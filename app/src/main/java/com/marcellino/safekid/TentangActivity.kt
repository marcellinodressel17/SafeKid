package com.marcellino.safekid

import android.os.Bundle
import androidx.appcompat.app.AppCompatActivity
import com.marcellino.safekid.databinding.ActivityAboutBinding

class TentangActivity : AppCompatActivity() {

    private lateinit var binding: ActivityAboutBinding

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityAboutBinding.inflate(layoutInflater)
        setContentView(binding.root)

        // 🔹 Efek animasi lembut saat halaman tampil
        binding.root.alpha = 0f
        binding.root.animate().alpha(1f).setDuration(600).start()

    }
}
