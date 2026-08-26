package com.marcellino.safekid

import android.content.Intent
import android.os.Bundle
import android.widget.Button
import androidx.appcompat.app.AppCompatActivity
import com.google.firebase.auth.FirebaseAuth

class AdminDashboardActivity : AppCompatActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_admin_dashboard)

        val btnLatihModel: Button =
            findViewById(R.id.btnLatihModel)

        val btnLihatUser: Button =
            findViewById(R.id.btnLihatUser)

        val btnRiwayatPelatihan: Button =
            findViewById(R.id.btnRiwayatPelatihan)

        val btnLogout: Button =
            findViewById(R.id.btnLogout)

        btnLatihModel.setOnClickListener {
            startActivity(
                Intent(this, LatihModelActivity::class.java)
            )
        }

        btnLihatUser.setOnClickListener {
            startActivity(
                Intent(this, UserListActivity::class.java)
            )
        }

        btnRiwayatPelatihan.setOnClickListener {
            startActivity(
                Intent(
                    this,
                    TrainingHistoryActivity::class.java
                )
            )

        }

        btnLogout.setOnClickListener {
            FirebaseAuth.getInstance().signOut()

            val intent =
                Intent(this, LoginActivity::class.java).apply {
                    flags =
                        Intent.FLAG_ACTIVITY_NEW_TASK or
                                Intent.FLAG_ACTIVITY_CLEAR_TASK
                }

            startActivity(intent)
            finish()
        }
    }
}