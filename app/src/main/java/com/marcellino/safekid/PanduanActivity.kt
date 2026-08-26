package com.marcellino.safekid

import android.os.Bundle
import androidx.appcompat.app.AppCompatActivity

class PanduanActivity : AppCompatActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        try {
            setContentView(R.layout.activity_panduan)
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }
}


