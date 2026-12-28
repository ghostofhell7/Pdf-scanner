package com.example.pdfscanner

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.pdf.PdfDocument
import android.graphics.pdf.PdfRenderer
import android.net.Uri
import android.os.ParcelFileDescriptor
import android.text.TextPaint
import android.util.Xml
import androidx.documentfile.provider.DocumentFile
import com.google.android.gms.tasks.Tasks
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.text.TextRecognition
import com.google.mlkit.vision.text.TextRecognizer
import com.google.mlkit.vision.text.latin.TextRecognizerOptions
import com.tom_roush.pdfbox.android.PDFBoxResourceLoader
import com.tom_roush.pdfbox.io.MemoryUsageSetting
import com.tom_roush.pdfbox.multipdf.PDFMergerUtility
import com.tom_roush.pdfbox.pdmodel.PDDocument
import com.tom_roush.pdfbox.pdmodel.PDPage
import com.tom_roush.pdfbox.pdmodel.PDPageContentStream
import com.tom_roush.pdfbox.pdmodel.common.PDRectangle
import com.tom_roush.pdfbox.pdmodel.encryption.AccessPermission
import com.tom_roush.pdfbox.pdmodel.encryption.StandardProtectionPolicy
import com.tom_roush.pdfbox.pdmodel.font.PDType1Font
import com.tom_roush.pdfbox.pdmodel.graphics.image.JPEGFactory
import com.tom_roush.pdfbox.pdmodel.graphics.image.LosslessFactory
import com.tom_roush.pdfbox.pdmodel.graphics.state.PDExtendedGraphicsState
import com.tom_roush.pdfbox.pdmodel.graphics.state.RenderingMode
import com.tom_roush.pdfbox.text.PDFTextStripper
import com.tom_roush.pdfbox.util.Matrix
import org.xmlpull.v1.XmlPullParser
import java.io.ByteArrayInputStream
import java.io.File
import java.net.HttpURLConnection
import java.net.URL
import java.util.zip.ZipEntry
import java.util.zip.ZipInputStream
import java.util.zip.ZipOutputStream
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.sqrt

// ================================================================ Alat PDF

object PdfTools {
    private fun init(c: Context) = PDFBoxResourceLoader.init(c.applicationContext)

    /** Hanya huruf Latin yang aman untuk font bawaan PDF. */
    fun latin(s: String) = s.filter { it.code in 32..126 || it.code in 160..255 }

    fun parseRanges(spec: String, total: Int): List<Int> {
        val r = linkedSetOf<Int>()
        for (part in spec.split(',')) {
            val p = part.trim()
            if (p.isEmpty()) continue
            if ('-' in p) {
                val a = p.substringBefore('-').trim().toIntOrNull() ?: 1
                val b = p.substringAfter('-').trim().toIntOrNull() ?: total
                for (i in a..b) if (i in 1..total) r.add(i)
            } else {
                p.toIntOrNull()?.let { if (it in 1..total) r.add(it) }
            }
        }
        if (r.isEmpty()) error("Rentang halaman tidak valid (contoh: 1-3,5)")
        return r.toList()
    }

    fun merge(c: Context, files: List<File>, out: File) {
        init(c)
        val m = PDFMergerUtility()
        m.setDestinationFileName(out.absolutePath)
        files.forEach { m.addSource(it) }
        m.mergeDocuments(MemoryUsageSetting.setupMainMemoryOnly())
    }

    fun extractPages(c: Context, src: File, spec: String, out: File) {
        init(c)
        PDDocument.load(src).use { s ->
            val pages = parseRanges(spec, s.numberOfPages)
            PDDocument().use { d ->
                pages.forEach { d.importPage(s.getPage(it - 1)) }
                d.save(out)
            }
        }
    }

    /** Setiap halaman menjadi file sendiri. Mengembalikan file terakhir. */
    fun splitAll(c: Context, src: File): File {
        init(c)
        var last = src
        PDDocument.load(src).use { s ->
            for (i in 0 until s.numberOfPages) {
                val o = Store.sibling(src, "hal${i + 1}")
                PDDocument().use { d ->
                    d.importPage(s.getPage(i))
                    d.save(o)
                }
                last = o
            }
        }
        return last
    }

    fun lock(c: Context, src: File, password: String, out: File) {
        init(c)
        if (password.isBlank()) error("Kata sandi kosong")
        PDDocument.load(src).use { d ->
            val spp = StandardProtectionPolicy(password, password, AccessPermission())
            spp.setEncryptionKeyLength(128)
            d.protect(spp)
            d.save(out)
        }
    }

    fun unlock(c: Context, src: File, password: String, out: File) {
        init(c)
        PDDocument.load(src, password).use { d ->
            d.setAllSecurityToBeRemoved(true)
            d.save(out)
        }
    }

    fun watermark(c: Context, src: File, text: String, out: File) {
        init(c)
        val safe = latin(text).trim()
        if (safe.isEmpty()) error("Teks watermark kosong (gunakan huruf Latin)")
        val font = PDType1Font.HELVETICA_BOLD
        PDDocument.load(src).use { d ->
            for (page in d.pages) {
                val box = page.mediaBox
                val bw = box.width
                val bh = box.height
                val diag = sqrt((bw * bw + bh * bh).toDouble()).toFloat()
                val w1 = font.getStringWidth(safe) / 1000f
                val size = (diag * 0.6f / w1).coerceIn(14f, 90f)
                val tw = w1 * size
                val angle = atan2(bh.toDouble(), bw.toDouble())
                val cx = box.lowerLeftX + bw / 2
                val cy = box.lowerLeftY + bh / 2
                val x = cx - (cos(angle) * tw / 2).toFloat()
                val y = cy - (sin(angle) * tw / 2).toFloat()
                val cs = PDPageContentStream(d, page, PDPageContentStream.AppendMode.APPEND, true, true)
                try {
                    val gs = PDExtendedGraphicsState()
                    gs.setNonStrokingAlphaConstant(0.25f)
                    cs.setGraphicsStateParameters(gs)
                    cs.setNonStrokingColor(120, 120, 120)
                    cs.beginText()
                    cs.setFont(font, size)
                    cs.setTextMatrix(Matrix.getRotateInstance(angle, x, y))
                    cs.showText(safe)
                    cs.endText()
                } finally {
                    cs.close()
                }
            }
            d.save(out)
        }
    }

    /** pos 0..8: baris atas/tengah/bawah x kolom kiri/tengah/kanan. Mengembalikan (x, y bawah-kiri). */
    private fun place(box: PDRectangle, w: Float, h: Float, pos: Int): Pair<Float, Float> {
        val m = 36f
        val col = pos % 3
        val row = pos / 3
        val x = when (col) {
            0 -> box.lowerLeftX + m
            1 -> box.lowerLeftX + (box.width - w) / 2
            else -> box.upperRightX - m - w
        }
        val y = when (row) {
            0 -> box.upperRightY - m - h
            1 -> box.lowerLeftY + (box.height - h) / 2
            else -> box.lowerLeftY + m
        }
        return Pair(x, y)
    }

    fun stampText(c: Context, src: File, text: String, size: Float, pageNo: Int, pos: Int, out: File) {
        init(c)
        val lines = text.lines().map { latin(it).trim() }.filter { it.isNotEmpty() }
        if (lines.isEmpty()) error("Teks kosong (gunakan huruf Latin)")
        val font = PDType1Font.HELVETICA
        PDDocument.load(src).use { d ->
            val page = d.getPage((pageNo - 1).coerceIn(0, d.numberOfPages - 1))
            val box = page.mediaBox
            val w = lines.maxOf { font.getStringWidth(it) / 1000f * size }
            val h = lines.size * size * 1.2f
            val (x, y) = place(box, w, h, pos)
            val cs = PDPageContentStream(d, page, PDPageContentStream.AppendMode.APPEND, true, true)
            try {
                cs.beginText()
                cs.setFont(font, size)
                cs.setNonStrokingColor(0, 0, 0)
                cs.newLineAtOffset(x, y + h - size)
                lines.forEachIndexed { i, l ->
                    if (i > 0) cs.newLineAtOffset(0f, -size * 1.2f)
                    cs.showText(l)
                }
                cs.endText()
            } finally {
                cs.close()
            }
            d.save(out)
        }
    }

    /** Tempel gambar (tanda tangan, logo, foto) pada halaman. widthFrac = lebar gambar / lebar halaman. */
    fun stampImage(c: Context, src: File, bmp: Bitmap, pageNo: Int, pos: Int, widthFrac: Float, out: File) {
        init(c)
        PDDocument.load(src).use { d ->
            val page = d.getPage((pageNo - 1).coerceIn(0, d.numberOfPages - 1))
            val box = page.mediaBox
            val img = LosslessFactory.createFromImage(d, bmp)
            val w = box.width * widthFrac
            val h = w * bmp.height / bmp.width
            val (x, y) = place(box, w, h, pos)
            val cs = PDPageContentStream(d, page, PDPageContentStream.AppendMode.APPEND, true, true)
            try {
                cs.drawImage(img, x, y, w, h)
            } finally {
                cs.close()
            }
            d.save(out)
        }
    }

    // ---------------------------------------------------------- Render halaman PDF

    fun renderPages(src: File, scale: Float, each: (Int, Bitmap, Float, Float) -> Unit) {
        val pfd = ParcelFileDescriptor.open(src, ParcelFileDescriptor.MODE_READ_ONLY)
        val r = PdfRenderer(pfd)
        try {
            for (i in 0 until r.pageCount) {
                val p = r.openPage(i)
                try {
                    val w = (p.width * scale).toInt().coerceAtLeast(1)
                    val h = (p.height * scale).toInt().coerceAtLeast(1)
                    val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
                    bmp.eraseColor(Color.WHITE)
                    p.render(bmp, null, null, PdfRenderer.Page.RENDER_MODE_FOR_PRINT)
                    each(i, bmp, p.width.toFloat(), p.height.toFloat())
                    bmp.recycle()
                } finally {
                    p.close()
                }
            }
        } finally {
            r.close()
            pfd.close()
        }
    }

    fun toImages(c: Context, src: File) {
        renderPages(src, 2.0f) { i, bmp, _, _ ->
            Store.saveImage(c, bmp, "${src.nameWithoutExtension}-${i + 1}")
        }
    }

    private fun invisibleText(cs: PDPageContentStream, rec: TextRecognizer, bmp: Bitmap, wPt: Float, hPt: Float) {
        val result = Tasks.await(rec.process(InputImage.fromBitmap(bmp, 0)))
        val sx = wPt / bmp.width
        val sy = hPt / bmp.height
        val font = PDType1Font.HELVETICA
        for (block in result.textBlocks) {
            for (line in block.lines) {
                val box = line.boundingBox ?: continue
                val t = latin(line.text).trim()
                if (t.isEmpty()) continue
                val w1 = font.getStringWidth(t) / 1000f
                if (w1 <= 0f) continue
                val size = (box.width() * sx / w1).coerceIn(2f, 80f)
                cs.beginText()
                cs.setRenderingMode(RenderingMode.NEITHER)
                cs.setFont(font, size)
                cs.newLineAtOffset(box.left * sx, hPt - box.bottom * sy)
                cs.showText(t)
                cs.endText()
            }
        }
    }

    /**
     * Bangun ulang PDF dari gambar halaman. Dipakai untuk: kompres (scale/quality kecil),
     * PDF bisa dicari (ocr = true) dan perjelas dokumen (enhance = true).
     */
    fun rebuild(c: Context, src: File, out: File, scale: Float, quality: Float, ocr: Boolean, enhance: Boolean) {
        init(c)
        val rec = if (ocr) TextRecognition.getClient(TextRecognizerOptions.DEFAULT_OPTIONS) else null
        val dst = PDDocument()
        try {
            renderPages(src, scale) { _, bmpIn, wPt, hPt ->
                val bmp = if (enhance) Enhance.run(bmpIn) else bmpIn
                val page = PDPage(PDRectangle(wPt, hPt))
                dst.addPage(page)
                val img = JPEGFactory.createFromImage(dst, bmp, quality)
                val cs = PDPageContentStream(dst, page)
                try {
                    cs.drawImage(img, 0f, 0f, wPt, hPt)
                    if (rec != null) invisibleText(cs, rec, bmp, wPt, hPt)
                } finally {
                    cs.close()
                }
                if (bmp !== bmpIn) bmp.recycle()
            }
            dst.save(out)
        } finally {
            rec?.close()
            dst.close()
        }
    }

    // ---------------------------------------------------------- PDF -> Word

    private fun esc(s: String) = s
        .replace(Regex("[\\u0000-\\u0008\\u000B\\u000C\\u000E-\\u001F]"), "")
        .replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;")

    fun toDocx(c: Context, src: File, out: File) {
        init(c)
        val texts = mutableListOf<String>()
        PDDocument.load(src).use { d ->
            val st = PDFTextStripper()
            for (i in 1..d.numberOfPages) {
                st.setStartPage(i)
                st.setEndPage(i)
                texts.add(st.getText(d))
            }
        }
        if (texts.any { it.isBlank() }) {
            val rec = TextRecognition.getClient(TextRecognizerOptions.DEFAULT_OPTIONS)
            try {
                renderPages(src, 2.5f) { i, bmp, _, _ ->
                    if (texts[i].isBlank()) {
                        texts[i] = Tasks.await(rec.process(InputImage.fromBitmap(bmp, 0))).text
                    }
                }
            } finally {
                rec.close()
            }
        }
        val xml = StringBuilder()
        xml.append("<?xml version=\"1.0\" encoding=\"UTF-8\" standalone=\"yes\"?>")
        xml.append("<w:document xmlns:w=\"http://schemas.openxmlformats.org/wordprocessingml/2006/main\"><w:body>")
        texts.forEachIndexed { i, t ->
            t.lines().forEach { line ->
                xml.append("<w:p><w:r><w:t xml:space=\"preserve\">").append(esc(line)).append("</w:t></w:r></w:p>")
            }
            if (i < texts.size - 1) xml.append("<w:p><w:r><w:br w:type=\"page\"/></w:r></w:p>")
        }
        xml.append("</w:body></w:document>")
        val types = "<?xml version=\"1.0\" encoding=\"UTF-8\"?><Types xmlns=\"http://schemas.openxmlformats.org/package/2006/content-types\">" +
            "<Default Extension=\"rels\" ContentType=\"application/vnd.openxmlformats-package.relationships+xml\"/>" +
            "<Default Extension=\"xml\" ContentType=\"application/xml\"/>" +
            "<Override PartName=\"/word/document.xml\" ContentType=\"application/vnd.openxmlformats-officedocument.wordprocessingml.document.main+xml\"/></Types>"
        val rels = "<?xml version=\"1.0\" encoding=\"UTF-8\"?><Relationships xmlns=\"http://schemas.openxmlformats.org/package/2006/relationships\">" +
            "<Relationship Id=\"rId1\" Type=\"http://schemas.openxmlformats.org/officeDocument/2006/relationships/officeDocument\" Target=\"word/document.xml\"/></Relationships>"
        ZipOutputStream(out.outputStream()).use { z ->
            fun put(name: String, data: String) {
                z.putNextEntry(ZipEntry(name))
                z.write(data.toByteArray(Charsets.UTF_8))
                z.closeEntry()
            }
            put("[Content_Types].xml", types)
            put("_rels/.rels", rels)
            put("word/document.xml", xml.toString())
        }
    }
    // ---------------------------------------------------------- PDF -> Excel

    private fun colName(i: Int): String {
        var n = i
        var s = ""
        while (true) {
            s = ('A' + n % 26) + s
            n = n / 26 - 1
            if (n < 0) break
        }
        return s
    }

    /** Setiap baris teks dipecah ke kolom pada spasi ganda/tab. Cocok untuk PDF berisi tabel. */
    fun toXlsx(c: Context, src: File, out: File) {
        init(c)
        val texts = mutableListOf<String>()
        PDDocument.load(src).use { d ->
            val st = PDFTextStripper()
            st.setSortByPosition(true)
            for (i in 1..d.numberOfPages) {
                st.setStartPage(i)
                st.setEndPage(i)
                texts.add(st.getText(d))
            }
        }
        if (texts.any { it.isBlank() }) {
            val rec = TextRecognition.getClient(TextRecognizerOptions.DEFAULT_OPTIONS)
            try {
                renderPages(src, 2.5f) { i, bmp, _, _ ->
                    if (texts[i].isBlank()) {
                        texts[i] = Tasks.await(rec.process(InputImage.fromBitmap(bmp, 0))).text
                    }
                }
            } finally {
                rec.close()
            }
        }
        val num = Regex("-?(0|[1-9]\\d{0,14})(\\.\\d+)?")
        val sb = StringBuilder()
        sb.append("<?xml version=\"1.0\" encoding=\"UTF-8\" standalone=\"yes\"?>")
        sb.append("<worksheet xmlns=\"http://schemas.openxmlformats.org/spreadsheetml/2006/main\"><sheetData>")
        var r = 0
        for (t in texts) {
            for (line in t.lines()) {
                if (line.isBlank()) continue
                r++
                sb.append("<row r=\"$r\">")
                line.trim().split(Regex("\\s{2,}|\\t+")).forEachIndexed { ci, v ->
                    val ref = colName(ci) + r
                    if (num.matches(v)) {
                        sb.append("<c r=\"$ref\"><v>$v</v></c>")
                    } else {
                        sb.append("<c r=\"$ref\" t=\"inlineStr\"><is><t xml:space=\"preserve\">").append(esc(v)).append("</t></is></c>")
                    }
                }
                sb.append("</row>")
            }
        }
        sb.append("</sheetData></worksheet>")
        val types = "<?xml version=\"1.0\" encoding=\"UTF-8\"?><Types xmlns=\"http://schemas.openxmlformats.org/package/2006/content-types\">" +
            "<Default Extension=\"rels\" ContentType=\"application/vnd.openxmlformats-package.relationships+xml\"/>" +
            "<Default Extension=\"xml\" ContentType=\"application/xml\"/>" +
            "<Override PartName=\"/xl/workbook.xml\" ContentType=\"application/vnd.openxmlformats-officedocument.spreadsheetml.sheet.main+xml\"/>" +
            "<Override PartName=\"/xl/worksheets/sheet1.xml\" ContentType=\"application/vnd.openxmlformats-officedocument.spreadsheetml.worksheet+xml\"/></Types>"
        val rels = "<?xml version=\"1.0\" encoding=\"UTF-8\"?><Relationships xmlns=\"http://schemas.openxmlformats.org/package/2006/relationships\">" +
            "<Relationship Id=\"rId1\" Type=\"http://schemas.openxmlformats.org/officeDocument/2006/relationships/officeDocument\" Target=\"xl/workbook.xml\"/></Relationships>"
        val wb = "<?xml version=\"1.0\" encoding=\"UTF-8\"?><workbook xmlns=\"http://schemas.openxmlformats.org/spreadsheetml/2006/main\" xmlns:r=\"http://schemas.openxmlformats.org/officeDocument/2006/relationships\">" +
            "<sheets><sheet name=\"Sheet1\" sheetId=\"1\" r:id=\"rId1\"/></sheets></workbook>"
        val wbRels = "<?xml version=\"1.0\" encoding=\"UTF-8\"?><Relationships xmlns=\"http://schemas.openxmlformats.org/package/2006/relationships\">" +
            "<Relationship Id=\"rId1\" Type=\"http://schemas.openxmlformats.org/officeDocument/2006/relationships/worksheet\" Target=\"worksheets/sheet1.xml\"/></Relationships>"
        ZipOutputStream(out.outputStream()).use { z ->
            fun put(name: String, data: String) {
                z.putNextEntry(ZipEntry(name))
                z.write(data.toByteArray(Charsets.UTF_8))
                z.closeEntry()
            }
            put("[Content_Types].xml", types)
            put("_rels/.rels", rels)
            put("xl/workbook.xml", wb)
            put("xl/_rels/workbook.xml.rels", wbRels)
            put("xl/worksheets/sheet1.xml", sb.toString())
        }
    }
}

// ================================================================ Perjelas dokumen

object Enhance {
    /** Perbesar bila kecil, putihkan kertas (auto-levels), lalu pertajam (unsharp mask). */
    fun run(src: Bitmap): Bitmap {
        var bmp = src
        val maxEdge = maxOf(bmp.width, bmp.height)
        if (maxEdge < 1800) {
            val f = minOf(2f, 2400f / maxEdge)
            bmp = Bitmap.createScaledBitmap(bmp, (bmp.width * f).toInt(), (bmp.height * f).toInt(), true)
        }
        val w = bmp.width
        val h = bmp.height
        val px = IntArray(w * h)
        bmp.getPixels(px, 0, w, 0, 0, w, h)
        if (bmp !== src) bmp.recycle()

        val hist = IntArray(256)
        for (p in px) {
            val l = (((p shr 16) and 255) * 299 + ((p shr 8) and 255) * 587 + (p and 255) * 114) / 1000
            hist[l]++
        }
        val total = px.size
        var acc = 0
        var lo = 0
        for (i in 0..255) { acc += hist[i]; if (acc >= total * 0.01) { lo = i; break } }
        acc = 0
        var hi = 255
        for (i in 0..255) { acc += hist[i]; if (acc >= total * 0.55) { hi = i; break } }
        if (hi - lo < 40) { lo = 0; hi = 255 }
        val scale = 255f / (hi - lo)

        for (shift in intArrayOf(16, 8, 0)) {
            val ch = IntArray(total)
            for (i in 0 until total) {
                val v = (((px[i] shr shift) and 255) - lo) * scale
                ch[i] = v.toInt().coerceIn(0, 255)
            }
            val blur = boxBlur(ch, w, h, 2)
            for (i in 0 until total) {
                val v = (ch[i] + 1.2f * (ch[i] - blur[i])).toInt().coerceIn(0, 255)
                px[i] = (px[i] and (255 shl shift).inv()) or (v shl shift)
            }
        }
        for (i in 0 until total) px[i] = px[i] or (0xFF shl 24)
        return Bitmap.createBitmap(px, w, h, Bitmap.Config.ARGB_8888)
    }

    private fun boxBlur(src: IntArray, w: Int, h: Int, r: Int): IntArray {
        val tmp = IntArray(src.size)
        val out = IntArray(src.size)
        val div = 2 * r + 1
        for (y in 0 until h) {
            val row = y * w
            var sum = 0
            for (x in -r..r) sum += src[row + x.coerceIn(0, w - 1)]
            for (x in 0 until w) {
                tmp[row + x] = sum / div
                val add = (x + r + 1).coerceAtMost(w - 1)
                val sub = (x - r).coerceAtLeast(0)
                sum += src[row + add] - src[row + sub]
            }
        }
        for (x in 0 until w) {
            var sum = 0
            for (y in -r..r) sum += tmp[y.coerceIn(0, h - 1) * w + x]
            for (y in 0 until h) {
                out[y * w + x] = sum / div
                val add = (y + r + 1).coerceAtMost(h - 1)
                val sub = (y - r).coerceAtLeast(0)
                sum += tmp[add * w + x] - tmp[sub * w + x]
            }
        }
        return out
    }
}

// ================================================================ Cadangan (Google Drive dll.)

object Backup {
    private fun prefs(c: Context) = c.getSharedPreferences("settings", Context.MODE_PRIVATE)

    fun treeUri(c: Context): Uri? = prefs(c).getString("backup_tree", null)?.let { Uri.parse(it) }
    fun setTree(c: Context, uri: Uri?) {
        prefs(c).edit().putString("backup_tree", uri?.toString()).putStringSet("backed", emptySet()).apply()
    }
    fun configured(c: Context) = treeUri(c) != null

    /** Salin PDF yang belum tercadang. Mengembalikan jumlah file, atau -1 bila folder belum dipilih. */
    fun run(c: Context): Int {
        val tree = treeUri(c) ?: return -1
        val root = DocumentFile.fromTreeUri(c, tree) ?: return -1
        val base = Store.dir(c)
        val done = HashSet(prefs(c).getStringSet("backed", emptySet()) ?: emptySet())
        var n = 0
        for (f in Store.listAll(c)) {
            val key = "${f.relativeTo(base).path}|${f.lastModified()}"
            if (key in done) continue
            val folder = Store.folderOf(c, f)
            val target = if (folder.isEmpty()) root else (root.findFile(folder) ?: root.createDirectory(folder) ?: root)
            target.findFile(f.name)?.delete()
            val doc = target.createFile("application/pdf", f.name) ?: continue
            c.contentResolver.openOutputStream(doc.uri)?.use { o -> f.inputStream().use { it.copyTo(o) } }
            done.add(key)
            n++
        }
        prefs(c).edit().putStringSet("backed", done).apply()
        return n
    }
}

// ================================================================ Server konversi (opsional)

object Remote {
    private fun prefs(c: Context) = c.getSharedPreferences("settings", Context.MODE_PRIVATE)
    fun url(c: Context): String = prefs(c).getString("server", "") ?: ""
    fun setUrl(c: Context, v: String) = prefs(c).edit().putString("server", v.trim()).apply()

    /** Kirim dokumen ke server Gotenberg (LibreOffice) dan terima PDF. */
    fun convert(c: Context, uri: Uri, name: String, out: File) {
        val base = url(c).trim().trimEnd('/')
        if (base.isEmpty()) error("Alamat server konversi belum diisi")
        val boundary = "----pdfscanner${System.currentTimeMillis()}"
        val safeName = name.replace(Regex("[^A-Za-z0-9._-]"), "_")
        val conn = URL("$base/forms/libreoffice/convert").openConnection() as HttpURLConnection
        conn.requestMethod = "POST"
        conn.doOutput = true
        conn.connectTimeout = 30000
        conn.readTimeout = 180000
        conn.setRequestProperty("Content-Type", "multipart/form-data; boundary=$boundary")
        conn.outputStream.use { o ->
            o.write("--$boundary\r\nContent-Disposition: form-data; name=\"files\"; filename=\"$safeName\"\r\nContent-Type: application/octet-stream\r\n\r\n".toByteArray())
            c.contentResolver.openInputStream(uri)!!.use { it.copyTo(o) }
            o.write("\r\n--$boundary--\r\n".toByteArray())
        }
        if (conn.responseCode !in 200..299) error("Server menjawab ${conn.responseCode}")
        conn.inputStream.use { i -> out.outputStream().use { i.copyTo(it) } }
    }
}

// ================================================================ KTP/ID, PowerPoint, Office

object Extra {
    /** Dua sisi kartu (depan, belakang) di satu halaman A4. */
    fun idCardToPdf(c: Context, uris: List<Uri>, out: File) {
        val doc = PdfDocument()
        val page = doc.startPage(PdfDocument.PageInfo.Builder(Paper.w, Paper.h, 1).create())
        val canvas = page.canvas
        val border = Paint().apply { style = Paint.Style.STROKE; color = Color.LTGRAY; strokeWidth = 0.8f }
        val cardW = 340f
        var y = 80f
        for (u in uris.take(2)) {
            var bmp = Converters.loadBitmap(c, u, 1800)
            if (bmp.height > bmp.width) {
                val m = android.graphics.Matrix().apply { postRotate(90f) }
                bmp = Bitmap.createBitmap(bmp, 0, 0, bmp.width, bmp.height, m, true)
            }
            val h = cardW * bmp.height / bmp.width
            val x = (Paper.w - cardW) / 2
            val r = RectF(x, y, x + cardW, y + h)
            canvas.drawBitmap(bmp, null, r, Paint(Paint.FILTER_BITMAP_FLAG))
            canvas.drawRect(r, border)
            y += h + 40f
            bmp.recycle()
        }
        doc.finishPage(page)
        out.outputStream().use { doc.writeTo(it) }
        doc.close()
    }

    private fun slideParagraphs(data: ByteArray): List<String> {
        val p = Xml.newPullParser()
        p.setInput(ByteArrayInputStream(data), "UTF-8")
        val out = mutableListOf<String>()
        val sb = StringBuilder()
        var ev = p.eventType
        while (ev != XmlPullParser.END_DOCUMENT) {
            if (ev == XmlPullParser.START_TAG) {
                when (p.name) {
                    "a:p" -> sb.setLength(0)
                    "a:t" -> sb.append(p.nextText())
                    "a:br" -> sb.append("\n")
                }
            } else if (ev == XmlPullParser.END_TAG && p.name == "a:p") {
                val t = sb.toString().trim()
                if (t.isNotEmpty()) out.add(t)
            }
            ev = p.next()
        }
        return out
    }

    /** PowerPoint sederhana: teks tiap slide menjadi satu halaman. */
    fun pptxToPdf(c: Context, uri: Uri, out: File) {
        val files = mutableMapOf<String, ByteArray>()
        ZipInputStream(c.contentResolver.openInputStream(uri)!!).use { z ->
            var e = z.nextEntry
            while (e != null) {
                if (e.name.startsWith("ppt/slides/slide") && e.name.endsWith(".xml")) files[e.name] = z.readBytes()
                e = z.nextEntry
            }
        }
        if (files.isEmpty()) error("File bukan .pptx yang valid")
        val names = files.keys.sortedBy {
            Regex("\\d+").find(it.substringAfterLast('/'))?.value?.toIntOrNull() ?: 0
        }
        val doc = PdfDocument()
        val body = TextPaint(Paint.ANTI_ALIAS_FLAG).apply { textSize = 18f; color = Color.BLACK }
        val title = boldPaint(28f)
        for (n in names) {
            val paras = slideParagraphs(files[n]!!)
            val w = PageWriter(doc, 960, 540, 48f)
            paras.forEachIndexed { i, t ->
                val l = makeLayout(t, if (i == 0) title else body, w.width.toInt())
                w.drawLayout(l, w.margin)
                w.y += if (i == 0) 16f else 8f
            }
            w.finish()
        }
        out.outputStream().use { doc.writeTo(it) }
        doc.close()
    }

    val OFFICE_EXTS = setOf("docx", "doc", "xlsx", "xls", "pptx", "ppt", "odt", "ods", "odp", "rtf")

    /** Pakai server konversi bila diisi; selain itu konverter bawaan (docx/xlsx/pptx). */
    fun convertOffice(c: Context, uri: Uri, name: String, out: File) {
        val ext = name.substringAfterLast('.', "").lowercase()
        if (Remote.url(c).isNotBlank()) {
            try {
                Remote.convert(c, uri, name, out)
                return
            } catch (e: Exception) {
                if (ext !in setOf("docx", "xlsx", "pptx")) throw e
            }
        }
        when (ext) {
            "docx" -> Converters.docxToPdf(c, uri, out)
            "xlsx" -> Converters.xlsxToPdf(c, uri, out)
            "pptx" -> pptxToPdf(c, uri, out)
            else -> error("Format .$ext butuh server konversi (Pengaturan). Atau simpan ulang sebagai .docx/.xlsx/.pptx")
        }
    }
}


// ================================================================ Pengaturan

object Paper {
    var w = 595
    var h = 842
    var maxPx = 2200
}

object Prefs {
    private fun p(c: Context) = c.getSharedPreferences("settings", Context.MODE_PRIVATE)
    fun theme6(c: Context) = p(c).getInt("theme6", 0)
    fun setTheme6(c: Context, v: Int) = p(c).edit().putInt("theme6", v).apply()
    fun paper(c: Context) = p(c).getInt("paper", 0)
    fun setPaper(c: Context, v: Int) = p(c).edit().putInt("paper", v).apply()
    fun quality(c: Context) = p(c).getInt("quality", 0)
    fun setQuality(c: Context, v: Int) = p(c).edit().putInt("quality", v).apply()

    fun camMode(c: Context) = p(c).getInt("cam", 0)
    fun setCamMode(c: Context, v: Int) = p(c).edit().putInt("cam", v).apply()
    fun camEnhance(c: Context) = p(c).getBoolean("camEnh", true)
    fun setCamEnhance(c: Context, v: Boolean) = p(c).edit().putBoolean("camEnh", v).apply()
    fun bg(c: Context) = p(c).getInt("bg", 0)
    fun setBg(c: Context, v: Int) = p(c).edit().putInt("bg", v).apply()

    fun reload(c: Context) {
        if (paper(c) == 1) { Paper.w = 612; Paper.h = 792 } else { Paper.w = 595; Paper.h = 842 }
        Paper.maxPx = when (quality(c)) { 1 -> 1600; 2 -> 1100; else -> 2200 }
    }
}
