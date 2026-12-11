package com.example.calendario

import org.json.JSONObject

data class PassDisplayField(
    val id: String,
    val label: String,
    val value: String
)

data class PassItem(
    val id: String = java.util.UUID.randomUUID().toString(),
    val title: String,
    val organizationName: String?,
    val description: String?,
    val barcodeMessage: String?,
    val barcodeFormat: String?,
    val barcodeAltText: String?,
    val headerLabel: String?,
    val headerValue: String?,
    val primaryFieldLabel: String?,
    val primaryFieldValue: String?,
    val destinationFieldLabel: String?,
    val destinationFieldValue: String?,
    val secondaryFieldLabel: String?,
    val secondaryFieldValue: String?,
    val auxiliaryFieldLabel: String?,
    val auxiliaryFieldValue: String?,
    val expiryDateText: String?,
    val logoPath: String?,
    val backgroundColorHex: String?,
    val labelColorHex: String?,
    val rawJsonData: String,
    val originalFilePath: String? = null,
    val cardDisplayFieldId: String? = null,
    val hiddenDetailFieldIds: Set<String> = emptySet()
)

fun PassItem.isTripPass(): Boolean {
    val raw = rawJsonData.lowercase()
    val titleLower = title.lowercase()
    val descLower = (description ?: "").lowercase()

    val isCardOrDiscount = titleLower.contains("tarjeta") || titleLower.contains("dorada") ||
            titleLower.contains("fideliz") || titleLower.contains("descuento") ||
            titleLower.contains("puntos") || titleLower.contains("club") ||
            descLower.contains("tarjeta") || descLower.contains("descuento") ||
            raw.contains("\"coupon\"") || raw.contains("\"generic\"")

    val isTripPattern = raw.contains("boardingpass") ||
            raw.contains("pktransittypetrain") ||
            raw.contains("pktransittypeair") ||
            raw.contains("pktransittypebus") ||
            raw.contains("eventticket") ||
            raw.contains("renfe") || raw.contains("iryo") || raw.contains("ouigo") ||
            raw.contains("iberia") || raw.contains("vueling") || raw.contains("alsa") ||
            titleLower.contains("viaje") || titleLower.contains("tren") || titleLower.contains("vuelo") ||
            titleLower.contains("entrada") || titleLower.contains("concierto") || titleLower.contains("teatro") || titleLower.contains("cine") ||
            descLower.contains("billete") || descLower.contains("embarque") || descLower.contains("entrada")

    return !isCardOrDiscount && isTripPattern
}

fun PassItem.getAuxiliaryFieldsList(): List<Pair<String, String>> {
    return try {
        val json = JSONObject(rawJsonData)
        val passTypeObj = json.optJSONObject("boardingPass")
            ?: json.optJSONObject("eventTicket")
            ?: json.optJSONObject("coupon")
            ?: json.optJSONObject("generic")
            ?: json.optJSONObject("ticket")
            ?: json.optJSONObject("storeCard")

        val auxArray = passTypeObj?.optJSONArray("auxiliaryFields") ?: return emptyList()
        val list = mutableListOf<Pair<String, String>>()
        for (i in 0 until auxArray.length()) {
            val obj = auxArray.optJSONObject(i) ?: continue
            val label = obj.optString("label", "")
            val value = obj.optString("value", "")
            if (label.isNotBlank() || value.isNotBlank()) {
                list.add(label to value)
            }
        }
        list
    } catch (_: Exception) {
        emptyList()
    }
}

fun PassItem.getSecondaryFieldsList(): List<Pair<String, String>> {
    return try {
        val json = JSONObject(rawJsonData)
        val passTypeObj = json.optJSONObject("boardingPass")
            ?: json.optJSONObject("eventTicket")
            ?: json.optJSONObject("coupon")
            ?: json.optJSONObject("generic")
            ?: json.optJSONObject("ticket")
            ?: json.optJSONObject("storeCard")

        val secArray = passTypeObj?.optJSONArray("secondaryFields") ?: return emptyList()
        val list = mutableListOf<Pair<String, String>>()
        for (i in 0 until secArray.length()) {
            val obj = secArray.optJSONObject(i) ?: continue
            val label = obj.optString("label", "")
            val value = obj.optString("value", "")
            if (label.isNotBlank() || value.isNotBlank()) {
                list.add(label to value)
            }
        }
        list
    } catch (_: Exception) {
        emptyList()
    }
}

fun PassItem.getAvailableCardFields(): List<PassDisplayField> {
    return try {
        val root = JSONObject(rawJsonData)
        val passType = listOf("boardingPass", "eventTicket", "coupon", "generic", "ticket", "storeCard")
            .firstNotNullOfOrNull { root.optJSONObject(it) }
            ?: return emptyList()
        val fieldNames = listOf("headerFields", "primaryFields", "secondaryFields", "auxiliaryFields")
        buildList {
            fieldNames.forEach { arrayName ->
                val fields = passType.optJSONArray(arrayName) ?: return@forEach
                for (index in 0 until fields.length()) {
                    val field = fields.optJSONObject(index) ?: continue
                    val value = field.optString("value").trim()
                    if (value.isBlank()) continue
                    val key = field.optString("key").trim()
                    val label = field.optString("label").trim().ifBlank { key }
                    if (label.isNotBlank()) {
                        val stablePart = key.ifBlank { index.toString() }
                        add(PassDisplayField("$arrayName:$stablePart", label, value))
                    }
                }
            }
        }
    } catch (_: Exception) {
        emptyList()
    }
}

fun PassItem.isExpired(): Boolean {
    if (!isTripPass()) return false
    try {
        val json = JSONObject(rawJsonData)
        val dateStr = json.optString("expirationDate").ifBlank { json.optString("relevantDate") }
        if (dateStr.isNotBlank()) {
            val parsedDate = try {
                java.time.OffsetDateTime.parse(dateStr).toLocalDate()
            } catch (_: Exception) {
                try {
                    java.time.LocalDate.parse(dateStr.substringBefore("T"))
                } catch (_: Exception) {
                    null
                }
            }
            if (parsedDate != null) {
                return parsedDate.isBefore(java.time.LocalDate.now())
            }
        }
    } catch (_: Exception) {}

    if (!expiryDateText.isNullOrBlank()) {
        try {
            val text = expiryDateText.trim()
            val parts = text.split("/", "-", ".")
            if (parts.size == 3) {
                val (d, m, y) = if (parts[0].length == 4) Triple(parts[2].toInt(), parts[1].toInt(), parts[0].toInt()) else Triple(parts[0].toInt(), parts[1].toInt(), parts[2].toInt())
                val date = java.time.LocalDate.of(y, m, d)
                return date.isBefore(java.time.LocalDate.now())
            }
        } catch (_: Exception) {}
    }
    return false
}
