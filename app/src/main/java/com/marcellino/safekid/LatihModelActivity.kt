package com.marcellino.safekid

import android.content.Intent
import android.graphics.Color
import android.graphics.Typeface
import android.net.Uri
import android.os.Bundle
import android.provider.OpenableColumns
import android.view.View
import android.widget.Button
import android.widget.TableLayout
import android.widget.TableRow
import android.widget.TextView
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore

class LatihModelActivity : AppCompatActivity() {

    private lateinit var btnPilihDataset: Button
    private lateinit var btnLatih: Button
    private lateinit var tvStatus: TextView
    private lateinit var tableConfusion: TableLayout

    private var dataset: List<DataLatih> = emptyList()
    private var datasetName: String = "-"

    private lateinit var auth: FirebaseAuth
    private lateinit var firestore: FirebaseFirestore

    // Activity Result Launcher modern untuk pilih file CSV
    private val selectCsvLauncher = registerForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) { result ->
        if (result.resultCode == RESULT_OK) {
            result.data?.data?.let { uri ->
                bacaDataset(uri)
            }
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_latih_model)

        auth = FirebaseAuth.getInstance()
        firestore = FirebaseFirestore.getInstance()

        btnPilihDataset = findViewById(R.id.btnPilihDataset)
        btnLatih = findViewById(R.id.btnLatihModel)
        tvStatus = findViewById(R.id.tvStatusLatih)
        tableConfusion = findViewById(R.id.tableConfusion)

        btnPilihDataset.setOnClickListener {
            pilihFileCSV()
        }

        btnLatih.setOnClickListener {
            if (dataset.isEmpty()) {
                Toast.makeText(this, "Dataset belum dipilih", Toast.LENGTH_SHORT).show()
            } else {
                latihDanEvaluasi()
            }
        }
    }

    // ==========================
    // PILIH DATASET CSV
    // ==========================
    private fun pilihFileCSV() {
        val intent = Intent(Intent.ACTION_GET_CONTENT).apply {
            type = "text/*"
        }
        selectCsvLauncher.launch(intent)
    }

    // ==========================
    // AMBIL NAMA FILE
    // ==========================
    private fun getFileNameFromUri(uri: Uri): String {
        var fileName = "dataset.csv"
        contentResolver.query(uri, null, null, null, null)?.use { cursor ->
            if (cursor.moveToFirst()) {
                val index = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                if (index >= 0) {
                    fileName = cursor.getString(index)
                }
            }
        }
        return fileName
    }

    // ==========================
    // BACA DATASET
    // ==========================
    private fun bacaDataset(uri: Uri) {
        try {
            dataset = CSVHelper.parseCSV(this, uri)
            datasetName = getFileNameFromUri(uri)

            val rendah = dataset.count { it.label == 0 }
            val sedang = dataset.count { it.label == 1 }
            val tinggi = dataset.count { it.label == 2 }

            tvStatus.text = """
                Dataset dimuat
                
                Total : ${dataset.size}
                
                Risiko Rendah : $rendah
                Risiko Sedang : $sedang
                Risiko Tinggi : $tinggi
            """.trimIndent()

            tableConfusion.visibility = View.GONE
        } catch (e: Exception) {
            tvStatus.text = "Gagal membaca dataset"
            e.printStackTrace()
        }
    }

    // ==========================
    // TRAINING + EVALUASI
    // ==========================
    private fun latihDanEvaluasi() {
        val shuffled = dataset.shuffled(RandomConfig.rng)
        val splitIndex = (shuffled.size * 0.8).toInt()

        val trainData = shuffled.take(splitIndex)
        val testData = shuffled.drop(splitIndex)

        val grouped = trainData.groupBy { it.label }

        if (grouped.size < 3) {
            Toast.makeText(this, "Dataset harus memiliki tiga kelas risiko", Toast.LENGTH_LONG).show()
            return
        }

        ModelManager.train(trainData, datasetName)

        val eval = ModelEvaluator.evaluate(ModelManager.randomForest, testData)

        ModelManager.lastMacroF1 = eval.f1Score.average().toFloat()
        ModelManager.lastAccuracy = eval.accuracy

        tampilkanHasilEvaluasi(eval, trainData.size, testData.size)
        tampilkanConfusionMatrix(eval.confusionMatrix)
        publikasikanModel(eval, trainData.size, testData.size)
    }

    // ==========================
    // PUBLIKASI MODEL
    // ==========================
    private fun publikasikanModel(
        eval: EvaluationResult,
        trainSize: Int,
        testSize: Int
    ) {
        val currentUser = auth.currentUser
        if (currentUser == null) {
            Toast.makeText(this, "Admin belum login", Toast.LENGTH_SHORT).show()
            return
        }

        val modelId = firestore.collection("model_training").document().id

        val persistedModel = runCatching {
            ModelManager.createPersistedModel(modelId)
        }.getOrElse {
            Toast.makeText(this, "Model gagal disiapkan", Toast.LENGTH_LONG).show()
            return
        }

        ModelManager.persist(this, modelId)

        val jumlahRendah = dataset.count { it.label == 0 }
        val jumlahSedang = dataset.count { it.label == 1 }
        val jumlahTinggi = dataset.count { it.label == 2 }

        val metadata = hashMapOf<String, Any>(
            "datasetName" to datasetName,
            "totalData" to dataset.size,
            "trainSize" to trainSize,
            "testSize" to testSize,
            "lowRiskCount" to jumlahRendah,
            "mediumRiskCount" to jumlahSedang,
            "highRiskCount" to jumlahTinggi,
            "accuracy" to eval.accuracy,
            "macroF1" to eval.f1Score.average(),
            "trainedBy" to currentUser.uid,
            "trainedAt" to FieldValue.serverTimestamp()
        )

        FirestoreModelRepository.publishActiveModel(
            persistedModel = persistedModel,
            trainingMetadata = metadata,
            onProgress = { uploaded, total ->
                btnLatih.text = "Upload $uploaded/$total"
            },
            onSuccess = {
                btnLatih.text = "Latih Model"
                Toast.makeText(this, "Model berhasil dipublikasikan", Toast.LENGTH_LONG).show()
            },
            onFailure = {
                btnLatih.text = "Latih Model"
            }
        )
    }

    // ==========================
    // TAMPILKAN HASIL EVALUASI
    // ==========================
    private fun tampilkanHasilEvaluasi(
        eval: EvaluationResult,
        trainSize: Int,
        testSize: Int
    ) {
        val total = dataset.size
        val trainPercent = if (total > 0) ((trainSize.toDouble() / total) * 100).toInt() else 0
        val testPercent = if (total > 0) ((testSize.toDouble() / total) * 100).toInt() else 0

        val labels = arrayOf("Risiko Rendah", "Risiko Sedang", "Risiko Tinggi")

        val sb = StringBuilder().apply {
            append("📊 HASIL EVALUASI MODEL\n")
            append("⎯⎯⎯⎯⎯⎯⎯⎯⎯⎯⎯⎯⎯⎯⎯⎯⎯⎯⎯⎯⎯⎯⎯⎯⎯⎯⎯⎯⎯⎯⎯⎯⎯⎯⎯⎯⎯⎯⎯⎯\n")
            append("Dataset Total : $total\n")
            append("Data Train    : $trainSize ($trainPercent%)\n")
            append("Data Test     : $testSize ($testPercent%)\n")
            append("Accuracy      : ${(eval.accuracy * 100).toInt()}%\n")
            append("⎯⎯⎯⎯⎯⎯⎯⎯⎯⎯⎯⎯⎯⎯⎯⎯⎯⎯⎯⎯⎯⎯⎯⎯⎯⎯⎯⎯⎯⎯⎯⎯⎯⎯⎯⎯⎯⎯⎯⎯\n\n")
            append("TABEL METRIK EVALUASI\n\n")

            for (i in 0..2) {
                val prec = (eval.precision[i] * 100).toInt()
                val rec = (eval.recall[i] * 100).toInt()
                val f1 = (eval.f1Score[i] * 100).toInt()

                append("• ${labels[i]}\n")
                append("  Precision : $prec% | Recall : $rec% | F1 : $f1%\n\n")
            }
        }

        tvStatus.text = sb.toString().trimEnd()
    }

    // ==========================
    // TAMPILKAN CONFUSION MATRIX
    // ==========================
    private fun tampilkanConfusionMatrix(matrix: Array<IntArray>) {
        tableConfusion.removeAllViews()
        tableConfusion.visibility = View.VISIBLE

        val labels = arrayOf("Rendah", "Sedang", "Tinggi")

        // 1. Header Baris (Aktual \ Prediksi | Rendah | Sedang | Tinggi)
        val headerRow = TableRow(this)
        headerRow.addView(makeCell("Aktual \\ Prediksi", isHeader = true, bgType = CellBg.HEADER))
        for (label in labels) {
            headerRow.addView(makeCell(label, isHeader = true, bgType = CellBg.HEADER))
        }
        tableConfusion.addView(headerRow)

        // 2. Isi Baris Matrix
        for (i in 0..2) {
            val row = TableRow(this)
            row.addView(makeCell(labels[i], isHeader = true, bgType = CellBg.HEADER))

            for (j in 0..2) {
                val isDiagonal = (i == j)
                val bgType = if (isDiagonal) CellBg.CORRECT else CellBg.WRONG

                row.addView(
                    makeCell(
                        text = matrix[i][j].toString(),
                        isHeader = isDiagonal,
                        bgType = bgType
                    )
                )
            }
            tableConfusion.addView(row)
        }
    }

    private enum class CellBg { HEADER, CORRECT, WRONG }

    private fun makeCell(text: String, isHeader: Boolean, bgType: CellBg): TextView {
        return TextView(this).apply {
            this.text = text
            textAlignment = View.TEXT_ALIGNMENT_CENTER
            setPadding(16, 16, 16, 16)

            if (isHeader) {
                setTypeface(null, Typeface.BOLD)
            }

            when (bgType) {
                CellBg.HEADER -> {
                    setBackgroundColor(Color.parseColor("#EEF2F6"))
                    setTextColor(Color.parseColor("#334155"))
                }
                CellBg.CORRECT -> {
                    setBackgroundColor(Color.parseColor("#E6F4EA"))
                    setTextColor(Color.parseColor("#137333"))
                }
                CellBg.WRONG -> {
                    setBackgroundColor(Color.parseColor("#FCE8E6"))
                    setTextColor(Color.parseColor("#C5221F"))
                }
            }

            val params = TableRow.LayoutParams(
                TableRow.LayoutParams.WRAP_CONTENT,
                TableRow.LayoutParams.WRAP_CONTENT
            ).apply {
                setMargins(4, 4, 4, 4)
            }
            layoutParams = params
        }
    }
}