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
                list.add(
                    PassItem(
                        id = obj.optString("id", java.util.UUID.randomUUID().toString()),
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
                        originalFilePath = obj.optString("originalFilePath").takeIf { it.isNotBlank() }
                    )
                )
            }
            list
        } catch (_: Exception) {
            emptyList()
        }
    }

    fun savePass(context: Context, pass: PassItem) {
        val current = getSavedPasses(context).toMutableList()
        current.removeAll { it.id == pass.id }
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
            }
            jsonArray.put(obj)
        }
        getPrefs(context).edit {
            putString(KEY_PASSES, jsonArray.toString())
        }
    }
}
