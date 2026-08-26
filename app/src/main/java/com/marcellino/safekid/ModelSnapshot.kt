package com.marcellino.safekid

/**
 * Representasi serializable dari satu node decision tree.
 * Node daun ditandai dengan label >= 0 dan tidak memiliki anak.
 */
data class TreeNodeSnapshot(
    val featureIndex: Int,
    val threshold: Float,
    val label: Int,
    val left: TreeNodeSnapshot?,
    val right: TreeNodeSnapshot?
)

/**
 * Struktur lengkap Random Forest yang dapat disimpan secara lokal maupun cloud.
 */
data class RandomForestSnapshot(
    val schemaVersion: Int = 1,
    val treeCount: Int,
    val maxDepth: Int,
    val minSamplesSplit: Int,
    val maxFeatures: Int,
    val numClasses: Int,
    val trees: List<TreeNodeSnapshot>
)

/**
 * Model aktif beserta metadata evaluasinya.
 * modelId bernilai null untuk file lokal lama yang dibuat sebelum sinkronisasi Firestore.
 */
data class PersistedModel(
    val schemaVersion: Int = 1,
    val modelId: String? = null,
    val datasetName: String,
    val trainTime: String,
    val accuracy: Float,
    val macroF1: Float,
    val forest: RandomForestSnapshot
)
