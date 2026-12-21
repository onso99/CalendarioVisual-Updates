package com.example.calendario

import android.content.Context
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
    val hiddenDetailFieldIds: Set<String> = emptySet(),
    val passTypeIdentifier: String? = null,
    val serialNumber: String? = null
)

fun PassItem.getPassFingerprint(): String {
    val typeId = passTypeIdentifier?.trim()?.lowercase() ?: ""
    val serial = serialNumber?.trim() ?: ""
    if (typeId.isNotBlank() && serial.isNotBlank()) {
        return "${typeId}_${serial}"
    }
    if (serial.isNotBlank()) {
        return serial
    }
    return "manual_$id"
}

fun PassItem.isManuallyCreated(): Boolean = originalFilePath.isNullOrBlank()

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

fun PassItem.getParsedExpiryDate(): java.time.LocalDate? {
    try {
        val json = JSONObject(rawJsonData)
        val dateStr = json.optString("expirationDate").ifBlank { json.optString("relevantDate") }
        if (dateStr.isNotBlank()) {
            try {
                return java.time.OffsetDateTime.parse(dateStr).toLocalDate()
            } catch (_: Exception) {
                try {
                    return java.time.LocalDate.parse(dateStr.substringBefore("T"))
                } catch (_: Exception) {}
            }
        }
    } catch (_: Exception) {}

    if (!expiryDateText.isNullOrBlank()) {
        try {
            val text = expiryDateText.trim()
            val parts = text.split("/", "-", ".")
            if (parts.size == 3) {
                val (d, m, y) = if (parts[0].length == 4) Triple(parts[2].toInt(), parts[1].toInt(), parts[0].toInt()) else Triple(parts[0].toInt(), parts[1].toInt(), parts[2].toInt())
                return java.time.LocalDate.of(y, m, d)
            }
        } catch (_: Exception) {}
    }
    return null
}

fun PassItem.isExpired(): Boolean {
    if (!isTripPass()) return false
    val date = getParsedExpiryDate()
    return date?.isBefore(java.time.LocalDate.now()) ?: false
}

fun String.stripLeadingZeros(): String {
    return this.replace(Regex("(?<=\\D|^)0+(?=\\d)"), "")
}

data class CalendarPassData(
    val title: String,
    val description: String,
    val dateStr: String, // YYYY-MM-DD
    val startTime: String?, // HH:mm
    val endTime: String? // HH:mm
)

fun PassItem.generateCalendarPassData(context: Context): CalendarPassData {
    val raw = rawJsonData
    var timeStr: String? = null
    var endTimeStr: String? = null
    var dateStr: String = java.time.LocalDate.now().toString()
    var destinationName = ""
    var trainNum = ""
    var carNum = ""
    var seatNum = ""

    try {
        val root = JSONObject(raw)
        val passType = listOf("boardingPass", "eventTicket", "coupon", "generic", "ticket", "storeCard")
            .firstNotNullOfOrNull { root.optJSONObject(it) }

        // 1. Extraer fecha y hora de SALIDA y LLEGADA
        val depVal = root.optString("departureDate").ifBlank { passType?.optString("departureDate") ?: "" }
        if (depVal.isNotBlank()) {
            try {
                val odt = java.time.OffsetDateTime.parse(depVal)
                dateStr = odt.toLocalDate().toString()
                timeStr = odt.toLocalTime().format(java.time.format.DateTimeFormatter.ofPattern("HH:mm"))
            } catch (_: Exception) {
                try {
                    val ldt = java.time.LocalDateTime.parse(depVal.substringBefore("Z"))
                    dateStr = ldt.toLocalDate().toString()
                    timeStr = ldt.toLocalTime().format(java.time.format.DateTimeFormatter.ofPattern("HH:mm"))
                } catch (_: Exception) {}
            }
        }
        val arrVal = root.optString("arrivalDate").ifBlank { passType?.optString("arrivalDate") ?: "" }
        if (arrVal.isNotBlank()) {
            try {
                val odt = java.time.OffsetDateTime.parse(arrVal)
                endTimeStr = odt.toLocalTime().format(java.time.format.DateTimeFormatter.ofPattern("HH:mm"))
            } catch (_: Exception) {
                try {
                    val ldt = java.time.LocalDateTime.parse(arrVal.substringBefore("Z"))
                    endTimeStr = ldt.toLocalTime().format(java.time.format.DateTimeFormatter.ofPattern("HH:mm"))
                } catch (_: Exception) {}
            }
        }

        if (timeStr == null) {
            val relVal = root.optString("relevantDate").ifBlank { passType?.optString("relevantDate") ?: "" }
            if (relVal.isNotBlank()) {
                try {
                    val odt = java.time.OffsetDateTime.parse(relVal)
                    dateStr = odt.toLocalDate().toString()
                    timeStr = odt.toLocalTime().format(java.time.format.DateTimeFormatter.ofPattern("HH:mm"))
                } catch (_: Exception) {}
            }
        }

        val primaryArr = passType?.optJSONArray("primaryFields")
        if (timeStr == null && primaryArr != null && primaryArr.length() > 0) {
            val p0 = primaryArr.optJSONObject(0)
            if (p0 != null && (p0.optString("key") == "boardingTime" || p0.optString("label").contains("OURENSE", true))) {
                val pVal = p0.optString("value")
                val match = Regex("\\d{1,2}:\\d{2}").find(pVal)
                if (match != null) timeStr = match.value
            }
        }

        // 2. Extraer Destino (Prioridad 1: primaryFields donde key == "destino", tomando label)
        if (primaryArr != null) {
            for (i in 0 until primaryArr.length()) {
                val obj = primaryArr.optJSONObject(i) ?: continue
                val key = obj.optString("key")
                val valStr = obj.optString("value")
                if (key.equals("destino", ignoreCase = true)) {
                    val labelVal = obj.optString("label").trim()
                    if (labelVal.isNotBlank()) {
                        destinationName = labelVal
                    }
                    val matchTime = Regex("\\d{1,2}:\\d{2}").find(valStr)
                    if (matchTime != null && endTimeStr == null) {
                        endTimeStr = matchTime.value
                    }
                }
            }
        }

        if (destinationName.isBlank()) {
            val headerArr = passType?.optJSONArray("headerFields")
            if (headerArr != null) {
                for (i in 0 until headerArr.length()) {
                    val obj = headerArr.optJSONObject(i) ?: continue
                    val label = obj.optString("label").trim()
                    if (label.startsWith("Viaje a:", ignoreCase = true)) {
                        destinationName = label.substringAfter("Viaje a:").trim()
                        break
                    }
                }
            }
        }

        if (destinationName.isBlank() && !destinationFieldValue.isNullOrBlank()) {
            destinationName = destinationFieldValue
        }

        // 3. Extraer Acomodación: Tren, Coche, Asiento
        val allFields = mutableListOf<JSONObject>()
        listOf("auxiliaryFields", "secondaryFields", "headerFields", "primaryFields").forEach { arrayName ->
            val arr = passType?.optJSONArray(arrayName) ?: return@forEach
            for (i in 0 until arr.length()) {
                arr.optJSONObject(i)?.let { allFields.add(it) }
            }
        }

        val trainObj = allFields.find { f ->
            val k = f.optString("key").lowercase()
            val l = f.optString("label").lowercase()
            k == "tren" || k == "train" || l.contains("tren") || l.contains("train") || l.contains("vuelo") || l.contains("flight")
        }
        if (trainObj != null) trainNum = trainObj.optString("value")

        val carObj = allFields.find { f ->
            val k = f.optString("key").lowercase()
            val l = f.optString("label").lowercase()
            k == "coche" || k == "car" || k == "wagon" || l.contains("coche") || l.contains("vagón") || l.contains("wagon")
        }
        if (carObj != null) carNum = carObj.optString("value")

        val seatObj = allFields.find { f ->
            val k = f.optString("key").lowercase()
            val l = f.optString("label").lowercase()
            k == "asiento" || k == "seat" || k == "place" || l.contains("asiento") || l.contains("seat") || l.contains("plaza")
        }
        if (seatObj != null) seatNum = seatObj.optString("value")

        if (trainNum.isBlank() && !headerValue.isNullOrBlank() && !headerValue.contains(":")) {
            trainNum = headerValue
        }

    } catch (_: Exception) {}

    if (timeStr == null && !headerValue.isNullOrBlank()) {
        val match = Regex("\\d{1,2}:\\d{2}").find(headerValue)
        if (match != null) timeStr = match.value
    }

    val formattedDest = (destinationName.ifBlank { destinationFieldValue ?: title }).take(14).trim().stripLeadingZeros()

    val transportParts = mutableListOf<String>()
    val cleanTrain = trainNum.trim().stripLeadingZeros()
    val cleanCar = carNum.trim().stripLeadingZeros()
    val cleanSeat = seatNum.trim().stripLeadingZeros()

    if (cleanTrain.isNotBlank() && cleanTrain != formattedDest && !cleanTrain.contains(":")) {
        transportParts.add(cleanTrain)
    }
    if (cleanCar.isNotBlank()) {
        transportParts.add(cleanCar)
    }
    if (cleanSeat.isNotBlank()) {
        transportParts.add(cleanSeat)
    }

    val titleComponents = mutableListOf<String>()
    if (formattedDest.isNotBlank()) titleComponents.add(formattedDest)
    if (transportParts.isNotEmpty()) {
        titleComponents.add(transportParts.joinToString("-"))
    }

    val calendarTitle = titleComponents.joinToString(" ").take(60)

    val fieldsList = (getAuxiliaryFieldsList() + getSecondaryFieldsList())
        .filter { (l, v) -> l.isNotBlank() || v.isNotBlank() }
    val descBuilder = StringBuilder()
    descBuilder.append(context.getString(R.string.pass_share_title_prefix, title))
    if (!organizationName.isNullOrBlank()) descBuilder.append(context.getString(R.string.pass_share_organizer_prefix, organizationName))
    if (!expiryDateText.isNullOrBlank()) {
        val expiryTrim = expiryDateText.trim()
        if (expiryTrim.startsWith("fecha", ignoreCase = true)) {
            descBuilder.append("$expiryTrim\n")
        } else {
            descBuilder.append(context.getString(R.string.pass_share_expiry_prefix, expiryTrim))
        }
    }
    if (fieldsList.isNotEmpty()) {
        descBuilder.append(context.getString(R.string.pass_share_details_header))
        fieldsList.forEach { pair ->
            val l = pair.first.trim()
            val v = pair.second.trim()
            if (l.isNotBlank() && v.isNotBlank()) {
                descBuilder.append("- $l: $v\n")
            } else if (v.isNotBlank()) {
                descBuilder.append("- $v\n")
            }
        }
    }

    return CalendarPassData(
        title = calendarTitle,
        description = descBuilder.toString().trim(),
        dateStr = dateStr,
        startTime = timeStr,
        endTime = endTimeStr
    )
}

fun PassItem.toPreFilledFestivo(targetCalendarId: Long = -1L, context: Context): Festivo {
    val calendarData = generateCalendarPassData(context)
    val parsedDate = try {
        java.time.LocalDate.parse(calendarData.dateStr)
    } catch (_: Exception) {
        java.time.LocalDate.now()
    }
    val startTime = calendarData.startTime?.let {
        try { java.time.LocalTime.parse(it) } catch (_: Exception) { null }
    }
    val endTime = calendarData.endTime?.let {
        try { java.time.LocalTime.parse(it) } catch (_: Exception) { null }
    } ?: startTime?.plusHours(2)

    return Festivo(
        id = 0L,
        title = calendarData.title,
        description = calendarData.description,
        date = parsedDate,
        startTime = startTime,
        endTime = endTime,
        isAllDay = startTime == null,
        calendarId = targetCalendarId,
        isFromHolidaySource = false,
        rrule = null
    )
}
