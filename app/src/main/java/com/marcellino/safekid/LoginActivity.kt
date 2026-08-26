package com.marcellino.safekid

import android.content.Intent
import android.os.Bundle
import android.util.Patterns
import android.widget.Button
import android.widget.EditText
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore

class LoginActivity : AppCompatActivity() {

    private lateinit var auth: FirebaseAuth
    private lateinit var firestore: FirebaseFirestore

    private lateinit var etEmail: EditText
    private lateinit var etPassword: EditText
    private lateinit var btnLogin: Button
    private lateinit var tvRegister: TextView

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_login)

        auth = FirebaseAuth.getInstance()
        firestore = FirebaseFirestore.getInstance()

        etEmail = findViewById(R.id.etEmail)
        etPassword = findViewById(R.id.etPassword)
        btnLogin = findViewById(R.id.btnLogin)
        tvRegister = findViewById(R.id.tvRegister)

        btnLogin.setOnClickListener {
            loginUser()
        }

        tvRegister.setOnClickListener {
            startActivity(Intent(this, RegisterActivity::class.java))
        }
    }

    private fun loginUser() {
        val email = etEmail.text.toString().trim()
        val password = etPassword.text.toString()

        if (email.isEmpty()) {
            etEmail.error = "Email wajib diisi"
            etEmail.requestFocus()
            return
        }

        if (!Patterns.EMAIL_ADDRESS.matcher(email).matches()) {
            etEmail.error = "Format email tidak valid"
            etEmail.requestFocus()
            return
        }

        if (password.isEmpty()) {
            etPassword.error = "Password wajib diisi"
            etPassword.requestFocus()
            return
        }

        btnLogin.isEnabled = false
        btnLogin.text = "Memproses..."

        auth.signInWithEmailAndPassword(email, password)
            .addOnCompleteListener { task ->
                if (task.isSuccessful) {
                    val uid = auth.currentUser?.uid

                    if (uid == null) {
                        resetButton()
                        showMessage("Data pengguna tidak ditemukan")
                        return@addOnCompleteListener
                    }

                    openDashboardByRole(uid)
                } else {
                    resetButton()
                    showMessage(
                        task.exception?.localizedMessage
                            ?: "Login gagal"
                    )
                }
            }
    }

    private fun openDashboardByRole(uid: String) {
        firestore.collection("users")
            .document(uid)
            .get()
            .addOnSuccessListener { document ->
                resetButton()

                if (!document.exists()) {
                    auth.signOut()
                    showMessage("Profil pengguna belum tersedia")
                    return@addOnSuccessListener
                }

                when (document.getString("role")) {
                    "admin" -> openActivity(AdminDashboardActivity::class.java)
                    "parent" -> openActivity(MainActivity::class.java)

                    else -> {
                        auth.signOut()
                        showMessage("Role pengguna tidak valid")
                    }
                }
            }
            .addOnFailureListener { exception ->
                resetButton()
                auth.signOut()
                showMessage(
                    exception.localizedMessage
                        ?: "Gagal membaca role pengguna"
                )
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

    private fun resetButton() {
        btnLogin.isEnabled = true
        btnLogin.text = "Login"
    }

    private fun showMessage(message: String) {
        Toast.makeText(this, message, Toast.LENGTH_LONG).show()
    }
}