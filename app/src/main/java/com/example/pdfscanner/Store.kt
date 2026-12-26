package com.example.pdfscanner

import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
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

fun fmtSize(bytes: Long): String {
    val kb = bytes / 1024.0
    return if (kb >= 1024) String.format(Locale.US, "%.1f MB", kb / 1024) else String.format(Locale.US, "%.0f KB", kb)
}

object Store {
    const val XLSX_MIME = "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet"
    const val DOCX_MIME = "application/vnd.openxmlformats-officedocument.wordprocessingml.document"

    /** Folder utama ("" ) atau subfolder kategori. */
    fun dir(c: Context, folder: String = ""): File {
        val base = File(c.filesDir, "pdfs")
        val d = if (folder.isEmpty()) base else File(base, folder)
        d.mkdirs()
        return d
    }

    fun folders(c: Context): List<String> =
        dir(c).listFiles { f -> f.isDirectory }?.map { it.name }?.sorted() ?: emptyList()

    fun listAll(c: Context): List<File> =
        dir(c).walkTopDown()
            .filter { it.isFile && it.extension.equals("pdf", true) }
            .sortedByDescending { it.lastModified() }
            .toList()

    fun folderOf(c: Context, f: File): String =
        if (f.parentFile == dir(c)) "" else (f.parentFile?.name ?: "")

    private fun stamp() = SimpleDateFormat("yyyyMMdd-HHmmss", Locale.US).format(Date())

    private fun clean(name: String) =
        name.replace(Regex("[^A-Za-z0-9 _.-]"), "_").trim().ifEmpty { "Dokumen" }

    fun newFile(c: Context, prefix: String, folder: String = "") =
        File(dir(c, folder), "$prefix-${stamp()}.pdf")

    /** Nama file mengikuti dokumen asal (mis. Laporan.docx -> Laporan.pdf). */
    fun namedFile(c: Context, original: String, folder: String = ""): File {
        val base = clean(original.substringBeforeLast('.'))
        var f = File(dir(c, folder), "$base.pdf")
        if (f.exists()) f = File(dir(c, folder), "$base-${stamp()}.pdf")
        return f
    }

    /** File hasil olahan di folder yang sama dengan file asal. */
    fun sibling(f: File, suffix: String): File {
        val parent = f.parentFile
        var t = File(parent, "${f.nameWithoutExtension}-$suffix.pdf")
        if (t.exists()) t = File(parent, "${f.nameWithoutExtension}-$suffix-${stamp()}.pdf")
        return t
    }

    fun createFolder(c: Context, name: String): Boolean {
        val n = clean(name)
        val d = File(dir(c), n)
        if (d.exists()) return false
        return d.mkdirs()
    }

    fun move(c: Context, f: File, folder: String): Boolean {
        var target = File(dir(c, folder), f.name)
        if (target == f) return true
        if (target.exists()) target = File(dir(c, folder), "${f.nameWithoutExtension}-${stamp()}.pdf")
        return f.renameTo(target)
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

    /** Salin ke Download/PDF Scanner agar mudah diakses dari aplikasi Files. */
    fun saveToDownloads(c: Context, f: File, mime: String = "application/pdf") {
        val values = ContentValues().apply {
            put(MediaStore.Downloads.DISPLAY_NAME, f.name)
            put(MediaStore.Downloads.MIME_TYPE, mime)
            put(MediaStore.Downloads.RELATIVE_PATH, Environment.DIRECTORY_DOWNLOADS + "/PDF Scanner")
        }
        val target = c.contentResolver.insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI, values)
            ?: error("Tidak bisa membuat file di Download")
        c.contentResolver.openOutputStream(target)!!.use { out ->
            f.inputStream().use { it.copyTo(out) }
        }
    }

    /** Simpan gambar ke Galeri (Pictures/PDF Scanner). */
    fun saveImage(c: Context, bmp: Bitmap, name: String) {
        val values = ContentValues().apply {
            put(MediaStore.Images.Media.DISPLAY_NAME, "$name.jpg")
            put(MediaStore.Images.Media.MIME_TYPE, "image/jpeg")
            put(MediaStore.Images.Media.RELATIVE_PATH, Environment.DIRECTORY_PICTURES + "/PDF Scanner")
        }
        val target = c.contentResolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, values)
            ?: error("Tidak bisa menyimpan gambar")
        c.contentResolver.openOutputStream(target)!!.use { bmp.compress(Bitmap.CompressFormat.JPEG, 92, it) }
    }

    fun print(c: Context, f: File) {
        val pm = c.getSystemService(Context.PRINT_SERVICE) as PrintManager
        pm.print(f.name, FilePrintAdapter(f), null)
    }

    fun rename(c: Context, f: File, newName: String): Boolean {
        val n = clean(newName.removeSuffix(".pdf"))
        val target = File(f.parentFile, "$n.pdf")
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
