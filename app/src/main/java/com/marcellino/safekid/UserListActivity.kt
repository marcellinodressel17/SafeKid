package com.marcellino.safekid

import android.os.Bundle
import android.view.View
import android.widget.ProgressBar
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.google.firebase.firestore.FirebaseFirestore

class UserListActivity : AppCompatActivity() {

    private lateinit var firestore: FirebaseFirestore
    private lateinit var adapter: UserAdapter

    private lateinit var recyclerUser: RecyclerView
    private lateinit var progressUser: ProgressBar
    private lateinit var tvUserKosong: TextView

    private val userList =
        mutableListOf<UserData>()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_user_list)

        firestore =
            FirebaseFirestore.getInstance()

        recyclerUser =
            findViewById(R.id.recyclerUser)

        progressUser =
            findViewById(R.id.progressUser)

        tvUserKosong =
            findViewById(R.id.tvUserKosong)

        recyclerUser.layoutManager =
            LinearLayoutManager(this)

        adapter = UserAdapter(userList)
        recyclerUser.adapter = adapter

        ambilDaftarUser()
    }

    private fun ambilDaftarUser() {
        progressUser.visibility = View.VISIBLE
        tvUserKosong.visibility = View.GONE

        firestore.collection("users")
            .get()
            .addOnSuccessListener { snapshot ->

                userList.clear()

                val users = snapshot.documents
                    .mapNotNull { document ->

                        document
                            .toObject(UserData::class.java)
                            ?.copy(uid = document.id)
                    }
                    .sortedWith(
                        compareBy<UserData> {
                            it.role != "admin"
                        }.thenBy {
                            it.name.lowercase()
                        }
                    )

                userList.addAll(users)
                adapter.notifyDataSetChanged()

                progressUser.visibility = View.GONE

                tvUserKosong.visibility =
                    if (userList.isEmpty()) {
                        View.VISIBLE
                    } else {
                        View.GONE
                    }
            }
            .addOnFailureListener { exception ->

                progressUser.visibility = View.GONE

                Toast.makeText(
                    this,
                    "Gagal mengambil pengguna: " +
                            (
                                    exception.localizedMessage
                                        ?: "Kesalahan tidak diketahui"
                                    ),
                    Toast.LENGTH_LONG
                ).show()
            }
    }
}