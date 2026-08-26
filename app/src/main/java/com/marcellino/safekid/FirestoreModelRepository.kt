package com.marcellino.safekid

import android.content.Context
import android.os.Handler
import android.os.Looper
import com.google.firebase.firestore.Blob
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.Query
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.security.MessageDigest
import java.util.concurrent.Executors
import java.util.zip.GZIPInputStream
import java.util.zip.GZIPOutputStream

/**
 * Menyimpan model Random Forest di Cloud Firestore dalam bentuk GZIP yang dipecah
 * menjadi beberapa dokumen. Pemecahan diperlukan agar setiap dokumen tetap jauh
 * di bawah batas ukuran dokumen Firestore.
 */
object FirestoreModelRepository {

    private const val MODEL_COLLECTION = "model_training"
    private const val CHUNK_COLLECTION = "model_chunks"
    private const val CONFIG_COLLECTION = "app_config"
    private const val ACTIVE_MODEL_DOCUMENT = "active_model"

    // 600 KiB memberi ruang aman untuk field metadata dokumen chunk.
    private const val CHUNK_SIZE_BYTES = 600 * 1024

    private val firestore: FirebaseFirestore
        get() = FirebaseFirestore.getInstance()

    private val worker = Executors.newSingleThreadExecutor()
    private val mainHandler = Handler(Looper.getMainLooper())

    sealed class SyncResult {
        data class Updated(val modelId: String) : SyncResult()
        data class AlreadyCurrent(val modelId: String) : SyncResult()
        object NoActiveModel : SyncResult()
    }

    data class PreparedCloudModel(
        val compressedBytes: ByteArray,
        val chunks: List<ByteArray>,
        val sha256: String,
        val uncompressedByteCount: Int
    )

    /**
     * Mengunggah model, menyimpan metrik pelatihan, lalu menetapkannya sebagai model aktif.
     * active_model baru diperbarui setelah seluruh chunk berhasil ditulis.
     */
    fun publishActiveModel(
        persistedModel: PersistedModel,
        trainingMetadata: Map<String, Any>,
        onProgress: (uploaded: Int, total: Int) -> Unit = { _, _ -> },
        onSuccess: (modelId: String) -> Unit,
        onFailure: (Throwable) -> Unit
    ) {
        val modelId = persistedModel.modelId?.takeIf { it.isNotBlank() }
            ?: run {
                onFailure(IllegalArgumentException("Model ID belum tersedia"))
                return
            }

        worker.execute {
            runCatching { prepareModel(persistedModel) }
                .onSuccess { prepared ->
                    mainHandler.post {
                        beginUpload(
                            modelId = modelId,
                            persistedModel = persistedModel,
                            prepared = prepared,
                            trainingMetadata = trainingMetadata,
                            onProgress = onProgress,
                            onSuccess = onSuccess,
                            onFailure = onFailure
                        )
                    }
                }
                .onFailure { error -> mainHandler.post { onFailure(error) } }
        }
    }

    private fun beginUpload(
        modelId: String,
        persistedModel: PersistedModel,
        prepared: PreparedCloudModel,
        trainingMetadata: Map<String, Any>,
        onProgress: (uploaded: Int, total: Int) -> Unit,
        onSuccess: (modelId: String) -> Unit,
        onFailure: (Throwable) -> Unit
    ) {
        val modelRef = firestore.collection(MODEL_COLLECTION).document(modelId)

        val metadata = HashMap<String, Any>()
        metadata.putAll(trainingMetadata)
        metadata["id"] = modelId
        metadata["modelId"] = modelId
        metadata["modelSchemaVersion"] = persistedModel.schemaVersion
        metadata["forestSchemaVersion"] = persistedModel.forest.schemaVersion
        metadata["treeCount"] = persistedModel.forest.treeCount
        metadata["maxDepth"] = persistedModel.forest.maxDepth
        metadata["minSamplesSplit"] = persistedModel.forest.minSamplesSplit
        metadata["maxFeatures"] = persistedModel.forest.maxFeatures
        metadata["numClasses"] = persistedModel.forest.numClasses
        metadata["storageFormat"] = "firestore_blob_chunks"
        metadata["compression"] = "gzip"
        metadata["chunkCount"] = prepared.chunks.size
        metadata["chunkSizeBytes"] = CHUNK_SIZE_BYTES
        metadata["compressedBytes"] = prepared.compressedBytes.size
        metadata["uncompressedBytes"] = prepared.uncompressedByteCount
        metadata["sha256"] = prepared.sha256
        metadata["status"] = "uploading"
        metadata["publishedAt"] = FieldValue.serverTimestamp()

        modelRef.set(metadata)
            .addOnSuccessListener {
                uploadChunk(
                    modelId = modelId,
                    chunkIndex = 0,
                    chunks = prepared.chunks,
                    onProgress = onProgress,
                    onSuccess = onSuccess,
                    onFailure = onFailure
                )
            }
            .addOnFailureListener(onFailure)
    }

    private fun uploadChunk(
        modelId: String,
        chunkIndex: Int,
        chunks: List<ByteArray>,
        onProgress: (uploaded: Int, total: Int) -> Unit,
        onSuccess: (modelId: String) -> Unit,
        onFailure: (Throwable) -> Unit
    ) {
        if (chunkIndex >= chunks.size) {
            finalizePublication(modelId, onSuccess, onFailure)
            return
        }

        val chunk = chunks[chunkIndex]
        val chunkId = chunkIndex.toString().padStart(5, '0')
        val chunkRef = firestore.collection(MODEL_COLLECTION)
            .document(modelId)
            .collection(CHUNK_COLLECTION)
            .document(chunkId)

        val chunkData = hashMapOf<String, Any>(
            "index" to chunkIndex,
            "byteCount" to chunk.size,
            "payload" to Blob.fromBytes(chunk)
        )

        chunkRef.set(chunkData)
            .addOnSuccessListener {
                onProgress(chunkIndex + 1, chunks.size)
                uploadChunk(
                    modelId = modelId,
                    chunkIndex = chunkIndex + 1,
                    chunks = chunks,
                    onProgress = onProgress,
                    onSuccess = onSuccess,
                    onFailure = onFailure
                )
            }
            .addOnFailureListener(onFailure)
    }

    private fun finalizePublication(
        modelId: String,
        onSuccess: (modelId: String) -> Unit,
        onFailure: (Throwable) -> Unit
    ) {
        val modelRef = firestore.collection(MODEL_COLLECTION).document(modelId)
        val configRef = firestore.collection(CONFIG_COLLECTION)
            .document(ACTIVE_MODEL_DOCUMENT)

        val batch = firestore.batch()
        batch.update(
            modelRef,
            mapOf(
                "status" to "ready",
                "readyAt" to FieldValue.serverTimestamp()
            )
        )
        batch.set(
            configRef,
            mapOf(
                "modelId" to modelId,
                "updatedAt" to FieldValue.serverTimestamp()
            )
        )

        batch.commit()
            .addOnSuccessListener { onSuccess(modelId) }
            .addOnFailureListener(onFailure)
    }

    /**
     * Memeriksa model aktif di Firestore. Jika model berbeda dari cache lokal,
     * seluruh chunk diunduh, diverifikasi, dipasang, lalu disimpan ke filesDir.
     */
    fun syncActiveModel(
        context: Context,
        onSuccess: (SyncResult) -> Unit,
        onFailure: (Throwable) -> Unit
    ) {
        val appContext = context.applicationContext
        val configRef = firestore.collection(CONFIG_COLLECTION)
            .document(ACTIVE_MODEL_DOCUMENT)

        configRef.get()
            .addOnSuccessListener { config ->
                val cloudModelId = config.getString("modelId")
                    ?.takeIf { it.isNotBlank() }

                if (cloudModelId == null) {
                    onSuccess(SyncResult.NoActiveModel)
                    return@addOnSuccessListener
                }

                if (
                    ModelManager.isTrained() &&
                    ModelManager.activeModelId == cloudModelId
                ) {
                    onSuccess(SyncResult.AlreadyCurrent(cloudModelId))
                    return@addOnSuccessListener
                }

                downloadModel(
                    context = appContext,
                    modelId = cloudModelId,
                    onSuccess = { onSuccess(SyncResult.Updated(cloudModelId)) },
                    onFailure = onFailure
                )
            }
            .addOnFailureListener(onFailure)
    }

    private fun downloadModel(
        context: Context,
        modelId: String,
        onSuccess: () -> Unit,
        onFailure: (Throwable) -> Unit
    ) {
        val modelRef = firestore.collection(MODEL_COLLECTION).document(modelId)

        modelRef.get()
            .addOnSuccessListener { metadata ->
                if (!metadata.exists()) {
                    onFailure(IllegalStateException("Metadata model aktif tidak ditemukan"))
                    return@addOnSuccessListener
                }

                if (metadata.getString("status") != "ready") {
                    onFailure(IllegalStateException("Model aktif belum selesai dipublikasikan"))
                    return@addOnSuccessListener
                }

                val expectedChunkCount = metadata.getLong("chunkCount")?.toInt() ?: 0
                val expectedHash = metadata.getString("sha256").orEmpty()

                if (expectedChunkCount <= 0 || expectedHash.isBlank()) {
                    onFailure(IllegalStateException("Metadata penyimpanan model tidak lengkap"))
                    return@addOnSuccessListener
                }

                modelRef.collection(CHUNK_COLLECTION)
                    .orderBy("index", Query.Direction.ASCENDING)
                    .get()
                    .addOnSuccessListener { snapshot ->
                        worker.execute {
                            runCatching {
                                require(snapshot.size() == expectedChunkCount) {
                                    "Jumlah chunk model tidak sesuai"
                                }

                                val output = ByteArrayOutputStream()
                                snapshot.documents.forEachIndexed { expectedIndex, document ->
                                    val actualIndex = document.getLong("index")?.toInt()
                                        ?: throw IllegalStateException("Index chunk tidak tersedia")
                                    require(actualIndex == expectedIndex) {
                                        "Urutan chunk model tidak valid"
                                    }

                                    val blob = document.getBlob("payload")
                                        ?: throw IllegalStateException("Payload chunk tidak tersedia")
                                    output.write(blob.toBytes())
                                }

                                val compressed = output.toByteArray()
                                require(sha256(compressed) == expectedHash) {
                                    "Checksum model tidak cocok"
                                }

                                val json = gunzip(compressed)
                                val downloaded = ModelStorage.deserialize(json)
                                val normalized = if (downloaded.modelId == modelId) {
                                    downloaded
                                } else {
                                    downloaded.copy(modelId = modelId)
                                }

                                ModelManager.installPersistedModel(context, normalized)
                                    .getOrThrow()
                            }.onSuccess {
                                mainHandler.post(onSuccess)
                            }.onFailure { error ->
                                mainHandler.post { onFailure(error) }
                            }
                        }
                    }
                    .addOnFailureListener(onFailure)
            }
            .addOnFailureListener(onFailure)
    }

    private fun prepareModel(model: PersistedModel): PreparedCloudModel {
        val jsonBytes = ModelStorage.serialize(model).toByteArray(Charsets.UTF_8)
        val compressed = gzip(jsonBytes)
        val chunks = compressed.toListOfChunks(CHUNK_SIZE_BYTES)

        return PreparedCloudModel(
            compressedBytes = compressed,
            chunks = chunks,
            sha256 = sha256(compressed),
            uncompressedByteCount = jsonBytes.size
        )
    }

    private fun gzip(bytes: ByteArray): ByteArray {
        val output = ByteArrayOutputStream()
        GZIPOutputStream(output).use { it.write(bytes) }
        return output.toByteArray()
    }

    private fun gunzip(bytes: ByteArray): String {
        val output = ByteArrayOutputStream()
        GZIPInputStream(ByteArrayInputStream(bytes)).use { input ->
            input.copyTo(output)
        }
        return output.toString(Charsets.UTF_8.name())
    }

    private fun sha256(bytes: ByteArray): String {
        return MessageDigest.getInstance("SHA-256")
            .digest(bytes)
            .joinToString("") { "%02x".format(it) }
    }

    private fun ByteArray.toListOfChunks(chunkSize: Int): List<ByteArray> {
        require(chunkSize > 0)
        if (isEmpty()) return emptyList()

        val result = ArrayList<ByteArray>((size + chunkSize - 1) / chunkSize)
        var offset = 0
        while (offset < size) {
            val end = minOf(offset + chunkSize, size)
            result.add(copyOfRange(offset, end))
            offset = end
        }
        return result
    }
}
