package com.example.pdfscanner

import android.app.Activity
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.result.IntentSenderRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.draw.shadow
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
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
import java.util.Locale

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        Prefs.reload(this)
        setContent {
            val sys = isSystemInDarkTheme()
            var mode by remember { mutableStateOf(Prefs.theme(this@MainActivity)) }
            val dark = when (mode) {
                1 -> true
                2 -> false
                else -> sys
            }
            MaterialTheme(colorScheme = if (dark) DarkScheme else LightScheme) {
                App(this@MainActivity, dark, mode) {
                    mode = it
                    Prefs.setTheme(this@MainActivity, it)
                }
            }
        }
    }
}

sealed class Tool {
    class Pick(val key: String) : Tool()
    class Menu(val f: File) : Tool()
    class Split(val f: File) : Tool()
    class Protect(val f: File) : Tool()
    class Input(val f: File, val kind: String) : Tool()
    class Compress(val f: File) : Tool()
    class Edit(val f: File) : Tool()
    class Place(val f: File, val kind: String, val img: Uri? = null) : Tool()
}

@Composable
fun App(activity: Activity, dark: Boolean, themeMode: Int, onTheme: (Int) -> Unit) {
    val ctx = activity
    val scope = rememberCoroutineScope()
    val snack = remember { SnackbarHostState() }
    val clipboard = LocalClipboardManager.current

    var all by remember { mutableStateOf(Store.listAll(ctx)) }
    var folders by remember { mutableStateOf(Store.folders(ctx)) }
    var tab by remember { mutableStateOf(0) }
    var filter by remember { mutableStateOf<String?>(null) } // null = semua, "" = utama
    var query by remember { mutableStateOf("") }
    var busy by remember { mutableStateOf<String?>(null) }
    var ocrText by remember { mutableStateOf<String?>(null) }
    var renaming by remember { mutableStateOf<File?>(null) }
    var deleting by remember { mutableStateOf<File?>(null) }
    var moving by remember { mutableStateOf<File?>(null) }
    var newFolder by remember { mutableStateOf(false) }
    var showMerge by remember { mutableStateOf(false) }
    var tool by remember { mutableStateOf<Tool?>(null) }
    var scanMode by remember { mutableStateOf("doc") }
    var enhanceNext by remember { mutableStateOf(false) }
    var showSigPad by remember { mutableStateOf(false) }
    var sigVersion by remember { mutableStateOf(0) }
    var treeVersion by remember { mutableStateOf(0) }
    var prefTick by remember { mutableStateOf(0) }
    var choice by remember { mutableStateOf("") }
    var serverDialog by remember { mutableStateOf(false) }
    var pendingKey by remember { mutableStateOf("") }
    var editFile by remember { mutableStateOf<File?>(null) }
    val shots = remember { mutableStateListOf<Uri>() }
    var camUri by remember { mutableStateOf<Uri?>(null) }
    var camPurpose by remember { mutableStateOf("doc") }
    var showCamDialog by remember { mutableStateOf(false) }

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
            "xlsx" -> task("Membuat Excel…", msg = { "Excel disimpan di Download/PDF Scanner" }) {
                val tmp = File(ctx.cacheDir, "${f.nameWithoutExtension}.xlsx")
                PdfTools.toXlsx(ctx, f, tmp)
                Store.saveToDownloads(ctx, tmp, Store.XLSX_MIME)
                f
            }
        }
    }

    fun runPlace(f: File, kind: String, text: String, size: Float, page: Int, pos: Int, img: Uri?) {
        when (kind) {
            "text" -> task("Menambah teks…") {
                val o = Store.sibling(f, "teks"); PdfTools.stampText(ctx, f, text, size, page, pos, o); o
            }
            "sign" -> task("Menempelkan tanda tangan…") {
                val bmp = BitmapFactory.decodeFile(File(ctx.filesDir, "signature.png").absolutePath)
                    ?: error("Tanda tangan belum dibuat")
                val o = Store.sibling(f, "ttd"); PdfTools.stampImage(ctx, f, bmp, page, pos, 0.28f, o); o
            }
            "image" -> task("Menempelkan gambar…") {
                val bmp = Converters.loadBitmap(ctx, img!!, 1400)
                val o = Store.sibling(f, "gambar"); PdfTools.stampImage(ctx, f, bmp, page, pos, 0.4f, o); o
            }
        }
    }

    fun startTool(f: File, key: String) {
        when (key) {
            "split" -> tool = Tool.Split(f)
            "protect" -> tool = Tool.Protect(f)
            "compress" -> tool = Tool.Compress(f)
            "edit" -> tool = Tool.Edit(f)
            "wm" -> tool = Tool.Input(f, "wm")
            else -> { tool = null; runTool(f, key, "") }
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

    val pdfPicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            val key = pendingKey
            scope.launch {
                try {
                    val f = withContext(Dispatchers.IO) {
                        val name = Store.displayName(ctx, uri) ?: "Dokumen.pdf"
                        val out = Store.namedFile(ctx, name, "")
                        ctx.contentResolver.openInputStream(uri)!!.use { i -> out.outputStream().use { i.copyTo(it) } }
                        out
                    }
                    refresh()
                    startTool(f, key)
                } catch (e: Exception) {
                    say("Gagal membuka file: ${e.message}")
                }
            }
        }
    }

    val editImagePicker = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri ->
        val f = editFile
        if (uri != null && f != null) tool = Tool.Place(f, "image", uri)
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

    fun finishShots() {
        val list = shots.toList()
        shots.clear()
        showCamDialog = false
        if (list.isEmpty()) return
        val enh = Prefs.camEnhance(ctx)
        if (camPurpose == "id") {
            task("Menyusun KTP/ID…") {
                val out = Store.newFile(ctx, "KTP", outFolder)
                Extra.idCardToPdf(ctx, list, out)
                out
            }
        } else {
            task("Membuat PDF…") {
                val out = Store.newFile(ctx, "Scan", outFolder)
                Converters.imagesToPdf(ctx, list, out, enh)
                out
            }
        }
    }

    val takePicture = rememberLauncherForActivityResult(ActivityResultContracts.TakePicture()) { ok ->
        val u = camUri
        if (ok && u != null) shots.add(u)
        if (shots.isNotEmpty()) {
            if (camPurpose == "id" && shots.size >= 2) finishShots() else showCamDialog = true
        }
    }

    fun shoot() {
        val dir = File(ctx.cacheDir, "cam").apply { mkdirs() }
        val f = File(dir, "shot-${System.currentTimeMillis()}.jpg")
        val u = Store.uri(ctx, f)
        camUri = u
        try {
            takePicture.launch(u)
        } catch (e: Exception) {
            say("Kamera tidak tersedia: ${e.message}")
        }
    }

    fun startManual(purpose: String) {
        camPurpose = purpose
        shots.clear()
        shoot()
    }

    val bgPicker = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri ->
        if (uri != null) {
            scope.launch {
                try {
                    withContext(Dispatchers.IO) {
                        val bmp = Converters.loadBitmap(ctx, uri, 1600)
                        File(ctx.filesDir, "bg.jpg").outputStream().use { bmp.compress(Bitmap.CompressFormat.JPEG, 85, it) }
                    }
                    Prefs.setBg(ctx, 5)
                    prefTick++
                } catch (e: Exception) {
                    say("Gagal memakai foto: ${e.message}")
                }
            }
        }
    }

    fun startScan(mode: String) {
        if (Prefs.camMode(ctx) == 1) { startManual(mode); return }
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

    fun pick(key: String) { pendingKey = key; tool = Tool.Pick(key) }

    // ---------------------------------------------------------- Daftar ubin

    val homeTiles = listOf(
        TileSpec(R.drawable.ic_t_camera, "Scan Kamera", "Crop & Filter", Color(0xFF3B82F6)) { startScan("doc") },
        TileSpec(R.drawable.ic_t_id, "Scan KTP/ID", "2 Sisi, 1 halaman", Color(0xFF22C55E)) { startScan("id") },
        TileSpec(R.drawable.ic_t_photo, "Foto → PDF", "Banyak foto", Color(0xFFF59E0B)) { enhanceNext = false; imagesPicker.launch("image/*") },
        TileSpec(R.drawable.ic_t_office, "Office → PDF", "Word, Excel, PPT", Color(0xFF2563EB)) { docPicker.launch(arrayOf("*/*")) },
        TileSpec(R.drawable.ic_t_merge, "Gabung PDF", "Satukan file", Color(0xFF8B5CF6)) { showMerge = true },
        TileSpec(R.drawable.ic_t_ocr, "Salin Teks", "OCR dari foto", Color(0xFF14B8A6)) { ocrPicker.launch("image/*") }
    )

    val createTiles = listOf(
        TileSpec(R.drawable.ic_t_camera, "Scan Kamera", "Deteksi tepi & crop otomatis", Color(0xFF3B82F6)) { startScan("doc") },
        TileSpec(R.drawable.ic_t_id, "Scan KTP/ID", "Depan-belakang dalam satu halaman", Color(0xFF22C55E)) { startScan("id") },
        TileSpec(R.drawable.ic_t_photo, "Foto → PDF", "Banyak foto sekaligus", Color(0xFFF59E0B)) { enhanceNext = false; imagesPicker.launch("image/*") },
        TileSpec(R.drawable.ic_t_sparkle, "Perjelas Foto", "Pertajam & putihkan kertas", Color(0xFFEC4899)) { enhanceNext = true; imagesPicker.launch("image/*") },
        TileSpec(R.drawable.ic_t_office, "Office → PDF", "Word, Excel, PowerPoint", Color(0xFF2563EB)) { docPicker.launch(arrayOf("*/*")) }
    )
    val convertTiles = listOf(
        TileSpec(R.drawable.ic_t_word, "PDF → Word", "Konversi ke .docx", Color(0xFF2563EB)) { pick("docx") },
        TileSpec(R.drawable.ic_t_excel, "PDF → Excel", "Konversi ke .xlsx", Color(0xFF16A34A)) { pick("xlsx") },
        TileSpec(R.drawable.ic_t_photo, "PDF → Gambar", "Simpan ke Galeri", Color(0xFFF59E0B)) { pick("images") },
        TileSpec(R.drawable.ic_t_ocr, "OCR Foto", "Foto menjadi teks", Color(0xFF14B8A6)) { ocrPicker.launch("image/*") },
        TileSpec(R.drawable.ic_t_search, "PDF Bisa Dicari", "OCR pada hasil scan", Color(0xFF0EA5E9)) { pick("ocr") }
    )
    val editTiles = listOf(
        TileSpec(R.drawable.ic_t_merge, "Gabung PDF", "Satukan beberapa file", Color(0xFF8B5CF6)) { showMerge = true },
        TileSpec(R.drawable.ic_t_split, "Pisah PDF", "Pecah halaman PDF", Color(0xFFEF4444)) { pick("split") },
        TileSpec(R.drawable.ic_t_compress, "Kompres PDF", "Kurangi ukuran file", Color(0xFF14B8A6)) { pick("compress") },
        TileSpec(R.drawable.ic_t_lock, "Proteksi PDF", "Kata sandi dokumen", Color(0xFFF59E0B)) { pick("protect") },
        TileSpec(R.drawable.ic_t_edit, "Edit PDF", "Teks, tanda tangan, gambar", Color(0xFF3B82F6)) { pick("edit") },
        TileSpec(R.drawable.ic_t_drop, "Watermark", "Tulisan transparan", Color(0xFF64748B)) { pick("wm") },
        TileSpec(R.drawable.ic_t_sparkle, "Perjelas PDF", "Upscale dokumen", Color(0xFFEC4899)) { pick("enhance") },
        TileSpec(R.drawable.ic_t_folder, "Riwayat & Folder", "Kelola dokumen", Color(0xFF22C55E)) { tab = 1 }
    )

    val fileRow: @Composable (File) -> Unit = { f ->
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

    // ---------------------------------------------------------- Tampilan utama

    val bgChoice = remember(prefTick) { Prefs.bg(ctx) }
    val bgImage = remember(prefTick) {
        BitmapFactory.decodeFile(File(ctx.filesDir, "bg.jpg").absolutePath)?.asImageBitmap()
    }

    Box(Modifier.fillMaxSize()) {
        if (bgChoice == 5 && bgImage != null) {
            Image(
                bitmap = bgImage,
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
            Box(Modifier.fillMaxSize().background(if (dark) Color(0xB3000000) else Color(0x99FFFFFF)))
        } else {
            val preset = BG_PRESETS[bgChoice.coerceIn(0, BG_PRESETS.size - 1)]
            Box(Modifier.fillMaxSize().background(Brush.verticalGradient(if (dark) preset.dark else preset.light)))
        }
        Surface(
            color = Color.Transparent,
            contentColor = MaterialTheme.colorScheme.onBackground,
            modifier = Modifier.fillMaxSize()
        ) {
        Scaffold(
            containerColor = Color.Transparent,
            snackbarHost = { SnackbarHost(snack) },
            bottomBar = { BottomBar(tab, { tab = it }) { startScan("doc") } }
        ) { pad ->
            Box(Modifier.padding(pad).fillMaxSize()) {
                when (tab) {
                    0 -> LazyColumn(
                        contentPadding = PaddingValues(16.dp),
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        item {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Image(
                                    painterResource(R.drawable.logo_app),
                                    contentDescription = null,
                                    modifier = Modifier.size(68.dp)
                                )
                                Spacer(Modifier.width(12.dp))
                                Column(Modifier.weight(1f)) {
                                    Text(
                                        buildAnnotatedString {
                                            withStyle(SpanStyle(color = MaterialTheme.colorScheme.onSurface)) { append("PDF ") }
                                            withStyle(SpanStyle(color = MaterialTheme.colorScheme.primary)) { append("Scanner") }
                                        },
                                        fontSize = 28.sp,
                                        fontWeight = FontWeight.ExtraBold
                                    )
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Text(
                                            "by Andrian",
                                            fontSize = 15.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                        Spacer(Modifier.width(8.dp))
                                        Box(
                                            Modifier.weight(1f).height(1.dp)
                                                .background(MaterialTheme.colorScheme.onSurface.copy(alpha = 0.15f))
                                        )
                                    }
                                }
                                Spacer(Modifier.width(10.dp))
                                Box(
                                    Modifier.size(48.dp).shadow(6.dp, CircleShape).clip(CircleShape)
                                        .background(MaterialTheme.colorScheme.surface)
                                        .clickable { tab = 3 },
                                    contentAlignment = Alignment.Center
                                ) {
                                    Image(
                                        painterResource(R.drawable.ic_n_gear),
                                        contentDescription = null,
                                        colorFilter = ColorFilter.tint(MaterialTheme.colorScheme.onSurface.copy(alpha = 0.85f)),
                                        modifier = Modifier.size(24.dp)
                                    )
                                }
                            }
                        }
                        item { HeroCard { startScan("doc") } }
                        item { SectionTitle("Fitur Utama", "Lihat Semua") { tab = 2 } }
                        item { TileGrid(homeTiles, 3) }
                        item { SectionTitle("File Terbaru", "Lihat Semua") { tab = 1 } }
                        if (all.isEmpty()) item { Text("Belum ada file. Mulai dengan Scan Sekarang.") }
                        items(all.take(3), key = { it.absolutePath }) { f -> fileRow(f) }
                    }

                    1 -> LazyColumn(
                        contentPadding = PaddingValues(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        item { Text("Daftar File", fontSize = 24.sp, fontWeight = FontWeight.Bold) }
                        item {
                            OutlinedTextField(
                                value = query,
                                onValueChange = { query = it },
                                label = { Text("🔍 Cari nama file") },
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                        item {
                            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                item { FolderChip("Semua", filter == null) { filter = null } }
                                item { FolderChip("Utama", filter == "") { filter = "" } }
                                items(folders) { name -> FolderChip("📁 $name", filter == name) { filter = name } }
                                item { OutlinedButton(onClick = { newFolder = true }) { Text("+ Folder") } }
                            }
                        }
                        if (visible.isEmpty()) item { Text("Tidak ada PDF di sini.") }
                        items(visible, key = { it.absolutePath }) { f -> fileRow(f) }
                    }

                    2 -> LazyColumn(
                        contentPadding = PaddingValues(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        item { Text("Tools", fontSize = 24.sp, fontWeight = FontWeight.Bold) }
                        item { SectionTitle("Buat PDF") }
                        item { TileGrid(createTiles, 2) }
                        item { SectionTitle("Konversi") }
                        item { TileGrid(convertTiles, 2) }
                        item { SectionTitle("Olah PDF") }
                        item { TileGrid(editTiles, 2) }
                    }

                    else -> {
                        val paper = remember(prefTick) { Prefs.paper(ctx) }
                        val quality = remember(prefTick) { Prefs.quality(ctx) }
                        val tree = remember(treeVersion) { Backup.treeUri(ctx) }
                        val server = remember(prefTick) { Remote.url(ctx) }
                        val camMode = remember(prefTick) { Prefs.camMode(ctx) }
                        val camEnh = remember(prefTick) { Prefs.camEnhance(ctx) }
                        val bgSel = remember(prefTick) { Prefs.bg(ctx) }
                        LazyColumn(
                            contentPadding = PaddingValues(16.dp),
                            verticalArrangement = Arrangement.spacedBy(16.dp)
                        ) {
                            item { Text("Pengaturan", fontSize = 24.sp, fontWeight = FontWeight.Bold) }
                            item { ThemeSegment(themeMode) { onTheme(it) } }
                            item {
                                SettingGroup("Tampilan") {
                                    SettingRow("Latar belakang dashboard", (BG_PRESETS.map { it.name } + "Foto sendiri")[bgSel.coerceIn(0, 5)]) { choice = "bg" }
                                }
                            }
                            item {
                                Column {
                                SettingGroup("Kamera") {
                                    SettingRow("Mode kamera", listOf("Scanner Google", "Kamera manual")[camMode]) { choice = "cam" }
                                    SettingRow("Perjelas hasil kamera manual", if (camEnh) "Aktif" else "Mati") {
                                        Prefs.setCamEnhance(ctx, !camEnh); prefTick++
                                    }
                                }
                                Text(
                                    "Layar kamera Scanner Google punya tombol Manual / Auto capture sendiri. Pilih \"Kamera manual\" agar tidak ada auto capture sama sekali.",
                                    fontSize = 12.sp,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.padding(top = 6.dp)
                                )
                                }
                            }
                            item {
                                SettingGroup("Pengaturan PDF") {
                                    SettingRow("Ukuran kertas", listOf("A4", "Letter")[paper]) { choice = "paper" }
                                    SettingRow("Kualitas foto", listOf("Tinggi", "Sedang", "Rendah")[quality]) { choice = "quality" }
                                }
                            }
                            item {
                                SettingGroup("Cadangan (Google Drive, dll.)") {
                                    SettingRow("Folder cadangan", if (tree != null) "Aktif" else "Belum dipilih") {
                                        treePicker.launch(null)
                                    }
                                    if (tree != null) {
                                        SettingRow("Cadangkan sekarang", "") {
                                            task("Mencadangkan…", msg = { "Cadangan selesai" }) {
                                                val n = Backup.run(ctx)
                                                if (n < 0) error("Folder cadangan belum dipilih")
                                                all.firstOrNull() ?: File(ctx.filesDir, "x")
                                            }
                                        }
                                        SettingRow("Matikan cadangan", "") { Backup.setTree(ctx, null); treeVersion++ }
                                    }
                                }
                            }
                            item {
                                SettingGroup("Fitur tambahan") {
                                    SettingRow("Server konversi (.doc/.xls/.ppt)", if (server.isBlank()) "Tidak diatur" else "Aktif") {
                                        serverDialog = true
                                    }
                                    SettingRow("Tanda tangan", "Gambar / ubah") { showSigPad = true }
                                }
                            }
                            item {
                                SettingGroup("Tentang") {
                                    SettingRow("PDF Scanner by Andrian", "v2.3") { }
                                }
                            }
                        }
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
    }
    }

    // ---------------------------------------------------------- Dialog umum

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

    // ---------------------------------------------------------- Dialog pengaturan

    when (choice) {
        "cam" -> ChoiceDialog(
            "Mode kamera",
            listOf("Scanner Google (ada tombol Manual/Auto)", "Kamera manual (tanpa auto capture)"),
            Prefs.camMode(ctx),
            { choice = "" }
        ) { Prefs.setCamMode(ctx, it); prefTick++; choice = "" }
        "bg" -> ChoiceDialog(
            "Latar belakang dashboard",
            BG_PRESETS.map { it.name } + "Foto dari galeri…",
            Prefs.bg(ctx),
            { choice = "" }
        ) { i ->
            choice = ""
            if (i == 5) bgPicker.launch("image/*") else { Prefs.setBg(ctx, i); prefTick++ }
        }
        "theme" -> ChoiceDialog("Tema", listOf("Ikuti sistem", "Gelap", "Terang"), themeMode, { choice = "" }) {
            onTheme(it); choice = ""
        }
        "paper" -> ChoiceDialog("Ukuran kertas", listOf("A4", "Letter"), Prefs.paper(ctx), { choice = "" }) {
            Prefs.setPaper(ctx, it); Prefs.reload(ctx); prefTick++; choice = ""
        }
        "quality" -> ChoiceDialog(
            "Kualitas foto di PDF",
            listOf("Tinggi (file lebih besar)", "Sedang", "Rendah (file kecil)"),
            Prefs.quality(ctx),
            { choice = "" }
        ) {
            Prefs.setQuality(ctx, it); Prefs.reload(ctx); prefTick++; choice = ""
        }
    }

    if (serverDialog) {
        InputDialog(
            "Server konversi",
            "https://server-anda.com (kosongkan untuk mematikan)",
            Remote.url(ctx),
            false,
            "Simpan",
            { serverDialog = false }
        ) { v ->
            Remote.setUrl(ctx, v)
            prefTick++
            serverDialog = false
        }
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

    // ---------------------------------------------------------- Dialog alat PDF

    if (showCamDialog) {
        AlertDialog(
            onDismissRequest = { },
            title = { Text("${shots.size} foto diambil") },
            text = {
                Text(if (camPurpose == "id") "Ambil sisi berikutnya (belakang)." else "Tambah halaman lagi atau selesai dan buat PDF.")
            },
            confirmButton = { TextButton(onClick = { showCamDialog = false; shoot() }) { Text("Tambah foto") } },
            dismissButton = {
                Row {
                    TextButton(onClick = { shots.clear(); showCamDialog = false }) { Text("Batal") }
                    TextButton(onClick = { finishShots() }) { Text("Selesai") }
                }
            }
        )
    }

    tool?.let { t ->
        when (t) {
            is Tool.Pick -> {
                AlertDialog(
                    onDismissRequest = { tool = null },
                    title = { Text("Pilih PDF") },
                    text = {
                        Column(Modifier.verticalScroll(rememberScrollState())) {
                            TextButton(
                                onClick = { pdfPicker.launch(arrayOf("application/pdf")) },
                                modifier = Modifier.fillMaxWidth()
                            ) { Text("📂 Dari penyimpanan…", modifier = Modifier.fillMaxWidth()) }
                            if (all.isEmpty()) Text("Belum ada PDF di aplikasi.")
                            all.forEach { f ->
                                TextButton(onClick = { startTool(f, t.key) }, modifier = Modifier.fillMaxWidth()) {
                                    Text(f.name, maxLines = 2, modifier = Modifier.fillMaxWidth())
                                }
                            }
                        }
                    },
                    confirmButton = {},
                    dismissButton = { TextButton(onClick = { tool = null }) { Text("Batal") } }
                )
            }
            is Tool.Menu -> {
                val f = t.f
                val items: List<Pair<String, String>> = listOf(
                    "✂️ Pisah PDF" to "split",
                    "🔒 Proteksi (kata sandi)" to "protect",
                    "🗜️ Kompres" to "compress",
                    "🔎 Jadikan bisa dicari (OCR)" to "ocr",
                    "✨ Perjelas / upscale" to "enhance",
                    "💧 Watermark" to "wm",
                    "✏️ Edit PDF (teks, TTD, gambar)" to "edit",
                    "🖼️ PDF → Gambar (JPG)" to "images",
                    "📝 PDF → Word (.docx)" to "docx",
                    "📊 PDF → Excel (.xlsx)" to "xlsx"
                )
                AlertDialog(
                    onDismissRequest = { tool = null },
                    title = { Text(f.name, maxLines = 2) },
                    text = {
                        Column(Modifier.verticalScroll(rememberScrollState())) {
                            items.forEach { (label, key) ->
                                TextButton(onClick = { startTool(f, key) }, modifier = Modifier.fillMaxWidth()) {
                                    Text(label, modifier = Modifier.fillMaxWidth())
                                }
                            }
                        }
                    },
                    confirmButton = {},
                    dismissButton = { TextButton(onClick = { tool = null }) { Text("Tutup") } }
                )
            }
            is Tool.Split -> {
                val f = t.f
                AlertDialog(
                    onDismissRequest = { tool = null },
                    title = { Text("Pisah PDF") },
                    text = {
                        Column {
                            TextButton(onClick = { tool = Tool.Input(f, "split") }, modifier = Modifier.fillMaxWidth()) {
                                Text("Ambil halaman tertentu (mis. 1-3,5)", modifier = Modifier.fillMaxWidth())
                            }
                            TextButton(onClick = { tool = null; runTool(f, "splitAll", "") }, modifier = Modifier.fillMaxWidth()) {
                                Text("Pisah semua halaman jadi file sendiri", modifier = Modifier.fillMaxWidth())
                            }
                        }
                    },
                    confirmButton = {},
                    dismissButton = { TextButton(onClick = { tool = null }) { Text("Batal") } }
                )
            }
            is Tool.Protect -> {
                val f = t.f
                AlertDialog(
                    onDismissRequest = { tool = null },
                    title = { Text("Proteksi PDF") },
                    text = {
                        Column {
                            TextButton(onClick = { tool = Tool.Input(f, "lock") }, modifier = Modifier.fillMaxWidth()) {
                                Text("🔒 Kunci dengan kata sandi", modifier = Modifier.fillMaxWidth())
                            }
                            TextButton(onClick = { tool = Tool.Input(f, "unlock") }, modifier = Modifier.fillMaxWidth()) {
                                Text("🔓 Buka kunci", modifier = Modifier.fillMaxWidth())
                            }
                        }
                    },
                    confirmButton = {},
                    dismissButton = { TextButton(onClick = { tool = null }) { Text("Batal") } }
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
                            Text(
                                "Halaman diubah menjadi gambar terkompres, jadi teks tidak bisa dipilih lagi (jalankan OCR sesudahnya bila perlu).",
                                style = MaterialTheme.typography.bodySmall
                            )
                            TextButton(onClick = { tool = null; runTool(f, "c1", "") }, modifier = Modifier.fillMaxWidth()) { Text("Ringan (kualitas tinggi)") }
                            TextButton(onClick = { tool = null; runTool(f, "c2", "") }, modifier = Modifier.fillMaxWidth()) { Text("Sedang") }
                            TextButton(onClick = { tool = null; runTool(f, "c3", "") }, modifier = Modifier.fillMaxWidth()) { Text("Maksimal (file paling kecil)") }
                        }
                    },
                    confirmButton = {},
                    dismissButton = { TextButton(onClick = { tool = null }) { Text("Batal") } }
                )
            }
            is Tool.Edit -> {
                val f = t.f
                AlertDialog(
                    onDismissRequest = { tool = null },
                    title = { Text("Edit PDF") },
                    text = {
                        Column {
                            TextButton(onClick = { tool = Tool.Place(f, "text") }, modifier = Modifier.fillMaxWidth()) {
                                Text("🔤 Tambah teks", modifier = Modifier.fillMaxWidth())
                            }
                            TextButton(onClick = { tool = Tool.Place(f, "sign") }, modifier = Modifier.fillMaxWidth()) {
                                Text("✍️ Tanda tangan", modifier = Modifier.fillMaxWidth())
                            }
                            TextButton(
                                onClick = { editFile = f; tool = null; editImagePicker.launch("image/*") },
                                modifier = Modifier.fillMaxWidth()
                            ) { Text("🖼️ Tambah gambar / logo", modifier = Modifier.fillMaxWidth()) }
                        }
                    },
                    confirmButton = {},
                    dismissButton = { TextButton(onClick = { tool = null }) { Text("Batal") } }
                )
            }
            is Tool.Place -> {
                val f = t.f
                var pageText by remember { mutableStateOf("1") }
                var pos by remember { mutableStateOf(if (t.kind == "text") 4 else 8) }
                var text by remember { mutableStateOf("") }
                var sizeIdx by remember { mutableStateOf(1) }
                val hasSig = remember(sigVersion) { File(ctx.filesDir, "signature.png").exists() }
                AlertDialog(
                    onDismissRequest = { tool = null },
                    title = {
                        Text(
                            when (t.kind) {
                                "text" -> "Tambah teks"
                                "sign" -> "Tanda tangan"
                                else -> "Tambah gambar"
                            }
                        )
                    },
                    text = {
                        Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            if (t.kind == "text") {
                                OutlinedTextField(
                                    value = text,
                                    onValueChange = { text = it },
                                    label = { Text("Teks (huruf Latin)") },
                                    modifier = Modifier.fillMaxWidth()
                                )
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    listOf("Kecil", "Sedang", "Besar").forEachIndexed { i, s ->
                                        RadioButton(selected = sizeIdx == i, onClick = { sizeIdx = i })
                                        Text(s, modifier = Modifier.padding(end = 8.dp))
                                    }
                                }
                            }
                            if (t.kind == "sign") {
                                Text(
                                    if (hasSig) "Tanda tangan sudah ada." else "Buat tanda tangan terlebih dahulu.",
                                    style = MaterialTheme.typography.bodySmall
                                )
                                OutlinedButton(onClick = { showSigPad = true }) {
                                    Text(if (hasSig) "Ubah tanda tangan" else "Gambar tanda tangan")
                                }
                            }
                            OutlinedTextField(
                                value = pageText,
                                onValueChange = { pageText = it.filter { ch -> ch.isDigit() } },
                                label = { Text("Halaman") },
                                singleLine = true
                            )
                            Text("Posisi di halaman", style = MaterialTheme.typography.bodySmall)
                            PositionGrid(pos) { pos = it }
                        }
                    },
                    confirmButton = {
                        TextButton(
                            enabled = when (t.kind) {
                                "text" -> text.isNotBlank()
                                "sign" -> hasSig
                                else -> true
                            },
                            onClick = {
                                tool = null
                                runPlace(f, t.kind, text, listOf(12f, 18f, 28f)[sizeIdx], pageText.toIntOrNull() ?: 1, pos, t.img)
                            }
                        ) { Text("Terapkan") }
                    },
                    dismissButton = { TextButton(onClick = { tool = null }) { Text("Batal") } }
                )
            }
        }
    }
}

// ---------------------------------------------------------------- Tanda tangan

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
                        .clip(RoundedCornerShape(12.dp))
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
