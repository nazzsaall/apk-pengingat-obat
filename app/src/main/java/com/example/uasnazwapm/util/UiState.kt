package com.example.uasnazwapm.util

import android.view.View
import androidx.annotation.StringRes
import com.example.uasnazwapm.R
import com.example.uasnazwapm.databinding.LayoutStateViewBinding

/**
 * Representasi state standar untuk layar yang memuat data:
 * Loading (memuat), Empty (data kosong), Success (data tersedia), dan Error (gagal memuat).
 */
sealed interface UiState<out T> {
    data object Loading : UiState<Nothing>
    data object Empty : UiState<Nothing>
    data class Success<T>(val data: T) : UiState<T>
    data class Error(
        val message: String? = null,
        @param:StringRes val messageResId: Int = R.string.state_error_message
    ) : UiState<Nothing>
}

/**
 * Mengatur tampilan komponen loading, empty, atau error secara seragam.
 */
fun LayoutStateViewBinding.renderState(
    state: UiState<*>,
    @StringRes emptyTitleRes: Int,
    @StringRes emptyDescRes: Int,
    onRetry: (() -> Unit)? = null
) {
    when (state) {
        is UiState.Loading -> {
            root.visibility = View.VISIBLE
            layoutLoading.visibility = View.VISIBLE
            layoutEmpty.visibility = View.GONE
            layoutError.visibility = View.GONE
        }

        is UiState.Empty -> {
            root.visibility = View.VISIBLE
            layoutLoading.visibility = View.GONE
            layoutEmpty.visibility = View.VISIBLE
            layoutError.visibility = View.GONE
            tvEmptyTitle.setText(emptyTitleRes)
            tvEmptyDescription.setText(emptyDescRes)
        }

        is UiState.Error -> {
            root.visibility = View.VISIBLE
            layoutLoading.visibility = View.GONE
            layoutEmpty.visibility = View.GONE
            layoutError.visibility = View.VISIBLE
            if (state.message != null) {
                tvErrorMessage.text = state.message
            } else {
                tvErrorMessage.setText(state.messageResId)
            }
            btnRetry.visibility = if (onRetry != null) View.VISIBLE else View.GONE
            btnRetry.setOnClickListener { onRetry?.invoke() }
        }

        is UiState.Success -> {
            root.visibility = View.GONE
            layoutLoading.visibility = View.GONE
            layoutEmpty.visibility = View.GONE
            layoutError.visibility = View.GONE
        }
    }
}
