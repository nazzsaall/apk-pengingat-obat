package com.example.uasnazwapm.ui.profile

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.fragment.app.Fragment
import androidx.fragment.app.activityViewModels
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import androidx.navigation.fragment.findNavController
import com.example.uasnazwapm.R
import com.example.uasnazwapm.databinding.FragmentProfileBinding
import com.example.uasnazwapm.util.showPdfExportedSnackbar
import com.example.uasnazwapm.viewmodel.AuthViewModel
import com.example.uasnazwapm.viewmodel.MedicineViewModel
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import com.google.android.material.snackbar.Snackbar
import kotlinx.coroutines.launch

/**
 * Layar Profil yang menampilkan info akun pengguna Firebase, unduh laporan PDF, dan logout.
 */
class ProfileFragment : Fragment() {

    private var _binding: FragmentProfileBinding? = null
    private val binding get() = _binding!!
    private val authViewModel: AuthViewModel by activityViewModels()
    private val medicineViewModel: MedicineViewModel by activityViewModels()

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentProfileBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        authViewModel.refreshCurrentUser()
        observeUserSession()
        observePdfExport()

        binding.btnDownloadReport.setOnClickListener {
            val user = authViewModel.uiState.value.currentUser
            val userName = user?.displayName?.takeIf { it.isNotBlank() }
                ?: getString(R.string.profile_default_name)
            val userEmail = user?.email?.takeIf { it.isNotBlank() }
                ?: getString(R.string.profile_default_email)
            medicineViewModel.exportPdfReport(userName, userEmail)
        }

        binding.btnLogout.setOnClickListener {
            showLogoutConfirmationDialog()
        }
    }

    private fun observeUserSession() {
        viewLifecycleOwner.lifecycleScope.launch {
            viewLifecycleOwner.repeatOnLifecycle(Lifecycle.State.STARTED) {
                authViewModel.uiState.collect { state ->
                    val user = state.currentUser
                    binding.tvUserName.text = user?.displayName
                        ?.takeIf { it.isNotBlank() }
                        ?: getString(R.string.profile_default_name)
                    binding.tvUserEmail.text = user?.email
                        ?.takeIf { it.isNotBlank() }
                        ?: getString(R.string.profile_default_email)
                }
            }
        }
    }

    private fun observePdfExport() {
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
                }
            }
        }
    }

    private fun showLogoutConfirmationDialog() {
        MaterialAlertDialogBuilder(requireContext())
            .setTitle(R.string.logout_dialog_title)
            .setMessage(R.string.logout_dialog_message)
            .setNegativeButton(R.string.btn_cancel, null)
            .setPositiveButton(R.string.logout_dialog_confirm) { _, _ ->
                authViewModel.logout()
                val navController = findNavController()
                if (navController.currentDestination?.id == R.id.profileFragment) {
                    navController.navigate(R.id.action_profile_to_login)
                }
            }
            .show()
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}
