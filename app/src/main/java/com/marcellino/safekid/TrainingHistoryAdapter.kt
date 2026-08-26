package com.marcellino.safekid

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView
import java.text.SimpleDateFormat
import java.util.Locale

class TrainingHistoryAdapter(
    private val historyList: List<TrainingHistory>
) : RecyclerView.Adapter<
        TrainingHistoryAdapter.TrainingViewHolder
        >() {

    class TrainingViewHolder(
        itemView: View
    ) : RecyclerView.ViewHolder(itemView) {

        val tvDataset: TextView =
            itemView.findViewById(
                R.id.tvDatasetHistory
            )

        val tvTanggal: TextView =
            itemView.findViewById(
                R.id.tvTrainingDate
            )

        val tvAccuracy: TextView =
            itemView.findViewById(
                R.id.tvAccuracyHistory
            )

        val tvMetric: TextView =
            itemView.findViewById(
                R.id.tvMetricHistory
            )

        val tvDataSplit: TextView =
            itemView.findViewById(
                R.id.tvDataSplitHistory
            )

        val tvDistribusi: TextView =
            itemView.findViewById(
                R.id.tvClassDistributionHistory
            )
    }

    override fun onCreateViewHolder(
        parent: ViewGroup,
        viewType: Int
    ): TrainingViewHolder {

        val view = LayoutInflater
            .from(parent.context)
            .inflate(
                R.layout.item_training_history,
                parent,
                false
            )

        return TrainingViewHolder(view)
    }

    override fun onBindViewHolder(
        holder: TrainingViewHolder,
        position: Int
    ) {
        val history = historyList[position]

        holder.tvDataset.text =
            history.datasetName.ifBlank {
                "Dataset tidak diketahui"
            }

        holder.tvTanggal.text =
            history.trainedAt?.toDate()?.let { date ->
                SimpleDateFormat(
                    "dd MMM yyyy, HH:mm",
                    Locale.getDefault()
                ).format(date)
            } ?: "Waktu pelatihan belum tersedia"

        holder.tvAccuracy.text =
            String.format(
                Locale.getDefault(),
                "Akurasi: %.2f%%",
                history.accuracy * 100
            )

        holder.tvMetric.text =
            String.format(
                Locale.getDefault(),
                "Precision: %.2f%%\n" +
                        "Recall: %.2f%%\n" +
                        "F1-Score: %.2f%%",
                history.macroPrecision * 100,
                history.macroRecall * 100,
                history.macroF1 * 100
            )

        holder.tvDataSplit.text =
            "Total data: ${history.totalData}\n" +
                    "Data latih: ${history.trainSize}\n" +
                    "Data uji: ${history.testSize}"

        holder.tvDistribusi.text =
            "Risiko rendah: ${history.lowRiskCount}\n" +
                    "Risiko sedang: ${history.mediumRiskCount}\n" +
                    "Risiko tinggi: ${history.highRiskCount}"
    }

    override fun getItemCount(): Int {
        return historyList.size
    }
}