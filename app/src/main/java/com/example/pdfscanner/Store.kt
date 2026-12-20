package com.example.pdfscanner

import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.os.CancellationSignal
import android.os.Environment
import android.os.ParcelFileDescriptor
import android.print.PageRange
import android.print.PrintAttributes
import android.print.PrintDocumentAdapter
import android.print.PrintDocumentInfo
import android.print.PrintManager
import android.provider.MediaStore
import android.provider.OpenableColumns
import androidx.core.content.FileProvider
import java.io.File
import java.io.FileOutputStream
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

object Store {
    fun dir(c: Context): File = File(c.filesDir, "pdfs").apply { mkdirs() }

    fun list(c: Context): List<File> =
        dir(c).listFiles { f -> f.extension.equals("pdf", true) }
            ?.sortedByDescending { it.lastModified() } ?: emptyList()

    private fun stamp() = SimpleDateFormat("yyyyMMdd-HHmmss", Locale.US).format(Date())

    fun newFile(c: Context, prefix: String) = File(dir(c), "$prefix-${stamp()}.pdf")

    private fun clean(name: String) =
        name.replace(Regex("[^A-Za-z0-9 _.-]"), "_").trim().ifEmpty { "Dokumen" }

    /** Nama file mengikuti dokumen asal (mis. Laporan.docx -> Laporan.pdf). */
    fun namedFile(c: Context, original: String): File {
        val base = clean(original.substringBeforeLast('.'))
        var f = File(dir(c), "$base.pdf")
        if (f.exists()) f = File(dir(c), "$base-${stamp()}.pdf")
        return f
    }

    fun displayName(c: Context, uri: Uri): String? =
        c.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)
            ?.use { if (it.moveToFirst()) it.getString(0) else null }

    fun uri(c: Context, f: File): Uri =
        FileProvider.getUriForFile(c, "${c.packageName}.fileprovider", f)

    fun open(c: Context, f: File) {
        val i = Intent(Intent.ACTION_VIEW).apply {
            setDataAndType(uri(c, f), "application/pdf")
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        c.startActivity(Intent.createChooser(i, "Buka PDF"))
    }

    fun share(c: Context, f: File) {
        val i = Intent(Intent.ACTION_SEND).apply {
            type = "application/pdf"
            putExtra(Intent.EXTRA_STREAM, uri(c, f))
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        c.startActivity(Intent.createChooser(i, "Bagikan PDF"))
    }

    /** Salin ke folder Download/PDF Scanner agar mudah diakses dari Files. */
    fun saveToDownloads(c: Context, f: File) {
        val values = ContentValues().apply {
            put(MediaStore.Downloads.DISPLAY_NAME, f.name)
            put(MediaStore.Downloads.MIME_TYPE, "application/pdf")
            put(MediaStore.Downloads.RELATIVE_PATH, Environment.DIRECTORY_DOWNLOADS + "/PDF Scanner")
        }
        val target = c.contentResolver.insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI, values)
            ?: error("Tidak bisa membuat file di Download")
        c.contentResolver.openOutputStream(target)!!.use { out ->
            f.inputStream().use { it.copyTo(out) }
        }
    }

    fun print(c: Context, f: File) {
        val pm = c.getSystemService(Context.PRINT_SERVICE) as PrintManager
        pm.print(f.name, FilePrintAdapter(f), null)
    }

    fun rename(c: Context, f: File, newName: String): Boolean {
        var n = clean(newName.removeSuffix(".pdf"))
        val target = File(dir(c), "$n.pdf")
        if (target.exists()) return false
        return f.renameTo(target)
    }
}

class FilePrintAdapter(private val file: File) : PrintDocumentAdapter() {
    override fun onLayout(
        oldAttributes: PrintAttributes?,
        newAttributes: PrintAttributes?,
        cancellationSignal: CancellationSignal?,
        callback: LayoutResultCallback,
        extras: Bundle?
    ) {
        if (cancellationSignal?.isCanceled == true) {
            callback.onLayoutCancelled()
            return
        }
        val info = PrintDocumentInfo.Builder(file.name)
            .setContentType(PrintDocumentInfo.CONTENT_TYPE_DOCUMENT)
            .setPageCount(PrintDocumentInfo.PAGE_COUNT_UNKNOWN)
            .build()
        callback.onLayoutFinished(info, true)
    }

    override fun onWrite(
        pages: Array<out PageRange>?,
        destination: ParcelFileDescriptor,
        cancellationSignal: CancellationSignal?,
        callback: WriteResultCallback
    ) {
        try {
            file.inputStream().use { input ->
                FileOutputStream(destination.fileDescriptor).use { output -> input.copyTo(output) }
            }
            callback.onWriteFinished(arrayOf(PageRange.ALL_PAGES))
        } catch (e: Exception) {
            callback.onWriteFailed(e.message)
        }
    }
}
