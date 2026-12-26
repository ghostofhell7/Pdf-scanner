package com.example.pdfscanner

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Matrix
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import android.net.Uri
import android.text.Layout
import android.text.SpannableStringBuilder
import android.text.StaticLayout
import android.text.TextPaint
import android.text.style.AbsoluteSizeSpan
import android.text.style.StyleSpan
import android.util.Xml
import androidx.exifinterface.media.ExifInterface
import org.xmlpull.v1.XmlPullParser
import java.io.ByteArrayInputStream
import java.io.File
import java.io.InputStream
import java.math.BigDecimal
import java.math.RoundingMode
import java.util.TreeMap
import java.util.zip.ZipInputStream

// ---------------------------------------------------------------- Penulis halaman PDF

fun makeLayout(
    text: CharSequence,
    paint: TextPaint,
    width: Int,
    align: Layout.Alignment = Layout.Alignment.ALIGN_NORMAL
): StaticLayout =
    StaticLayout.Builder.obtain(text, 0, text.length, paint, width.coerceAtLeast(10))
        .setAlignment(align)
        .setLineSpacing(0f, 1.15f)
        .build()

fun boldPaint(size: Float): TextPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
    textSize = size
    color = Color.BLACK
    typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
}

class PageWriter(
    private val doc: PdfDocument,
    private val pw: Int,
    private val ph: Int,
    val margin: Float = 48f
) {
    private var pageNo = 0
    private var page: PdfDocument.Page? = null
    var y = 0f
    val width: Float get() = pw - 2 * margin
    private val bottom: Float get() = ph - margin
    private val canvas: Canvas get() = page!!.canvas

    init { newPage() }

    private fun newPage() {
        page?.let { doc.finishPage(it) }
        pageNo++
        page = doc.startPage(PdfDocument.PageInfo.Builder(pw, ph, pageNo).create())
        y = margin
    }

    fun ensure(h: Float) {
        if (y + h > bottom) newPage()
    }

    fun finish() {
        page?.let { doc.finishPage(it) }
        page = null
    }

    /** Menggambar teks baris demi baris sehingga paragraf panjang otomatis pindah halaman. */
    fun drawLayout(l: StaticLayout, x: Float) {
        for (i in 0 until l.lineCount) {
            val top = l.getLineTop(i)
            val bot = l.getLineBottom(i)
            val h = (bot - top).toFloat()
            ensure(h)
            canvas.save()
            canvas.translate(x, y - top)
            canvas.clipRect(0f, top.toFloat(), l.width.toFloat(), bot.toFloat())
            l.draw(canvas)
            canvas.restore()
            y += h
        }
    }

    fun drawTable(rows: List<List<String>>, colW: FloatArray, tp: TextPaint, boldFirstRow: Boolean) {
        val pad = 4f
        val border = Paint().apply { style = Paint.Style.STROKE; color = Color.GRAY; strokeWidth = 0.6f }
        val fill = Paint().apply { style = Paint.Style.FILL; color = 0xFFEEEEEE.toInt() }
        val bp = boldPaint(tp.textSize)
        rows.forEachIndexed { ri, r ->
            val header = boldFirstRow && ri == 0
            val layouts = colW.indices.map { c ->
                makeLayout(r.getOrNull(c) ?: "", if (header) bp else tp, (colW[c] - 2 * pad).toInt())
            }
            val h = layouts.maxOf { it.height } + 2 * pad
            ensure(minOf(h, bottom - margin))
            var x = margin
            for (ci in colW.indices) {
                if (header) canvas.drawRect(x, y, x + colW[ci], y + h, fill)
                canvas.drawRect(x, y, x + colW[ci], y + h, border)
                canvas.save()
                canvas.translate(x + pad, y + pad)
                layouts[ci].draw(canvas)
                canvas.restore()
                x += colW[ci]
            }
            y += h
        }
        y += 8f
    }
}

// ---------------------------------------------------------------- Konverter

object Converters {

    // ===== Foto -> PDF =====
    fun imagesToPdf(c: Context, uris: List<Uri>, out: File, enhance: Boolean = false) {
        val doc = PdfDocument()
        uris.forEachIndexed { i, uri ->
            val bmp = loadBitmap(c, uri, Paper.maxPx).let { if (enhance) Enhance.run(it) else it }
            val landscape = bmp.width > bmp.height
            val pw = if (landscape) Paper.h else Paper.w
            val ph = if (landscape) Paper.w else Paper.h
            val page = doc.startPage(PdfDocument.PageInfo.Builder(pw, ph, i + 1).create())
            val m = 24f
            val scale = minOf((pw - 2 * m) / bmp.width, (ph - 2 * m) / bmp.height)
            val w = bmp.width * scale
            val h = bmp.height * scale
            val left = (pw - w) / 2
            val top = (ph - h) / 2
            page.canvas.drawBitmap(bmp, null, RectF(left, top, left + w, top + h), Paint(Paint.FILTER_BITMAP_FLAG))
            doc.finishPage(page)
            bmp.recycle()
        }
        out.outputStream().use { doc.writeTo(it) }
        doc.close()
    }

    fun loadBitmap(c: Context, uri: Uri, max: Int): Bitmap {
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        c.contentResolver.openInputStream(uri)!!.use { BitmapFactory.decodeStream(it, null, bounds) }
        var sample = 1
        while (maxOf(bounds.outWidth, bounds.outHeight) / (sample * 2) >= max) sample *= 2
        val opts = BitmapFactory.Options().apply { inSampleSize = sample }
        var bmp = c.contentResolver.openInputStream(uri)!!.use { BitmapFactory.decodeStream(it, null, opts) }
            ?: error("Gambar tidak bisa dibaca")
        val deg = try {
            c.contentResolver.openInputStream(uri)!!.use { ExifInterface(it).rotationDegrees }
        } catch (e: Exception) { 0 }
        if (deg != 0) {
            val m = Matrix().apply { postRotate(deg.toFloat()) }
            val rotated = Bitmap.createBitmap(bmp, 0, 0, bmp.width, bmp.height, m, true)
            if (rotated !== bmp) bmp.recycle()
            bmp = rotated
        }
        return bmp
    }

    // ===== Word (.docx) -> PDF =====
    class Run(val text: String, val bold: Boolean, val italic: Boolean, val size: Float?)
    class Para(val runs: List<Run>, val align: Int, val heading: Int, val bullet: Boolean)
    sealed interface Block {
        class P(val p: Para) : Block
        class T(val rows: List<List<String>>) : Block
    }

    private fun newParser(data: ByteArray): XmlPullParser =
        Xml.newPullParser().apply { setInput(ByteArrayInputStream(data), "UTF-8") }

    private fun readZipEntries(input: InputStream, wanted: (String) -> Boolean): Map<String, ByteArray> {
        val map = mutableMapOf<String, ByteArray>()
        ZipInputStream(input).use { z ->
            var e = z.nextEntry
            while (e != null) {
                if (wanted(e.name)) map[e.name] = z.readBytes()
                e = z.nextEntry
            }
        }
        return map
    }

    fun parseDocx(input: InputStream): List<Block> {
        val data = readZipEntries(input) { it == "word/document.xml" }["word/document.xml"]
            ?: error("File bukan .docx yang valid")
        val p = newParser(data)
        val blocks = mutableListOf<Block>()
        var tableDepth = 0
        var rows = mutableListOf<List<String>>()
        var cur: MutableList<String>? = null
        var cell = StringBuilder()
        var runs = mutableListOf<Run>()
        var align = 0
        var heading = 0
        var bullet = false
        var bold = false
        var italic = false
        var size: Float? = null
        var inRun = false

        var ev = p.eventType
        while (ev != XmlPullParser.END_DOCUMENT) {
            if (ev == XmlPullParser.START_TAG) {
                when (p.name) {
                    "w:tbl" -> { tableDepth++; if (tableDepth == 1) rows = mutableListOf() }
                    "w:tr" -> if (tableDepth == 1) cur = mutableListOf()
                    "w:tc" -> if (tableDepth == 1) cell = StringBuilder()
                    "w:p" -> { runs = mutableListOf(); align = 0; heading = 0; bullet = false }
                    "w:pStyle" -> {
                        val v = p.getAttributeValue(null, "w:val") ?: ""
                        if (v.startsWith("Heading") || v == "Title") {
                            heading = v.removePrefix("Heading").toIntOrNull() ?: 1
                        }
                    }
                    "w:jc" -> align = when (p.getAttributeValue(null, "w:val")) {
                        "center" -> 1
                        "right", "end" -> 2
                        else -> 0
                    }
                    "w:numPr" -> bullet = true
                    "w:r" -> { inRun = true; bold = false; italic = false; size = null }
                    "w:b" -> if (inRun) bold = p.getAttributeValue(null, "w:val") !in listOf("0", "false")
                    "w:i" -> if (inRun) italic = p.getAttributeValue(null, "w:val") !in listOf("0", "false")
                    "w:sz" -> if (inRun) size = p.getAttributeValue(null, "w:val")?.toFloatOrNull()?.div(2f)
                    "w:t" -> { val t = p.nextText(); if (inRun) runs.add(Run(t, bold, italic, size)) }
                    "w:tab" -> if (inRun) runs.add(Run("    ", bold, italic, size))
                    "w:br" -> if (inRun) runs.add(Run("\n", bold, italic, size))
                }
            } else if (ev == XmlPullParser.END_TAG) {
                when (p.name) {
                    "w:r" -> inRun = false
                    "w:p" -> {
                        if (tableDepth > 0) {
                            if (cell.isNotEmpty()) cell.append("\n")
                            cell.append(runs.joinToString("") { it.text })
                        } else {
                            blocks.add(Block.P(Para(runs, align, heading, bullet)))
                        }
                    }
                    "w:tc" -> if (tableDepth == 1) cur?.add(cell.toString())
                    "w:tr" -> if (tableDepth == 1) cur?.let { rows.add(it) }
                    "w:tbl" -> {
                        if (tableDepth == 1 && rows.isNotEmpty()) blocks.add(Block.T(rows))
                        tableDepth--
                    }
                }
            }
            ev = p.next()
        }
        return blocks
    }

    fun docxToPdf(c: Context, uri: Uri, out: File) {
        val blocks = c.contentResolver.openInputStream(uri)!!.use { parseDocx(it) }
        val doc = PdfDocument()
        val w = PageWriter(doc, Paper.w, Paper.h, 56f)
        val base = TextPaint(Paint.ANTI_ALIAS_FLAG).apply { textSize = 11f; color = Color.BLACK }
        for (b in blocks) {
            when (b) {
                is Block.P -> {
                    val p = b.p
                    val ssb = SpannableStringBuilder()
                    if (p.bullet) ssb.append("•  ")
                    for (r in p.runs) {
                        val s = ssb.length
                        ssb.append(r.text)
                        val e = ssb.length
                        if (e == s) continue
                        val bold = r.bold || p.heading > 0
                        if (bold || r.italic) {
                            val style = when {
                                bold && r.italic -> Typeface.BOLD_ITALIC
                                bold -> Typeface.BOLD
                                else -> Typeface.ITALIC
                            }
                            ssb.setSpan(StyleSpan(style), s, e, 0)
                        }
                        val sz = r.size ?: when (p.heading) {
                            0 -> null
                            1 -> 20f
                            2 -> 16f
                            3 -> 14f
                            else -> 12f
                        }
                        if (sz != null) ssb.setSpan(AbsoluteSizeSpan(sz.toInt(), false), s, e, 0)
                    }
                    if (ssb.isBlank()) {
                        w.ensure(14f)
                        w.y += 14f
                    } else {
                        if (p.heading > 0) w.y += 6f
                        val al = when (p.align) {
                            1 -> Layout.Alignment.ALIGN_CENTER
                            2 -> Layout.Alignment.ALIGN_OPPOSITE
                            else -> Layout.Alignment.ALIGN_NORMAL
                        }
                        w.drawLayout(makeLayout(ssb, base, w.width.toInt(), al), w.margin)
                        w.y += if (p.heading > 0) 8f else 4f
                    }
                }
                is Block.T -> {
                    val cols = b.rows.maxOf { it.size }.coerceAtLeast(1)
                    val widths = FloatArray(cols) { w.width / cols }
                    val tp = TextPaint(Paint.ANTI_ALIAS_FLAG).apply { textSize = 10f; color = Color.BLACK }
                    w.y += 4f
                    w.drawTable(b.rows, widths, tp, false)
                }
            }
        }
        w.finish()
        out.outputStream().use { doc.writeTo(it) }
        doc.close()
    }

    // ===== Excel (.xlsx) -> PDF =====
    private fun colIndex(ref: String): Int {
        var n = 0
        for (ch in ref) {
            if (ch in 'A'..'Z') n = n * 26 + (ch - 'A' + 1) else break
        }
        return n - 1
    }

    private fun fmtNum(v: String): String =
        if (v.isEmpty()) "" else try {
            BigDecimal(v).setScale(2, RoundingMode.HALF_UP).stripTrailingZeros().toPlainString()
        } catch (e: Exception) { v }

    private fun parseSharedStrings(data: ByteArray): List<String> {
        val p = newParser(data)
        val out = mutableListOf<String>()
        val sb = StringBuilder()
        var inPh = false
        var ev = p.eventType
        while (ev != XmlPullParser.END_DOCUMENT) {
            if (ev == XmlPullParser.START_TAG) {
                when (p.name) {
                    "si" -> sb.setLength(0)
                    "rPh" -> inPh = true
                    "t" -> { val t = p.nextText(); if (!inPh) sb.append(t) }
                }
            } else if (ev == XmlPullParser.END_TAG) {
                when (p.name) {
                    "rPh" -> inPh = false
                    "si" -> out.add(sb.toString())
                }
            }
            ev = p.next()
        }
        return out
    }

    private fun parseSheet(data: ByteArray, ss: List<String>): List<List<String>> {
        val p = newParser(data)
        val grid = TreeMap<Int, TreeMap<Int, String>>()
        var rowIdx = 0
        var col = 0
        var type = ""
        var v = ""
        val inline = StringBuilder()
        var maxCol = 0
        var ev = p.eventType
        while (ev != XmlPullParser.END_DOCUMENT) {
            if (ev == XmlPullParser.START_TAG) {
                when (p.name) {
                    "row" -> rowIdx = p.getAttributeValue(null, "r")?.toIntOrNull() ?: (rowIdx + 1)
                    "c" -> {
                        col = colIndex(p.getAttributeValue(null, "r") ?: "A")
                        type = p.getAttributeValue(null, "t") ?: ""
                        v = ""
                        inline.setLength(0)
                    }
                    "v" -> v = p.nextText()
                    "t" -> inline.append(p.nextText())
                }
            } else if (ev == XmlPullParser.END_TAG && p.name == "c") {
                val text = when (type) {
                    "s" -> ss.getOrNull(v.toIntOrNull() ?: -1) ?: ""
                    "inlineStr" -> inline.toString()
                    "b" -> if (v == "1") "TRUE" else "FALSE"
                    else -> if (inline.isNotEmpty()) inline.toString() else fmtNum(v)
                }
                if (text.isNotEmpty() && col >= 0) {
                    grid.getOrPut(rowIdx) { TreeMap() }[col] = text
                    if (col > maxCol) maxCol = col
                }
            }
            ev = p.next()
        }
        return grid.values.map { r -> List(maxCol + 1) { c -> r[c] ?: "" } }
    }

    fun parseXlsx(input: InputStream): List<Pair<String, List<List<String>>>> {
        val files = readZipEntries(input) {
            it == "xl/sharedStrings.xml" || it == "xl/workbook.xml" ||
                (it.startsWith("xl/worksheets/sheet") && it.endsWith(".xml"))
        }
        val ss = files["xl/sharedStrings.xml"]?.let { parseSharedStrings(it) } ?: emptyList()
        val names = mutableListOf<String>()
        files["xl/workbook.xml"]?.let { d ->
            val p = newParser(d)
            var ev = p.eventType
            while (ev != XmlPullParser.END_DOCUMENT) {
                if (ev == XmlPullParser.START_TAG && p.name == "sheet") {
                    names.add(p.getAttributeValue(null, "name") ?: "Sheet")
                }
                ev = p.next()
            }
        }
        val sheetFiles = files.keys.filter { it.startsWith("xl/worksheets/sheet") }
            .sortedBy { Regex("\\d+").find(it)?.value?.toIntOrNull() ?: 0 }
        if (sheetFiles.isEmpty()) error("File bukan .xlsx yang valid")
        return sheetFiles.mapIndexed { i, f ->
            (names.getOrNull(i) ?: "Sheet ${i + 1}") to parseSheet(files[f]!!, ss)
        }
    }

    fun xlsxToPdf(c: Context, uri: Uri, out: File) {
        val sheets = c.contentResolver.openInputStream(uri)!!.use { parseXlsx(it) }
        val doc = PdfDocument()
        var any = false
        for ((name, allRows) in sheets) {
            if (allRows.isEmpty()) continue
            any = true
            val rows = allRows.take(3000)
            val cols = rows.maxOf { it.size }
            val landscape = cols > 5
            val w = if (landscape) PageWriter(doc, Paper.h, Paper.w, 32f) else PageWriter(doc, Paper.w, Paper.h, 32f)
            val tp = TextPaint(Paint.ANTI_ALIAS_FLAG).apply { textSize = 9f; color = Color.BLACK }
            if (sheets.size > 1) {
                w.drawLayout(makeLayout(name, boldPaint(12f), w.width.toInt()), w.margin)
                w.y += 6f
            }
            val sample = rows.take(300)
            val widths = FloatArray(cols) { ci ->
                val m = sample.maxOf { r -> (r.getOrNull(ci) ?: "").lines().maxOf { it.length } }
                (m * 4.8f + 10f).coerceIn(28f, 220f)
            }
            val total = widths.sum()
            if (total > w.width) {
                val s = w.width / total
                for (i in widths.indices) widths[i] = widths[i] * s
            }
            w.drawTable(rows, widths, tp, true)
            w.finish()
        }
        if (!any) error("File Excel kosong")
        out.outputStream().use { doc.writeTo(it) }
        doc.close()
    }
}
