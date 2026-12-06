package com.example.uasnazwapm.ui.auth

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.core.widget.doAfterTextChanged
import androidx.fragment.app.Fragment
import androidx.fragment.app.viewModels
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import androidx.navigation.fragment.findNavController
import com.example.uasnazwapm.R
import com.example.uasnazwapm.databinding.FragmentLoginBinding
import com.example.uasnazwapm.viewmodel.AuthViewModel
import kotlinx.coroutines.launch

/**
 * Layar Login dengan Firebase Authentication, validasi input, dan auto-redirect bila sesi aktif.
 */
class LoginFragment : Fragment() {

    private var _binding: FragmentLoginBinding? = null
    private val binding get() = _binding!!
    private val authViewModel: AuthViewModel by viewModels()

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentLoginBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        // Jika pengguna sudah memiliki sesi aktif, langsung arahkan ke Beranda
        if (authViewModel.isUserLoggedIn()) {
            navigateToHome()
            return
        }

        setupInputListeners()
        setupClickListeners()
        observeUiState()
    }

    private fun setupInputListeners() {
        binding.etEmail.doAfterTextChanged {
            binding.tilEmail.error = null
            binding.cardErrorBanner.visibility = View.GONE
        }
        binding.etPassword.doAfterTextChanged {
            binding.tilPassword.error = null
            binding.cardErrorBanner.visibility = View.GONE
        }
    }

    private fun setupClickListeners() {
        binding.btnLogin.setOnClickListener {
            val email = binding.etEmail.text?.toString().orEmpty()
            val password = binding.etPassword.text?.toString().orEmpty()
            authViewModel.login(email, password)
        }

        binding.btnToRegister.setOnClickListener {
            authViewModel.clearErrors()
            if (findNavController().currentDestination?.id == R.id.loginFragment) {
                findNavController().navigate(R.id.action_login_to_register)
            }
        }
    }

    private fun observeUiState() {
        viewLifecycleOwner.lifecycleScope.launch {
            viewLifecycleOwner.repeatOnLifecycle(Lifecycle.State.STARTED) {
                authViewModel.uiState.collect { state ->
                    // Menampilkan error validasi per kolom
                    binding.tilEmail.error = state.validation.emailErrorRes?.let(::getString)
                    binding.tilPassword.error = state.validation.passwordErrorRes?.let(::getString)

                    // Menampilkan pesan error jaringan atau Firebase di banner
                    if (state.generalErrorRes != null) {
                        binding.cardErrorBanner.visibility = View.VISIBLE
                        binding.tvErrorBanner.text = getString(state.generalErrorRes)
                    } else {
                        binding.cardErrorBanner.visibility = View.GONE
                    }

                    // Mengatur progress indicator serta menonaktifkan tombol & input saat loading
                    binding.progressIndicator.visibility =
                        if (state.isLoading) View.VISIBLE else View.GONE
                    binding.btnLogin.isEnabled = !state.isLoading
                    binding.btnToRegister.isEnabled = !state.isLoading
                    binding.etEmail.isEnabled = !state.isLoading
                    binding.etPassword.isEnabled = !state.isLoading
                    binding.btnLogin.text = getString(
                        if (state.isLoading) R.string.auth_loading_login else R.string.btn_login
                    )

                    if (state.isAuthenticated) {
                        navigateToHome()
                    }
                }
            }
        }
    }

    private fun navigateToHome() {
        val navController = findNavController()
        if (navController.currentDestination?.id == R.id.loginFragment) {
            navController.navigate(R.id.action_login_to_home)
        }
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}
