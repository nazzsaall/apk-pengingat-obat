package com.example.uasnazwapm.util

import android.view.View
import com.example.uasnazwapm.R
import com.google.android.material.snackbar.Snackbar

/**
 * Menampilkan Snackbar hasil ekspor PDF beserta tombol aksi untuk langsung membuka file.
 */
fun View.showPdfExportedSnackbar(exported: PdfExportResult) {
    Snackbar.make(
        this,
        context.getString(R.string.msg_report_saved, exported.fileName),
        Snackbar.LENGTH_LONG
    ).setAction(R.string.action_open_pdf) {
        val opened = ObatkuPdfReportExporter.openPdf(context, exported.uri)
        if (!opened) {
            Snackbar.make(this, R.string.msg_no_pdf_viewer, Snackbar.LENGTH_SHORT).show()
        }
    }.show()
}
