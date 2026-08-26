package com.marcellino.safekid
class RandomForest(
    private val treeCount: Int = 200,
    private val maxDepth: Int = 10,
    private val minSamplesSplit: Int = 5,
    private val maxFeatures: Int = 3,
    private val numClasses: Int = 3
) {
    private val trees = mutableListOf<DecisionTree>()
    data class PredictionResult(
        val label: Int,
        val confidence: Float
    )
    fun train(data: List<DataLatih>) {
        require(data.isNotEmpty()) { "Data pelatihan tidak boleh kosong" }
        trees.clear()
        repeat(treeCount) {
            val sample = bootstrap(data)
            val tree = DecisionTree(
                maxDepth = maxDepth,
                minSamplesSplit = minSamplesSplit,
                maxFeatures = maxFeatures
            )
            tree.train(sample)
            trees.add(tree)
        }
    }
    fun predict(data: DataLatih): Int {
        if (trees.isEmpty()) return -1

        val votes = IntArray(numClasses)
        for (tree in trees) {
            val prediction = tree.predict(data)
            if (prediction in 0 until numClasses) {
                votes[prediction]++
            }
        }

        return votes.indices.maxByOrNull { votes[it] } ?: -1
    }

    /**
     * Prediksi + confidence
     *
     * Confidence dihitung berdasarkan: jumlah voting tree / total tree
     */
    fun predictWithConfidence(data: DataLatih): PredictionResult {
        if (trees.isEmpty()) return PredictionResult(-1, 0f)

        val votes = IntArray(numClasses)
        for (tree in trees) {
            val prediction = tree.predict(data)
            if (prediction in 0 until numClasses) {
                votes[prediction]++
            }
        }

        val totalVote = votes.sum()
        if (totalVote == 0) return PredictionResult(-1, 0f)

        val maxVote = votes.maxOrNull() ?: 0
        val label = votes.indexOf(maxVote)
        val confidence = maxVote.toFloat() / totalVote.toFloat()

        return PredictionResult(label, confidence)
    }

    /**
     * Bootstrap sampling
     *
     * Setiap tree mendapatkan kombinasi data yang berbeda.
     */
    private fun bootstrap(data: List<DataLatih>): List<DataLatih> {
        return List(data.size) {
            data[RandomConfig.rng.nextInt(data.size)]
        }
    }

    /**
     * Menyimpan model
     */
    fun toSnapshot(): RandomForestSnapshot {
        check(trees.isNotEmpty()) { "Model belum dilatih" }

        return RandomForestSnapshot(
            treeCount = treeCount,
            maxDepth = maxDepth,
            minSamplesSplit = minSamplesSplit,
            maxFeatures = maxFeatures,
            numClasses = numClasses,
            trees = trees.map { it.toSnapshot() }
        )
    }

    companion object {
        /**
         * Load kembali model dari penyimpanan
         */
        fun fromSnapshot(snapshot: RandomForestSnapshot): RandomForest {
            require(snapshot.schemaVersion == 1) {
                "Versi struktur Random Forest tidak didukung"
            }
            require(snapshot.trees.isNotEmpty()) {
                "Snapshot tidak berisi pohon keputusan"
            }

            val forest = RandomForest(
                treeCount = snapshot.treeCount,
                maxDepth = snapshot.maxDepth,
                minSamplesSplit = snapshot.minSamplesSplit,
                maxFeatures = snapshot.maxFeatures,
                numClasses = snapshot.numClasses
            )

            forest.trees.addAll(
                snapshot.trees.map {
                    DecisionTree.fromSnapshot(
                        snapshot = it,
                        maxDepth = snapshot.maxDepth,
                        minSamplesSplit = snapshot.minSamplesSplit,
                        maxFeatures = snapshot.maxFeatures
                    )
                }
            )

            return forest
        }
    }
}