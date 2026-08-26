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
import com.google.firebase.auth.UserProfileChangeRequest
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore

class RegisterActivity : AppCompatActivity() {

    private lateinit var auth: FirebaseAuth
    private lateinit var firestore: FirebaseFirestore

    private lateinit var etName: EditText
    private lateinit var etEmail: EditText
    private lateinit var etPassword: EditText
    private lateinit var etConfirmPassword: EditText
    private lateinit var btnRegister: Button
    private lateinit var tvLogin: TextView

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_register)

        auth = FirebaseAuth.getInstance()
        firestore = FirebaseFirestore.getInstance()

        etName = findViewById(R.id.etName)
        etEmail = findViewById(R.id.etEmail)
        etPassword = findViewById(R.id.etPassword)
        etConfirmPassword = findViewById(R.id.etConfirmPassword)
        btnRegister = findViewById(R.id.btnRegister)
        tvLogin = findViewById(R.id.tvLogin)

        btnRegister.setOnClickListener {
            registerParent()
        }

        tvLogin.setOnClickListener {
            finish()
        }
    }

    private fun registerParent() {
        val name = etName.text.toString().trim()
        val email = etEmail.text.toString().trim()
        val password = etPassword.text.toString()
        val confirmPassword = etConfirmPassword.text.toString()

        if (name.isEmpty()) {
            etName.error = "Nama wajib diisi"
            etName.requestFocus()
            return
        }

        if (!Patterns.EMAIL_ADDRESS.matcher(email).matches()) {
            etEmail.error = "Email tidak valid"
            etEmail.requestFocus()
            return
        }

        if (password.length < 6) {
            etPassword.error = "Password minimal 6 karakter"
            etPassword.requestFocus()
            return
        }

        if (password != confirmPassword) {
            etConfirmPassword.error = "Konfirmasi password tidak sama"
            etConfirmPassword.requestFocus()
            return
        }

        btnRegister.isEnabled = false
        btnRegister.text = "Mendaftarkan..."

        auth.createUserWithEmailAndPassword(email, password)
            .addOnCompleteListener { task ->
                if (!task.isSuccessful) {
                    resetButton()
                    showMessage(
                        task.exception?.localizedMessage
                            ?: "Registrasi gagal"
                    )
                    return@addOnCompleteListener
                }

                val user = auth.currentUser

                if (user == null) {
                    resetButton()
                    showMessage("Akun gagal dibuat")
                    return@addOnCompleteListener
                }

                // 1. Simpan display name ke Firebase Auth Profile
                val profileUpdates = UserProfileChangeRequest.Builder()
                    .setDisplayName(name)
                    .build()

                user.updateProfile(profileUpdates)
                    .addOnCompleteListener { profileTask ->
                        if (!profileTask.isSuccessful) {
                            resetButton()
                            showMessage("Gagal memperbarui profil pengguna")
                            return@addOnCompleteListener
                        }

                        // 2. Lanjut simpan dokumen ke Cloud Firestore
                        val profile = hashMapOf(
                            "uid" to user.uid,
                            "name" to name,
                            "email" to email,
                            "role" to "parent",
                            "createdAt" to FieldValue.serverTimestamp()
                        )

                        firestore.collection("users")
                            .document(user.uid)
                            .set(profile)
                            .addOnSuccessListener {
                                openParentDashboard()
                            }
                            .addOnFailureListener { exception ->
                                // Menghindari akun Authentication tanpa profil
                                user.delete()
                                auth.signOut()

                                resetButton()
                                showMessage(
                                    exception.localizedMessage
                                        ?: "Gagal menyimpan profil"
                                )
                            }
                    }
            }
    }

    private fun openParentDashboard() {
        val intent = Intent(this, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or
                    Intent.FLAG_ACTIVITY_CLEAR_TASK
        }

        startActivity(intent)
        finish()
    }

    private fun resetButton() {
        btnRegister.isEnabled = true
        btnRegister.text = "Register"
    }

    private fun showMessage(message: String) {
        Toast.makeText(this, message, Toast.LENGTH_LONG).show()
    }
}