package com.marcellino.safekid

import android.content.Context
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ImageView
import android.widget.TextView
import androidx.core.content.ContextCompat
import androidx.recyclerview.widget.RecyclerView
import com.google.android.material.card.MaterialCardView
import java.text.SimpleDateFormat
import java.util.Locale

class RiwayatAdapter(
    private val dataList: List<PredictionHistory>
) : RecyclerView.Adapter<RiwayatAdapter.ViewHolder>() {

    private lateinit var context: Context

    class ViewHolder(view: View) : RecyclerView.ViewHolder(view) {
        val cardView: MaterialCardView = view.findViewById(R.id.cardHasil)
        val ivStatusIcon: ImageView = view.findViewById(R.id.ivStatusIcon)
        val tvHasil: TextView = view.findViewById(R.id.tvHasilRiwayat)
        val tvDeskripsi: TextView = view.findViewById(R.id.tvDeskripsiRiwayat)
        val tvTanggal: TextView = view.findViewById(R.id.tvTanggalRiwayat)
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ViewHolder {
        context = parent.context
        val view = LayoutInflater.from(context).inflate(R.layout.card_riwayat, parent, false)
        return ViewHolder(view)
    }

    override fun getItemCount(): Int = dataList.size

    override fun onBindViewHolder(holder: ViewHolder, position: Int) {
        val data = dataList[position]

        // Status Risiko & UI Styling
        when (data.hasil) {
            0 -> {
                holder.cardView.setCardBackgroundColor(ContextCompat.getColor(context, R.color.green_soft))
                holder.ivStatusIcon.setImageResource(R.drawable.ic_safe)
                holder.tvHasil.text = "Risiko Rendah"
            }

            1 -> {
                holder.cardView.setCardBackgroundColor(ContextCompat.getColor(context, R.color.orange_soft))
                holder.ivStatusIcon.setImageResource(R.drawable.ic_warning)
                holder.tvHasil.text = "Risiko Sedang"
            }

            2 -> {
                holder.cardView.setCardBackgroundColor(ContextCompat.getColor(context, R.color.red_soft))
                holder.ivStatusIcon.setImageResource(R.drawable.ic_danger)
                holder.tvHasil.text = "Risiko Tinggi"
            }

            else -> {
                holder.cardView.setCardBackgroundColor(ContextCompat.getColor(context, R.color.gray_soft))
                holder.ivStatusIcon.setImageResource(R.drawable.ic_unknown)
                holder.tvHasil.text = "Tidak Diketahui"
            }
        }

        // Tampilkan 8 Fitur Utama secara Ringkas di Card
        holder.tvDeskripsi.text = """
            Usia: ${data.usia} tahun
            Penggunaan HP: ${data.dailyUsageHours} jam/hari
            Tidur: ${data.sleepHours} jam | Screen-Time Bed: ${data.screenTimeBeforeBed} jam
            Sosmed: ${data.timeOnSocialMedia}j | Game: ${data.timeOnGaming}j | Edukasi: ${data.timeOnEducation}j
            Confidence: ${data.confidence}%
        """.trimIndent()

        holder.tvTanggal.text = getTanggal(data)
    }

    private fun getTanggal(data: PredictionHistory): String {
        if (data.tanggal.isNotBlank()) {
            return data.tanggal
        }

        val date = data.createdAt?.toDate() ?: return "-"

        return SimpleDateFormat("dd MMM yyyy, HH:mm", Locale.getDefault()).format(date)
    }
}