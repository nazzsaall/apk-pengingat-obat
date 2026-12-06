package com.example.uasnazwapm.data.model

/**
 * Model data obat yang disimpan di Cloud Firestore.
 */
data class Medicine(
    val id: String = "",
    val userId: String = "",
    val name: String = "",
    val category: String = MedicineCategory.GENERAL.name,
    val form: String = MedicineForm.TABLET.name,
    val dosage: String = "",
    val stock: Int = 0,
    val frequency: String = "",
    val notes: String = "",
    val reminderHour: Int = 8,
    val reminderMinute: Int = 0,
    val reminderEnabled: Boolean = false,
    val createdAt: Long = System.currentTimeMillis()
) {
    fun toMap(): Map<String, Any> = mapOf(
        "id" to id,
        "userId" to userId,
        "name" to name,
        "category" to category,
        "form" to form,
        "dosage" to dosage,
        "stock" to stock,
        "frequency" to frequency,
        "notes" to notes,
        "reminderHour" to reminderHour,
        "reminderMinute" to reminderMinute,
        "reminderEnabled" to reminderEnabled,
        "createdAt" to createdAt
    )

    companion object {
        fun fromMap(map: Map<String, Any>, documentId: String): Medicine {
            return Medicine(
                id = documentId,
                userId = map["userId"] as? String ?: "",
                name = map["name"] as? String ?: "",
                category = map["category"] as? String ?: MedicineCategory.GENERAL.name,
                form = map["form"] as? String ?: MedicineForm.TABLET.name,
                dosage = map["dosage"] as? String ?: "",
                stock = (map["stock"] as? Number)?.toInt() ?: 0,
                frequency = map["frequency"] as? String ?: "",
                notes = map["notes"] as? String ?: "",
                reminderHour = (map["reminderHour"] as? Number)?.toInt() ?: 8,
                reminderMinute = (map["reminderMinute"] as? Number)?.toInt() ?: 0,
                reminderEnabled = map["reminderEnabled"] as? Boolean ?: false,
                createdAt = (map["createdAt"] as? Number)?.toLong() ?: System.currentTimeMillis()
            )
        }
    }
}
