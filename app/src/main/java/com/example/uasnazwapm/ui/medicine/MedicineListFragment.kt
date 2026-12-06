package com.example.uasnazwapm.ui.medicine

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.core.os.bundleOf
import androidx.core.widget.doAfterTextChanged
import androidx.fragment.app.Fragment
import androidx.fragment.app.activityViewModels
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import androidx.navigation.fragment.findNavController
import androidx.recyclerview.widget.LinearLayoutManager
import com.example.uasnazwapm.R
import com.example.uasnazwapm.data.model.IntakeStatus
import com.example.uasnazwapm.data.model.MedicineCategory
import com.example.uasnazwapm.databinding.FragmentMedicineListBinding
import com.example.uasnazwapm.notification.MedicineNotificationHelper
import com.example.uasnazwapm.util.UiState
import com.example.uasnazwapm.util.renderState
import com.example.uasnazwapm.viewmodel.MedicineViewModel
import com.google.android.material.snackbar.Snackbar
import kotlinx.coroutines.launch

/**
 * Layar Daftar Obat lengkap dengan RecyclerView, pencarian, filter kategori,
 * state loading/empty/error, dan tombol tambah obat.
 */
class MedicineListFragment : Fragment() {

    private var _binding: FragmentMedicineListBinding? = null
    private val binding get() = _binding!!
    private val medicineViewModel: MedicineViewModel by activityViewModels()
    private lateinit var medicineAdapter: MedicineAdapter

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentMedicineListBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        setupRecyclerView()
        setupSearchAndFilter()
        setupClickListeners()
        observeUiState()
        medicineViewModel.loadMedicines()
    }

    private fun setupRecyclerView() {
        medicineAdapter = MedicineAdapter(
            onItemClick = { medicine ->
                val navController = findNavController()
                if (navController.currentDestination?.id == R.id.medicineListFragment) {
                    navController.navigate(
                        R.id.action_medicineList_to_medicineDetail,
                        bundleOf(MedicineFormFragment.ARG_MEDICINE_ID to medicine.id)
                    )
                }
            },
            onQuickTakeClick = { medicine ->
                medicineViewModel.recordIntake(medicine, IntakeStatus.TAKEN) { newStock ->
                    MedicineNotificationHelper.showLowStockAlertIfNeeded(
                        requireContext(),
                        medicine.copy(stock = newStock)
                    )
                }
            }
        )
        binding.rvMedicines.apply {
            layoutManager = LinearLayoutManager(requireContext())
            adapter = medicineAdapter
        }
    }

    private fun setupSearchAndFilter() {
        binding.etSearchMedicine.doAfterTextChanged { text ->
            medicineViewModel.setSearchQuery(text?.toString().orEmpty())
        }

        binding.chipGroupCategories.setOnCheckedStateChangeListener { _, checkedIds ->
            val checkedId = checkedIds.firstOrNull()
            val category = when (checkedId) {
                R.id.chipGeneral -> MedicineCategory.GENERAL
                R.id.chipAntibiotic -> MedicineCategory.ANTIBIOTIC
                R.id.chipVitamin -> MedicineCategory.VITAMIN
                R.id.chipChronic -> MedicineCategory.CHRONIC
                R.id.chipPainRelief -> MedicineCategory.PAIN_RELIEF
                R.id.chipAllergy -> MedicineCategory.ALLERGY
                else -> null
            }
            medicineViewModel.setCategoryFilter(category)
        }
    }

    private fun setupClickListeners() {
        binding.fabAddMedicine.setOnClickListener {
            val navController = findNavController()
            if (navController.currentDestination?.id == R.id.medicineListFragment) {
                navController.navigate(R.id.action_medicineList_to_medicineForm)
            }
        }
    }

    private fun observeUiState() {
        viewLifecycleOwner.lifecycleScope.launch {
            viewLifecycleOwner.repeatOnLifecycle(Lifecycle.State.STARTED) {
                medicineViewModel.uiState.collect { state ->
                    when {
                        state.isLoading && state.medicines.isEmpty() -> {
                            binding.rvMedicines.visibility = View.GONE
                            binding.stateView.renderState(
                                state = UiState.Loading,
                                emptyTitleRes = R.string.medicines_empty_title,
                                emptyDescRes = R.string.medicines_empty_desc
                            )
                        }
                        state.errorMessage != null && state.medicines.isEmpty() -> {
                            binding.rvMedicines.visibility = View.GONE
                            binding.stateView.renderState(
                                state = UiState.Error(message = state.errorMessage),
                                emptyTitleRes = R.string.medicines_empty_title,
                                emptyDescRes = R.string.medicines_empty_desc,
                                onRetry = { medicineViewModel.loadMedicines() }
                            )
                        }
                        state.filteredMedicines.isEmpty() -> {
                            binding.rvMedicines.visibility = View.GONE
                            val isFiltering = state.searchQuery.isNotBlank() || state.selectedCategory != null
                            binding.stateView.renderState(
                                state = UiState.Empty,
                                emptyTitleRes = if (isFiltering && state.medicines.isNotEmpty()) {
                                    R.string.medicines_search_empty_title
                                } else {
                                    R.string.medicines_empty_title
                                },
                                emptyDescRes = if (isFiltering && state.medicines.isNotEmpty()) {
                                    R.string.medicines_search_empty_desc
                                } else {
                                    R.string.medicines_empty_desc
                                }
                            )
                        }
                        else -> {
                            binding.rvMedicines.visibility = View.VISIBLE
                            binding.stateView.renderState(
                                state = UiState.Success(state.filteredMedicines),
                                emptyTitleRes = R.string.medicines_empty_title,
                                emptyDescRes = R.string.medicines_empty_desc
                            )
                            medicineAdapter.submitList(state.filteredMedicines)
                        }
                    }

                    state.successMessage?.let { msg ->
                        Snackbar.make(binding.root, msg, Snackbar.LENGTH_SHORT).show()
                        medicineViewModel.clearMessages()
                    }
                    if (state.errorMessage != null && state.medicines.isNotEmpty()) {
                        Snackbar.make(binding.root, state.errorMessage, Snackbar.LENGTH_LONG).show()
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
}
