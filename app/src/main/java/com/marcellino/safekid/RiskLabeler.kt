package com.marcellino.safekid

object RiskLabeler {
    fun label(durasi: Float): Int {
        return when {
            durasi <= 1f -> 0
            durasi <= 3f -> 1
            else -> 2
        }
    }
}
