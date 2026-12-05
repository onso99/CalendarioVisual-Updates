package com.example.calendario

import android.content.Context
import android.net.Uri
import android.util.Log
import org.json.JSONObject
import java.io.BufferedReader
import java.io.InputStreamReader
import java.util.zip.ZipInputStream

object PassParser {

    fun parsePass(context: Context, uri: Uri): PassItem? {
        return try {
            val mimeType = context.contentResolver.getType(uri) ?: ""
            val fileName = getFileName(context, uri)

            if (fileName.endsWith(".pkpass", ignoreCase = true) || mimeType.contains("pkpass", ignoreCase = true)) {
                parsePkpass(context, uri)
            } else {
                context.contentResolver.openInputStream(uri)?.use { inputStream ->
                    val reader = BufferedReader(InputStreamReader(inputStream))
                    val jsonStr = reader.readText()
                    val json = JSONObject(jsonStr)
                    jsonToPassItem(json, fileName)
                }
            }
        } catch (e: Exception) {
            Log.e("PassParser", "Error parsing pass", e)
            null
        }
    }

    private fun parsePkpass(context: Context, uri: Uri): PassItem? {
        try {
            context.contentResolver.openInputStream(uri)?.use { inputStream ->
                ZipInputStream(inputStream).use { zis ->
                    var entry = zis.nextEntry
                    var passJsonStr: String? = null
                    while (entry != null) {
                        if (entry.name.equals("pass.json", ignoreCase = true)) {
                            val reader = BufferedReader(InputStreamReader(zis))
                            passJsonStr = reader.readText()
                            break
                        }
                        zis.closeEntry()
                        entry = zis.nextEntry
                    }
                    if (passJsonStr != null) {
                        val json = JSONObject(passJsonStr)
                        return pkpassToJsonPassItem(json)
                    }
                }
            }
        } catch (e: Exception) {
            Log.e("PassParser", "Error reading .pkpass zip", e)
        }
        return null
    }

    private fun pkpassToJsonPassItem(json: JSONObject): PassItem {
        val orgName = json.optString("organizationName", "Pase")
        val desc = json.optString("description", "")

        val barcode = json.optJSONObject("barcode") ?: json.optJSONArray("barcodes")?.optJSONObject(0)
        val message = barcode?.optString("message") ?: ""
        val format = barcode?.optString("format") ?: "QR"

        val passTypeObj = json.optJSONObject("boardingPass")
            ?: json.optJSONObject("eventTicket")
            ?: json.optJSONObject("coupon")
            ?: json.optJSONObject("generic")
            ?: json.optJSONObject("ticket")

        val primaryFields = passTypeObj?.optJSONArray("primaryFields")?.optJSONObject(0)
        val secondaryFields = passTypeObj?.optJSONArray("secondaryFields")?.optJSONObject(0)
        val auxiliaryFields = passTypeObj?.optJSONArray("auxiliaryFields")?.optJSONObject(0)

        val title = primaryFields?.optString("label")?.let { "${primaryFields.optString("label")}: ${primaryFields.optString("value")}" } ?: orgName

        return PassItem(
            title = title,
            organizationName = orgName,
            description = desc,
            barcodeMessage = message.ifBlank { title },
            barcodeFormat = format,
            primaryFieldLabel = primaryFields?.optString("label"),
            primaryFieldValue = primaryFields?.optString("value"),
            secondaryFieldLabel = secondaryFields?.optString("label"),
            secondaryFieldValue = secondaryFields?.optString("value"),
            auxiliaryFieldLabel = auxiliaryFields?.optString("label"),
            auxiliaryFieldValue = auxiliaryFields?.optString("value"),
            backgroundColorHex = json.optString("backgroundColor"),
            rawJsonData = json.toString()
        )
    }

    private fun jsonToPassItem(json: JSONObject, fileName: String): PassItem {
        val manifest = json.optJSONObject("themeManifest")
        val title = manifest?.optString("name") ?: fileName
        return PassItem(
            title = title,
            organizationName = "Calendario Pass",
            description = "Pase importado",
            barcodeMessage = title,
            barcodeFormat = "QR",
            primaryFieldLabel = "Nombre",
            primaryFieldValue = title,
            secondaryFieldLabel = null,
            secondaryFieldValue = null,
            auxiliaryFieldLabel = null,
            auxiliaryFieldValue = null,
            backgroundColorHex = null,
            rawJsonData = json.toString()
        )
    }

    private fun getFileName(context: Context, uri: Uri): String {
        var fileName = "pase"
        context.contentResolver.query(uri, null, null, null, null)?.use { cursor ->
            val nameIndex = cursor.getColumnIndex(android.provider.OpenableColumns.DISPLAY_NAME)
            if (nameIndex != -1 && cursor.moveToFirst()) {
                fileName = cursor.getString(nameIndex)
            }
        }
        return fileName
    }
}
