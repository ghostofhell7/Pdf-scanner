// DIHASILKAN OTOMATIS oleh tools/icons_spec.py. Jangan edit manual.
package com.example.pdfscanner

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.vector.PathParser
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/** role: 1 = ink (warna tema), 2 = accent (warna fitur), 3 = putih */
class IconLayer(val d: String, val role: Int, val stroke: Boolean, val sw: Float, val alpha: Float, val grad: Boolean)

class IconDef(val accent: Color, val layers: List<IconLayer>)

/** Komponen ikon duotone vektor: tajam di semua resolusi, warna mengikuti tema. */
@Composable
fun DuoIcon(def: IconDef, ink: Color, accent: Color, modifier: Modifier = Modifier, size: Dp = 48.dp) {
    val paths = remember(def) { def.layers.map { PathParser().parsePathString(it.d).toPath() } }
    Canvas(modifier.size(size)) {
        val sc = this.size.width / 48f
        scale(sc, sc, pivot = Offset.Zero) {
            def.layers.forEachIndexed { i, l ->
                val base = when (l.role) {
                    1 -> ink
                    2 -> accent
                    else -> Color.White
                }
                val col = base.copy(alpha = base.alpha * l.alpha)
                if (l.stroke) {
                    drawPath(paths[i], col, style = Stroke(width = l.sw, cap = StrokeCap.Round, join = StrokeJoin.Round))
                } else if (l.grad && l.role == 2) {
                    val top = lerp(accent, Color.White, 0.35f).copy(alpha = l.alpha)
                    drawPath(paths[i], Brush.verticalGradient(listOf(top, accent.copy(alpha = l.alpha)), startY = 0f, endY = 48f))
                } else {
                    drawPath(paths[i], col)
                }
            }
        }
    }
}

object AppIcons {

    val camera = IconDef(Color(0xFF4C8DFF), listOf(
        IconLayer("M13 15 H35 A7 7 0 0 1 42 22 V33 A7 7 0 0 1 35 40 H13 A7 7 0 0 1 6 33 V22 A7 7 0 0 1 13 15 Z", 2, false, 0f, 0.2f, true),
        IconLayer("M13 15 H35 A7 7 0 0 1 42 22 V33 A7 7 0 0 1 35 40 H13 A7 7 0 0 1 6 33 V22 A7 7 0 0 1 13 15 Z", 1, true, 2.2f, 1.0f, false),
        IconLayer("M17 15 L19.2 10.5 H28.8 L31 15", 1, true, 2.2f, 1.0f, false),
        IconLayer("M15.8 27.5 A8.2 8.2 0 1 0 32.2 27.5 A8.2 8.2 0 1 0 15.8 27.5 Z", 1, true, 2.2f, 1.0f, false),
        IconLayer("M19.3 27.5 A4.7 4.7 0 1 0 28.7 27.5 A4.7 4.7 0 1 0 19.3 27.5 Z", 2, false, 0f, 1f, true),
        IconLayer("M21 25.8 A1.3 1.3 0 1 0 23.6 25.8 A1.3 1.3 0 1 0 21 25.8 Z", 3, false, 0f, 0.85f, false),
        IconLayer("M34.3 20.5 A1.7 1.7 0 1 0 37.7 20.5 A1.7 1.7 0 1 0 34.3 20.5 Z", 2, false, 0f, 1.0f, false)
    ))

    val id = IconDef(Color(0xFF22C55E), listOf(
        IconLayer("M11 10 H37 A6 6 0 0 1 43 16 V32 A6 6 0 0 1 37 38 H11 A6 6 0 0 1 5 32 V16 A6 6 0 0 1 11 10 Z", 2, false, 0f, 0.2f, true),
        IconLayer("M11 10 H37 A6 6 0 0 1 43 16 V32 A6 6 0 0 1 37 38 H11 A6 6 0 0 1 5 32 V16 A6 6 0 0 1 11 10 Z", 1, true, 2.2f, 1.0f, false),
        IconLayer("M12.5 21 A4 4 0 1 0 20.5 21 A4 4 0 1 0 12.5 21 Z", 2, false, 0f, 1.0f, false),
        IconLayer("M9.5 32.5 A7 5.5 0 0 1 23.5 32.5", 2, true, 2.4f, 1.0f, false),
        IconLayer("M27.5 20 L37 20", 1, true, 2.2f, 1.0f, false),
        IconLayer("M27.5 26 L37 26", 1, true, 2.2f, 1.0f, false),
        IconLayer("M27.5 32 L33.5 32", 1, true, 2.2f, 0.6f, false)
    ))

    val photoPdf = IconDef(Color(0xFFF59E0B), listOf(
        IconLayer("M10 8 H31 A5 5 0 0 1 36 13 V29 A5 5 0 0 1 31 34 H10 A5 5 0 0 1 5 29 V13 A5 5 0 0 1 10 8 Z", 2, false, 0f, 0.2f, true),
        IconLayer("M10 8 H31 A5 5 0 0 1 36 13 V29 A5 5 0 0 1 31 34 H10 A5 5 0 0 1 5 29 V13 A5 5 0 0 1 10 8 Z", 1, true, 2.2f, 1.0f, false),
        IconLayer("M11.2 16.5 A2.8 2.8 0 1 0 16.8 16.5 A2.8 2.8 0 1 0 11.2 16.5 Z", 2, false, 0f, 1.0f, false),
        IconLayer("M8.5 29.5 L16 21.5 L21.5 27 L26 22.5 L32.5 29.5", 2, true, 2.4f, 1.0f, false),
        IconLayer("M26.5 34.5 A9.5 9.5 0 1 0 45.5 34.5 A9.5 9.5 0 1 0 26.5 34.5 Z", 2, false, 0f, 1f, true),
        IconLayer("M31.5 34.5 H40 M36.8 31 L40.3 34.5 L36.8 38", 3, true, 2.2f, 1.0f, false)
    ))

    val image = IconDef(Color(0xFFF97316), listOf(
        IconLayer("M11 8 H37 A6 6 0 0 1 43 14 V34 A6 6 0 0 1 37 40 H11 A6 6 0 0 1 5 34 V14 A6 6 0 0 1 11 8 Z", 2, false, 0f, 0.2f, true),
        IconLayer("M11 8 H37 A6 6 0 0 1 43 14 V34 A6 6 0 0 1 37 40 H11 A6 6 0 0 1 5 34 V14 A6 6 0 0 1 11 8 Z", 1, true, 2.2f, 1.0f, false),
        IconLayer("M11.8 18 A3.2 3.2 0 1 0 18.2 18 A3.2 3.2 0 1 0 11.8 18 Z", 2, false, 0f, 1.0f, false),
        IconLayer("M7.5 35 L17 25 L24 32 L30 26 L40.5 36", 2, true, 2.6f, 1.0f, false)
    ))

    val office = IconDef(Color(0xFF3B82F6), listOf(
        IconLayer("M13 5 H29 L39 15 V40 A3 3 0 0 1 36 43 H13 A3 3 0 0 1 10 40 V8 A3 3 0 0 1 13 5 Z", 2, false, 0f, 0.2f, true),
        IconLayer("M13 5 H29 L39 15 V40 A3 3 0 0 1 36 43 H13 A3 3 0 0 1 10 40 V8 A3 3 0 0 1 13 5 Z", 1, true, 2.2f, 1.0f, false),
        IconLayer("M29 5 V13 A2 2 0 0 0 31 15 H39", 1, true, 2.2f, 1.0f, false),
        IconLayer("M15 20 L26 20", 1, true, 2.2f, 1.0f, false),
        IconLayer("M15 28 L16.8 35 L18.8 30.5 L20.8 35 L22.6 28", 2, true, 2.0f, 1.0f, false),
        IconLayer("M24.3 28 L30.3 35 M30.3 28 L24.3 35", 2, true, 2.0f, 1.0f, false),
        IconLayer("M32.5 35 V28 H34.8 A2.1 2.1 0 0 1 34.8 32.2 H32.5", 2, true, 2.0f, 1.0f, false)
    ))

    val word = IconDef(Color(0xFF2B7CD3), listOf(
        IconLayer("M13 5 H29 L39 15 V40 A3 3 0 0 1 36 43 H13 A3 3 0 0 1 10 40 V8 A3 3 0 0 1 13 5 Z", 2, false, 0f, 0.2f, true),
        IconLayer("M13 5 H29 L39 15 V40 A3 3 0 0 1 36 43 H13 A3 3 0 0 1 10 40 V8 A3 3 0 0 1 13 5 Z", 1, true, 2.2f, 1.0f, false),
        IconLayer("M29 5 V13 A2 2 0 0 0 31 15 H39", 1, true, 2.2f, 1.0f, false),
        IconLayer("M17 24 L20.5 37 L24.5 29 L28.5 37 L32 24", 2, true, 3.0f, 1.0f, false)
    ))

    val excel = IconDef(Color(0xFF1FA463), listOf(
        IconLayer("M13 5 H29 L39 15 V40 A3 3 0 0 1 36 43 H13 A3 3 0 0 1 10 40 V8 A3 3 0 0 1 13 5 Z", 2, false, 0f, 0.2f, true),
        IconLayer("M13 5 H29 L39 15 V40 A3 3 0 0 1 36 43 H13 A3 3 0 0 1 10 40 V8 A3 3 0 0 1 13 5 Z", 1, true, 2.2f, 1.0f, false),
        IconLayer("M29 5 V13 A2 2 0 0 0 31 15 H39", 1, true, 2.2f, 1.0f, false),
        IconLayer("M18 24 L31 37 M31 24 L18 37", 2, true, 3.0f, 1.0f, false)
    ))

    val merge = IconDef(Color(0xFF8B5CF6), listOf(
        IconLayer("M10 7 H24 A5 5 0 0 1 29 12 V32 A5 5 0 0 1 24 37 H10 A5 5 0 0 1 5 32 V12 A5 5 0 0 1 10 7 Z", 1, true, 2.2f, 0.5f, false),
        IconLayer("M22 13 H36 A5 5 0 0 1 41 18 V38 A5 5 0 0 1 36 43 H22 A5 5 0 0 1 17 38 V18 A5 5 0 0 1 22 13 Z", 2, false, 0f, 0.2f, true),
        IconLayer("M22 13 H36 A5 5 0 0 1 41 18 V38 A5 5 0 0 1 36 43 H22 A5 5 0 0 1 17 38 V18 A5 5 0 0 1 22 13 Z", 1, true, 2.2f, 1.0f, false),
        IconLayer("M23 24 L35 24", 1, true, 2.2f, 1.0f, false),
        IconLayer("M23 30 L31 30", 1, true, 2.2f, 0.6f, false),
        IconLayer("M29 38 A8 8 0 1 0 45 38 A8 8 0 1 0 29 38 Z", 2, false, 0f, 1f, true),
        IconLayer("M37 34 V42 M33 38 H41", 3, true, 2.4f, 1.0f, false)
    ))

    val ocr = IconDef(Color(0xFF06B6D4), listOf(
        IconLayer("M6 15 V9 A3 3 0 0 1 9 6 H15 M33 6 H39 A3 3 0 0 1 42 9 V15 M42 33 V39 A3 3 0 0 1 39 42 H33 M15 42 H9 A3 3 0 0 1 6 39 V33", 1, true, 2.4f, 1.0f, false),
        IconLayer("M16 17 H32 M24 17 V31", 2, true, 3.0f, 1.0f, false),
        IconLayer("M17 37 L31 37", 1, true, 2.2f, 0.55f, false)
    ))

    val search = IconDef(Color(0xFF0EA5E9), listOf(
        IconLayer("M13 5 H29 L39 15 V40 A3 3 0 0 1 36 43 H13 A3 3 0 0 1 10 40 V8 A3 3 0 0 1 13 5 Z", 2, false, 0f, 0.2f, true),
        IconLayer("M13 5 H29 L39 15 V40 A3 3 0 0 1 36 43 H13 A3 3 0 0 1 10 40 V8 A3 3 0 0 1 13 5 Z", 1, true, 2.2f, 1.0f, false),
        IconLayer("M29 5 V13 A2 2 0 0 0 31 15 H39", 1, true, 2.2f, 1.0f, false),
        IconLayer("M15 19 L24 19", 1, true, 2.2f, 0.6f, false),
        IconLayer("M16.5 28.5 A6 6 0 1 0 28.5 28.5 A6 6 0 1 0 16.5 28.5 Z", 2, true, 2.6f, 1.0f, false),
        IconLayer("M27 33 L32.5 38.5", 2, true, 3.0f, 1.0f, false)
    ))

    val folder = IconDef(Color(0xFFF5B93B), listOf(
        IconLayer("M5 14 A3 3 0 0 1 8 11 H18 L22.5 15.5 H40 A3 3 0 0 1 43 18.5 V37 A3 3 0 0 1 40 40 H8 A3 3 0 0 1 5 37 Z", 2, false, 0f, 0.25f, false),
        IconLayer("M5 14 A3 3 0 0 1 8 11 H18 L22.5 15.5 H40 A3 3 0 0 1 43 18.5 V37 A3 3 0 0 1 40 40 H8 A3 3 0 0 1 5 37 Z", 1, true, 2.2f, 1.0f, false),
        IconLayer("M5 22 A3 3 0 0 1 8 19 H40 A3 3 0 0 1 43 22 V37 A3 3 0 0 1 40 40 H8 A3 3 0 0 1 5 37 Z", 2, false, 0f, 1f, true),
        IconLayer("M9 23.2 H39", 3, true, 1.4f, 0.35f, false)
    ))

    val edit = IconDef(Color(0xFF6D7CFF), listOf(
        IconLayer("M13 5 H29 L39 15 V40 A3 3 0 0 1 36 43 H13 A3 3 0 0 1 10 40 V8 A3 3 0 0 1 13 5 Z", 2, false, 0f, 0.2f, true),
        IconLayer("M13 5 H29 L39 15 V40 A3 3 0 0 1 36 43 H13 A3 3 0 0 1 10 40 V8 A3 3 0 0 1 13 5 Z", 1, true, 2.2f, 1.0f, false),
        IconLayer("M29 5 V13 A2 2 0 0 0 31 15 H39", 1, true, 2.2f, 1.0f, false),
        IconLayer("M15 20 L24 20", 1, true, 2.2f, 1.0f, false),
        IconLayer("M15 26 L21 26", 1, true, 2.2f, 0.6f, false),
        IconLayer("M24.5 41.5 L32.07 39.17 L44.12 27.12 L38.88 21.88 L26.83 33.93 Z", 2, false, 0f, 1.0f, false),
        IconLayer("M24.5 41.5 L32.07 39.17 L44.12 27.12 L38.88 21.88 L26.83 33.93 Z", 2, true, 1.6f, 1.0f, false)
    ))

    val compress = IconDef(Color(0xFF14B8A6), listOf(
        IconLayer("M13 5 H29 L39 15 V40 A3 3 0 0 1 36 43 H13 A3 3 0 0 1 10 40 V8 A3 3 0 0 1 13 5 Z", 2, false, 0f, 0.2f, true),
        IconLayer("M13 5 H29 L39 15 V40 A3 3 0 0 1 36 43 H13 A3 3 0 0 1 10 40 V8 A3 3 0 0 1 13 5 Z", 1, true, 2.2f, 1.0f, false),
        IconLayer("M29 5 V13 A2 2 0 0 0 31 15 H39", 1, true, 2.2f, 1.0f, false),
        IconLayer("M24.5 17 V24 M21 21 L24.5 24.5 L28 21", 2, true, 2.4f, 1.0f, false),
        IconLayer("M24.5 40 V33 M21 36 L24.5 32.5 L28 36", 2, true, 2.4f, 1.0f, false),
        IconLayer("M19 28.5 L30 28.5", 1, true, 2.2f, 1.0f, false)
    ))

    val split = IconDef(Color(0xFFF43F5E), listOf(
        IconLayer("M10 8 A3 3 0 0 1 13 5 H21.5 V43 H13 A3 3 0 0 1 10 40 Z", 2, false, 0f, 0.2f, true),
        IconLayer("M10 8 A3 3 0 0 1 13 5 H21.5 V43 H13 A3 3 0 0 1 10 40 Z", 1, true, 2.2f, 1.0f, false),
        IconLayer("M27.5 5 H29 L39 15 V40 A3 3 0 0 1 36 43 H27.5 Z", 2, false, 0f, 0.2f, true),
        IconLayer("M27.5 5 H29 L39 15 V40 A3 3 0 0 1 36 43 H27.5 Z", 1, true, 2.2f, 1.0f, false),
        IconLayer("M29 5 V13 A2 2 0 0 0 31 15 H39", 1, true, 2.2f, 1.0f, false),
        IconLayer("M24.5 5 V9 M24.5 15 V19 M24.5 25 V29 M24.5 35 V39", 2, true, 2.6f, 1.0f, false)
    ))

    val protect = IconDef(Color(0xFFEAB308), listOf(
        IconLayer("M24 5 L38 10 V22 C38 31 32 38 24 43 C16 38 10 31 10 22 V10 Z", 2, false, 0f, 0.2f, true),
        IconLayer("M24 5 L38 10 V22 C38 31 32 38 24 43 C16 38 10 31 10 22 V10 Z", 1, true, 2.2f, 1.0f, false),
        IconLayer("M20.7 22 H27.3 A2.2 2.2 0 0 1 29.5 24.2 V29.3 A2.2 2.2 0 0 1 27.3 31.5 H20.7 A2.2 2.2 0 0 1 18.5 29.3 V24.2 A2.2 2.2 0 0 1 20.7 22 Z", 2, false, 0f, 1f, true),
        IconLayer("M21 22 V19.5 A3 3 0 0 1 27 19.5 V22", 2, true, 2.2f, 1.0f, false),
        IconLayer("M22.6 26.5 A1.4 1.4 0 1 0 25.4 26.5 A1.4 1.4 0 1 0 22.6 26.5 Z", 3, false, 0f, 1.0f, false)
    ))

    val share = IconDef(Color(0xFF38BDF8), listOf(
        IconLayer("M16.5 21.5 L31.5 13.5 M16.5 26.5 L31.5 34.5", 1, true, 2.4f, 1.0f, false),
        IconLayer("M30.6 11 A5.4 5.4 0 1 0 41.4 11 A5.4 5.4 0 1 0 30.6 11 Z", 2, false, 0f, 1f, true),
        IconLayer("M6.6 24 A5.4 5.4 0 1 0 17.4 24 A5.4 5.4 0 1 0 6.6 24 Z", 2, false, 0f, 1f, true),
        IconLayer("M30.6 37 A5.4 5.4 0 1 0 41.4 37 A5.4 5.4 0 1 0 30.6 37 Z", 2, false, 0f, 1f, true)
    ))

    val settings = IconDef(Color(0xFF94A3B8), listOf(
        IconLayer("M20.59 9.8 L21.47 5.17 L26.53 5.17 L27.41 9.8 L31.63 11.55 L35.53 8.9 L39.1 12.47 L36.45 16.37 L38.2 20.59 L42.83 21.47 L42.83 26.53 L38.2 27.41 L36.45 31.63 L39.1 35.53 L35.53 39.1 L31.63 36.45 L27.41 38.2 L26.53 42.83 L21.47 42.83 L20.59 38.2 L16.37 36.45 L12.47 39.1 L8.9 35.53 L11.55 31.63 L9.8 27.41 L5.17 26.53 L5.17 21.47 L9.8 20.59 L11.55 16.37 L8.9 12.47 L12.47 8.9 L16.37 11.55 Z", 2, false, 0f, 0.22f, true),
        IconLayer("M20.59 9.8 L21.47 5.17 L26.53 5.17 L27.41 9.8 L31.63 11.55 L35.53 8.9 L39.1 12.47 L36.45 16.37 L38.2 20.59 L42.83 21.47 L42.83 26.53 L38.2 27.41 L36.45 31.63 L39.1 35.53 L35.53 39.1 L31.63 36.45 L27.41 38.2 L26.53 42.83 L21.47 42.83 L20.59 38.2 L16.37 36.45 L12.47 39.1 L8.9 35.53 L11.55 31.63 L9.8 27.41 L5.17 26.53 L5.17 21.47 L9.8 20.59 L11.55 16.37 L8.9 12.47 L12.47 8.9 L16.37 11.55 Z", 1, true, 2.2f, 1.0f, false),
        IconLayer("M17.8 24 A6.2 6.2 0 1 0 30.2 24 A6.2 6.2 0 1 0 17.8 24 Z", 2, true, 2.6f, 1.0f, false)
    ))

    val history = IconDef(Color(0xFFA78BFA), listOf(
        IconLayer("M9.6 17.5 A15.5 15.5 0 1 1 8.6 25", 1, true, 2.5f, 1.0f, false),
        IconLayer("M9 10.5 V18 H16.5", 1, true, 2.5f, 1.0f, false),
        IconLayer("M24 15 V24.5 L30.5 28.5", 2, true, 2.6f, 1.0f, false),
        IconLayer("M22.5 24.5 A1.5 1.5 0 1 0 25.5 24.5 A1.5 1.5 0 1 0 22.5 24.5 Z", 2, false, 0f, 1.0f, false)
    ))

    val print = IconDef(Color(0xFF64A3FF), listOf(
        IconLayer("M16.5 6 H31.5 A2.5 2.5 0 0 1 34 8.5 V16.5 A2.5 2.5 0 0 1 31.5 19 H16.5 A2.5 2.5 0 0 1 14 16.5 V8.5 A2.5 2.5 0 0 1 16.5 6 Z", 1, true, 2.2f, 1.0f, false),
        IconLayer("M11 18 H37 A5 5 0 0 1 42 23 V30 A5 5 0 0 1 37 35 H11 A5 5 0 0 1 6 30 V23 A5 5 0 0 1 11 18 Z", 2, false, 0f, 0.22f, true),
        IconLayer("M11 18 H37 A5 5 0 0 1 42 23 V30 A5 5 0 0 1 37 35 H11 A5 5 0 0 1 6 30 V23 A5 5 0 0 1 11 18 Z", 1, true, 2.2f, 1.0f, false),
        IconLayer("M16.5 28 H31.5 A2.5 2.5 0 0 1 34 30.5 V39.5 A2.5 2.5 0 0 1 31.5 42 H16.5 A2.5 2.5 0 0 1 14 39.5 V30.5 A2.5 2.5 0 0 1 16.5 28 Z", 1, false, 0f, 0.16f, false),
        IconLayer("M16.5 28 H31.5 A2.5 2.5 0 0 1 34 30.5 V39.5 A2.5 2.5 0 0 1 31.5 42 H16.5 A2.5 2.5 0 0 1 14 39.5 V30.5 A2.5 2.5 0 0 1 16.5 28 Z", 1, true, 2.2f, 1.0f, false),
        IconLayer("M18 33 L30 33", 2, true, 2.2f, 1.0f, false),
        IconLayer("M18 37.5 L26 37.5", 2, true, 2.2f, 1.0f, false),
        IconLayer("M35.3 23 A1.7 1.7 0 1 0 38.7 23 A1.7 1.7 0 1 0 35.3 23 Z", 2, false, 0f, 1.0f, false)
    ))

    val drop = IconDef(Color(0xFF60A5FA), listOf(
        IconLayer("M24 6 C24 6 11 20.5 11 29 A13 13 0 0 0 37 29 C37 20.5 24 6 24 6 Z", 2, false, 0f, 0.22f, true),
        IconLayer("M24 6 C24 6 11 20.5 11 29 A13 13 0 0 0 37 29 C37 20.5 24 6 24 6 Z", 1, true, 2.2f, 1.0f, false),
        IconLayer("M17.5 30 A7 7 0 0 0 22 36", 2, true, 2.4f, 1.0f, false)
    ))

    val sparkle = IconDef(Color(0xFFEC4899), listOf(
        IconLayer("M21 10 L24.11 23.89 L38 27 L24.11 30.11 L21 44 L17.89 30.11 L4 27 L17.89 23.89 Z", 2, false, 0f, 1f, true),
        IconLayer("M37 4.5 L38.27 9.73 L43.5 11 L38.27 12.27 L37 17.5 L35.73 12.27 L30.5 11 L35.73 9.73 Z", 1, false, 0f, 1.0f, false),
        IconLayer("M38 33.5 L38.92 37.08 L42.5 38 L38.92 38.92 L38 42.5 L37.08 38.92 L33.5 38 L37.08 37.08 Z", 2, false, 0f, 1.0f, false)
    ))

    val pdf = IconDef(Color(0xFFEF4444), listOf(
        IconLayer("M12 4 H28 L38 14 V41 A3 3 0 0 1 35 44 H12 A3 3 0 0 1 9 41 V7 A3 3 0 0 1 12 4 Z", 2, false, 0f, 1f, true),
        IconLayer("M28 4 L38 14 H31 A3 3 0 0 1 28 11 Z", 3, false, 0f, 0.38f, false),
        IconLayer("M14 37 V28.5 H17.4 A2.5 2.5 0 0 1 17.4 33.5 H14", 3, true, 1.9f, 1.0f, false),
        IconLayer("M22 28.5 H24 A4.2 4.2 0 0 1 24 37 H22 Z", 3, true, 1.9f, 1.0f, false),
        IconLayer("M30.5 37 V28.5 H35.5 M30.5 32.8 H34.5", 3, true, 1.9f, 1.0f, false)
    ))

    val home = IconDef(Color(0xFF3B82F6), listOf(
        IconLayer("M10 20 V38 A3 3 0 0 0 13 41 H35 A3 3 0 0 0 38 38 V20 L24 9 Z", 2, false, 0f, 0.22f, true),
        IconLayer("M6 23 L24 8.5 L42 23", 1, true, 2.6f, 1.0f, false),
        IconLayer("M10 21 V38 A3 3 0 0 0 13 41 H35 A3 3 0 0 0 38 38 V21", 1, true, 2.4f, 1.0f, false),
        IconLayer("M20 41 V31 A1.5 1.5 0 0 1 21.5 29.5 H26.5 A1.5 1.5 0 0 1 28 31 V41", 2, true, 2.4f, 1.0f, false)
    ))

    val tools = IconDef(Color(0xFF3B82F6), listOf(
        IconLayer("M10 15 H38 A5 5 0 0 1 43 20 V36 A5 5 0 0 1 38 41 H10 A5 5 0 0 1 5 36 V20 A5 5 0 0 1 10 15 Z", 2, false, 0f, 0.22f, true),
        IconLayer("M10 15 H38 A5 5 0 0 1 43 20 V36 A5 5 0 0 1 38 41 H10 A5 5 0 0 1 5 36 V20 A5 5 0 0 1 10 15 Z", 1, true, 2.2f, 1.0f, false),
        IconLayer("M17 15 V12 A3 3 0 0 1 20 9 H28 A3 3 0 0 1 31 12 V15", 1, true, 2.2f, 1.0f, false),
        IconLayer("M5 27.5 H43", 1, true, 2.2f, 1.0f, false),
        IconLayer("M22.3 24 H25.7 A1.8 1.8 0 0 1 27.5 25.8 V29.2 A1.8 1.8 0 0 1 25.7 31 H22.3 A1.8 1.8 0 0 1 20.5 29.2 V25.8 A1.8 1.8 0 0 1 22.3 24 Z", 2, false, 0f, 1.0f, false)
    ))

    val scan = IconDef(Color(0xFFFFFFFF), listOf(
        IconLayer("M6 15 V9 A3 3 0 0 1 9 6 H15 M33 6 H39 A3 3 0 0 1 42 9 V15 M42 33 V39 A3 3 0 0 1 39 42 H33 M15 42 H9 A3 3 0 0 1 6 39 V33", 1, true, 2.8f, 1.0f, false),
        IconLayer("M13 24 H35", 2, true, 3.0f, 1.0f, false)
    ))

    val eye = IconDef(Color(0xFF3B82F6), listOf(
        IconLayer("M3.5 24 C9 14.5 16 10.5 24 10.5 C32 10.5 39 14.5 44.5 24 C39 33.5 32 37.5 24 37.5 C16 37.5 9 33.5 3.5 24 Z", 1, true, 2.4f, 1.0f, false),
        IconLayer("M17.7 24 A6.3 6.3 0 1 0 30.3 24 A6.3 6.3 0 1 0 17.7 24 Z", 2, false, 0f, 1f, true),
        IconLayer("M20.7 22.2 A1.5 1.5 0 1 0 23.7 22.2 A1.5 1.5 0 1 0 20.7 22.2 Z", 3, false, 0f, 0.8f, false)
    ))

    val more = IconDef(Color(0xFF3B82F6), listOf(
        IconLayer("M20.7 9 A3.3 3.3 0 1 0 27.3 9 A3.3 3.3 0 1 0 20.7 9 Z", 1, false, 0f, 1.0f, false),
        IconLayer("M20.7 24 A3.3 3.3 0 1 0 27.3 24 A3.3 3.3 0 1 0 20.7 24 Z", 1, false, 0f, 1.0f, false),
        IconLayer("M20.7 39 A3.3 3.3 0 1 0 27.3 39 A3.3 3.3 0 1 0 20.7 39 Z", 1, false, 0f, 1.0f, false)
    ))

}
