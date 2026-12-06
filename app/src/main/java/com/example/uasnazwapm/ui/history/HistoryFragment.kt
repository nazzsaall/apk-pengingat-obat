package com.example.uasnazwapm.ui.history

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.fragment.app.Fragment
import androidx.fragment.app.activityViewModels
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import androidx.recyclerview.widget.LinearLayoutManager
import com.example.uasnazwapm.R
import com.example.uasnazwapm.databinding.FragmentHistoryBinding
import com.example.uasnazwapm.util.UiState
import com.example.uasnazwapm.util.renderState
import com.example.uasnazwapm.util.showPdfExportedSnackbar
import com.example.uasnazwapm.viewmodel.AuthViewModel
import com.example.uasnazwapm.viewmodel.MedicineViewModel
import com.google.android.material.snackbar.Snackbar
import kotlinx.coroutines.launch

/**
 * Layar Riwayat konsumsi obat harian pengguna dengan fitur unduh laporan PDF.
 */
class HistoryFragment : Fragment() {

    private var _binding: FragmentHistoryBinding? = null
    private val binding get() = _binding!!
    private val authViewModel: AuthViewModel by activityViewModels()
    private val medicineViewModel: MedicineViewModel by activityViewModels()
    private lateinit var historyAdapter: HistoryAdapter

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentHistoryBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        historyAdapter = HistoryAdapter()
        binding.rvHistory.apply {
            layoutManager = LinearLayoutManager(requireContext())
            adapter = historyAdapter
        }

        binding.btnDownloadReport.setOnClickListener {
            val user = authViewModel.uiState.value.currentUser
            val userName = user?.displayName?.takeIf { it.isNotBlank() }
                ?: getString(R.string.profile_default_name)
            val userEmail = user?.email?.takeIf { it.isNotBlank() }
                ?: getString(R.string.profile_default_email)
            medicineViewModel.exportPdfReport(userName, userEmail)
        }

        authViewModel.refreshCurrentUser()
        medicineViewModel.loadHistory()
        observeHistory()
    }

    private fun observeHistory() {
        viewLifecycleOwner.lifecycleScope.launch {
            viewLifecycleOwner.repeatOnLifecycle(Lifecycle.State.STARTED) {
                medicineViewModel.uiState.collect { state ->
                    binding.btnDownloadReport.isEnabled = !state.isExportingPdf
                    binding.btnDownloadReport.text = getString(
                        if (state.isExportingPdf) R.string.downloading_report else R.string.btn_download_report
                    )

                    state.exportedPdf?.let { exported ->
                        binding.root.showPdfExportedSnackbar(exported)
                        medicineViewModel.clearExportedPdf()
                    }

                    state.errorMessage?.let { msg ->
                        Snackbar.make(binding.root, msg, Snackbar.LENGTH_SHORT).show()
                        medicineViewModel.clearMessages()
                    }

                    when {
                        state.historyLoading && state.historyRecords.isEmpty() -> {
                            binding.rvHistory.visibility = View.GONE
                            binding.stateView.renderState(
                                state = UiState.Loading,
                                emptyTitleRes = R.string.history_empty_title,
                                emptyDescRes = R.string.history_empty_desc
                            )
                        }
                        state.historyErrorMessage != null && state.historyRecords.isEmpty() -> {
                            binding.rvHistory.visibility = View.GONE
                            binding.stateView.renderState(
                                state = UiState.Error(message = state.historyErrorMessage),
                                emptyTitleRes = R.string.history_empty_title,
                                emptyDescRes = R.string.history_empty_desc,
                                onRetry = { medicineViewModel.loadHistory() }
                            )
                        }
                        state.historyRecords.isEmpty() -> {
                            binding.rvHistory.visibility = View.GONE
                            binding.stateView.renderState(
                                state = UiState.Empty,
                                emptyTitleRes = R.string.history_empty_title,
                                emptyDescRes = R.string.history_empty_desc
                            )
                        }
                        else -> {
                            binding.rvHistory.visibility = View.VISIBLE
                            binding.stateView.renderState(
                                state = UiState.Success(state.historyRecords),
                                emptyTitleRes = R.string.history_empty_title,
                                emptyDescRes = R.string.history_empty_desc
                            )
                            historyAdapter.submitList(state.historyRecords)
                        }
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
