package com.marcellino.safekid

import android.content.Intent
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.view.animation.AlphaAnimation
import android.widget.ImageView
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore

class SplashActivity : AppCompatActivity() {

    private lateinit var auth: FirebaseAuth
    private lateinit var firestore: FirebaseFirestore

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.splash_activity)

        auth = FirebaseAuth.getInstance()
        firestore = FirebaseFirestore.getInstance()

        val logo = findViewById<ImageView>(R.id.ivLogo)
        val appName = findViewById<TextView>(R.id.tvAppName)

        val fadeIn = AlphaAnimation(0f, 1f).apply {
            duration = 1500
            fillAfter = true
        }

        logo.startAnimation(fadeIn)
        appName.startAnimation(fadeIn)

        Handler(Looper.getMainLooper()).postDelayed({
            checkAuthentication()
        }, 2500)
    }

    private fun checkAuthentication() {
        val user = auth.currentUser

        if (user == null) {
            openActivity(LoginActivity::class.java)
            return
        }

        firestore.collection("users")
            .document(user.uid)
            .get()
            .addOnSuccessListener { document ->
                when (document.getString("role")) {
                    "admin" -> {
                        openActivity(AdminDashboardActivity::class.java)
                    }

                    "parent" -> {
                        openActivity(MainActivity::class.java)
                    }

                    else -> {
                        auth.signOut()
                        Toast.makeText(
                            this,
                            "Role pengguna tidak valid",
                            Toast.LENGTH_LONG
                        ).show()

                        openActivity(LoginActivity::class.java)
                    }
                }
            }
            .addOnFailureListener {
                auth.signOut()

                Toast.makeText(
                    this,
                    "Gagal memeriksa akun",
                    Toast.LENGTH_LONG
                ).show()

                openActivity(LoginActivity::class.java)
            }
    }

    private fun openActivity(destination: Class<*>) {
        val intent = Intent(this, destination).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or
                    Intent.FLAG_ACTIVITY_CLEAR_TASK
        }

        startActivity(intent)
        finish()
    }
}
