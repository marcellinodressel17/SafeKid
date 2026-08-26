package com.marcellino.safekid

import android.os.Bundle
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.recyclerview.widget.ItemTouchHelper
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.Query

class RiwayatActivity : AppCompatActivity() {

    private lateinit var auth: FirebaseAuth
    private lateinit var firestore: FirebaseFirestore
    private lateinit var adapter: RiwayatAdapter

    private val dataList = mutableListOf<PredictionHistory>()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_riwayat)

        auth = FirebaseAuth.getInstance()
        firestore = FirebaseFirestore.getInstance()

        val recyclerView: RecyclerView =
            findViewById(R.id.recyclerRiwayat)

        recyclerView.layoutManager =
            LinearLayoutManager(this)

        adapter = RiwayatAdapter(dataList)
        recyclerView.adapter = adapter

        ambilRoleDanRiwayat()
        aktifkanSwipeHapus(recyclerView)
    }

    private fun ambilRoleDanRiwayat() {
        val currentUser = auth.currentUser

        if (currentUser == null) {
            Toast.makeText(
                this,
                "Pengguna belum login",
                Toast.LENGTH_SHORT
            ).show()

            finish()
            return
        }

        firestore.collection("users")
            .document(currentUser.uid)
            .get()
            .addOnSuccessListener { userDocument ->

                val role = userDocument.getString("role")

                val query: Query =
                    if (role == "admin") {
                        // Admin dapat melihat seluruh riwayat
                        firestore.collection("predictions")
                    } else {
                        // Orang tua hanya melihat riwayat miliknya
                        firestore.collection("predictions")
                            .whereEqualTo(
                                "ownerUid",
                                currentUser.uid
                            )
                    }

                ambilDataRiwayat(query)
            }
            .addOnFailureListener { exception ->
                Toast.makeText(
                    this,
                    "Gagal membaca role: " +
                            (
                                    exception.localizedMessage
                                        ?: "Kesalahan tidak diketahui"
                                    ),
                    Toast.LENGTH_LONG
                ).show()
            }
    }

    private fun ambilDataRiwayat(query: Query) {
        query.get()
            .addOnSuccessListener { querySnapshot ->

                val hasilRiwayat =
                    querySnapshot.documents
                        .mapNotNull { document ->
                            document.toObject(
                                PredictionHistory::class.java
                            )?.copy(
                                id = document.id
                            )
                        }
                        .sortedByDescending {
                            it.createdAt?.seconds ?: 0L
                        }

                dataList.clear()
                dataList.addAll(hasilRiwayat)
                adapter.notifyDataSetChanged()

                if (dataList.isEmpty()) {
                    Toast.makeText(
                        this,
                        "Belum terdapat riwayat prediksi",
                        Toast.LENGTH_SHORT
                    ).show()
                }
            }
            .addOnFailureListener { exception ->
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

    private fun aktifkanSwipeHapus(
        recyclerView: RecyclerView
    ) {
        val itemTouchHelper =
            ItemTouchHelper(
                object : ItemTouchHelper.SimpleCallback(
                    0,
                    ItemTouchHelper.LEFT or
                            ItemTouchHelper.RIGHT
                ) {

                    override fun onMove(
                        recyclerView: RecyclerView,
                        viewHolder: RecyclerView.ViewHolder,
                        target: RecyclerView.ViewHolder
                    ): Boolean {
                        return false
                    }

                    override fun onSwiped(
                        viewHolder: RecyclerView.ViewHolder,
                        direction: Int
                    ) {
                        val position =
                            viewHolder.bindingAdapterPosition

                        if (
                            position == RecyclerView.NO_POSITION ||
                            position >= dataList.size
                        ) {
                            return
                        }

                        hapusRiwayat(position)
                    }
                }
            )

        itemTouchHelper.attachToRecyclerView(recyclerView)
    }

    private fun hapusRiwayat(position: Int) {
        val itemDihapus = dataList[position]

        if (itemDihapus.id.isBlank()) {
            adapter.notifyItemChanged(position)

            Toast.makeText(
                this,
                "ID riwayat tidak ditemukan",
                Toast.LENGTH_SHORT
            ).show()

            return
        }

        // Hapus sementara dari tampilan
        dataList.removeAt(position)
        adapter.notifyItemRemoved(position)

        firestore.collection("predictions")
            .document(itemDihapus.id)
            .delete()
            .addOnSuccessListener {
                Toast.makeText(
                    this,
                    "Riwayat berhasil dihapus",
                    Toast.LENGTH_SHORT
                ).show()
            }
            .addOnFailureListener { exception ->
                // Kembalikan item jika gagal dihapus
                val restorePosition =
                    position.coerceAtMost(dataList.size)

                dataList.add(
                    restorePosition,
                    itemDihapus
                )

                adapter.notifyItemInserted(
                    restorePosition
                )

                Toast.makeText(
                    this,
                    "Gagal menghapus riwayat: " +
                            (
                                    exception.localizedMessage
                                        ?: "Kesalahan tidak diketahui"
                                    ),
                    Toast.LENGTH_LONG
                ).show()
            }
    }
}