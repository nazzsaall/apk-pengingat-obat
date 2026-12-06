package com.example.uasnazwapm.ui.medicine

import android.Manifest
import android.content.res.ColorStateList
import android.os.Build
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.content.ContextCompat
import androidx.core.os.bundleOf
import androidx.core.view.ViewCompat
import androidx.fragment.app.Fragment
import androidx.fragment.app.activityViewModels
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import androidx.navigation.fragment.findNavController
import com.example.uasnazwapm.R
import com.example.uasnazwapm.data.model.IntakeStatus
import com.example.uasnazwapm.data.model.Medicine
import com.example.uasnazwapm.data.model.MedicineCategory
import com.example.uasnazwapm.data.model.MedicineForm
import com.example.uasnazwapm.databinding.FragmentMedicineDetailBinding
import com.example.uasnazwapm.notification.MedicineNotificationHelper
import com.example.uasnazwapm.viewmodel.MedicineViewModel
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import com.google.android.material.snackbar.Snackbar
import kotlinx.coroutines.launch

/**
 * Layar Detail Obat yang menampilkan seluruh atribut obat, aksi catat konsumsi,
 * uji notifikasi pengingat, serta navigasi edit dan hapus dengan konfirmasi.
 */
class MedicineDetailFragment : Fragment() {

    private var _binding: FragmentMedicineDetailBinding? = null
    private val binding get() = _binding!!
    private val medicineViewModel: MedicineViewModel by activityViewModels()

    private var medicineId: String = ""
    private var currentMedicine: Medicine? = null

    private val requestNotificationPermission =
        registerForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
            val med = currentMedicine ?: return@registerForActivityResult
            if (granted) {
                triggerTestNotification(med)
            } else if (_binding != null) {
                Snackbar.make(
                    binding.root,
                    R.string.msg_notif_permission_denied,
                    Snackbar.LENGTH_LONG
                ).show()
            }
        }

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentMedicineDetailBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        medicineId = arguments?.getString(MedicineFormFragment.ARG_MEDICINE_ID).orEmpty()
        setupClickListeners()
        observeUiState()
    }

    private fun setupClickListeners() {
        binding.btnMarkTaken.setOnClickListener {
            val med = currentMedicine ?: return@setOnClickListener
            medicineViewModel.recordIntake(med, IntakeStatus.TAKEN) { newStock ->
                MedicineNotificationHelper.showLowStockAlertIfNeeded(
                    requireContext(),
                    med.copy(stock = newStock)
                )
            }
        }

        binding.btnMarkSkipped.setOnClickListener {
            val med = currentMedicine ?: return@setOnClickListener
            medicineViewModel.recordIntake(med, IntakeStatus.SKIPPED)
        }

        binding.btnTestReminder.setOnClickListener {
            val med = currentMedicine ?: return@setOnClickListener
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                !MedicineNotificationHelper.hasNotificationPermission(requireContext())
            ) {
                requestNotificationPermission.launch(Manifest.permission.POST_NOTIFICATIONS)
            } else {
                triggerTestNotification(med)
            }
        }

        binding.btnEditMedicine.setOnClickListener {
            val navController = findNavController()
            if (navController.currentDestination?.id == R.id.medicineDetailFragment) {
                navController.navigate(
                    R.id.action_medicineDetail_to_medicineForm,
                    bundleOf(MedicineFormFragment.ARG_MEDICINE_ID to medicineId)
                )
            }
        }

        binding.btnDeleteMedicine.setOnClickListener {
            val med = currentMedicine ?: return@setOnClickListener
            showDeleteDialog(med)
        }
    }

    private fun triggerTestNotification(medicine: Medicine) {
        MedicineNotificationHelper.showReminderNotification(
            context = requireContext(),
            medicineId = medicine.id,
            medicineName = medicine.name,
            dosage = medicine.dosage,
            hour = medicine.reminderHour,
            minute = medicine.reminderMinute
        )
        Snackbar.make(binding.root, R.string.msg_notif_test_sent, Snackbar.LENGTH_SHORT).show()
    }

    private fun showDeleteDialog(medicine: Medicine) {
        MaterialAlertDialogBuilder(requireContext())
            .setTitle(R.string.delete_dialog_title)
            .setMessage(getString(R.string.delete_dialog_message, medicine.name))
            .setNegativeButton(R.string.btn_cancel, null)
            .setPositiveButton(R.string.delete_dialog_confirm) { _, _ ->
                medicineViewModel.deleteMedicine(medicine.id) {
                    MedicineNotificationHelper.cancelMedicineReminder(requireContext(), medicine.id)
                    findNavController().navigateUp()
                }
            }
            .show()
    }

    private fun observeUiState() {
        viewLifecycleOwner.lifecycleScope.launch {
            viewLifecycleOwner.repeatOnLifecycle(Lifecycle.State.STARTED) {
                medicineViewModel.uiState.collect { state ->
                    val med = state.medicines.firstOrNull { it.id == medicineId }
                    if (med != null) {
                        currentMedicine = med
                        renderMedicine(med)
                    }

                    val enabled = !state.isSaving
                    binding.btnMarkTaken.isEnabled = enabled
                    binding.btnMarkSkipped.isEnabled = enabled
                    binding.btnEditMedicine.isEnabled = enabled
                    binding.btnDeleteMedicine.isEnabled = enabled

                    state.successMessage?.let { msg ->
                        Snackbar.make(binding.root, msg, Snackbar.LENGTH_SHORT).show()
                        medicineViewModel.clearMessages()
                    }
                    state.errorMessage?.let { msg ->
                        Snackbar.make(binding.root, msg, Snackbar.LENGTH_LONG).show()
                        medicineViewModel.clearMessages()
                    }
                }
            }
        }
    }

    private fun renderMedicine(medicine: Medicine) {
        val context = requireContext()
        binding.tvDetailName.text = medicine.name

        val categoryLabel = runCatching {
            getString(MedicineCategory.valueOf(medicine.category).labelResId)
        }.getOrElse { getString(R.string.category_general) }
        val formLabel = runCatching {
            getString(MedicineForm.valueOf(medicine.form).labelResId)
        }.getOrElse { getString(R.string.form_tablet) }

        binding.tvDetailCategory.text = categoryLabel
        binding.tvDetailForm.text = formLabel
        binding.tvDetailDosage.text = medicine.dosage
        binding.tvDetailFrequency.text = medicine.frequency
        binding.tvDetailReminder.text = if (medicine.reminderEnabled) {
            getString(R.string.medicine_reminder_badge, medicine.reminderHour, medicine.reminderMinute)
        } else {
            getString(R.string.medicine_reminder_off)
        }
        binding.tvDetailNotes.text = medicine.notes.takeIf { it.isNotBlank() }
            ?: getString(R.string.detail_no_notes)

        val (bgRes, textRes, badgeText) = when {
            medicine.stock <= 0 -> Triple(
                R.color.status_danger_bg,
                R.color.status_danger_text,
                getString(R.string.medicine_stock_badge_empty)
            )
            medicine.stock <= 5 -> Triple(
                R.color.status_warning_bg,
                R.color.status_warning_text,
                getString(R.string.medicine_stock_badge_low, medicine.stock)
            )
            else -> Triple(
                R.color.status_safe_bg,
                R.color.status_safe_text,
                getString(R.string.medicine_stock_badge_safe, medicine.stock)
            )
        }
        binding.tvDetailStockBadge.text = badgeText
        binding.tvDetailStockBadge.setTextColor(ContextCompat.getColor(context, textRes))
        binding.tvDetailStockBadge.setBackgroundResource(R.drawable.bg_social_circle)
        ViewCompat.setBackgroundTintList(
            binding.tvDetailStockBadge,
            ColorStateList.valueOf(ContextCompat.getColor(context, bgRes))
        )
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}
