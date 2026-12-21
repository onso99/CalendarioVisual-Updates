package com.example.calendario

import android.content.Context
import android.net.Uri
import android.util.Log
import org.json.JSONObject
import java.io.BufferedReader
import java.io.File
import java.io.FileOutputStream
import java.io.InputStreamReader
import java.util.zip.ZipInputStream

object PassParser {

    fun parsePass(context: Context, uri: Uri): PassItem? {
        return try {
            val mimeType = context.contentResolver.getType(uri) ?: ""
            val fileName = getFileName(context, uri)
            LogCollector.addLog("PASES: Importando archivo -> '$fileName' (Mime: $mimeType)")

            if (fileName.endsWith(".pkpass", ignoreCase = true) ||
                mimeType.contains("pkpass", ignoreCase = true) ||
                isZipUri(context, uri)
            ) {
                parsePkpass(context, uri)
            } else {
                context.contentResolver.openInputStream(uri)?.use { inputStream ->
                    val reader = BufferedReader(InputStreamReader(inputStream))
                    val jsonStr = reader.readText()
                    val json = JSONObject(jsonStr)
                    LogCollector.addLog("PASES: JSON genérico leído con éxito")
                    jsonToPassItem(context, json, fileName).copy(originalFilePath = saveImportedFile(context, uri, fileName))
                }
            }
        } catch (e: Exception) {
            Log.e("PassParser", "Error parsing pass", e)
            LogCollector.addLog("PASES: ERROR de parseo -> ${e.message}")
            null
        }
    }

    private fun parsePkpass(context: Context, uri: Uri): PassItem? {
        try {
            val passId = java.util.UUID.randomUUID().toString()
            val sourceFileName = getFileName(context, uri).ifBlank { "pass.pkpass" }
            val originalFilePath = saveImportedFile(context, uri, sourceFileName)
            var passJsonStr: String? = null
            var logoBytes: ByteArray? = null

            context.contentResolver.openInputStream(uri)?.use { inputStream ->
                ZipInputStream(inputStream).use { zis ->
                    var entry = zis.nextEntry
                    while (entry != null) {
                        val name = entry.name.lowercase()
                        LogCollector.addLog("PASES: Fichero en ZIP -> '${entry.name}'")
                        when {
                            name.endsWith("pass.json") -> {
                                val reader = BufferedReader(InputStreamReader(zis))
                                passJsonStr = reader.readText()
                                LogCollector.addLog("PASES: pass.json encontrado y leído (${passJsonStr.length} chars)")
                            }
                            name.endsWith("logo.png") || name.endsWith("logo@2x.png") -> {
                                logoBytes = zis.readBytes()
                                LogCollector.addLog("PASES: Logo encontrado en ZIP ('${entry.name}', ${logoBytes.size} bytes)")
                            }
                        }
                        zis.closeEntry()
                        entry = zis.nextEntry
                    }
                }
            }

            var logoPath: String? = null
            if (logoBytes != null) {
                val logoFile = File(context.filesDir, "pass_logo_$passId.png")
                FileOutputStream(logoFile).use { fos ->
                    fos.write(logoBytes)
                }
                logoPath = logoFile.absolutePath
                LogCollector.addLog("PASES: Logo guardado en '$logoPath'")
            } else {
                LogCollector.addLog("PASES: AVISO -> No se encontró ningún fichero logo.png en el ZIP")
            }

            if (passJsonStr != null) {
                val json = JSONObject(passJsonStr)
                return pkpassToJsonPassItem(context, json, logoPath).copy(originalFilePath = originalFilePath)
            } else {
                LogCollector.addLog("PASES: ERROR -> pass.json no encontrado dentro del archivo .pkpass")
            }
        } catch (e: Exception) {
            Log.e("PassParser", "Error reading .pkpass zip", e)
            LogCollector.addLog("PASES: ERROR leyendo ZIP .pkpass -> ${e.message}")
        }
        return null
    }

    private fun saveImportedFile(context: Context, uri: Uri, originalName: String): String {
        val directory = File(context.filesDir, "passes").apply { mkdirs() }
        val safeName = originalName.substringAfterLast('/').substringAfterLast('\\')
            .replace(Regex("[^A-Za-z0-9._-]"), "_")
        val target = File(directory, "${java.util.UUID.randomUUID()}_$safeName")
        context.contentResolver.openInputStream(uri)?.use { input ->
            FileOutputStream(target).use { output -> input.copyTo(output) }
        } ?: throw IllegalStateException(context.getString(R.string.error_reading_pass_file))
        return target.absolutePath
    }

    private fun pkpassToJsonPassItem(context: Context, json: JSONObject, logoPath: String?): PassItem {
        val orgName = json.optString("organizationName", context.getString(R.string.pass_header_label))
        val desc = json.optString("description", "")

        val barcode = json.optJSONObject("barcode") ?: json.optJSONArray("barcodes")?.optJSONObject(0)
        val message = barcode?.optString("message") ?: ""
        val format = barcode?.optString("format") ?: "QR"
        val altText = barcode?.optString("altText")

        val passTypeObj = json.optJSONObject("boardingPass")
            ?: json.optJSONObject("eventTicket")
            ?: json.optJSONObject("coupon")
            ?: json.optJSONObject("generic")
            ?: json.optJSONObject("ticket")

        val headerFields = passTypeObj?.optJSONArray("headerFields")?.optJSONObject(0)
        val headerLabel = headerFields?.optString("label")
        val headerValue = headerFields?.optString("value")

        val primaryArray = passTypeObj?.optJSONArray("primaryFields")
        val p0 = primaryArray?.optJSONObject(0)
        val p1 = primaryArray?.optJSONObject(1)

        val secondaryArray = passTypeObj?.optJSONArray("secondaryFields")
        val s0 = secondaryArray?.optJSONObject(0)
        val s1 = secondaryArray?.optJSONObject(1)

        val expiryText = findExpiryDate(passTypeObj, json)

        val title = headerLabel?.let { "$headerLabel: $headerValue" } ?: p0?.optString("label")?.let { "${p0.optString("label")}: ${p0.optString("value")}" } ?: orgName

        LogCollector.addLog("PASES: Mapeo OK -> orgName='$orgName', headerLabel='$headerLabel', headerValue='$headerValue', altText='$altText', title='$title'")

        return PassItem(
            title = title,
            organizationName = orgName,
            description = desc,
            barcodeMessage = message.ifBlank { title },
            barcodeFormat = format,
            barcodeAltText = altText,
            headerLabel = headerLabel,
            headerValue = headerValue,
            primaryFieldLabel = p0?.optString("label"),
            primaryFieldValue = p0?.optString("value"),
            destinationFieldLabel = p1?.optString("label"),
            destinationFieldValue = p1?.optString("value"),
            secondaryFieldLabel = s0?.optString("label"),
            secondaryFieldValue = s0?.optString("value"),
            auxiliaryFieldLabel = s1?.optString("label"),
            auxiliaryFieldValue = s1?.optString("value"),
            expiryDateText = expiryText,
            logoPath = logoPath,
            backgroundColorHex = json.optString("backgroundColor"),
            labelColorHex = json.optString("labelColor"),
            rawJsonData = json.toString(),
            passTypeIdentifier = json.optString("passTypeIdentifier").takeIf { it.isNotBlank() },
            serialNumber = json.optString("serialNumber").takeIf { it.isNotBlank() }
        )
    }

    private fun findExpiryDate(passTypeObj: JSONObject?, rootJson: JSONObject): String? {
        val rootExp = rootJson.optString("expirationDate")
        if (rootExp.isNotBlank()) return formatPassDate(rootExp)

        val storeCardObj = rootJson.optJSONObject("storeCard")

        val arrays = listOf(
            passTypeObj?.optJSONArray("auxiliaryFields"),
            passTypeObj?.optJSONArray("backFields"),
            passTypeObj?.optJSONArray("secondaryFields"),
            passTypeObj?.optJSONArray("primaryFields"),
            passTypeObj?.optJSONArray("headerFields"),
            storeCardObj?.optJSONArray("headerFields"),
            storeCardObj?.optJSONArray("primaryFields"),
            storeCardObj?.optJSONArray("secondaryFields"),
            storeCardObj?.optJSONArray("auxiliaryFields"),
            storeCardObj?.optJSONArray("backFields")
        )

        for (arr in arrays) {
            if (arr != null) {
                for (i in 0 until arr.length()) {
                    val obj = arr.optJSONObject(i) ?: continue
                    val label = obj.optString("label", "").trim()
                    val key = obj.optString("key", "").trim().lowercase()
                    val value = obj.optString("value", "").trim()

                    val labelLower = label.lowercase()
                    if (labelLower.contains("caduc") || labelLower.contains("validez") || labelLower.contains("valid") || labelLower.contains("expir") ||
                        key.contains("caduc") || key.contains("validez") || key.contains("valid") || key.contains("expir") || key.contains("caduca") ||
                        labelLower.contains("fecha") || labelLower.contains("date") || key.contains("date")) {
                        if (value.isNotBlank()) {
                            return if (label.isNotBlank() && !label.equals(value, ignoreCase = true)) {
                                "$label: $value"
                            } else {
                                value
                            }
                        }
                    }
                }
            }
        }
        return null
    }

    private fun formatPassDate(dateStr: String): String {
        return try {
            if (dateStr.contains("T")) {
                val parts = dateStr.split("T")[0].split("-")
                if (parts.size == 3) "${parts[2]}/${parts[1]}/${parts[0]}" else dateStr
            } else dateStr
        } catch (_: Exception) {
            dateStr
        }
    }

    private fun jsonToPassItem(context: Context, json: JSONObject, fileName: String): PassItem {
        val manifest = json.optJSONObject("themeManifest")
        val title = manifest?.optString("name") ?: fileName
        LogCollector.addLog("PASES: Mapeo JSON genérico -> title='$title'")
        return PassItem(
            title = title,
            organizationName = context.getString(R.string.pass_default_organization),
            description = context.getString(R.string.pass_imported_description),
            barcodeMessage = title,
            barcodeFormat = "QR",
            barcodeAltText = null,
            headerLabel = context.getString(R.string.pass_header_label),
            headerValue = title,
            primaryFieldLabel = context.getString(R.string.pass_label_origin),
            primaryFieldValue = title,
            destinationFieldLabel = context.getString(R.string.pass_label_destination),
            destinationFieldValue = title,
            secondaryFieldLabel = context.getString(R.string.pass_label_passenger),
            secondaryFieldValue = context.getString(R.string.pass_preview_holder_name),
            auxiliaryFieldLabel = context.getString(R.string.pass_label_booking_reference),
            auxiliaryFieldValue = context.getString(R.string.pass_default_reference),
            expiryDateText = null,
            logoPath = null,
            backgroundColorHex = null,
            labelColorHex = null,
            rawJsonData = json.toString(),
            originalFilePath = null
        )
    }

    fun isZipUri(context: Context, uri: Uri): Boolean {
        return try {
            context.contentResolver.openInputStream(uri)?.use { stream ->
                val header = ByteArray(2)
                val read = stream.read(header)
                read == 2 && header[0] == 0x50.toByte() && header[1] == 0x4B.toByte()
            } ?: false
        } catch (_: Exception) {
            false
        }
    }

    fun getFileName(context: Context, uri: Uri): String {
        var fileName = "pase"
        try {
            context.contentResolver.query(uri, null, null, null, null)?.use { cursor ->
                val nameIndex = cursor.getColumnIndex(android.provider.OpenableColumns.DISPLAY_NAME)
                if (nameIndex != -1 && cursor.moveToFirst()) {
                    fileName = cursor.getString(nameIndex) ?: "pase"
                }
            }
        } catch (_: Exception) {}
        return fileName
    }
}
