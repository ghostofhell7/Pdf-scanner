package com.example.pdfscanner

import android.app.Activity
import android.content.Intent
import android.graphics.Bitmap
import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.result.IntentSenderRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.IntSize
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

sealed class Tool {
    class Menu(val f: File) : Tool()
    class Input(val f: File, val kind: String) : Tool()
    class Compress(val f: File) : Tool()
    class Sign(val f: File) : Tool()
}

@Composable
fun App(activity: Activity) {
    val ctx = activity
    val scope = rememberCoroutineScope()
    val snack = remember { SnackbarHostState() }
    val clipboard = LocalClipboardManager.current

    var all by remember { mutableStateOf(Store.listAll(ctx)) }
    var folders by remember { mutableStateOf(Store.folders(ctx)) }
    var filter by remember { mutableStateOf<String?>(null) } // null = semua, "" = utama
    var query by remember { mutableStateOf("") }
    var busy by remember { mutableStateOf<String?>(null) }
    var ocrText by remember { mutableStateOf<String?>(null) }
    var renaming by remember { mutableStateOf<File?>(null) }
    var deleting by remember { mutableStateOf<File?>(null) }
    var moving by remember { mutableStateOf<File?>(null) }
    var newFolder by remember { mutableStateOf(false) }
    var showMerge by remember { mutableStateOf(false) }
    var showSettings by remember { mutableStateOf(false) }
    var tool by remember { mutableStateOf<Tool?>(null) }
    var scanMode by remember { mutableStateOf("doc") }
    var enhanceNext by remember { mutableStateOf(false) }
    var showSigPad by remember { mutableStateOf(false) }
    var sigVersion by remember { mutableStateOf(0) }
    var treeVersion by remember { mutableStateOf(0) }

    val outFolder = filter ?: ""
    val visible = all.filter { f ->
        (query.isBlank() || f.name.contains(query, true)) &&
            (filter == null || Store.folderOf(ctx, f) == filter)
    }

    fun refresh() {
        all = Store.listAll(ctx)
        folders = Store.folders(ctx)
    }

    fun say(m: String) { scope.launch { snack.showSnackbar(m) } }

    fun task(label: String, msg: (File) -> String = { "Tersimpan: ${it.name}" }, block: () -> File) {
        scope.launch {
            busy = label
            try {
                val f = withContext(Dispatchers.IO) {
                    val r = block()
                    try { Backup.run(ctx) } catch (e: Exception) { }
                    r
                }
                refresh()
                say(msg(f))
            } catch (e: Throwable) {
                say("Gagal: ${e.message ?: e.javaClass.simpleName}")
            } finally {
                busy = null
            }
        }
    }

    // ---------------------------------------------------------- Peluncur (launcher)

    val scanLauncher = rememberLauncherForActivityResult(ActivityResultContracts.StartIntentSenderForResult()) { r ->
        if (r.resultCode == Activity.RESULT_OK) {
            val res = GmsDocumentScanningResult.fromActivityResultIntent(r.data)
            if (scanMode == "id") {
                val uris = res?.pages?.map { it.imageUri } ?: emptyList()
                if (uris.isNotEmpty()) {
                    task("Menyusun KTP/ID…") {
                        val out = Store.newFile(ctx, "KTP", outFolder)
                        Extra.idCardToPdf(ctx, uris, out)
                        out
                    }
                }
            } else {
                val uri = res?.pdf?.uri
                if (uri != null) {
                    task("Menyimpan hasil scan…") {
                        val out = Store.newFile(ctx, "Scan", outFolder)
                        ctx.contentResolver.openInputStream(uri)!!.use { i -> out.outputStream().use { i.copyTo(it) } }
                        out
                    }
                }
            }
        }
    }

    val imagesPicker = rememberLauncherForActivityResult(ActivityResultContracts.GetMultipleContents()) { uris ->
        if (uris.isNotEmpty()) {
            val enh = enhanceNext
            task(if (enh) "Memperjelas ${uris.size} foto…" else "Membuat PDF dari ${uris.size} foto…") {
                val out = Store.newFile(ctx, if (enh) "Jelas" else "Foto", outFolder)
                Converters.imagesToPdf(ctx, uris, out, enh)
                out
            }
        }
    }

    val docPicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            val name = Store.displayName(ctx, uri) ?: "Dokumen"
            val ext = name.substringAfterLast('.', "").lowercase(Locale.ROOT)
            if (ext in Extra.OFFICE_EXTS) {
                task("Mengonversi $name…") {
                    val out = Store.namedFile(ctx, name, outFolder)
                    Extra.convertOffice(ctx, uri, name, out)
                    out
                }
            } else {
                say("Format belum didukung. Pilih Word, Excel, atau PowerPoint")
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

    val treePicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocumentTree()) { uri ->
        if (uri != null) {
            try {
                ctx.contentResolver.takePersistableUriPermission(
                    uri, Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_WRITE_URI_PERMISSION
                )
                Backup.setTree(ctx, uri)
                treeVersion++
                say("Folder cadangan dipilih")
            } catch (e: Exception) {
                say("Folder tidak bisa dipakai: ${e.message}")
            }
        }
    }

    fun startScan(mode: String) {
        scanMode = mode
        val b = GmsDocumentScannerOptions.Builder()
            .setGalleryImportAllowed(true)
            .setScannerMode(GmsDocumentScannerOptions.SCANNER_MODE_FULL)
        if (mode == "id") {
            b.setPageLimit(2).setResultFormats(GmsDocumentScannerOptions.RESULT_FORMAT_JPEG)
        } else {
            b.setPageLimit(50).setResultFormats(GmsDocumentScannerOptions.RESULT_FORMAT_PDF)
        }
        GmsDocumentScanning.getClient(b.build()).getStartScanIntent(activity)
            .addOnSuccessListener { scanLauncher.launch(IntentSenderRequest.Builder(it).build()) }
            .addOnFailureListener { say("Scanner tidak tersedia: ${it.message}") }
    }

    fun safe(block: () -> Unit) {
        try { block() } catch (e: Exception) {
            Toast.makeText(ctx, e.message ?: "Terjadi kesalahan", Toast.LENGTH_SHORT).show()
        }
    }

    // ---------------------------------------------------------- Menjalankan alat PDF

    fun runTool(f: File, kind: String, arg: String) {
        val before = f.length()
        when (kind) {
            "split" -> task("Mengambil halaman…") {
                val o = Store.sibling(f, "hal"); PdfTools.extractPages(ctx, f, arg, o); o
            }
            "splitAll" -> task("Memisah halaman…") { PdfTools.splitAll(ctx, f) }
            "lock" -> task("Mengunci PDF…") {
                val o = Store.sibling(f, "terkunci"); PdfTools.lock(ctx, f, arg, o); o
            }
            "unlock" -> task("Membuka kunci…") {
                val o = Store.sibling(f, "terbuka"); PdfTools.unlock(ctx, f, arg, o); o
            }
            "wm" -> task("Menambah watermark…") {
                val o = Store.sibling(f, "wm"); PdfTools.watermark(ctx, f, arg, o); o
            }
            "ocr" -> task("Membaca teks (OCR)…") {
                val o = Store.sibling(f, "ocr"); PdfTools.rebuild(ctx, f, o, 2.5f, 0.8f, true, false); o
            }
            "enhance" -> task("Memperjelas dokumen…") {
                val o = Store.sibling(f, "jelas"); PdfTools.rebuild(ctx, f, o, 3f, 0.85f, true, true); o
            }
            "c1", "c2", "c3" -> task(
                "Mengompres…",
                msg = { "Ukuran ${fmtSize(before)} → ${fmtSize(it.length())}" }
            ) {
                val (sc, q) = when (kind) {
                    "c1" -> 2.5f to 0.85f
                    "c2" -> 2.0f to 0.65f
                    else -> 1.5f to 0.45f
                }
                val o = Store.sibling(f, "kecil"); PdfTools.rebuild(ctx, f, o, sc, q, false, false); o
            }
            "images" -> task("Menyimpan gambar…", msg = { "Gambar disimpan di Pictures/PDF Scanner" }) {
                PdfTools.toImages(ctx, f); f
            }
            "docx" -> task("Membuat Word…", msg = { "Word disimpan di Download/PDF Scanner" }) {
                val tmp = File(ctx.cacheDir, "${f.nameWithoutExtension}.docx")
                PdfTools.toDocx(ctx, f, tmp)
                Store.saveToDownloads(ctx, tmp, Store.DOCX_MIME)
                f
            }
        }
    }

    // ---------------------------------------------------------- Tampilan utama

    Scaffold(snackbarHost = { SnackbarHost(snack) }) { pad ->
        Box(Modifier.padding(pad).fillMaxSize()) {
            LazyColumn(
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                item {
                    Column {
                        Text("PDF Scanner", style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold)
                        Text("Scan, konversi, dan olah PDF. Tanpa batas scan.", style = MaterialTheme.typography.bodyMedium)
                    }
                }
                item {
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        MiniCard(Modifier.weight(1f), "📷 Scan Kamera", "Crop & filter otomatis") { startScan("doc") }
                        MiniCard(Modifier.weight(1f), "🪪 Scan KTP/ID", "2 sisi dalam 1 halaman") { startScan("id") }
                    }
                }
                item {
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        MiniCard(Modifier.weight(1f), "🖼️ Foto → PDF", "Banyak foto sekaligus") {
                            enhanceNext = false; imagesPicker.launch("image/*")
                        }
                        MiniCard(Modifier.weight(1f), "✨ Perjelas Foto", "Pertajam + putihkan kertas") {
                            enhanceNext = true; imagesPicker.launch("image/*")
                        }
                    }
                }
                item {
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        MiniCard(Modifier.weight(1f), "📄 Office → PDF", "Word, Excel, PowerPoint") { docPicker.launch(arrayOf("*/*")) }
                        MiniCard(Modifier.weight(1f), "🔗 Gabung PDF", "Satukan beberapa PDF") { showMerge = true }
                    }
                }
                item {
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        MiniCard(Modifier.weight(1f), "🔤 Salin Teks (OCR)", "Dari foto/tangkapan layar") { ocrPicker.launch("image/*") }
                        MiniCard(Modifier.weight(1f), "⚙️ Pengaturan", "Cadangan & server konversi") { showSettings = true }
                    }
                }
                item {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("Riwayat PDF (${visible.size})", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                        OutlinedTextField(
                            value = query,
                            onValueChange = { query = it },
                            label = { Text("Cari nama file") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            item { FolderChip("Semua", filter == null) { filter = null } }
                            item { FolderChip("Utama", filter == "") { filter = "" } }
                            items(folders) { name -> FolderChip("📁 $name", filter == name) { filter = name } }
                            item { OutlinedButton(onClick = { newFolder = true }) { Text("+ Folder") } }
                        }
                    }
                }
                if (visible.isEmpty()) item { Text("Tidak ada PDF di sini.") }
                items(visible, key = { it.absolutePath }) { f ->
                    FileRow(
                        f,
                        folder = Store.folderOf(ctx, f),
                        onOpen = { safe { Store.open(ctx, f) } },
                        onShare = { safe { Store.share(ctx, f) } },
                        onTools = { tool = Tool.Menu(f) },
                        onPrint = { safe { Store.print(ctx, f) } },
                        onSave = { safe { Store.saveToDownloads(ctx, f); say("Disalin ke Download/PDF Scanner") } },
                        onMove = { moving = f },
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

    // ---------------------------------------------------------- Dialog

    ocrText?.let { text ->
        AlertDialog(
            onDismissRequest = { ocrText = null },
            title = { Text("Hasil OCR") },
            text = { Column(Modifier.verticalScroll(rememberScrollState())) { Text(text) } },
            confirmButton = {
                TextButton(onClick = { clipboard.setText(AnnotatedString(text)); say("Teks disalin"); ocrText = null }) { Text("Salin") }
            },
            dismissButton = { TextButton(onClick = { ocrText = null }) { Text("Tutup") } }
        )
    }

    renaming?.let { f ->
        InputDialog("Ganti nama", "Nama file", f.nameWithoutExtension, false, "Simpan", { renaming = null }) { v ->
            if (!Store.rename(ctx, f, v)) say("Nama sudah dipakai / tidak valid")
            refresh()
            renaming = null
        }
    }

    deleting?.let { f ->
        AlertDialog(
            onDismissRequest = { deleting = null },
            title = { Text("Hapus PDF?") },
            text = { Text(f.name) },
            confirmButton = { TextButton(onClick = { f.delete(); refresh(); deleting = null }) { Text("Hapus") } },
            dismissButton = { TextButton(onClick = { deleting = null }) { Text("Batal") } }
        )
    }

    if (newFolder) {
        InputDialog("Folder baru", "Nama folder", "", false, "Buat", { newFolder = false }) { v ->
            if (!Store.createFolder(ctx, v)) say("Folder sudah ada / nama tidak valid")
            refresh()
            newFolder = false
        }
    }

    moving?.let { f ->
        AlertDialog(
            onDismissRequest = { moving = null },
            title = { Text("Pindahkan ke…") },
            text = {
                Column(Modifier.verticalScroll(rememberScrollState())) {
                    TextButton(onClick = { Store.move(ctx, f, ""); refresh(); moving = null }) { Text("Utama") }
                    folders.forEach { name ->
                        TextButton(onClick = { Store.move(ctx, f, name); refresh(); moving = null }) { Text("📁 $name") }
                    }
                }
            },
            confirmButton = {},
            dismissButton = { TextButton(onClick = { moving = null }) { Text("Batal") } }
        )
    }

    if (showMerge) {
        val sel = remember { mutableStateListOf<File>() }
        AlertDialog(
            onDismissRequest = { showMerge = false },
            title = { Text("Gabung PDF (urut sesuai pilihan)") },
            text = {
                Column(Modifier.verticalScroll(rememberScrollState())) {
                    if (all.isEmpty()) Text("Belum ada PDF.")
                    all.forEach { f ->
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Checkbox(
                                checked = f in sel,
                                onCheckedChange = { if (it) sel.add(f) else sel.remove(f) }
                            )
                            Text(
                                (if (f in sel) "${sel.indexOf(f) + 1}. " else "") + f.name,
                                modifier = Modifier.weight(1f),
                                maxLines = 2
                            )
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(
                    enabled = sel.size >= 2,
                    onClick = {
                        val list = sel.toList()
                        showMerge = false
                        task("Menggabungkan ${list.size} PDF…") {
                            val o = Store.newFile(ctx, "Gabungan", outFolder)
                            PdfTools.merge(ctx, list, o)
                            o
                        }
                    }
                ) { Text("Gabung") }
            },
            dismissButton = { TextButton(onClick = { showMerge = false }) { Text("Batal") } }
        )
    }

    if (showSettings) {
        var server by remember { mutableStateOf(Remote.url(ctx)) }
        val tree = remember(treeVersion) { Backup.treeUri(ctx) }
        AlertDialog(
            onDismissRequest = { showSettings = false },
            title = { Text("Pengaturan") },
            text = {
                Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Cadangan otomatis", fontWeight = FontWeight.Bold)
                    Text(
                        if (tree != null) "Folder cadangan sudah dipilih. PDF baru disalin otomatis."
                        else "Pilih folder di Google Drive (atau penyimpanan lain). PDF baru akan disalin otomatis ke sana.",
                        style = MaterialTheme.typography.bodySmall
                    )
                    OutlinedButton(onClick = { treePicker.launch(null) }) { Text("Pilih folder cadangan") }
                    if (tree != null) {
                        OutlinedButton(onClick = {
                            showSettings = false
                            task("Mencadangkan…", msg = { "Cadangan selesai" }) {
                                val n = Backup.run(ctx)
                                if (n < 0) error("Folder cadangan belum dipilih")
                                all.firstOrNull() ?: File(ctx.filesDir, "x")
                            }
                        }) { Text("Cadangkan sekarang") }
                        TextButton(onClick = { Backup.setTree(ctx, null); treeVersion++; showSettings = false }) { Text("Matikan cadangan") }
                    }
                    Text("Server konversi (opsional)", fontWeight = FontWeight.Bold)
                    Text(
                        "Untuk .doc, .xls, .ppt dan hasil Word yang persis. Isi alamat server Gotenberg milik Anda, mis. https://server-anda.com",
                        style = MaterialTheme.typography.bodySmall
                    )
                    OutlinedTextField(value = server, onValueChange = { server = it }, singleLine = true, label = { Text("Alamat server") })
                    Text("Tanda tangan", fontWeight = FontWeight.Bold)
                    OutlinedButton(onClick = { showSettings = false; showSigPad = true }) { Text("Gambar / ubah tanda tangan") }
                }
            },
            confirmButton = { TextButton(onClick = { Remote.setUrl(ctx, server); showSettings = false }) { Text("Simpan") } },
            dismissButton = { TextButton(onClick = { showSettings = false }) { Text("Tutup") } }
        )
    }

    if (showSigPad) {
        SignatureDialog(onDismiss = { showSigPad = false }) { bmp ->
            try {
                File(ctx.filesDir, "signature.png").outputStream().use { bmp.compress(Bitmap.CompressFormat.PNG, 100, it) }
                sigVersion++
                say("Tanda tangan disimpan")
            } catch (e: Exception) {
                say("Gagal menyimpan: ${e.message}")
            }
            showSigPad = false
        }
    }

    tool?.let { t ->
        when (t) {
            is Tool.Menu -> {
                val f = t.f
                val items: List<Pair<String, () -> Unit>> = listOf(
                    "✂️ Ambil / pisah halaman" to { tool = Tool.Input(f, "split") },
                    "📑 Pisah semua halaman" to { tool = null; runTool(f, "splitAll", "") },
                    "🔒 Kunci dengan kata sandi" to { tool = Tool.Input(f, "lock") },
                    "🔓 Buka kunci" to { tool = Tool.Input(f, "unlock") },
                    "🗜️ Kompres" to { tool = Tool.Compress(f) },
                    "🔎 Jadikan bisa dicari (OCR)" to { tool = null; runTool(f, "ocr", "") },
                    "✨ Perjelas / upscale dokumen" to { tool = null; runTool(f, "enhance", "") },
                    "💧 Watermark teks" to { tool = Tool.Input(f, "wm") },
                    "✍️ Tanda tangan" to { tool = Tool.Sign(f) },
                    "🖼️ PDF → Gambar (JPG)" to { tool = null; runTool(f, "images", "") },
                    "📝 PDF → Word (.docx)" to { tool = null; runTool(f, "docx", "") }
                )
                AlertDialog(
                    onDismissRequest = { tool = null },
                    title = { Text(f.name, maxLines = 2) },
                    text = {
                        Column(Modifier.verticalScroll(rememberScrollState())) {
                            items.forEach { (label, action) ->
                                TextButton(onClick = action, modifier = Modifier.fillMaxWidth()) {
                                    Text(label, modifier = Modifier.fillMaxWidth())
                                }
                            }
                        }
                    },
                    confirmButton = {},
                    dismissButton = { TextButton(onClick = { tool = null }) { Text("Tutup") } }
                )
            }
            is Tool.Input -> {
                val f = t.f
                val (title, label, pw) = when (t.kind) {
                    "split" -> Triple("Ambil halaman", "Contoh: 1-3,5", false)
                    "lock" -> Triple("Kunci PDF", "Kata sandi baru", true)
                    "unlock" -> Triple("Buka kunci", "Kata sandi PDF", true)
                    else -> Triple("Watermark", "Teks (huruf Latin)", false)
                }
                InputDialog(title, label, "", pw, "Proses", { tool = null }) { v ->
                    tool = null
                    runTool(f, t.kind, v)
                }
            }
            is Tool.Compress -> {
                val f = t.f
                AlertDialog(
                    onDismissRequest = { tool = null },
                    title = { Text("Kompres PDF") },
                    text = {
                        Column {
                            Text("Halaman diubah menjadi gambar terkompres, jadi teks tidak bisa dipilih lagi (jalankan OCR sesudahnya bila perlu).", style = MaterialTheme.typography.bodySmall)
                            TextButton(onClick = { tool = null; runTool(f, "c1", "") }, modifier = Modifier.fillMaxWidth()) { Text("Ringan (kualitas tinggi)") }
                            TextButton(onClick = { tool = null; runTool(f, "c2", "") }, modifier = Modifier.fillMaxWidth()) { Text("Sedang") }
                            TextButton(onClick = { tool = null; runTool(f, "c3", "") }, modifier = Modifier.fillMaxWidth()) { Text("Maksimal (file paling kecil)") }
                        }
                    },
                    confirmButton = {},
                    dismissButton = { TextButton(onClick = { tool = null }) { Text("Batal") } }
                )
            }
            is Tool.Sign -> {
                val f = t.f
                var pageText by remember { mutableStateOf("1") }
                var pos by remember { mutableStateOf(2) }
                val hasSig = remember(sigVersion) { File(ctx.filesDir, "signature.png").exists() }
                AlertDialog(
                    onDismissRequest = { tool = null },
                    title = { Text("Tanda tangan") },
                    text = {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text(
                                if (hasSig) "Tanda tangan sudah ada." else "Buat tanda tangan terlebih dahulu.",
                                style = MaterialTheme.typography.bodySmall
                            )
                            OutlinedButton(onClick = { showSigPad = true }) { Text(if (hasSig) "Ubah tanda tangan" else "Gambar tanda tangan") }
                            OutlinedTextField(
                                value = pageText,
                                onValueChange = { pageText = it.filter { ch -> ch.isDigit() } },
                                label = { Text("Halaman") },
                                singleLine = true
                            )
                            Text("Posisi", style = MaterialTheme.typography.bodySmall)
                            listOf("Kiri bawah", "Tengah bawah", "Kanan bawah", "Tengah halaman").forEachIndexed { i, s ->
                                Row(
                                    Modifier.fillMaxWidth().clickable { pos = i },
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    RadioButton(selected = pos == i, onClick = { pos = i })
                                    Text(s)
                                }
                            }
                        }
                    },
                    confirmButton = {
                        TextButton(
                            enabled = hasSig,
                            onClick = {
                                tool = null
                                val pg = pageText.toIntOrNull() ?: 1
                                task("Menempelkan tanda tangan…") {
                                    val o = Store.sibling(f, "ttd")
                                    PdfTools.sign(ctx, f, File(ctx.filesDir, "signature.png"), pg, pos, o)
                                    o
                                }
                            }
                        ) { Text("Terapkan") }
                    },
                    dismissButton = { TextButton(onClick = { tool = null }) { Text("Batal") } }
                )
            }
        }
    }
}

// ---------------------------------------------------------------- Komponen

@Composable
fun MiniCard(modifier: Modifier, title: String, sub: String, onClick: () -> Unit) {
    Card(modifier.clickable(onClick = onClick)) {
        Column(Modifier.padding(12.dp).heightIn(min = 56.dp)) {
            Text(title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
            Text(sub, style = MaterialTheme.typography.bodySmall)
        }
    }
}

@Composable
fun FolderChip(label: String, selected: Boolean, onClick: () -> Unit) {
    if (selected) Button(onClick = onClick) { Text(label) }
    else OutlinedButton(onClick = onClick) { Text(label) }
}

@Composable
fun InputDialog(
    title: String,
    label: String,
    initial: String,
    password: Boolean,
    confirm: String,
    onDismiss: () -> Unit,
    onOk: (String) -> Unit
) {
    var v by remember { mutableStateOf(initial) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = {
            OutlinedTextField(
                value = v,
                onValueChange = { v = it },
                label = { Text(label) },
                singleLine = true,
                visualTransformation = if (password) PasswordVisualTransformation() else VisualTransformation.None
            )
        },
        confirmButton = { TextButton(onClick = { onOk(v) }) { Text(confirm) } },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Batal") } }
    )
}

@Composable
fun FileRow(
    f: File,
    folder: String,
    onOpen: () -> Unit,
    onShare: () -> Unit,
    onTools: () -> Unit,
    onPrint: () -> Unit,
    onSave: () -> Unit,
    onMove: () -> Unit,
    onRename: () -> Unit,
    onDelete: () -> Unit
) {
    var menu by remember { mutableStateOf(false) }
    val date = SimpleDateFormat("dd MMM yyyy HH:mm", Locale.getDefault()).format(Date(f.lastModified()))
    val where = if (folder.isEmpty()) "" else " • 📁 $folder"
    Card(Modifier.fillMaxWidth().clickable { onOpen() }) {
        Row(
            Modifier.padding(start = 16.dp, top = 8.dp, bottom = 8.dp, end = 4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(Modifier.weight(1f)) {
                Text(f.name, maxLines = 2, fontWeight = FontWeight.Medium)
                Text("$date • ${fmtSize(f.length())}$where", style = MaterialTheme.typography.bodySmall)
            }
            TextButton(onClick = onTools) { Text("Alat") }
            Box {
                TextButton(onClick = { menu = true }) { Text("⋮") }
                DropdownMenu(expanded = menu, onDismissRequest = { menu = false }) {
                    DropdownMenuItem(text = { Text("Bagikan") }, onClick = { menu = false; onShare() })
                    DropdownMenuItem(text = { Text("Cetak") }, onClick = { menu = false; onPrint() })
                    DropdownMenuItem(text = { Text("Simpan ke Download") }, onClick = { menu = false; onSave() })
                    DropdownMenuItem(text = { Text("Pindahkan ke folder") }, onClick = { menu = false; onMove() })
                    DropdownMenuItem(text = { Text("Ganti nama") }, onClick = { menu = false; onRename() })
                    DropdownMenuItem(text = { Text("Hapus") }, onClick = { menu = false; onDelete() })
                }
            }
        }
    }
}

@Composable
fun SignatureDialog(onDismiss: () -> Unit, onSaved: (Bitmap) -> Unit) {
    val strokes = remember { mutableStateListOf<List<Offset>>() }
    var current by remember { mutableStateOf<List<Offset>>(emptyList()) }
    var size by remember { mutableStateOf(IntSize.Zero) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Tanda tangan") },
        text = {
            Column {
                Text("Goreskan tanda tangan Anda di kotak putih.", style = MaterialTheme.typography.bodySmall)
                Box(
                    Modifier
                        .fillMaxWidth()
                        .height(200.dp)
                        .background(Color.White)
                        .onSizeChanged { size = it }
                        .pointerInput(Unit) {
                            detectDragGestures(
                                onDragStart = { current = listOf(it) },
                                onDrag = { change, _ -> current = current + change.position },
                                onDragEnd = { strokes.add(current); current = emptyList() }
                            )
                        }
                ) {
                    Canvas(Modifier.fillMaxSize()) {
                        for (s in strokes + listOf(current)) {
                            for (i in 1 until s.size) {
                                drawLine(Color.Black, s[i - 1], s[i], strokeWidth = 5f, cap = StrokeCap.Round)
                            }
                        }
                    }
                }
                TextButton(onClick = { strokes.clear(); current = emptyList() }) { Text("Hapus coretan") }
            }
        },
        confirmButton = {
            TextButton(onClick = {
                val all = strokes.toList().filter { it.size > 1 }
                if (all.isEmpty() || size.width < 2 || size.height < 2) return@TextButton
                val bmp = Bitmap.createBitmap(size.width, size.height, Bitmap.Config.ARGB_8888)
                val cv = android.graphics.Canvas(bmp)
                val p = android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG).apply {
                    color = android.graphics.Color.BLACK
                    strokeWidth = 5f
                    style = android.graphics.Paint.Style.STROKE
                    strokeCap = android.graphics.Paint.Cap.ROUND
                }
                var minX = Float.MAX_VALUE; var minY = Float.MAX_VALUE
                var maxX = 0f; var maxY = 0f
                for (s in all) for (i in 1 until s.size) {
                    cv.drawLine(s[i - 1].x, s[i - 1].y, s[i].x, s[i].y, p)
                    for (pt in listOf(s[i - 1], s[i])) {
                        if (pt.x < minX) minX = pt.x
                        if (pt.y < minY) minY = pt.y
                        if (pt.x > maxX) maxX = pt.x
                        if (pt.y > maxY) maxY = pt.y
                    }
                }
                val x0 = (minX - 10f).toInt().coerceIn(0, bmp.width - 1)
                val y0 = (minY - 10f).toInt().coerceIn(0, bmp.height - 1)
                val x1 = (maxX + 10f).toInt().coerceIn(x0 + 1, bmp.width)
                val y1 = (maxY + 10f).toInt().coerceIn(y0 + 1, bmp.height)
                onSaved(Bitmap.createBitmap(bmp, x0, y0, x1 - x0, y1 - y0))
            }) { Text("Simpan") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Batal") } }
    )
}
