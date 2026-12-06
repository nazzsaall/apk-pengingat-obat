package com.example.uasnazwapm.ui.history

import android.content.res.ColorStateList
import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.core.content.ContextCompat
import androidx.core.view.ViewCompat
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import com.example.uasnazwapm.R
import com.example.uasnazwapm.data.model.IntakeHistory
import com.example.uasnazwapm.data.model.IntakeStatus
import com.example.uasnazwapm.databinding.ItemHistoryBinding
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * Adapter RecyclerView untuk menampilkan riwayat konsumsi obat harian pengguna.
 */
class HistoryAdapter :
    ListAdapter<IntakeHistory, HistoryAdapter.HistoryViewHolder>(HistoryDiffCallback) {

    private val dateFormatter = SimpleDateFormat("dd MMM yyyy • HH:mm", Locale.getDefault())

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): HistoryViewHolder {
        val binding = ItemHistoryBinding.inflate(
            LayoutInflater.from(parent.context),
            parent,
            false
        )
        return HistoryViewHolder(binding)
    }

    override fun onBindViewHolder(holder: HistoryViewHolder, position: Int) {
        holder.bind(getItem(position))
    }

    inner class HistoryViewHolder(
        private val binding: ItemHistoryBinding
    ) : RecyclerView.ViewHolder(binding.root) {

        fun bind(record: IntakeHistory) {
            val context = binding.root.context
            binding.tvHistoryMedName.text = record.medicineName
            val timeText = dateFormatter.format(Date(record.timestamp))
            binding.tvHistoryDosageTime.text = "${record.dosage} • $timeText"

            val status = runCatching { IntakeStatus.valueOf(record.status) }
                .getOrDefault(IntakeStatus.TAKEN)

            val (bgRes, textRes, iconRes) = when (status) {
                IntakeStatus.TAKEN -> Triple(
                    R.color.status_safe_bg,
                    R.color.status_safe_text,
                    R.drawable.ic_check_circle
                )
                IntakeStatus.SKIPPED -> Triple(
                    R.color.status_warning_bg,
                    R.color.status_warning_text,
                    R.drawable.ic_schedule
                )
                IntakeStatus.MISSED -> Triple(
                    R.color.status_danger_bg,
                    R.color.status_danger_text,
                    R.drawable.ic_error_outline
                )
            }

            binding.tvHistoryStatusBadge.text = context.getString(status.labelResId)
            binding.tvHistoryStatusBadge.setTextColor(ContextCompat.getColor(context, textRes))
            binding.tvHistoryStatusBadge.setBackgroundResource(R.drawable.bg_social_circle)
            ViewCompat.setBackgroundTintList(
                binding.tvHistoryStatusBadge,
                ColorStateList.valueOf(ContextCompat.getColor(context, bgRes))
            )
            binding.ivHistoryStatus.setImageResource(iconRes)
            binding.ivHistoryStatus.setColorFilter(ContextCompat.getColor(context, textRes))
        }
    }

    private object HistoryDiffCallback : DiffUtil.ItemCallback<IntakeHistory>() {
        override fun areItemsTheSame(oldItem: IntakeHistory, newItem: IntakeHistory): Boolean =
            oldItem.id == newItem.id

        override fun areContentsTheSame(oldItem: IntakeHistory, newItem: IntakeHistory): Boolean =
            oldItem == newItem
    }
}
