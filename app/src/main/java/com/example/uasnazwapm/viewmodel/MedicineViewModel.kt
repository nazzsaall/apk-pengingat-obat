package com.example.uasnazwapm.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.uasnazwapm.R
import com.example.uasnazwapm.data.model.IntakeHistory
import com.example.uasnazwapm.data.model.IntakeStatus
import com.example.uasnazwapm.data.model.Medicine
import com.example.uasnazwapm.data.model.MedicineCategory
import com.example.uasnazwapm.data.repository.AuthRepository
import com.example.uasnazwapm.data.repository.MedicineRepository
import com.example.uasnazwapm.notification.MedicineNotificationHelper
import com.example.uasnazwapm.util.ObatkuPdfReportExporter
import com.example.uasnazwapm.util.PdfExportResult
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/**
 * Representasi state UI untuk pengelolaan data obat, pencarian/filter, dan riwayat di Firestore.
 */
data class MedicineUiState(
    val isLoading: Boolean = false,
    val isSaving: Boolean = false,
    val medicines: List<Medicine> = emptyList(),
    val filteredMedicines: List<Medicine> = emptyList(),
    val searchQuery: String = "",
    val selectedCategory: MedicineCategory? = null,
    val historyLoading: Boolean = false,
    val historyRecords: List<IntakeHistory> = emptyList(),
    val historyErrorMessage: String? = null,
    val isExportingPdf: Boolean = false,
    val exportedPdf: PdfExportResult? = null,
    val errorMessage: String? = null,
    val successMessage: String? = null
)

/**
 * ViewModel bersama (activity-scoped) untuk operasi CRUD obat, filter/pencarian, dan riwayat konsumsi.
 */
class MedicineViewModel(application: Application) : AndroidViewModel(application) {

    private val medicineRepository = MedicineRepository()
    private val authRepository = AuthRepository()

    private val _uiState = MutableStateFlow(MedicineUiState())
    val uiState: StateFlow<MedicineUiState> = _uiState.asStateFlow()

    init {
        loadMedicines()
        loadHistory()
    }

    /**
     * Memuat daftar obat milik pengguna yang sedang masuk dari Cloud Firestore.
     */
    fun loadMedicines() {
        val currentUser = authRepository.getCurrentUser()
        if (currentUser == null) {
            _uiState.update {
                it.copy(isLoading = false, medicines = emptyList(), filteredMedicines = emptyList())
            }
            return
        }
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, errorMessage = null) }
            val result = medicineRepository.getMedicinesForUser(currentUser.uid)
            result.fold(
                onSuccess = { list ->
                    MedicineNotificationHelper.syncMedicineReminders(getApplication(), list)
                    _uiState.update { state ->
                        state.copy(
                            isLoading = false,
                            medicines = list,
                            filteredMedicines = applyFilter(
                                list = list,
                                query = state.searchQuery,
                                category = state.selectedCategory
                            )
                        )
                    }
                },
                onFailure = { error ->
                    _uiState.update {
                        it.copy(
                            isLoading = false,
                            errorMessage = error.localizedMessage
                                ?: getApplication<Application>().getString(R.string.state_error_message)
                        )
                    }
                }
            )
        }
    }

    /**
     * Memuat riwayat konsumsi obat pengguna dari Cloud Firestore.
     */
    fun loadHistory() {
        val currentUser = authRepository.getCurrentUser()
        if (currentUser == null) {
            _uiState.update { it.copy(historyLoading = false, historyRecords = emptyList()) }
            return
        }
        viewModelScope.launch {
            _uiState.update { it.copy(historyLoading = true, historyErrorMessage = null) }
            val result = medicineRepository.getHistoryForUser(currentUser.uid)
            result.fold(
                onSuccess = { records ->
                    _uiState.update {
                        it.copy(historyLoading = false, historyRecords = records)
                    }
                },
                onFailure = { error ->
                    _uiState.update {
                        it.copy(
                            historyLoading = false,
                            historyErrorMessage = error.localizedMessage
                                ?: getApplication<Application>().getString(R.string.state_error_message)
                        )
                    }
                }
            )
        }
    }

    fun setSearchQuery(query: String) {
        _uiState.update { state ->
            state.copy(
                searchQuery = query,
                filteredMedicines = applyFilter(state.medicines, query, state.selectedCategory)
            )
        }
    }

    fun setCategoryFilter(category: MedicineCategory?) {
        _uiState.update { state ->
            state.copy(
                selectedCategory = category,
                filteredMedicines = applyFilter(state.medicines, state.searchQuery, category)
            )
        }
    }

    private fun applyFilter(
        list: List<Medicine>,
        query: String,
        category: MedicineCategory?
    ): List<Medicine> {
        val q = query.trim().lowercase()
        return list.filter { medicine ->
            val matchesCategory = category == null || medicine.category == category.name
            val matchesQuery = q.isEmpty() ||
                medicine.name.lowercase().contains(q) ||
                medicine.dosage.lowercase().contains(q) ||
                medicine.notes.lowercase().contains(q)
            matchesCategory && matchesQuery
        }
    }

    fun getMedicineById(medicineId: String): Medicine? {
        return _uiState.value.medicines.firstOrNull { it.id == medicineId }
    }

    /**
     * Menambahkan data obat baru ke Cloud Firestore dan mengembalikan ID dokumen yang tersimpan.
     */
    fun addMedicine(medicine: Medicine, onSuccess: (Medicine) -> Unit = {}) {
        val currentUser = authRepository.getCurrentUser()
        if (currentUser == null) {
            _uiState.update {
                it.copy(errorMessage = getApplication<Application>().getString(R.string.error_auth_general))
            }
            return
        }
        viewModelScope.launch {
            _uiState.update { it.copy(isSaving = true, errorMessage = null) }
            val medicineWithUser = medicine.copy(userId = currentUser.uid)
            val result = medicineRepository.addMedicine(medicineWithUser)
            result.fold(
                onSuccess = { docId ->
                    val savedMedicine = medicineWithUser.copy(id = docId)
                    _uiState.update {
                        it.copy(
                            isSaving = false,
                            successMessage = getApplication<Application>()
                                .getString(R.string.msg_medicine_added)
                        )
                    }
                    loadMedicines()
                    onSuccess(savedMedicine)
                },
                onFailure = { error ->
                    _uiState.update {
                        it.copy(
                            isSaving = false,
                            errorMessage = error.localizedMessage
                                ?: getApplication<Application>().getString(R.string.error_medicine_save)
                        )
                    }
                }
            )
        }
    }

    /**
     * Memperbarui data obat yang sudah ada.
     */
    fun updateMedicine(medicine: Medicine, onSuccess: (Medicine) -> Unit = {}) {
        viewModelScope.launch {
            _uiState.update { it.copy(isSaving = true, errorMessage = null) }
            val result = medicineRepository.updateMedicine(medicine)
            result.fold(
                onSuccess = {
                    _uiState.update {
                        it.copy(
                            isSaving = false,
                            successMessage = getApplication<Application>()
                                .getString(R.string.msg_medicine_updated)
                        )
                    }
                    loadMedicines()
                    onSuccess(medicine)
                },
                onFailure = { error ->
                    _uiState.update {
                        it.copy(
                            isSaving = false,
                            errorMessage = error.localizedMessage
                                ?: getApplication<Application>().getString(R.string.error_medicine_update)
                        )
                    }
                }
            )
        }
    }

    /**
     * Menghapus data obat berdasarkan ID dari Cloud Firestore.
     */
    fun deleteMedicine(medicineId: String, onSuccess: () -> Unit = {}) {
        viewModelScope.launch {
            _uiState.update { it.copy(isSaving = true, errorMessage = null) }
            val result = medicineRepository.deleteMedicine(medicineId)
            result.fold(
                onSuccess = {
                    _uiState.update {
                        it.copy(
                            isSaving = false,
                            successMessage = getApplication<Application>()
                                .getString(R.string.msg_medicine_deleted)
                        )
                    }
                    loadMedicines()
                    onSuccess()
                },
                onFailure = { error ->
                    _uiState.update {
                        it.copy(
                            isSaving = false,
                            errorMessage = error.localizedMessage
                                ?: getApplication<Application>().getString(R.string.error_medicine_delete)
                        )
                    }
                }
            )
        }
    }

    /**
     * Mencatat konsumsi obat (diminum / dilewati) dan mengurangi stok bila diminum.
     */
    fun recordIntake(
        medicine: Medicine,
        status: IntakeStatus,
        onComplete: (updatedStock: Int) -> Unit = {}
    ) {
        val currentUser = authRepository.getCurrentUser() ?: return
        viewModelScope.launch {
            _uiState.update { it.copy(isSaving = true, errorMessage = null) }

            val newStock = if (status == IntakeStatus.TAKEN && medicine.stock > 0) {
                medicine.stock - 1
            } else {
                medicine.stock
            }

            if (status == IntakeStatus.TAKEN && medicine.stock > 0) {
                medicineRepository.updateMedicine(medicine.copy(stock = newStock))
            }

            val record = IntakeHistory(
                userId = currentUser.uid,
                medicineId = medicine.id,
                medicineName = medicine.name,
                dosage = medicine.dosage,
                status = status.name,
                timestamp = System.currentTimeMillis()
            )
            val historyResult = medicineRepository.addHistoryRecord(record)
            historyResult.fold(
                onSuccess = {
                    val msgRes = if (status == IntakeStatus.TAKEN) {
                        R.string.msg_intake_taken
                    } else {
                        R.string.msg_intake_skipped
                    }
                    _uiState.update {
                        it.copy(
                            isSaving = false,
                            successMessage = getApplication<Application>().getString(msgRes)
                        )
                    }
                    loadMedicines()
                    loadHistory()
                    onComplete(newStock)
                },
                onFailure = { error ->
                    _uiState.update {
                        it.copy(
                            isSaving = false,
                            errorMessage = error.localizedMessage
                                ?: getApplication<Application>().getString(R.string.state_error_message)
                        )
                    }
                }
            )
        }
    }

    /**
     * Mengekspor daftar obat dan riwayat konsumsi pengguna menjadi file PDF di folder Downloads.
     */
    fun exportPdfReport(userName: String, userEmail: String) {
        val state = _uiState.value
        if (state.medicines.isEmpty() && state.historyRecords.isEmpty()) {
            _uiState.update {
                it.copy(
                    errorMessage = getApplication<Application>()
                        .getString(R.string.msg_report_empty)
                )
            }
            return
        }
        viewModelScope.launch {
            _uiState.update { it.copy(isExportingPdf = true, errorMessage = null, exportedPdf = null) }
            val result = ObatkuPdfReportExporter.exportReport(
                context = getApplication(),
                userName = userName,
                userEmail = userEmail,
                medicines = state.medicines,
                historyRecords = state.historyRecords
            )
            result.fold(
                onSuccess = { exported ->
                    _uiState.update {
                        it.copy(isExportingPdf = false, exportedPdf = exported)
                    }
                },
                onFailure = {
                    _uiState.update {
                        it.copy(
                            isExportingPdf = false,
                            errorMessage = getApplication<Application>()
                                .getString(R.string.msg_report_failed)
                        )
                    }
                }
            )
        }
    }

    fun clearExportedPdf() {
        _uiState.update { it.copy(exportedPdf = null) }
    }

    fun clearMessages() {
        _uiState.update { it.copy(errorMessage = null, successMessage = null) }
    }
}
