package com.marcellino.safekid

import android.content.Context
import android.net.Uri
import android.util.Log

object CSVHelper {

    private const val TAG = "CSVHelper"

    fun parseCSV(context: Context, uri: Uri): List<DataLatih> {
        val result = mutableListOf<DataLatih>()

        var totalLine = 0
        var berhasil = 0
        var gagal = 0

        try {
            context.contentResolver.openInputStream(uri)?.bufferedReader()?.useLines { lines ->
                val iterator = lines.iterator()

                if (!iterator.hasNext()) return result

                // Hapus BOM UTF-8 jika ada di header
                val header = iterator.next().replace("\uFEFF", "")
                Log.d(TAG, "HEADER = $header")

                iterator.forEachRemaining { rawLine ->
                    val line = rawLine.replace("\uFEFF", "").trim()
                    if (line.isBlank()) return@forEachRemaining

                    totalLine++

                    try {
                        val separator = if (line.contains(";")) ";" else ","
                        val row = line.split(separator).map { it.trim() }

                        // Memastikan ada 10 kolom (A - J)
                        if (row.size < 10) {
                            gagal++
                            Log.e(TAG, "Baris $totalLine kurang dari 10 kolom (${row.size}): $line")
                            return@forEachRemaining
                        }

                        val dataLatih = DataLatih(
                            age = row[0].cleanFloat(),
                            dailyUsageHours = row[1].cleanFloat(),
                            sleepHours = row[2].cleanFloat(),
                            screenTimeBeforeBed = row[3].cleanFloat(),
                            phoneChecksPerDay = row[4].cleanFloat(),
                            timeOnSocialMedia = row[5].cleanFloat(),
                            timeOnGaming = row[6].cleanFloat(),
                            timeOnEducation = row[7].cleanFloat(),
                            // Ambil label dari kolom J (indeks ke-9) -> Risk_Level
                            label = row[9].cleanInt()
                        )

                        result.add(dataLatih)
                        berhasil++

                    } catch (e: Exception) {
                        gagal++
                        Log.e(TAG, "Baris $totalLine gagal diproses: $line", e)
                    }
                }
            }
        } catch (e: Exception) {
            Log.e(TAG, "Gagal membuka File stream", e)
        }

        Log.d(
            TAG,
            """
            === CSV PARSE RESULT ===
            Total baris : $totalLine
            Berhasil    : $berhasil
            Gagal       : $gagal
            """.trimIndent()
        )

        return result
    }

    private fun String.cleanFloat(): Float {
        return this.replace(",", ".").toFloatOrNull() ?: 0f
    }

    private fun String.cleanInt(): Int {
        return this.toIntOrNull() ?: 0
    }
}