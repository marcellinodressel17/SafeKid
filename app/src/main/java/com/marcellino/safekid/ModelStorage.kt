package com.marcellino.safekid

import android.content.Context
import com.google.gson.Gson
import com.google.gson.GsonBuilder
import java.io.File

/**
 * Menyimpan model aktif ke internal storage aplikasi.
 * File di filesDir tetap tersedia setelah aplikasi ditutup atau perangkat restart.
 */
object ModelStorage {

    private const val DIRECTORY_NAME = "models"
    private const val MODEL_FILE_NAME = "active_random_forest.json"
    private const val TEMP_FILE_NAME = "active_random_forest.tmp"

    private val gson: Gson = GsonBuilder()
        .disableHtmlEscaping()
        .create()

    private fun modelDirectory(context: Context): File =
        File(context.filesDir, DIRECTORY_NAME)

    private fun modelFile(context: Context): File =
        File(modelDirectory(context), MODEL_FILE_NAME)

    fun serialize(model: PersistedModel): String = gson.toJson(model)

    fun deserialize(json: String): PersistedModel {
        val model = gson.fromJson(json, PersistedModel::class.java)
            ?: throw IllegalArgumentException("Data model kosong")

        validate(model)
        return model
    }

    private fun validate(model: PersistedModel) {

        require(model.schemaVersion == 1) {
            "Versi metadata model tidak didukung"
        }


        require(model.forest.schemaVersion == 1) {
            "Versi struktur Random Forest tidak didukung"
        }


        require(model.forest.trees.isNotEmpty()) {
            "File model tidak berisi pohon keputusan"
        }


        require(model.forest.numClasses == 3) {
            "Model harus memiliki 3 kelas risiko"
        }

    }
    @Synchronized
    fun save(context: Context, model: PersistedModel) {
        validate(model)

        val directory = modelDirectory(context)
        if (!directory.exists() && !directory.mkdirs()) {
            throw IllegalStateException("Direktori penyimpanan model gagal dibuat")
        }

        val target = modelFile(context)
        val temporary = File(directory, TEMP_FILE_NAME)

        temporary.writeText(serialize(model), Charsets.UTF_8)

        if (target.exists() && !target.delete()) {
            temporary.delete()
            throw IllegalStateException("Model lama gagal diganti")
        }

        if (!temporary.renameTo(target)) {
            temporary.copyTo(target, overwrite = true)
            temporary.delete()
        }
    }

    @Synchronized
    fun load(context: Context): PersistedModel? {
        val file = modelFile(context)
        if (!file.exists()) return null

        return runCatching {
            deserialize(file.readText(Charsets.UTF_8))
        }.getOrNull()
    }

    @Synchronized
    fun delete(context: Context): Boolean {
        val file = modelFile(context)
        return !file.exists() || file.delete()
    }

    fun exists(context: Context): Boolean = modelFile(context).exists()
}
