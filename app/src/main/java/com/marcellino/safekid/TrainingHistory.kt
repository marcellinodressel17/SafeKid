package com.marcellino.safekid

import com.google.firebase.Timestamp

data class TrainingHistory(
    val id: String = "",
    val datasetName: String = "",

    val totalData: Long = 0L,
    val trainSize: Long = 0L,
    val testSize: Long = 0L,

    val lowRiskCount: Long = 0L,
    val mediumRiskCount: Long = 0L,
    val highRiskCount: Long = 0L,

    val accuracy: Double = 0.0,
    val macroPrecision: Double = 0.0,
    val macroRecall: Double = 0.0,
    val macroF1: Double = 0.0,

    val trainedBy: String = "",
    val trainedAt: Timestamp? = null
)