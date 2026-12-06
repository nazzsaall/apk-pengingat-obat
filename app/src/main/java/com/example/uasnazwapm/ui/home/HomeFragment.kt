package com.example.uasnazwapm.ui.home

import android.content.res.ColorStateList
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.core.content.ContextCompat
import androidx.core.os.bundleOf
import androidx.fragment.app.Fragment
import androidx.fragment.app.activityViewModels
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import androidx.navigation.fragment.findNavController
import androidx.recyclerview.widget.LinearLayoutManager
import com.example.uasnazwapm.R
import com.example.uasnazwapm.data.model.IntakeStatus
import com.example.uasnazwapm.databinding.FragmentHomeBinding
import com.example.uasnazwapm.notification.MedicineNotificationHelper
import com.example.uasnazwapm.ui.medicine.MedicineAdapter
import com.example.uasnazwapm.ui.medicine.MedicineFormFragment
import com.example.uasnazwapm.util.UiState
import com.example.uasnazwapm.util.renderState
import com.example.uasnazwapm.viewmodel.AuthViewModel
import com.example.uasnazwapm.viewmodel.MedicineViewModel
import com.google.android.material.snackbar.Snackbar
import kotlinx.coroutines.launch

/**
 * Layar Beranda yang menampilkan sapaan pengguna, peringatan stok, dan jadwal obat hari ini.
 */
class HomeFragment : Fragment() {

    private var _binding: FragmentHomeBinding? = null
    private val binding get() = _binding!!
    private val authViewModel: AuthViewModel by activityViewModels()
    private val medicineViewModel: MedicineViewModel by activityViewModels()
    private lateinit var todayAdapter: MedicineAdapter

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentHomeBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        setupTodayList()
        authViewModel.refreshCurrentUser()
        medicineViewModel.loadMedicines()
        observeUserGreeting()
        observeMedicines()

        binding.btnQuickAddMedicine.setOnClickListener {
            val navController = findNavController()
            if (navController.currentDestination?.id == R.id.homeFragment) {
                navController.navigate(R.id.action_home_to_medicineForm)
            }
        }
    }

    private fun setupTodayList() {
        todayAdapter = MedicineAdapter(
            onItemClick = { medicine ->
                val navController = findNavController()
                if (navController.currentDestination?.id == R.id.homeFragment) {
                    navController.navigate(
                        R.id.action_home_to_medicineDetail,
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
        binding.rvTodaySchedule.apply {
            layoutManager = LinearLayoutManager(requireContext())
            adapter = todayAdapter
        }
    }

    private fun observeUserGreeting() {
        viewLifecycleOwner.lifecycleScope.launch {
            viewLifecycleOwner.repeatOnLifecycle(Lifecycle.State.STARTED) {
                authViewModel.uiState.collect { state ->
                    val name = state.currentUser?.displayName?.takeIf { it.isNotBlank() }
                    binding.tvGreetingTitle.text = if (name != null) {
                        getString(R.string.home_greeting_user, name)
                    } else {
                        getString(R.string.home_greeting_default)
                    }
                }
            }
        }
    }

    private fun observeMedicines() {
        viewLifecycleOwner.lifecycleScope.launch {
            viewLifecycleOwner.repeatOnLifecycle(Lifecycle.State.STARTED) {
                medicineViewModel.uiState.collect { state ->
                    // Update kartu peringatan stok menipis / habis
                    val lowStockCount = state.medicines.count { it.stock <= 5 }
                    val context = requireContext()
                    if (lowStockCount > 0) {
                        binding.tvAlertTitle.text =
                            getString(R.string.home_alert_warning_title, lowStockCount)
                        binding.tvAlertDesc.text = getString(R.string.home_alert_warning_desc)
                        binding.ivAlertIcon.setImageResource(R.drawable.ic_warning)
                        binding.ivAlertIcon.setColorFilter(
                            ContextCompat.getColor(context, R.color.status_danger_text)
                        )
                        binding.flAlertBadge.backgroundTintList = ColorStateList.valueOf(
                            ContextCompat.getColor(context, R.color.status_danger_bg)
                        )
                    } else {
                        binding.tvAlertTitle.setText(R.string.home_alert_safe_title)
                        binding.tvAlertDesc.setText(R.string.home_alert_safe_desc)
                        binding.ivAlertIcon.setImageResource(R.drawable.ic_notifications)
                        binding.ivAlertIcon.setColorFilter(
                            ContextCompat.getColor(context, R.color.pastel_secondary)
                        )
                        binding.flAlertBadge.backgroundTintList = ColorStateList.valueOf(
                            ContextCompat.getColor(context, R.color.pastel_secondary_container)
                        )
                    }

                    // Render state jadwal hari ini
                    when {
                        state.isLoading && state.medicines.isEmpty() -> {
                            binding.rvTodaySchedule.visibility = View.GONE
                            binding.stateView.renderState(
                                state = UiState.Loading,
                                emptyTitleRes = R.string.home_empty_schedule_title,
                                emptyDescRes = R.string.home_empty_schedule_desc
                            )
                        }
                        state.errorMessage != null && state.medicines.isEmpty() -> {
                            binding.rvTodaySchedule.visibility = View.GONE
                            binding.stateView.renderState(
                                state = UiState.Error(message = state.errorMessage),
                                emptyTitleRes = R.string.home_empty_schedule_title,
                                emptyDescRes = R.string.home_empty_schedule_desc,
                                onRetry = { medicineViewModel.loadMedicines() }
                            )
                        }
                        state.medicines.isEmpty() -> {
                            binding.rvTodaySchedule.visibility = View.GONE
                            binding.stateView.renderState(
                                state = UiState.Empty,
                                emptyTitleRes = R.string.home_empty_schedule_title,
                                emptyDescRes = R.string.home_empty_schedule_desc
                            )
                        }
                        else -> {
                            binding.rvTodaySchedule.visibility = View.VISIBLE
                            binding.stateView.renderState(
                                state = UiState.Success(state.medicines),
                                emptyTitleRes = R.string.home_empty_schedule_title,
                                emptyDescRes = R.string.home_empty_schedule_desc
                            )
                            todayAdapter.submitList(state.medicines)
                        }
                    }

                    state.successMessage?.let { msg ->
                        Snackbar.make(binding.root, msg, Snackbar.LENGTH_SHORT).show()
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
