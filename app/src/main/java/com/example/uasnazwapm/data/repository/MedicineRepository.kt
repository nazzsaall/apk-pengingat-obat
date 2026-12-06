package com.example.uasnazwapm.data.repository

import com.example.uasnazwapm.data.model.IntakeHistory
import com.example.uasnazwapm.data.model.Medicine
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.tasks.await

/**
 * Repository untuk mengelola data obat dan riwayat konsumsi pengguna di Cloud Firestore.
 */
class MedicineRepository {

    private val firestore: FirebaseFirestore? = try {
        FirebaseFirestore.getInstance()
    } catch (_: Exception) {
        null
    }

    private val medicinesCollection
        get() = firestore?.collection("medicines")

    private val historyCollection
        get() = firestore?.collection("intake_history")

    /**
     * Mengambil daftar obat berdasarkan UID pengguna tanpa membutuhkan composite index tambahan.
     */
    suspend fun getMedicinesForUser(userId: String): Result<List<Medicine>> {
        val collection = medicinesCollection
            ?: return Result.failure(IllegalStateException("Firestore tidak tersedia"))
        return try {
            val snapshot = collection
                .whereEqualTo("userId", userId)
                .get()
                .await()

            val medicines = snapshot.documents
                .mapNotNull { doc -> doc.toObject(Medicine::class.java)?.copy(id = doc.id) }
                .sortedByDescending { it.createdAt }
            Result.success(medicines)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    /**
     * Menambahkan data obat baru ke Cloud Firestore dan mengembalikan ID dokumennya.
     */
    suspend fun addMedicine(medicine: Medicine): Result<String> {
        val collection = medicinesCollection
            ?: return Result.failure(IllegalStateException("Firestore tidak tersedia"))
        return try {
            val docRef = if (medicine.id.isBlank()) {
                collection.document()
            } else {
                collection.document(medicine.id)
            }

            val newMedicine = medicine.copy(id = docRef.id)
            docRef.set(newMedicine).await()
            Result.success(docRef.id)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    /**
     * Memperbarui data obat yang sudah ada.
     */
    suspend fun updateMedicine(medicine: Medicine): Result<Unit> {
        val collection = medicinesCollection
            ?: return Result.failure(IllegalStateException("Firestore tidak tersedia"))
        return try {
            if (medicine.id.isBlank()) {
                return Result.failure(IllegalArgumentException("ID obat tidak valid"))
            }
            collection.document(medicine.id).set(medicine).await()
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    /**
     * Menghapus data obat berdasarkan ID.
     */
    suspend fun deleteMedicine(medicineId: String): Result<Unit> {
        val collection = medicinesCollection
            ?: return Result.failure(IllegalStateException("Firestore tidak tersedia"))
        return try {
            if (medicineId.isBlank()) {
                return Result.failure(IllegalArgumentException("ID obat tidak valid"))
            }
            collection.document(medicineId).delete().await()
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    /**
     * Mengambil riwayat konsumsi obat milik pengguna.
     */
    suspend fun getHistoryForUser(userId: String): Result<List<IntakeHistory>> {
        val collection = historyCollection
            ?: return Result.failure(IllegalStateException("Firestore tidak tersedia"))
        return try {
            val snapshot = collection
                .whereEqualTo("userId", userId)
                .get()
                .await()

            val records = snapshot.documents
                .mapNotNull { doc -> doc.toObject(IntakeHistory::class.java)?.copy(id = doc.id) }
                .sortedByDescending { it.timestamp }
            Result.success(records)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    /**
     * Menyimpan catatan konsumsi obat baru ke riwayat.
     */
    suspend fun addHistoryRecord(record: IntakeHistory): Result<Unit> {
        val collection = historyCollection
            ?: return Result.failure(IllegalStateException("Firestore tidak tersedia"))
        return try {
            val docRef = collection.document()
            collection.document(docRef.id).set(record.copy(id = docRef.id)).await()
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }
}
