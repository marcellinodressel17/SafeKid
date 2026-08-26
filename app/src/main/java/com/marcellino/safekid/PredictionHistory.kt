package com.marcellino.safekid

import com.google.firebase.Timestamp

data class PredictionHistory(
    val id: String = "",
    val ownerUid: String = "",

    // 8 Fitur Input Dataset Utama SafeKid
    val usia: Int = 0,
    val dailyUsageHours: Double = 0.0,
    val sleepHours: Double = 0.0,
    val screenTimeBeforeBed: Double = 0.0,
    val phoneChecksPerDay: Double = 0.0,
    val timeOnSocialMedia: Double = 0.0,
    val timeOnGaming: Double = 0.0,
    val timeOnEducation: Double = 0.0,

    // Hasil Prediksi
    val hasil: Int = 0, // Label: 0 (Rendah), 1 (Sedang), 2 (Tinggi)
    val tingkatRisiko: String = "",
    val confidence: Int = 0,

    // Metriks & Metadata Model
    val akurasiModel: Double = 0.0,
    val macroF1: Double = 0.0,
    val modelId: String = "",
    val dataset: String = "",
    val waktuPelatihan: String = "",

    // Informasi Tanggal
    val tanggal: String = "",
    val createdAt: Timestamp? = null
)