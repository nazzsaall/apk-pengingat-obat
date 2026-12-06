package com.example.uasnazwapm.ui.medicine

import android.Manifest
import android.app.TimePickerDialog
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ArrayAdapter
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.widget.doAfterTextChanged
import androidx.fragment.app.Fragment
import androidx.fragment.app.activityViewModels
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import androidx.navigation.fragment.findNavController
import com.example.uasnazwapm.R
import com.example.uasnazwapm.data.model.Medicine
import com.example.uasnazwapm.data.model.MedicineCategory
import com.example.uasnazwapm.data.model.MedicineForm
import com.example.uasnazwapm.databinding.FragmentMedicineFormBinding
import com.example.uasnazwapm.notification.MedicineNotificationHelper
import com.example.uasnazwapm.util.MedicineValidator
import com.example.uasnazwapm.viewmodel.MedicineViewModel
import com.google.android.material.snackbar.Snackbar
import kotlinx.coroutines.launch

/**
 * Layar Form Tambah atau Ubah Data Obat lengkap dengan validasi dan pengaturan pengingat.
 */
class MedicineFormFragment : Fragment() {

    private var _binding: FragmentMedicineFormBinding? = null
    private val binding get() = _binding!!
    private val medicineViewModel: MedicineViewModel by activityViewModels()

    private var editingMedicineId: String? = null
    private var existingMedicine: Medicine? = null
    private var selectedCategory: MedicineCategory = MedicineCategory.GENERAL
    private var selectedForm: MedicineForm = MedicineForm.TABLET
    private var reminderHour: Int = 8
    private var reminderMinute: Int = 0
    private var isFormPopulated: Boolean = false

    private val requestNotificationPermission =
        registerForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
            if (!granted && _binding != null) {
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
        _binding = FragmentMedicineFormBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        editingMedicineId = arguments?.getString(ARG_MEDICINE_ID)?.takeIf { it.isNotBlank() }

        if (savedInstanceState != null) {
            reminderHour = savedInstanceState.getInt(KEY_HOUR, 8)
            reminderMinute = savedInstanceState.getInt(KEY_MINUTE, 0)
            selectedCategory = runCatching {
                MedicineCategory.valueOf(savedInstanceState.getString(KEY_CATEGORY, MedicineCategory.GENERAL.name))
            }.getOrDefault(MedicineCategory.GENERAL)
            selectedForm = runCatching {
                MedicineForm.valueOf(savedInstanceState.getString(KEY_FORM, MedicineForm.TABLET.name))
            }.getOrDefault(MedicineForm.TABLET)
            isFormPopulated = savedInstanceState.getBoolean(KEY_POPULATED, false)
        }

        setupDropdowns()
        setupListeners()
        populateInitialData()
        observeUiState()
    }

    override fun onSaveInstanceState(outState: Bundle) {
        super.onSaveInstanceState(outState)
        outState.putInt(KEY_HOUR, reminderHour)
        outState.putInt(KEY_MINUTE, reminderMinute)
        outState.putString(KEY_CATEGORY, selectedCategory.name)
        outState.putString(KEY_FORM, selectedForm.name)
        outState.putBoolean(KEY_POPULATED, isFormPopulated)
    }

    private fun setupDropdowns() {
        val categories = MedicineCategory.entries
        val categoryLabels = categories.map { getString(it.labelResId) }
        val categoryAdapter = ArrayAdapter(
            requireContext(),
            android.R.layout.simple_list_item_1,
            categoryLabels
        )
        binding.actvMedCategory.setAdapter(categoryAdapter)
        binding.actvMedCategory.setOnItemClickListener { _, _, position, _ ->
            selectedCategory = categories[position]
        }

        val forms = MedicineForm.entries
        val formLabels = forms.map { getString(it.labelResId) }
        val formAdapter = ArrayAdapter(
            requireContext(),
            android.R.layout.simple_list_item_1,
            formLabels
        )
        binding.actvMedForm.setAdapter(formAdapter)
        binding.actvMedForm.setOnItemClickListener { _, _, position, _ ->
            selectedForm = forms[position]
        }
    }

    private fun populateInitialData() {
        val medId = editingMedicineId
        if (medId != null) {
            existingMedicine = medicineViewModel.getMedicineById(medId)
            binding.tvFormTitle.setText(R.string.medicine_form_edit_title)
            binding.btnSaveMedicine.setText(R.string.btn_update_medicine)

            val med = existingMedicine
            if (med != null && !isFormPopulated) {
                isFormPopulated = true
                binding.etMedName.setText(med.name)
                binding.etMedDosage.setText(med.dosage)
                binding.etMedStock.setText(med.stock.toString())
                binding.etMedFrequency.setText(med.frequency)
                binding.etMedNotes.setText(med.notes)
                binding.switchReminder.isChecked = med.reminderEnabled
                reminderHour = med.reminderHour
                reminderMinute = med.reminderMinute
                selectedCategory = runCatching { MedicineCategory.valueOf(med.category) }
                    .getOrDefault(MedicineCategory.GENERAL)
                selectedForm = runCatching { MedicineForm.valueOf(med.form) }
                    .getOrDefault(MedicineForm.TABLET)
            }
        } else {
            binding.tvFormTitle.setText(R.string.medicine_form_add_title)
            binding.btnSaveMedicine.setText(R.string.btn_save_medicine)
        }

        binding.actvMedCategory.setText(getString(selectedCategory.labelResId), false)
        binding.actvMedForm.setText(getString(selectedForm.labelResId), false)
        updateReminderTimeUi()
    }

    private fun setupListeners() {
        binding.etMedName.doAfterTextChanged { binding.tilMedName.error = null }
        binding.etMedDosage.doAfterTextChanged { binding.tilMedDosage.error = null }
        binding.etMedStock.doAfterTextChanged { binding.tilMedStock.error = null }
        binding.etMedFrequency.doAfterTextChanged { binding.tilMedFrequency.error = null }

        binding.switchReminder.setOnCheckedChangeListener { _, isChecked ->
            updateReminderTimeUi()
            if (isChecked) {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                    !MedicineNotificationHelper.hasNotificationPermission(requireContext())
                ) {
                    requestNotificationPermission.launch(Manifest.permission.POST_NOTIFICATIONS)
                }
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S &&
                    !MedicineNotificationHelper.canScheduleExactAlarms(requireContext())
                ) {
                    Snackbar.make(binding.root, R.string.msg_exact_alarm_prompt, Snackbar.LENGTH_LONG)
                        .setAction(R.string.action_enable_alarm) {
                            val intent = Intent(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM).apply {
                                data = Uri.parse("package:${requireContext().packageName}")
                            }
                            startActivity(intent)
                        }
                        .show()
                }
            }
        }

        binding.btnPickTime.setOnClickListener {
            TimePickerDialog(
                requireContext(),
                { _, hourOfDay, minute ->
                    reminderHour = hourOfDay
                    reminderMinute = minute
                    updateReminderTimeUi()
                },
                reminderHour,
                reminderMinute,
                true
            ).show()
        }

        binding.btnSaveMedicine.setOnClickListener {
            submitForm()
        }
    }

    private fun updateReminderTimeUi() {
        val enabled = binding.switchReminder.isChecked
        binding.btnPickTime.isEnabled = enabled
        binding.tvReminderTime.text = getString(
            R.string.label_reminder_time_format,
            reminderHour,
            reminderMinute
        )
        binding.tvReminderTime.alpha = if (enabled) 1f else 0.55f
    }

    private fun submitForm() {
        val name = binding.etMedName.text?.toString().orEmpty()
        val dosage = binding.etMedDosage.text?.toString().orEmpty()
        val stockText = binding.etMedStock.text?.toString().orEmpty()
        val frequency = binding.etMedFrequency.text?.toString().orEmpty()
        val notes = binding.etMedNotes.text?.toString()?.trim().orEmpty()

        val validation = MedicineValidator.validate(name, dosage, stockText, frequency)
        binding.tilMedName.error = validation.nameErrorRes?.let(::getString)
        binding.tilMedDosage.error = validation.dosageErrorRes?.let(::getString)
        binding.tilMedStock.error = validation.stockErrorRes?.let(::getString)
        binding.tilMedFrequency.error = validation.frequencyErrorRes?.let(::getString)

        if (!validation.isValid) return

        val stock = stockText.trim().toInt()
        val reminderEnabled = binding.switchReminder.isChecked

        if (reminderEnabled && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            !MedicineNotificationHelper.hasNotificationPermission(requireContext())
        ) {
            requestNotificationPermission.launch(Manifest.permission.POST_NOTIFICATIONS)
        }

        val current = existingMedicine
        if (current != null) {
            val updated = current.copy(
                name = name.trim(),
                category = selectedCategory.name,
                form = selectedForm.name,
                dosage = dosage.trim(),
                stock = stock,
                frequency = frequency.trim(),
                notes = notes,
                reminderHour = reminderHour,
                reminderMinute = reminderMinute,
                reminderEnabled = reminderEnabled
            )
            medicineViewModel.updateMedicine(updated) { saved ->
                MedicineNotificationHelper.scheduleMedicineReminder(requireContext(), saved)
                MedicineNotificationHelper.showLowStockAlertIfNeeded(requireContext(), saved)
                findNavController().navigateUp()
            }
        } else {
            val newMedicine = Medicine(
                name = name.trim(),
                category = selectedCategory.name,
                form = selectedForm.name,
                dosage = dosage.trim(),
                stock = stock,
                frequency = frequency.trim(),
                notes = notes,
                reminderHour = reminderHour,
                reminderMinute = reminderMinute,
                reminderEnabled = reminderEnabled
            )
            medicineViewModel.addMedicine(newMedicine) { saved ->
                MedicineNotificationHelper.scheduleMedicineReminder(requireContext(), saved)
                MedicineNotificationHelper.showLowStockAlertIfNeeded(requireContext(), saved)
                findNavController().navigateUp()
            }
        }
    }

    private fun observeUiState() {
        viewLifecycleOwner.lifecycleScope.launch {
            viewLifecycleOwner.repeatOnLifecycle(Lifecycle.State.STARTED) {
                medicineViewModel.uiState.collect { state ->
                    binding.progressSaving.visibility =
                        if (state.isSaving) View.VISIBLE else View.GONE
                    binding.btnSaveMedicine.isEnabled = !state.isSaving
                    binding.btnSaveMedicine.text = when {
                        state.isSaving -> getString(R.string.saving_medicine)
                        editingMedicineId != null -> getString(R.string.btn_update_medicine)
                        else -> getString(R.string.btn_save_medicine)
                    }

                    state.errorMessage?.let { msg ->
                        Snackbar.make(binding.root, msg, Snackbar.LENGTH_LONG).show()
                        medicineViewModel.clearMessages()
                    }
                }
            }
        }
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }

    companion object {
        const val ARG_MEDICINE_ID = "medicineId"
        private const val KEY_HOUR = "key_hour"
        private const val KEY_MINUTE = "key_minute"
        private const val KEY_CATEGORY = "key_category"
        private const val KEY_FORM = "key_form"
        private const val KEY_POPULATED = "key_populated"
    }
}
