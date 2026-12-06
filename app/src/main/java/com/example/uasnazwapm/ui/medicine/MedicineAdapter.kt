package com.example.uasnazwapm.ui.medicine

import android.content.res.ColorStateList
import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.core.content.ContextCompat
import androidx.core.view.ViewCompat
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import com.example.uasnazwapm.R
import com.example.uasnazwapm.data.model.Medicine
import com.example.uasnazwapm.data.model.MedicineCategory
import com.example.uasnazwapm.data.model.MedicineForm
import com.example.uasnazwapm.databinding.ItemMedicineBinding

/**
 * Adapter RecyclerView untuk menampilkan daftar kartu obat beserta status stok dan tombol minum cepat.
 */
class MedicineAdapter(
    private val onItemClick: (Medicine) -> Unit,
    private val onQuickTakeClick: (Medicine) -> Unit
) : ListAdapter<Medicine, MedicineAdapter.MedicineViewHolder>(MedicineDiffCallback) {

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): MedicineViewHolder {
        val binding = ItemMedicineBinding.inflate(
            LayoutInflater.from(parent.context),
            parent,
            false
        )
        return MedicineViewHolder(binding)
    }

    override fun onBindViewHolder(holder: MedicineViewHolder, position: Int) {
        holder.bind(getItem(position))
    }

    inner class MedicineViewHolder(
        private val binding: ItemMedicineBinding
    ) : RecyclerView.ViewHolder(binding.root) {

        fun bind(medicine: Medicine) {
            val context = binding.root.context
            binding.tvMedName.text = medicine.name

            val categoryLabel = runCatching {
                context.getString(MedicineCategory.valueOf(medicine.category).labelResId)
            }.getOrElse { context.getString(R.string.category_general) }

            val formLabel = runCatching {
                context.getString(MedicineForm.valueOf(medicine.form).labelResId)
            }.getOrElse { context.getString(R.string.form_tablet) }

            binding.tvMedCategoryForm.text = "$categoryLabel • $formLabel"
            binding.tvMedDosageFreq.text = "${medicine.dosage} • ${medicine.frequency}"

            binding.tvReminderInfo.text = if (medicine.reminderEnabled) {
                context.getString(
                    R.string.medicine_reminder_badge,
                    medicine.reminderHour,
                    medicine.reminderMinute
                )
            } else {
                context.getString(R.string.medicine_reminder_off)
            }

            // Status stok aman / menipis / habis
            val (bgRes, textRes, badgeText) = when {
                medicine.stock <= 0 -> Triple(
                    R.color.status_danger_bg,
                    R.color.status_danger_text,
                    context.getString(R.string.medicine_stock_badge_empty)
                )
                medicine.stock <= 5 -> Triple(
                    R.color.status_warning_bg,
                    R.color.status_warning_text,
                    context.getString(R.string.medicine_stock_badge_low, medicine.stock)
                )
                else -> Triple(
                    R.color.status_safe_bg,
                    R.color.status_safe_text,
                    context.getString(R.string.medicine_stock_badge_safe, medicine.stock)
                )
            }

            binding.tvStockBadge.text = badgeText
            binding.tvStockBadge.setTextColor(ContextCompat.getColor(context, textRes))
            ViewCompat.setBackgroundTintList(
                binding.tvStockBadge,
                ColorStateList.valueOf(ContextCompat.getColor(context, bgRes))
            )

            binding.root.setOnClickListener { onItemClick(medicine) }
            binding.btnQuickTake.setOnClickListener { onQuickTakeClick(medicine) }
        }
    }

    private object MedicineDiffCallback : DiffUtil.ItemCallback<Medicine>() {
        override fun areItemsTheSame(oldItem: Medicine, newItem: Medicine): Boolean =
            oldItem.id == newItem.id

        override fun areContentsTheSame(oldItem: Medicine, newItem: Medicine): Boolean =
            oldItem == newItem
    }
}
