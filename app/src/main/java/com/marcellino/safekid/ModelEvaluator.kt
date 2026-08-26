package com.marcellino.safekid

data class EvaluationResult(
    val accuracy: Float,
    val confusionMatrix: Array<IntArray>,
    val precision: FloatArray,
    val recall: FloatArray,
    val f1Score: FloatArray,
    val macroF1: Float
)

object ModelEvaluator {

    fun evaluate(
        model: RandomForest,
        testData: List<DataLatih>
    ): EvaluationResult {
        require(testData.isNotEmpty()) { "Data pengujian tidak boleh kosong" }

        val classCount = 3
        val matrix = Array(classCount) { IntArray(classCount) }
        var correct = 0

        // =========================
        // CONFUSION MATRIX
        // =========================
        testData.forEach { data ->
            val actual = data.label
            val predicted = model.predict(data)

            if (actual == predicted) {
                correct++
            }

            if (actual in 0 until classCount && predicted in 0 until classCount) {
                matrix[actual][predicted]++
            }
        }

        val accuracy = correct.toFloat() / testData.size.toFloat()
        val precision = FloatArray(classCount)
        val recall = FloatArray(classCount)
        val f1 = FloatArray(classCount)

        // =========================
        // METRIC PER CLASS
        // =========================
        for (i in 0 until classCount) {
            val tp = matrix[i][i]
            val fp = (0 until classCount).sumOf { matrix[it][i] } - tp
            val fn = (0 until classCount).sumOf { matrix[i][it] } - tp

            precision[i] = if (tp + fp == 0) 0f else tp.toFloat() / (tp + fp).toFloat()
            recall[i] = if (tp + fn == 0) 0f else tp.toFloat() / (tp + fn).toFloat()

            val precisionPlusRecall = precision[i] + recall[i]
            f1[i] = if (precisionPlusRecall == 0f) 0f else (2f * precision[i] * recall[i]) / precisionPlusRecall
        }

        // =========================
        // MACRO F1
        // =========================
        val macroF1 = f1.average().toFloat()

        return EvaluationResult(
            accuracy = accuracy,
            confusionMatrix = matrix,
            precision = precision,
            recall = recall,
            f1Score = f1,
            macroF1 = macroF1
        )
    }
}