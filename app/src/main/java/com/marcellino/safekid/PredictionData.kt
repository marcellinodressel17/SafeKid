package com.marcellino.safekid

data class PredictionData(
    val id: String = "",
    val ownerUid: String = "",
    val age: Int = 0,
    val gender: String = "",
    val duration: Double = 0.0,
    val contentType: String = "",
    val riskLevel: String = "",
    val confidence: Double = 0.0,
    val createdAt: Long = 0L
)