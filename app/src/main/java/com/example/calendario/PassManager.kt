package com.example.calendario

import android.content.Context
import android.content.SharedPreferences
import androidx.core.content.edit
import org.json.JSONArray
import org.json.JSONObject

object PassManager {
    private const val PREFS_NAME = "calendario_passes_prefs"
    private const val KEY_PASSES = "saved_passes_json"

    private fun getPrefs(context: Context): SharedPreferences {
        return context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
    }

    fun getSavedPasses(context: Context): List<PassItem> {
        val prefs = getPrefs(context)
        val jsonStr = prefs.getString(KEY_PASSES, null) ?: return emptyList()
        return try {
            val jsonArray = JSONArray(jsonStr)
            val list = mutableListOf<PassItem>()
            for (i in 0 until jsonArray.length()) {
                val obj = jsonArray.getJSONObject(i)
                val passId = obj.optString("id", java.util.UUID.randomUUID().toString())
                list.add(
                    PassItem(
                        id = passId,
                        title = obj.optString("title", "Pase"),
                        organizationName = obj.optString("organizationName").takeIf { it.isNotBlank() },
                        description = obj.optString("description").takeIf { it.isNotBlank() },
                        barcodeMessage = obj.optString("barcodeMessage").takeIf { it.isNotBlank() },
                        barcodeFormat = obj.optString("barcodeFormat").takeIf { it.isNotBlank() },
                        barcodeAltText = obj.optString("barcodeAltText").takeIf { it.isNotBlank() },
                        headerLabel = obj.optString("headerLabel").takeIf { it.isNotBlank() },
                        headerValue = obj.optString("headerValue").takeIf { it.isNotBlank() },
                        primaryFieldLabel = obj.optString("primaryFieldLabel").takeIf { it.isNotBlank() },
                        primaryFieldValue = obj.optString("primaryFieldValue").takeIf { it.isNotBlank() },
                        destinationFieldLabel = obj.optString("destinationFieldLabel").takeIf { it.isNotBlank() },
                        destinationFieldValue = obj.optString("destinationFieldValue").takeIf { it.isNotBlank() },
                        secondaryFieldLabel = obj.optString("secondaryFieldLabel").takeIf { it.isNotBlank() },
                        secondaryFieldValue = obj.optString("secondaryFieldValue").takeIf { it.isNotBlank() },
                        auxiliaryFieldLabel = obj.optString("auxiliaryFieldLabel").takeIf { it.isNotBlank() },
                        auxiliaryFieldValue = obj.optString("auxiliaryFieldValue").takeIf { it.isNotBlank() },
                        expiryDateText = obj.optString("expiryDateText").takeIf { it.isNotBlank() },
                        logoPath = obj.optString("logoPath").takeIf { it.isNotBlank() },
                        backgroundColorHex = obj.optString("backgroundColorHex").takeIf { it.isNotBlank() },
                        labelColorHex = obj.optString("labelColorHex").takeIf { it.isNotBlank() },
                        rawJsonData = obj.optString("rawJsonData", "{}"),
                        originalFilePath = obj.optString("originalFilePath").takeIf { it.isNotBlank() },
                        cardDisplayFieldId = obj.optString("cardDisplayFieldId").takeIf { it.isNotBlank() },
                        hiddenDetailFieldIds = obj.optJSONArray("hiddenDetailFieldIds")?.let { array ->
                            (0 until array.length()).mapNotNull { array.optString(it).takeIf(String::isNotBlank) }.toSet()
                        } ?: emptySet(),
                        passTypeIdentifier = obj.optString("passTypeIdentifier").takeIf { it.isNotBlank() },
                        serialNumber = obj.optString("serialNumber").takeIf { it.isNotBlank() } ?: "manual_$passId"
                    )
                )
            }
            val uniqueList = mutableListOf<PassItem>()
            val seenFingerprints = mutableSetOf<String>()
            for (item in list) {
                val fp = item.getPassFingerprint()
                if (seenFingerprints.add(fp)) {
                    uniqueList.add(item)
                }
            }
            if (uniqueList.size < list.size) {
                persistPasses(context, uniqueList)
            }
            uniqueList
        } catch (_: Exception) {
            emptyList()
        }
    }

    private fun getPassFingerprint(passObj: JSONObject): String {
        val rawJson = passObj.optString("rawJsonData", "{}")
        val isTrip = rawJson.contains("boardingPass") || rawJson.contains("eventTicket") ||
                    passObj.optString("headerValue").contains(":")
        if (isTrip) {
            return passObj.optString("id")
        }
        val title = passObj.optString("title").trim().lowercase()
        val barcode = passObj.optString("barcodeMessage").trim()
        val org = passObj.optString("organizationName").trim().lowercase()
        return if (barcode.isNotBlank()) {
            "content_${title}_${barcode}_${org}"
        } else {
            passObj.optString("id")
        }
    }

    fun savePass(context: Context, pass: PassItem) {
        val current = getSavedPasses(context).toMutableList()
        val fingerprint = pass.getPassFingerprint()
        val existingIndex = current.indexOfFirst {
            it.id == pass.id || it.getPassFingerprint() == fingerprint
        }

        if (existingIndex != -1) {
            val existing = current[existingIndex]
            val updatedPass = pass.copy(
                id = existing.id,
                originalFilePath = pass.originalFilePath ?: existing.originalFilePath
            )
            current[existingIndex] = updatedPass
        } else {

            current.add(0, pass)
        }
        persistPasses(context, current)
    }

    fun savePassForceNew(context: Context, pass: PassItem) {
        val current = getSavedPasses(context).toMutableList()
        current.removeAll { existing -> existing.id == pass.id }
        current.add(0, pass)
        persistPasses(context, current)
    }

    fun deletePass(context: Context, passId: String) {
        val current = getSavedPasses(context).toMutableList()
        val removed = current.filter { it.id == passId }
        current.removeAll { it.id == passId }
        persistPasses(context, current)
        removed.forEach { pass ->
            pass.originalFilePath?.let { java.io.File(it).delete() }
            pass.logoPath?.let { java.io.File(it).delete() }
        }
    }

    fun savePassesOrder(context: Context, passes: List<PassItem>) {
        persistPasses(context, passes)
    }

    fun updatePresentation(context: Context, updatedPass: PassItem) {
        val passes = getSavedPasses(context).map { pass ->
            if (pass.id == updatedPass.id) updatedPass else pass
        }
        persistPasses(context, passes)
    }

    fun exportPassesForBackup(context: Context): JSONArray {
        val stored = JSONArray(getPrefs(context).getString(KEY_PASSES, "[]") ?: "[]")
        val backup = JSONArray()
        for (index in 0 until stored.length()) {
            val pass = stored.optJSONObject(index)?.let { JSONObject(it.toString()) } ?: continue
            val originalPath = pass.optString("originalFilePath")
            val logoPath = pass.optString("logoPath")
            pass.put("originalFileName", originalPath.takeIf { it.isNotBlank() }?.let { java.io.File(it).name } ?: "")
            pass.put("originalFileBase64", readFileAsBase64(originalPath))
            pass.put("logoBase64", readFileAsBase64(logoPath))
            pass.put("originalFilePath", "")
            pass.put("logoPath", "")
            backup.put(pass)
        }
        return backup
    }

    fun restorePassesFromBackup(context: Context, backup: JSONArray) {
        val oldPasses = getSavedPasses(context)
        val restored = JSONArray()
        val seenFingerprints = mutableSetOf<String>()

        for (index in 0 until backup.length()) {
            val pass = backup.optJSONObject(index)?.let { JSONObject(it.toString()) } ?: continue
            val fingerprint = getPassFingerprint(pass)
            if (fingerprint.isNotBlank() && fingerprint.startsWith("content_") && !seenFingerprints.add(fingerprint)) {
                continue
            }

            val safeId = pass.optString("id").ifBlank { java.util.UUID.randomUUID().toString() }
            val originalName = pass.optString("originalFileName")
            val originalExtension = originalName.substringAfterLast('.', "").replace(Regex("[^A-Za-z0-9]"), "")
            val originalPath = writeBase64File(
                context,
                "passes",
                "backup_${java.util.UUID.randomUUID()}${if (originalExtension.isNotBlank()) ".$originalExtension" else ""}",
                pass.optString("originalFileBase64")
            )
            val logoPath = writeBase64File(
                context,
                "",
                "pass_logo_backup_${java.util.UUID.randomUUID()}.png",
                pass.optString("logoBase64")
            )

            pass.remove("originalFileBase64")
            pass.remove("originalFileName")
            pass.remove("logoBase64")
            pass.put("id", safeId)
            pass.put("originalFilePath", originalPath ?: "")
            pass.put("logoPath", logoPath ?: "")
            restored.put(pass)
        }

        getPrefs(context).edit {
            putString(KEY_PASSES, restored.toString())
        }
        oldPasses.forEach { pass ->
            deleteManagedPassFile(context, pass.originalFilePath, "passes")
            deleteManagedPassFile(context, pass.logoPath, "pass_logo_")
        }
    }

    fun mergePassesFromBackup(context: Context, remoteBackup: JSONArray) {
        val merged = exportPassesForBackup(context)
        val seenFingerprints = (0 until merged.length()).mapNotNull { index ->
            merged.optJSONObject(index)?.let { getPassFingerprint(it) }
        }.filter { it.isNotBlank() && it.startsWith("content_") }.toMutableSet()
        val localIds = (0 until merged.length()).mapNotNull { merged.optJSONObject(it)?.optString("id") }.toMutableSet()

        for (index in 0 until remoteBackup.length()) {
            val pass = remoteBackup.optJSONObject(index) ?: continue
            val id = pass.optString("id")
            val fingerprint = getPassFingerprint(pass)
            val isDuplicateFingerprint = fingerprint.startsWith("content_") && !seenFingerprints.add(fingerprint)
            if (!isDuplicateFingerprint && (id.isBlank() || localIds.add(id))) {
                merged.put(JSONObject(pass.toString()))
            }
        }
        restorePassesFromBackup(context, merged)
    }

    private fun readFileAsBase64(path: String): String {
        if (path.isBlank()) return ""
        return try {
            val file = java.io.File(path)
            if (file.isFile) android.util.Base64.encodeToString(file.readBytes(), android.util.Base64.NO_WRAP) else ""
        } catch (_: Exception) {
            ""
        }
    }

    private fun writeBase64File(context: Context, directoryName: String, fileName: String, encoded: String): String? {
        if (encoded.isBlank()) return null
        return try {
            val directory = if (directoryName.isBlank()) context.filesDir else java.io.File(context.filesDir, directoryName)
            if (!directory.exists()) directory.mkdirs()
            val file = java.io.File(directory, fileName)
            file.writeBytes(android.util.Base64.decode(encoded, android.util.Base64.DEFAULT))
            file.absolutePath
        } catch (_: Exception) {
            null
        }
    }

    private fun deleteManagedPassFile(context: Context, path: String?, managedPrefix: String) {
        if (path.isNullOrBlank()) return
        try {
            val file = java.io.File(path).canonicalFile
            val filesDir = context.filesDir.canonicalFile
            val isManaged = if (managedPrefix == "passes") {
                file.parentFile == java.io.File(filesDir, "passes").canonicalFile
            } else {
                file.parentFile == filesDir && file.name.startsWith(managedPrefix)
            }
            if (isManaged) file.delete()
        } catch (_: Exception) {}
    }

    private fun persistPasses(context: Context, passes: List<PassItem>) {
        val jsonArray = JSONArray()
        passes.forEach { pass ->
            val obj = JSONObject().apply {
                put("id", pass.id)
                put("title", pass.title)
                put("organizationName", pass.organizationName ?: "")
                put("description", pass.description ?: "")
                put("barcodeMessage", pass.barcodeMessage ?: "")
                put("barcodeFormat", pass.barcodeFormat ?: "")
                put("barcodeAltText", pass.barcodeAltText ?: "")
                put("headerLabel", pass.headerLabel ?: "")
                put("headerValue", pass.headerValue ?: "")
                put("primaryFieldLabel", pass.primaryFieldLabel ?: "")
                put("primaryFieldValue", pass.primaryFieldValue ?: "")
                put("destinationFieldLabel", pass.destinationFieldLabel ?: "")
                put("destinationFieldValue", pass.destinationFieldValue ?: "")
                put("secondaryFieldLabel", pass.secondaryFieldLabel ?: "")
                put("secondaryFieldValue", pass.secondaryFieldValue ?: "")
                put("auxiliaryFieldLabel", pass.auxiliaryFieldLabel ?: "")
                put("auxiliaryFieldValue", pass.auxiliaryFieldValue ?: "")
                put("expiryDateText", pass.expiryDateText ?: "")
                put("logoPath", pass.logoPath ?: "")
                put("backgroundColorHex", pass.backgroundColorHex ?: "")
                put("labelColorHex", pass.labelColorHex ?: "")
                put("rawJsonData", pass.rawJsonData)
                put("originalFilePath", pass.originalFilePath ?: "")
                put("cardDisplayFieldId", pass.cardDisplayFieldId ?: "")
                put("hiddenDetailFieldIds", JSONArray(pass.hiddenDetailFieldIds))
                put("passTypeIdentifier", pass.passTypeIdentifier ?: "")
                put("serialNumber", pass.serialNumber ?: "")
            }
            jsonArray.put(obj)
        }
        getPrefs(context).edit {
            putString(KEY_PASSES, jsonArray.toString())
        }
    }
}
