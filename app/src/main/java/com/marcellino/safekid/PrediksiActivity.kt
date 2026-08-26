package com.marcellino.safekid

import android.content.res.ColorStateList
import android.os.Bundle
import android.view.View
import android.widget.Button
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.ProgressBar
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class PrediksiActivity : AppCompatActivity() {

    private lateinit var auth: FirebaseAuth
    private lateinit var firestore: FirebaseFirestore

    // Input Views
    private lateinit var inputUsia: EditText
    private lateinit var inputDailyUsage: EditText
    private lateinit var inputSleepHours: EditText
    private lateinit var inputScreenBeforeBed: EditText
    private lateinit var inputPhoneChecks: EditText
    private lateinit var inputSocialMedia: EditText
    private lateinit var inputGaming: EditText
    private lateinit var inputEducation: EditText
    private lateinit var btnPrediksi: Button

    // Result Views
    private lateinit var layoutHasil: LinearLayout
    private lateinit var layoutConfidence: LinearLayout
    private lateinit var tvHasil: TextView
    private lateinit var tvConfidence: TextView
    private lateinit var tvDataset: TextView
    private lateinit var tvCatatanRisiko: TextView
    private lateinit var tvDatasetConfidence: TextView
    private lateinit var progressConfidence: ProgressBar
    private lateinit var tvConfidenceValue: TextView

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_prediksi)

        ModelManager.initialize(applicationContext)
        auth = FirebaseAuth.getInstance()
        firestore = FirebaseFirestore.getInstance()

        initViews()
        resetResultVisibility()

        sinkronkanModelAktif(btnPrediksi)

        btnPrediksi.setOnClickListener {
            prosesPrediksi()
        }
    }

    private fun initViews() {
        // Inputs
        inputUsia = findViewById(R.id.inputUsia)
        inputDailyUsage = findViewById(R.id.inputDailyUsage)
        inputSleepHours = findViewById(R.id.inputSleepHours)
        inputScreenBeforeBed = findViewById(R.id.inputScreenBeforeBed)
        inputPhoneChecks = findViewById(R.id.inputPhoneChecks)
        inputSocialMedia = findViewById(R.id.inputSocialMedia)
        inputGaming = findViewById(R.id.inputGaming)
        inputEducation = findViewById(R.id.inputEducation)
        btnPrediksi = findViewById(R.id.btnPrediksi)

        // Outputs
        layoutHasil = findViewById(R.id.layoutHasil)
        layoutConfidence = findViewById(R.id.layoutConfidence)
        tvHasil = findViewById(R.id.tvHasilPrediksi)
        tvConfidence = findViewById(R.id.tvConfidence)
        tvDataset = findViewById(R.id.tvDataset)
        tvCatatanRisiko = findViewById(R.id.tvCatatanRisiko)
        tvDatasetConfidence = findViewById(R.id.tvDatasetConfidence)
        progressConfidence = findViewById(R.id.progressConfidence)
        tvConfidenceValue = findViewById(R.id.tvConfidenceValue)
    }

    private fun resetResultVisibility() {
        layoutHasil.visibility = View.GONE
        layoutConfidence.visibility = View.GONE
        tvCatatanRisiko.visibility = View.GONE
    }

    private fun prosesPrediksi() {
        val usia = inputUsia.text.toString().toFloatOrNull()
        val dailyUsage = inputDailyUsage.text.toString().toFloatOrNull()
        val sleep = inputSleepHours.text.toString().toFloatOrNull()
        val screenBeforeBed = inputScreenBeforeBed.text.toString().toFloatOrNull()
        val phoneChecks = inputPhoneChecks.text.toString().toFloatOrNull()
        val socialMedia = inputSocialMedia.text.toString().toFloatOrNull()
        val gaming = inputGaming.text.toString().toFloatOrNull()
        val education = inputEducation.text.toString().toFloatOrNull()

        // Validasi Kelengkapan Input
        if (usia == null || dailyUsage == null || sleep == null || screenBeforeBed == null ||
            phoneChecks == null || socialMedia == null || gaming == null || education == null
        ) {
            Toast.makeText(this, "Semua data harus diisi", Toast.LENGTH_SHORT).show()
            return
        }

        // Validasi Range Usia
        if (usia !in 2.0f..17.0f) {
            inputUsia.error = "Usia harus 2-17 tahun"
            return
        }

        val dataUji = DataLatih(
            age = usia,
            dailyUsageHours = dailyUsage,
            sleepHours = sleep,
            screenTimeBeforeBed = screenBeforeBed,
            phoneChecksPerDay = phoneChecks,
            timeOnSocialMedia = socialMedia,
            timeOnGaming = gaming,
            timeOnEducation = education,
            label = 0
        )

        val result = ModelManager.predictWithConfidence(dataUji)

        if (result.label == -1) {
            Toast.makeText(this, "Model belum tersedia", Toast.LENGTH_SHORT).show()
            return
        }

        val hasil = result.label
        val tingkatRisiko = getTingkatRisikoText(hasil)
        val confidencePercent = (result.confidence * 100).toInt().coerceIn(0, 100)

        // Tampilkan Hasil ke UI
        displayResult(hasil, tingkatRisiko, confidencePercent)

        // Simpan ke Firestore
        simpanRiwayatPrediksi(
            usia = usia.toInt(),
            dailyUsageHours = dailyUsage,
            sleepHours = sleep,
            screenTimeBeforeBed = screenBeforeBed,
            phoneChecksPerDay = phoneChecks,
            timeOnSocialMedia = socialMedia,
            timeOnGaming = gaming,
            timeOnEducation = education,
            hasil = hasil,
            tingkatRisiko = tingkatRisiko,
            confidence = confidencePercent
        )
    }

    private fun displayResult(hasil: Int, tingkatRisiko: String, confidencePercent: Int) {
        layoutHasil.visibility = View.VISIBLE
        layoutConfidence.visibility = View.VISIBLE
        tvCatatanRisiko.visibility = View.VISIBLE

        tvHasil.text = tingkatRisiko
        tvHasil.setTextColor(getRiskColor(hasil))
        tvCatatanRisiko.text = getCatatanRisikoText(hasil)

        tvConfidence.text = "Confidence Prediksi : $confidencePercent%"

        tvDataset.text = """
            Dataset :
            ${ModelManager.lastDatasetName}

            Training :
            ${ModelManager.lastTrainTime}
        """.trimIndent()

        tvDatasetConfidence.text = """
            Akurasi Model :
            ${(ModelManager.lastAccuracy * 100).toInt()}%

            Macro F1 :
            ${(ModelManager.lastMacroF1 * 100).toInt()}%

            Dataset :
            ${ModelManager.lastDatasetName}
        """.trimIndent()

        progressConfidence.progress = confidencePercent
        tvConfidenceValue.text = "$confidencePercent%"
        progressConfidence.progressTintList = getProgressColorState(confidencePercent)
    }

    // ==========================
    // HELPER FUNCTIONS
    // ==========================

    private fun getTingkatRisikoText(label: Int): String {
        return when (label) {
            0 -> "Risiko Rendah"
            1 -> "Risiko Sedang"
            else -> "Risiko Tinggi"
        }
    }

    private fun getRiskColor(label: Int): Int {
        return when (label) {
            0 -> ContextCompat.getColor(this, android.R.color.holo_green_dark)
            1 -> ContextCompat.getColor(this, android.R.color.holo_orange_dark)
            else -> ContextCompat.getColor(this, android.R.color.holo_red_dark)
        }
    }

    private fun getCatatanRisikoText(label: Int): String {
        return when (label) {
            0 -> """
                Tingkat risiko paparan digital tergolong rendah.

                Tetap lakukan pendampingan penggunaan perangkat,
                pengaturan waktu layar, serta kebiasaan digital yang sehat.
            """.trimIndent()

            1 -> """
                Tingkat risiko paparan digital tergolong sedang.

                Disarankan melakukan pengawasan terhadap pola
                penggunaan perangkat dan menjaga keseimbangan
                antara aktivitas digital dan aktivitas fisik.
            """.trimIndent()

            else -> """
                Tingkat risiko paparan digital tergolong tinggi.

                Perlu dilakukan pendampingan lebih aktif,
                pembatasan waktu penggunaan perangkat,
                serta pengawasan aktivitas digital anak.
            """.trimIndent()
        }
    }

    private fun getProgressColorState(confidence: Int): ColorStateList {
        val colorHex = when {
            confidence >= 80 -> 0xFF4CAF50.toInt()
            confidence >= 60 -> 0xFFFFC107.toInt()
            else -> 0xFFF44336.toInt()
        }
        return ColorStateList.valueOf(colorHex)
    }

    private fun sinkronkanModelAktif(btnPrediksi: Button) {
        btnPrediksi.isEnabled = false
        btnPrediksi.text = "Memeriksa Model..."

        FirestoreModelRepository.syncActiveModel(
            context = applicationContext,
            onSuccess = {
                btnPrediksi.isEnabled = true
                btnPrediksi.text = "Prediksi"
            },
            onFailure = {
                btnPrediksi.isEnabled = ModelManager.isTrained()
                btnPrediksi.text = "Prediksi"
            }
        )
    }

    private fun simpanRiwayatPrediksi(
        usia: Int,
        dailyUsageHours: Float,
        sleepHours: Float,
        screenTimeBeforeBed: Float,
        phoneChecksPerDay: Float,
        timeOnSocialMedia: Float,
        timeOnGaming: Float,
        timeOnEducation: Float,
        hasil: Int,
        tingkatRisiko: String,
        confidence: Int
    ) {
        val user = auth.currentUser ?: return

        val tanggal = SimpleDateFormat("dd MMM yyyy, HH:mm", Locale.getDefault()).format(Date())
        val ref = firestore.collection("predictions").document()

        val data = hashMapOf<String, Any>(
            "id" to ref.id,
            "ownerUid" to user.uid,
            "usia" to usia,
            "dailyUsageHours" to dailyUsageHours,
            "sleepHours" to sleepHours,
            "screenTimeBeforeBed" to screenTimeBeforeBed,
            "phoneChecksPerDay" to phoneChecksPerDay,
            "timeOnSocialMedia" to timeOnSocialMedia,
            "timeOnGaming" to timeOnGaming,
            "timeOnEducation" to timeOnEducation,
            "hasil" to hasil,
            "tingkatRisiko" to tingkatRisiko,
            "confidence" to confidence,
            "akurasiModel" to ModelManager.lastAccuracy,
            "macroF1" to ModelManager.lastMacroF1,
            "modelId" to (ModelManager.activeModelId ?: "model_lokal"),
            "dataset" to ModelManager.lastDatasetName,
            "waktuPelatihan" to ModelManager.lastTrainTime,
            "tanggal" to tanggal,
            "createdAt" to FieldValue.serverTimestamp()
        )

        ref.set(data)
    }
}