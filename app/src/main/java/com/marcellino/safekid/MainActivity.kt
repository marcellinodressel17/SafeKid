package com.marcellino.safekid

import android.content.Intent
import android.os.Bundle
import android.widget.Button
import android.widget.TextView
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.cardview.widget.CardView
import com.google.firebase.auth.FirebaseAuth

class MainActivity : AppCompatActivity() {

    private lateinit var auth: FirebaseAuth
    private lateinit var tvWelcome: TextView

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        // Inisialisasi Firebase Auth
        auth = FirebaseAuth.getInstance()

        // Inisialisasi Views
        tvWelcome = findViewById(R.id.tvWelcome)
        val menuPrediksi = findViewById<CardView>(R.id.menuPrediksi)
        val menuRiwayat = findViewById<CardView>(R.id.menuRiwayat)
        val menuPanduan = findViewById<CardView>(R.id.menuPanduan)
        val menuTentang = findViewById<CardView>(R.id.menuTentang)
        val btnLogout = findViewById<Button>(R.id.btnLogout)

        // 1. Coba ambil dari Firebase Auth terlebih dahulu
        val authName = auth.currentUser?.displayName

        if (!authName.isNullOrEmpty()) {
            tvWelcome.text = "Selamat Datang, $authName 👋"
        } else {
            // 2. Jika di Auth masih kosong (akun lama), ambil dari Cloud Firestore
            val uid = auth.currentUser?.uid
            if (uid != null) {
                com.google.firebase.firestore.FirebaseFirestore.getInstance()
                    .collection("users")
                    .document(uid)
                    .get()
                    .addOnSuccessListener { document ->
                        if (document.exists()) {
                            val firestoreName = document.getString("name") ?: "Orang Tua"
                            tvWelcome.text = "Selamat Datang, $firestoreName 👋"
                        } else {
                            tvWelcome.text = "Selamat Datang, Orang Tua 👋"
                        }
                    }
                    .addOnFailureListener {
                        tvWelcome.text = "Selamat Datang, Orang Tua 👋"
                    }
            } else {
                tvWelcome.text = "Selamat Datang, Orang Tua 👋"
            }
        }

        // Navigation Click Listeners
        menuPrediksi.setOnClickListener {
            startActivity(Intent(this, PrediksiActivity::class.java))
        }

        menuRiwayat.setOnClickListener {
            startActivity(Intent(this, RiwayatActivity::class.java))
        }

        menuPanduan.setOnClickListener {
            startActivity(Intent(this, PanduanActivity::class.java))
        }

        menuTentang.setOnClickListener {
            startActivity(Intent(this, TentangActivity::class.java))
        }

        btnLogout.setOnClickListener {
            auth.signOut()

            val intent = Intent(this, LoginActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or
                        Intent.FLAG_ACTIVITY_CLEAR_TASK
            }

            startActivity(intent)
            finish()
        }
    }
    override fun onBackPressed() {
        val builder = AlertDialog.Builder(this)
        builder.setTitle("Konfirmasi Keluar")
        builder.setMessage("Apakah kamu yakin ingin keluar dari aplikasi?")
        builder.setCancelable(false)

        builder.setPositiveButton("Ya") { dialog, _ ->
            dialog.dismiss()
            finishAffinity()
        }

        builder.setNegativeButton("Tidak") { dialog, _ ->
            dialog.dismiss()
        }

        val alert = builder.create()
        alert.show()
    }
}