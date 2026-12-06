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
import com.example.uasnazwapm.databinding.FragmentRegisterBinding
import com.example.uasnazwapm.viewmodel.AuthViewModel
import kotlinx.coroutines.launch

/**
 * Layar Registrasi akun baru menggunakan nama, email, kata sandi, dan konfirmasi kata sandi.
 */
class RegisterFragment : Fragment() {

    private var _binding: FragmentRegisterBinding? = null
    private val binding get() = _binding!!
    private val authViewModel: AuthViewModel by viewModels()

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentRegisterBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        setupInputListeners()
        setupClickListeners()
        observeUiState()
    }

    private fun setupInputListeners() {
        binding.etFullName.doAfterTextChanged {
            binding.tilFullName.error = null
            binding.cardErrorBanner.visibility = View.GONE
        }
        binding.etEmail.doAfterTextChanged {
            binding.tilEmail.error = null
            binding.cardErrorBanner.visibility = View.GONE
        }
        binding.etPassword.doAfterTextChanged {
            binding.tilPassword.error = null
            binding.cardErrorBanner.visibility = View.GONE
        }
        binding.etConfirmPassword.doAfterTextChanged {
            binding.tilConfirmPassword.error = null
            binding.cardErrorBanner.visibility = View.GONE
        }
    }

    private fun setupClickListeners() {
        binding.btnRegister.setOnClickListener {
            val fullName = binding.etFullName.text?.toString().orEmpty()
            val email = binding.etEmail.text?.toString().orEmpty()
            val password = binding.etPassword.text?.toString().orEmpty()
            val confirmPassword = binding.etConfirmPassword.text?.toString().orEmpty()
            authViewModel.register(fullName, email, password, confirmPassword)
        }

        binding.btnToLogin.setOnClickListener {
            authViewModel.clearErrors()
            findNavController().navigateUp()
        }
    }

    private fun observeUiState() {
        viewLifecycleOwner.lifecycleScope.launch {
            viewLifecycleOwner.repeatOnLifecycle(Lifecycle.State.STARTED) {
                authViewModel.uiState.collect { state ->
                    binding.tilFullName.error = state.validation.nameErrorRes?.let(::getString)
                    binding.tilEmail.error = state.validation.emailErrorRes?.let(::getString)
                    binding.tilPassword.error = state.validation.passwordErrorRes?.let(::getString)
                    binding.tilConfirmPassword.error =
                        state.validation.confirmPasswordErrorRes?.let(::getString)

                    if (state.generalErrorRes != null) {
                        binding.cardErrorBanner.visibility = View.VISIBLE
                        binding.tvErrorBanner.text = getString(state.generalErrorRes)
                    } else {
                        binding.cardErrorBanner.visibility = View.GONE
                    }

                    binding.progressIndicator.visibility =
                        if (state.isLoading) View.VISIBLE else View.GONE
                    binding.btnRegister.isEnabled = !state.isLoading
                    binding.btnToLogin.isEnabled = !state.isLoading
                    binding.etFullName.isEnabled = !state.isLoading
                    binding.etEmail.isEnabled = !state.isLoading
                    binding.etPassword.isEnabled = !state.isLoading
                    binding.etConfirmPassword.isEnabled = !state.isLoading
                    binding.btnRegister.text = getString(
                        if (state.isLoading) R.string.auth_loading_register else R.string.btn_register
                    )

                    if (state.isAuthenticated) {
                        val navController = findNavController()
                        if (navController.currentDestination?.id == R.id.registerFragment) {
                            navController.navigate(R.id.action_register_to_home)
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
