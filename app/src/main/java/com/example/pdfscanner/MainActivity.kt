package com.example.pdfscanner

import android.app.Activity
import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.result.IntentSenderRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.documentscanner.GmsDocumentScannerOptions
import com.google.mlkit.vision.documentscanner.GmsDocumentScanning
import com.google.mlkit.vision.documentscanner.GmsDocumentScanningResult
import com.google.mlkit.vision.text.TextRecognition
import com.google.mlkit.vision.text.latin.TextRecognizerOptions
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            MaterialTheme(colorScheme = if (isSystemInDarkTheme()) darkColorScheme() else lightColorScheme()) {
                Surface(Modifier.fillMaxSize()) { App(this) }
            }
        }
    }
}

private const val DOCX = "application/vnd.openxmlformats-officedocument.wordprocessingml.document"
private const val XLSX = "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet"

@Composable
fun App(activity: Activity) {
    val ctx = activity
    val scope = rememberCoroutineScope()
    val snack = remember { SnackbarHostState() }
    val clipboard = LocalClipboardManager.current

    var files by remember { mutableStateOf(Store.list(ctx)) }
    var busy by remember { mutableStateOf<String?>(null) }
    var ocrText by remember { mutableStateOf<String?>(null) }
    var renaming by remember { mutableStateOf<File?>(null) }
    var deleting by remember { mutableStateOf<File?>(null) }

    fun say(m: String) { scope.launch { snack.showSnackbar(m) } }

    fun task(label: String, block: () -> File) {
        scope.launch {
            busy = label
            try {
                val f = withContext(Dispatchers.IO) { block() }
                files = Store.list(ctx)
                say("Tersimpan: ${f.name}")
            } catch (e: Exception) {
                say("Gagal: ${e.message ?: e.javaClass.simpleName}")
            } finally {
                busy = null
            }
        }
    }

    val scanLauncher = rememberLauncherForActivityResult(ActivityResultContracts.StartIntentSenderForResult()) { r ->
        if (r.resultCode == Activity.RESULT_OK) {
            val uri = GmsDocumentScanningResult.fromActivityResultIntent(r.data)?.pdf?.uri
            if (uri != null) {
                task("Menyimpan hasil scan…") {
                    val out = Store.newFile(ctx, "Scan")
                    ctx.contentResolver.openInputStream(uri)!!.use { i -> out.outputStream().use { i.copyTo(it) } }
                    out
                }
            }
        }
    }

    val imagesPicker = rememberLauncherForActivityResult(ActivityResultContracts.GetMultipleContents()) { uris ->
        if (uris.isNotEmpty()) {
            task("Membuat PDF dari ${uris.size} foto…") {
                val out = Store.newFile(ctx, "Foto")
                Converters.imagesToPdf(ctx, uris, out)
                out
            }
        }
    }

    val docPicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            val name = Store.displayName(ctx, uri) ?: "Dokumen"
            val lower = name.lowercase(Locale.ROOT)
            when {
                lower.endsWith(".docx") -> task("Mengonversi Word ke PDF…") {
                    val out = Store.namedFile(ctx, name)
                    Converters.docxToPdf(ctx, uri, out)
                    out
                }
                lower.endsWith(".xlsx") -> task("Mengonversi Excel ke PDF…") {
                    val out = Store.namedFile(ctx, name)
                    Converters.xlsxToPdf(ctx, uri, out)
                    out
                }
                else -> say("Format belum didukung. Pilih file .docx atau .xlsx")
            }
        }
    }

    val ocrPicker = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri ->
        if (uri != null) {
            busy = "Membaca teks dari foto…"
            try {
                TextRecognition.getClient(TextRecognizerOptions.DEFAULT_OPTIONS)
                    .process(InputImage.fromFilePath(ctx, uri))
                    .addOnSuccessListener {
                        busy = null
                        ocrText = it.text.ifBlank { "(Tidak ada teks terdeteksi)" }
                    }
                    .addOnFailureListener {
                        busy = null
                        say("OCR gagal: ${it.message}")
                    }
            } catch (e: Exception) {
                busy = null
                say("OCR gagal: ${e.message}")
            }
        }
    }

    fun startScan() {
        val options = GmsDocumentScannerOptions.Builder()
            .setGalleryImportAllowed(true)
            .setPageLimit(50)
            .setResultFormats(GmsDocumentScannerOptions.RESULT_FORMAT_PDF)
            .setScannerMode(GmsDocumentScannerOptions.SCANNER_MODE_FULL)
            .build()
        GmsDocumentScanning.getClient(options).getStartScanIntent(activity)
            .addOnSuccessListener { scanLauncher.launch(IntentSenderRequest.Builder(it).build()) }
            .addOnFailureListener { say("Scanner tidak tersedia: ${it.message}") }
    }

    fun safe(block: () -> Unit) {
        try { block() } catch (e: Exception) {
            Toast.makeText(ctx, e.message ?: "Terjadi kesalahan", Toast.LENGTH_SHORT).show()
        }
    }

    Scaffold(snackbarHost = { SnackbarHost(snack) }) { pad ->
        Box(Modifier.padding(pad).fillMaxSize()) {
            LazyColumn(
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                item {
                    Column {
                        Text("PDF Scanner", style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold)
                        Text("Kamera, foto, Word & Excel menjadi PDF rapi. Tanpa batas scan.", style = MaterialTheme.typography.bodyMedium)
                    }
                }
                item { ActionCard("📷  Scan dengan Kamera", "Deteksi tepi otomatis, crop, filter, banyak halaman") { startScan() } }
                item { ActionCard("🖼️  Foto dari Galeri → PDF", "Pilih beberapa foto, 1 foto = 1 halaman A4") { imagesPicker.launch("image/*") } }
                item { ActionCard("📄  Word / Excel → PDF", "Pilih file .docx atau .xlsx") { docPicker.launch(arrayOf(DOCX, XLSX)) } }
                item { ActionCard("🔤  Salin Teks dari Foto (OCR)", "Ambil teks dari foto atau tangkapan layar") { ocrPicker.launch("image/*") } }
                item { Text("Riwayat PDF (${files.size})", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold) }
                if (files.isEmpty()) item { Text("Belum ada PDF. Mulai dengan salah satu tombol di atas.") }
                items(files, key = { it.absolutePath }) { f ->
                    FileRow(
                        f,
                        onOpen = { safe { Store.open(ctx, f) } },
                        onShare = { safe { Store.share(ctx, f) } },
                        onPrint = { safe { Store.print(ctx, f) } },
                        onSave = {
                            safe { Store.saveToDownloads(ctx, f); say("Disalin ke Download/PDF Scanner") }
                        },
                        onRename = { renaming = f },
                        onDelete = { deleting = f }
                    )
                }
            }
            busy?.let { label ->
                Box(
                    Modifier.fillMaxSize().background(Color(0xAA000000)).clickable(enabled = true) {},
                    contentAlignment = Alignment.Center
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        CircularProgressIndicator()
                        Text(label, color = Color.White, modifier = Modifier.padding(top = 12.dp))
                    }
                }
            }
        }
    }

    ocrText?.let { text ->
        AlertDialog(
            onDismissRequest = { ocrText = null },
            title = { Text("Hasil OCR") },
            text = { Column { Text(text) } },
            confirmButton = {
                TextButton(onClick = { clipboard.setText(AnnotatedString(text)); say("Teks disalin"); ocrText = null }) { Text("Salin") }
            },
            dismissButton = { TextButton(onClick = { ocrText = null }) { Text("Tutup") } }
        )
    }

    renaming?.let { f ->
        var name by remember(f) { mutableStateOf(f.nameWithoutExtension) }
        AlertDialog(
            onDismissRequest = { renaming = null },
            title = { Text("Ganti nama") },
            text = { OutlinedTextField(value = name, onValueChange = { name = it }, singleLine = true) },
            confirmButton = {
                TextButton(onClick = {
                    if (!Store.rename(ctx, f, name)) say("Nama sudah dipakai / tidak valid")
                    files = Store.list(ctx)
                    renaming = null
                }) { Text("Simpan") }
            },
            dismissButton = { TextButton(onClick = { renaming = null }) { Text("Batal") } }
        )
    }

    deleting?.let { f ->
        AlertDialog(
            onDismissRequest = { deleting = null },
            title = { Text("Hapus PDF?") },
            text = { Text(f.name) },
            confirmButton = {
                TextButton(onClick = { f.delete(); files = Store.list(ctx); deleting = null }) { Text("Hapus") }
            },
            dismissButton = { TextButton(onClick = { deleting = null }) { Text("Batal") } }
        )
    }
}

@Composable
fun ActionCard(title: String, sub: String, onClick: () -> Unit) {
    Card(Modifier.fillMaxWidth().clickable(onClick = onClick)) {
        Column(Modifier.padding(16.dp)) {
            Text(title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            Text(sub, style = MaterialTheme.typography.bodySmall)
        }
    }
}

@Composable
fun FileRow(
    f: File,
    onOpen: () -> Unit,
    onShare: () -> Unit,
    onPrint: () -> Unit,
    onSave: () -> Unit,
    onRename: () -> Unit,
    onDelete: () -> Unit
) {
    var menu by remember { mutableStateOf(false) }
    val date = SimpleDateFormat("dd MMM yyyy HH:mm", Locale.getDefault()).format(Date(f.lastModified()))
    val kb = f.length() / 1024.0
    val size = if (kb >= 1024) String.format(Locale.US, "%.1f MB", kb / 1024) else String.format(Locale.US, "%.0f KB", kb)
    Card(Modifier.fillMaxWidth().clickable { onOpen() }) {
        Row(
            Modifier.padding(start = 16.dp, top = 8.dp, bottom = 8.dp, end = 4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(Modifier.weight(1f)) {
                Text(f.name, maxLines = 2, fontWeight = FontWeight.Medium)
                Text("$date • $size", style = MaterialTheme.typography.bodySmall)
            }
            TextButton(onClick = onShare) { Text("Bagikan") }
            Box {
                TextButton(onClick = { menu = true }) { Text("⋮") }
                DropdownMenu(expanded = menu, onDismissRequest = { menu = false }) {
                    DropdownMenuItem(text = { Text("Cetak") }, onClick = { menu = false; onPrint() })
                    DropdownMenuItem(text = { Text("Simpan ke Download") }, onClick = { menu = false; onSave() })
                    DropdownMenuItem(text = { Text("Ganti nama") }, onClick = { menu = false; onRename() })
                    DropdownMenuItem(text = { Text("Hapus") }, onClick = { menu = false; onDelete() })
                }
            }
        }
    }
}
