package com.example.uasnazwapm.util

import android.content.ActivityNotFoundException
import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import androidx.core.content.FileProvider
import com.example.uasnazwapm.R
import com.example.uasnazwapm.data.model.IntakeHistory
import com.example.uasnazwapm.data.model.IntakeStatus
import com.example.uasnazwapm.data.model.Medicine
import com.example.uasnazwapm.data.model.MedicineCategory
import com.example.uasnazwapm.data.model.MedicineForm
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

data class PdfExportResult(
    val uri: Uri,
    val fileName: String
)

/**
 * Generator laporan PDF Obatku (daftar stok obat + riwayat konsumsi) yang disimpan ke folder Downloads.
 */
object ObatkuPdfReportExporter {

    private const val PAGE_WIDTH = 595
    private const val PAGE_HEIGHT = 842
    private const val MARGIN_X = 36f
    private const val CONTENT_WIDTH = PAGE_WIDTH - (MARGIN_X * 2)
    private const val BOTTOM_LIMIT = PAGE_HEIGHT - 48f

    suspend fun exportReport(
        context: Context,
        userName: String,
        userEmail: String,
        medicines: List<Medicine>,
        historyRecords: List<IntakeHistory>
    ): Result<PdfExportResult> = withContext(Dispatchers.IO) {
        val document = PdfDocument()
        try {
            val timestampFmt = SimpleDateFormat("yyyyMMdd_HHmmss", Locale.getDefault())
            val displayFmt = SimpleDateFormat("dd MMM yyyy • HH:mm", Locale.getDefault())
            val now = Date()
            val fileName = "Obatku_Laporan_${timestampFmt.format(now)}.pdf"

            val writer = PdfPageWriter(document)
            writer.drawHeader(
                userName = userName,
                userEmail = userEmail,
                generatedAt = displayFmt.format(now),
                totalMedicines = medicines.size,
                lowStockCount = medicines.count { it.stock <= 5 },
                totalHistory = historyRecords.size
            )

            writer.drawSectionTitle("1. Daftar Obat & Stok")
            if (medicines.isEmpty()) {
                writer.drawMutedLine("Belum ada data obat tersimpan.")
            } else {
                medicines.forEachIndexed { index, med ->
                    val categoryLabel = runCatching {
                        context.getString(MedicineCategory.valueOf(med.category).labelResId)
                    }.getOrElse { context.getString(R.string.category_general) }

                    val formLabel = runCatching {
                        context.getString(MedicineForm.valueOf(med.form).labelResId)
                    }.getOrElse { context.getString(R.string.form_tablet) }

                    val reminderText = if (med.reminderEnabled) {
                        String.format(Locale.getDefault(), "%02d:%02d", med.reminderHour, med.reminderMinute)
                    } else {
                        "Nonaktif"
                    }

                    val stockLabel = when {
                        med.stock <= 0 -> "Habis (0)"
                        med.stock <= 5 -> "Menipis (${med.stock})"
                        else -> "Aman (${med.stock})"
                    }

                    writer.drawMedicineRow(
                        index = index + 1,
                        title = "${med.name}  [$stockLabel]",
                        subtitle = "$categoryLabel • $formLabel • Dosis: ${med.dosage} • Aturan: ${med.frequency}",
                        extra = "Pengingat: $reminderText" +
                            if (med.notes.isNotBlank()) " • Catatan: ${med.notes}" else ""
                    )
                }
            }

            writer.addVerticalSpace(12f)
            writer.drawSectionTitle("2. Riwayat Konsumsi Obat")
            if (historyRecords.isEmpty()) {
                writer.drawMutedLine("Belum ada riwayat konsumsi obat tercatat.")
            } else {
                historyRecords.forEachIndexed { index, record ->
                    val statusLabel = runCatching {
                        context.getString(IntakeStatus.valueOf(record.status).labelResId)
                    }.getOrElse { record.status }
                    val timeText = displayFmt.format(Date(record.timestamp))
                    writer.drawHistoryRow(
                        index = index + 1,
                        title = "${record.medicineName} — $statusLabel",
                        subtitle = "Dosis: ${record.dosage} • Waktu: $timeText"
                    )
                }
            }

            writer.finishCurrentPage()

            val uri = savePdfToDownloads(context, document, fileName)
            Result.success(PdfExportResult(uri = uri, fileName = fileName))
        } catch (e: Exception) {
            Result.failure(e)
        } finally {
            document.close()
        }
    }

    private fun savePdfToDownloads(
        context: Context,
        document: PdfDocument,
        fileName: String
    ): Uri {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            val resolver = context.contentResolver
            val values = ContentValues().apply {
                put(MediaStore.Downloads.DISPLAY_NAME, fileName)
                put(MediaStore.Downloads.MIME_TYPE, "application/pdf")
                put(MediaStore.Downloads.RELATIVE_PATH, Environment.DIRECTORY_DOWNLOADS)
                put(MediaStore.Downloads.IS_PENDING, 1)
            }
            val uri = resolver.insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI, values)
                ?: throw IllegalStateException("Gagal membuat entri file di Downloads")

            resolver.openOutputStream(uri)?.use { out ->
                document.writeTo(out)
            } ?: throw IllegalStateException("Gagal menulis file PDF")

            values.clear()
            values.put(MediaStore.Downloads.IS_PENDING, 0)
            resolver.update(uri, values, null, null)
            uri
        } else {
            val dir = context.getExternalFilesDir(Environment.DIRECTORY_DOWNLOADS)
                ?: File(context.filesDir, "Download").apply { mkdirs() }
            if (!dir.exists()) dir.mkdirs()
            val file = File(dir, fileName)
            FileOutputStream(file).use { out ->
                document.writeTo(out)
            }
            FileProvider.getUriForFile(
                context,
                "${context.packageName}.fileprovider",
                file
            )
        }
    }

    /**
     * Membuka file PDF yang baru diunduh dengan aplikasi pembaca PDF di perangkat.
     * Mengembalikan false jika tidak ada aplikasi pembaca PDF tersedia.
     */
    fun openPdf(context: Context, uri: Uri): Boolean {
        val intent = Intent(Intent.ACTION_VIEW).apply {
            setDataAndType(uri, "application/pdf")
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        return try {
            context.startActivity(intent)
            true
        } catch (_: ActivityNotFoundException) {
            false
        }
    }

    private class PdfPageWriter(private val document: PdfDocument) {
        private var pageNumber = 0
        private var currentPage: PdfDocument.Page? = null
        private var y = 40f

        private val headerBgPaint = Paint().apply {
            color = Color.parseColor("#F1EAFF")
            style = Paint.Style.FILL
        }
        private val headerAccentPaint = Paint().apply {
            color = Color.parseColor("#8E6CEF")
            style = Paint.Style.FILL
        }
        private val cardBgPaint = Paint().apply {
            color = Color.parseColor("#FAF8FC")
            style = Paint.Style.FILL
        }
        private val borderPaint = Paint().apply {
            color = Color.parseColor("#E4DFEC")
            style = Paint.Style.STROKE
            strokeWidth = 1f
        }
        private val titlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#1E293B")
            textSize = 18f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        private val sectionPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#3B2373")
            textSize = 13f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        private val rowTitlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#1E293B")
            textSize = 11f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        private val bodyPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#475569")
            textSize = 10f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.NORMAL)
        }
        private val footerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#94A3B8")
            textSize = 9f
        }

        init {
            startNewPage()
        }

        private fun startNewPage() {
            finishCurrentPage()
            pageNumber++
            val info = PdfDocument.PageInfo.Builder(PAGE_WIDTH, PAGE_HEIGHT, pageNumber).create()
            currentPage = document.startPage(info)
            y = 40f
        }

        fun finishCurrentPage() {
            val page = currentPage ?: return
            page.canvas.drawText(
                "Obatku • Halaman $pageNumber",
                MARGIN_X,
                PAGE_HEIGHT - 22f,
                footerPaint
            )
            document.finishPage(page)
            currentPage = null
        }

        private fun ensureSpace(neededHeight: Float) {
            if (y + neededHeight > BOTTOM_LIMIT) {
                startNewPage()
            }
        }

        fun addVerticalSpace(space: Float) {
            y += space
        }

        fun drawHeader(
            userName: String,
            userEmail: String,
            generatedAt: String,
            totalMedicines: Int,
            lowStockCount: Int,
            totalHistory: Int
        ) {
            val canvas = currentPage?.canvas ?: return
            val boxRect = RectF(MARGIN_X, y, MARGIN_X + CONTENT_WIDTH, y + 108f)
            canvas.drawRoundRect(boxRect, 14f, 14f, headerBgPaint)

            val stripRect = RectF(MARGIN_X, y, MARGIN_X + 6f, y + 108f)
            canvas.drawRoundRect(stripRect, 6f, 6f, headerAccentPaint)

            canvas.drawText("Laporan Obatku — Jadwal & Stok Obat", MARGIN_X + 18f, y + 26f, titlePaint)
            canvas.drawText("Pengguna: $userName ($userEmail)", MARGIN_X + 18f, y + 46f, bodyPaint)
            canvas.drawText("Dicetak: $generatedAt", MARGIN_X + 18f, y + 62f, bodyPaint)
            canvas.drawText(
                "Ringkasan: $totalMedicines Obat Terdaftar  •  $lowStockCount Stok Perlu Perhatian  •  $totalHistory Catatan Riwayat",
                MARGIN_X + 18f,
                y + 84f,
                rowTitlePaint
            )
            y += 126f
        }

        fun drawSectionTitle(title: String) {
            ensureSpace(28f)
            val canvas = currentPage?.canvas ?: return
            canvas.drawText(title, MARGIN_X, y + 14f, sectionPaint)
            y += 24f
        }

        fun drawMutedLine(text: String) {
            ensureSpace(22f)
            val canvas = currentPage?.canvas ?: return
            canvas.drawText(text, MARGIN_X, y + 12f, bodyPaint)
            y += 22f
        }

        fun drawMedicineRow(index: Int, title: String, subtitle: String, extra: String) {
            val rowHeight = if (extra.isNotBlank()) 54f else 42f
            ensureSpace(rowHeight + 8f)
            val canvas = currentPage?.canvas ?: return
            val rect = RectF(MARGIN_X, y, MARGIN_X + CONTENT_WIDTH, y + rowHeight)
            canvas.drawRoundRect(rect, 10f, 10f, cardBgPaint)
            canvas.drawRoundRect(rect, 10f, 10f, borderPaint)

            canvas.drawText(truncate("$index. $title", 78), MARGIN_X + 12f, y + 17f, rowTitlePaint)
            canvas.drawText(truncate(subtitle, 90), MARGIN_X + 12f, y + 32f, bodyPaint)
            if (extra.isNotBlank()) {
                canvas.drawText(truncate(extra, 90), MARGIN_X + 12f, y + 46f, bodyPaint)
            }
            y += rowHeight + 8f
        }

        fun drawHistoryRow(index: Int, title: String, subtitle: String) {
            val rowHeight = 40f
            ensureSpace(rowHeight + 8f)
            val canvas = currentPage?.canvas ?: return
            val rect = RectF(MARGIN_X, y, MARGIN_X + CONTENT_WIDTH, y + rowHeight)
            canvas.drawRoundRect(rect, 10f, 10f, cardBgPaint)
            canvas.drawRoundRect(rect, 10f, 10f, borderPaint)

            canvas.drawText(truncate("$index. $title", 78), MARGIN_X + 12f, y + 16f, rowTitlePaint)
            canvas.drawText(truncate(subtitle, 90), MARGIN_X + 12f, y + 31f, bodyPaint)
            y += rowHeight + 8f
        }

        private fun truncate(text: String, maxChars: Int): String {
            return if (text.length <= maxChars) text else text.take(maxChars - 1) + "…"
        }
    }
}
