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
import com.google.firebase.firestore.Query

class TrainingHistoryActivity :
    AppCompatActivity() {

    private lateinit var firestore:
            FirebaseFirestore

    private lateinit var adapter:
            TrainingHistoryAdapter

    private lateinit var recyclerView:
            RecyclerView

    private lateinit var progressBar:
            ProgressBar

    private lateinit var tvEmpty:
            TextView

    private val historyList =
        mutableListOf<TrainingHistory>()

    override fun onCreate(
        savedInstanceState: Bundle?
    ) {
        super.onCreate(savedInstanceState)
        setContentView(
            R.layout.activity_training_history
        )

        firestore =
            FirebaseFirestore.getInstance()

        recyclerView =
            findViewById(
                R.id.recyclerTrainingHistory
            )

        progressBar =
            findViewById(
                R.id.progressTrainingHistory
            )

        tvEmpty =
            findViewById(
                R.id.tvTrainingHistoryEmpty
            )

        recyclerView.layoutManager =
            LinearLayoutManager(this)

        adapter =
            TrainingHistoryAdapter(historyList)

        recyclerView.adapter = adapter
    }

    override fun onResume() {
        super.onResume()
        ambilRiwayatPelatihan()
    }

    private fun ambilRiwayatPelatihan() {
        progressBar.visibility = View.VISIBLE
        tvEmpty.visibility = View.GONE

        firestore.collection("model_training")
            .orderBy(
                "trainedAt",
                Query.Direction.DESCENDING
            )
            .get()
            .addOnSuccessListener { snapshot ->

                val data =
                    snapshot.documents.mapNotNull {
                            document ->

                        document.toObject(
                            TrainingHistory::class.java
                        )?.copy(
                            id = document.id
                        )
                    }

                historyList.clear()
                historyList.addAll(data)

                adapter.notifyDataSetChanged()

                progressBar.visibility = View.GONE

                tvEmpty.visibility =
                    if (historyList.isEmpty()) {
                        View.VISIBLE
                    } else {
                        View.GONE
                    }
            }
            .addOnFailureListener { exception ->

                progressBar.visibility = View.GONE

                Toast.makeText(
                    this,
                    "Gagal mengambil riwayat: " +
                            (
                                    exception.localizedMessage
                                        ?: "Kesalahan tidak diketahui"
                                    ),
                    Toast.LENGTH_LONG
                ).show()
            }
    }
}