package com.example.calendario

data class PassItem(
    val id: String = java.util.UUID.randomUUID().toString(),
    val title: String,
    val organizationName: String?,
    val description: String?,
    val barcodeMessage: String?,
    val barcodeFormat: String?,
    val headerLabel: String?,
    val headerValue: String?,
    val primaryFieldLabel: String?,
    val primaryFieldValue: String?,
    val secondaryFieldLabel: String?,
    val secondaryFieldValue: String?,
    val auxiliaryFieldLabel: String?,
    val auxiliaryFieldValue: String?,
    val expiryDateText: String?,
    val logoPath: String?,
    val backgroundColorHex: String?,
    val labelColorHex: String?,
    val rawJsonData: String
)
