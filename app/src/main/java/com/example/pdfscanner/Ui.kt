package com.example.pdfscanner

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

// ---------------------------------------------------------------- Warna tema

val DarkScheme = darkColorScheme(
    primary = Color(0xFF5B94FF),
    onPrimary = Color.White,
    secondary = Color(0xFF8FB4FF),
    background = Color(0xFF0B0F1E),
    onBackground = Color(0xFFEAEFFF),
    surface = Color(0xFF131A33),
    onSurface = Color(0xFFEAEFFF),
    surfaceVariant = Color(0xFF1A2342),
    onSurfaceVariant = Color(0xFFA9B4D6)
)

val LightScheme = lightColorScheme(
    primary = Color(0xFF1456F0),
    onPrimary = Color.White,
    secondary = Color(0xFF5B6B8A),
    background = Color(0xFFF3F7FF),
    onBackground = Color(0xFF0B1B3F),
    surface = Color.White,
    onSurface = Color(0xFF0B1B3F),
    surfaceVariant = Color.White,
    onSurfaceVariant = Color(0xFF5B6B8A)
)

class BgPreset(val name: String, val dark: List<Color>, val light: List<Color>)

val BG_PRESETS = listOf(
    BgPreset("Biru langit", listOf(Color(0xFF16285A), Color(0xFF0B0F1E), Color(0xFF0B0F1E)), listOf(Color(0xFFDCE8FF), Color(0xFFF3F7FF), Color(0xFFF7F9FF))),
    BgPreset("Ungu", listOf(Color(0xFF2E1A5E), Color(0xFF0F0B1E), Color(0xFF0F0B1E)), listOf(Color(0xFFE6DDFF), Color(0xFFF7F4FF), Color(0xFFF7F4FF))),
    BgPreset("Hijau", listOf(Color(0xFF0F3D2E), Color(0xFF07130E), Color(0xFF07130E)), listOf(Color(0xFFD7F5E6), Color(0xFFF3FBF7), Color(0xFFF3FBF7))),
    BgPreset("Merah marun", listOf(Color(0xFF4A1426), Color(0xFF14070C), Color(0xFF14070C)), listOf(Color(0xFFFFDDE5), Color(0xFFFFF4F6), Color(0xFFFFF4F6))),
    BgPreset("Polos", listOf(Color(0xFF0B0F1E), Color(0xFF0B0F1E), Color(0xFF0B0F1E)), listOf(Color(0xFFF4F6FF), Color(0xFFF4F6FF), Color(0xFFF4F6FF)))
)

private val Dark: Boolean @Composable get() = MaterialTheme.colorScheme.background.red < 0.3f

// ---------------------------------------------------------------- Ubin

class TileSpec(val icon: Int, val title: String, val sub: String, val color: Color, val onClick: () -> Unit)

@Composable
fun TileGrid(specs: List<TileSpec>, columns: Int) {
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        specs.chunked(columns).forEach { row ->
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                row.forEach { s -> HomeTile(Modifier.weight(1f), s) }
                repeat(columns - row.size) { Spacer(Modifier.weight(1f)) }
            }
        }
    }
}

@Composable
fun HomeTile(modifier: Modifier, s: TileSpec) {
    Card(
        modifier = modifier.clickable(onClick = s.onClick),
        shape = RoundedCornerShape(22.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
        elevation = CardDefaults.cardElevation(defaultElevation = 4.dp)
    ) {
        Column(Modifier.fillMaxWidth().padding(horizontal = 10.dp, vertical = 10.dp)) {
            Box(Modifier.fillMaxWidth().height(66.dp), contentAlignment = Alignment.Center) {
                Image(painterResource(s.icon), contentDescription = null, modifier = Modifier.size(64.dp))
            }
            Spacer(Modifier.height(6.dp))
            Text(
                s.title,
                fontSize = 12.sp,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    s.sub,
                    fontSize = 10.sp,
                    maxLines = 2,
                    modifier = Modifier.weight(1f),
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Box(
                    Modifier.size(22.dp).clip(CircleShape).background(MaterialTheme.colorScheme.primary.copy(alpha = 0.12f)),
                    contentAlignment = Alignment.Center
                ) { Text("›", color = MaterialTheme.colorScheme.primary, fontSize = 16.sp, fontWeight = FontWeight.Bold) }
            }
        }
    }
}

@Composable
fun SectionTitle(text: String, action: String? = null, onAction: () -> Unit = {}) {
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Box(Modifier.width(4.dp).height(24.dp).clip(RoundedCornerShape(2.dp)).background(MaterialTheme.colorScheme.primary))
        Spacer(Modifier.width(10.dp))
        Text(text, fontSize = 20.sp, fontWeight = FontWeight.ExtraBold, modifier = Modifier.weight(1f))
        if (action != null) {
            Text(
                "$action  ›",
                color = MaterialTheme.colorScheme.primary,
                fontSize = 14.sp,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.clickable(onClick = onAction).padding(4.dp)
            )
        }
    }
}

@Composable
fun HeroCard(onClick: () -> Unit) {
    val dark = Dark
    val shape = RoundedCornerShape(28.dp)
    val colors = if (dark) listOf(Color(0xFF1B2A5C), Color(0xFF223A8A), Color(0xFF2F6BFF))
    else listOf(Color(0xFFFAFCFF), Color(0xFFD9E7FF), Color(0xFF6C9BFF))
    Box(
        Modifier
            .fillMaxWidth()
            .shadow(10.dp, shape, ambientColor = Color(0xFF3B6CFF), spotColor = Color(0xFF3B6CFF))
            .clip(shape)
            .background(Brush.horizontalGradient(colors))
            .clickable(onClick = onClick)
    ) {
        Row(Modifier.padding(start = 20.dp, top = 18.dp, bottom = 18.dp), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text("Scan Sekarang", fontSize = 26.sp, fontWeight = FontWeight.ExtraBold)
                Text(
                    "Dokumen → PDF",
                    fontSize = 17.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.72f)
                )
                Text(
                    "Cepat, mudah dan berkualitas",
                    fontSize = 12.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(top = 4.dp)
                )
                Spacer(Modifier.height(14.dp))
                Row(
                    Modifier
                        .clip(RoundedCornerShape(50))
                        .background(Brush.horizontalGradient(listOf(Color(0xFF2F7BFF), Color(0xFF0B3FD6))))
                        .padding(horizontal = 16.dp, vertical = 11.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Image(
                        painterResource(R.drawable.ic_n_scan),
                        contentDescription = null,
                        colorFilter = ColorFilter.tint(Color.White),
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(Modifier.width(8.dp))
                    Text("Mulai Scan", color = Color.White, fontSize = 15.sp, fontWeight = FontWeight.Bold)
                    Text("  ›", color = Color.White, fontSize = 18.sp, fontWeight = FontWeight.Bold)
                }
            }
            Image(painterResource(R.drawable.hero_scan), contentDescription = null, modifier = Modifier.size(150.dp))
        }
    }
}

@Composable
fun PdfBadge() {
    Image(painterResource(R.drawable.ic_t_pdf), contentDescription = null, modifier = Modifier.size(46.dp))
}

// ---------------------------------------------------------------- Bar bawah

@Composable
fun BottomBar(tab: Int, onTab: (Int) -> Unit, onCamera: () -> Unit) {
    Box(Modifier.fillMaxWidth().height(104.dp)) {
        Surface(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(start = 12.dp, end = 12.dp, bottom = 10.dp)
                .fillMaxWidth()
                .height(66.dp),
            shape = RoundedCornerShape(32.dp),
            color = MaterialTheme.colorScheme.surface,
            shadowElevation = 12.dp
        ) {
            Row(Modifier.fillMaxSize(), verticalAlignment = Alignment.CenterVertically) {
                NavItem(Modifier.weight(1f), R.drawable.ic_n_home, "Home", tab == 0) { onTab(0) }
                NavItem(Modifier.weight(1f), R.drawable.ic_n_file, "File", tab == 1) { onTab(1) }
                Spacer(Modifier.weight(1f))
                NavItem(Modifier.weight(1f), R.drawable.ic_n_tools, "Tools", tab == 2) { onTab(2) }
                NavItem(Modifier.weight(1f), R.drawable.ic_n_gear, "Setting", tab == 3) { onTab(3) }
            }
        }
        Box(
            Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = 22.dp)
                .size(80.dp)
                .clip(CircleShape)
                .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.16f))
                .padding(8.dp)
        ) {
            Box(
                Modifier
                    .fillMaxSize()
                    .shadow(8.dp, CircleShape)
                    .clip(CircleShape)
                    .background(Brush.linearGradient(listOf(Color(0xFF3A86FF), Color(0xFF0B3FD6))))
                    .clickable(onClick = onCamera),
                contentAlignment = Alignment.Center
            ) {
                Image(
                    painterResource(R.drawable.ic_n_scan),
                    contentDescription = null,
                    colorFilter = ColorFilter.tint(Color.White),
                    modifier = Modifier.size(32.dp)
                )
            }
        }
    }
}

@Composable
fun NavItem(modifier: Modifier, icon: Int, label: String, selected: Boolean, onClick: () -> Unit) {
    val col = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.72f)
    Column(
        modifier.clickable(onClick = onClick).padding(vertical = 4.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Image(painterResource(icon), contentDescription = null, colorFilter = ColorFilter.tint(col), modifier = Modifier.size(26.dp))
        Text(label, fontSize = 12.sp, fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium, color = col)
        Box(
            Modifier.padding(top = 3.dp).width(32.dp).height(3.dp).clip(RoundedCornerShape(2.dp))
                .background(if (selected) MaterialTheme.colorScheme.primary else Color.Transparent)
        )
    }
}

// ---------------------------------------------------------------- Ikon aksi (digambar)

@Composable
fun EyeIcon(color: Color, modifier: Modifier = Modifier.size(22.dp)) {
    Canvas(modifier) {
        val w = size.width; val h = size.height
        val path = Path().apply {
            moveTo(0f, h / 2); quadraticBezierTo(w / 2, -h * 0.30f, w, h / 2)
            quadraticBezierTo(w / 2, h * 1.30f, 0f, h / 2); close()
        }
        drawPath(path, color, style = Stroke(width = 2.4.dp.toPx()))
        drawCircle(color, radius = h * 0.17f, center = Offset(w / 2, h / 2))
    }
}

@Composable
fun ShareIcon(color: Color, modifier: Modifier = Modifier.size(22.dp)) {
    Canvas(modifier) {
        val w = size.width; val h = size.height
        val a = Offset(w * 0.80f, h * 0.18f); val b = Offset(w * 0.20f, h * 0.50f); val c = Offset(w * 0.80f, h * 0.82f)
        val sw = 2.2.dp.toPx()
        drawLine(color, a, b, strokeWidth = sw, cap = StrokeCap.Round)
        drawLine(color, b, c, strokeWidth = sw, cap = StrokeCap.Round)
        for (p in listOf(a, b, c)) drawCircle(color, radius = w * 0.14f, center = p)
    }
}

@Composable
fun MoreIcon(color: Color, modifier: Modifier = Modifier.size(22.dp)) {
    Canvas(modifier) {
        for (i in 0..2) drawCircle(color, radius = size.width * 0.085f, center = Offset(size.width / 2, size.height * (0.2f + 0.3f * i)))
    }
}

@Composable
fun FolderChip(label: String, selected: Boolean, onClick: () -> Unit) {
    if (selected) Button(onClick = onClick) { Text(label) }
    else OutlinedButton(onClick = onClick) { Text(label) }
}

// ---------------------------------------------------------------- Pengaturan

@Composable
fun ThemeSegment(mode: Int, onMode: (Int) -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text("Mode tampilan", fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary, fontSize = 13.sp)
        Row(
            Modifier
                .fillMaxWidth()
                .shadow(3.dp, RoundedCornerShape(18.dp))
                .clip(RoundedCornerShape(18.dp))
                .background(MaterialTheme.colorScheme.surfaceVariant)
                .padding(4.dp),
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            listOf(2 to "☀️ Terang", 1 to "🌙 Gelap", 0 to "📱 Sistem").forEach { (m, label) ->
                val sel = mode == m
                Box(
                    Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(14.dp))
                        .background(if (sel) MaterialTheme.colorScheme.primary else Color.Transparent)
                        .clickable { onMode(m) }
                        .padding(vertical = 12.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        label,
                        fontSize = 14.sp,
                        fontWeight = if (sel) FontWeight.Bold else FontWeight.Medium,
                        color = if (sel) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface
                    )
                }
            }
        }
    }
}

@Composable
fun SettingGroup(title: String, content: @Composable ColumnScope.() -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text(title, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary, fontSize = 13.sp)
        Card(
            shape = RoundedCornerShape(20.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
            elevation = CardDefaults.cardElevation(defaultElevation = 3.dp)
        ) { Column(content = content) }
    }
}

@Composable
fun SettingRow(title: String, value: String, onClick: () -> Unit) {
    Row(
        Modifier.fillMaxWidth().clickable(onClick = onClick).padding(horizontal = 16.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(title, modifier = Modifier.weight(1f))
        Text(value, color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 13.sp)
        Text("  ›", color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

@Composable
fun ChoiceDialog(title: String, options: List<String>, selected: Int, onDismiss: () -> Unit, onSelect: (Int) -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = {
            Column {
                options.forEachIndexed { i, o ->
                    Row(
                        Modifier.fillMaxWidth().clickable { onSelect(i) },
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        RadioButton(selected = selected == i, onClick = { onSelect(i) })
                        Text(o)
                    }
                }
            }
        },
        confirmButton = {},
        dismissButton = { TextButton(onClick = onDismiss) { Text("Tutup") } }
    )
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
fun PositionGrid(selected: Int, onSelect: (Int) -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        for (r in 0..2) {
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                for (cc in 0..2) {
                    val i = r * 3 + cc
                    Box(
                        Modifier
                            .size(44.dp)
                            .clip(RoundedCornerShape(8.dp))
                            .background(
                                if (selected == i) MaterialTheme.colorScheme.primary
                                else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.12f)
                            )
                            .clickable { onSelect(i) }
                    )
                }
            }
        }
    }
}

// ---------------------------------------------------------------- Baris file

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
    val date = SimpleDateFormat("dd MMM yyyy, HH:mm", Locale.getDefault()).format(Date(f.lastModified()))
    val where = if (folder.isEmpty()) "" else " • 📁 $folder"
    val ink = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.85f)
    Card(
        Modifier.fillMaxWidth().clickable { onOpen() },
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
        elevation = CardDefaults.cardElevation(defaultElevation = 3.dp)
    ) {
        Row(
            Modifier.padding(start = 12.dp, top = 10.dp, bottom = 10.dp, end = 4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            PdfBadge()
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text(f.name, fontSize = 15.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(
                    "${fmtSize(f.length())} • $date$where",
                    fontSize = 11.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Box(Modifier.width(1.dp).height(34.dp).background(MaterialTheme.colorScheme.onSurface.copy(alpha = 0.12f)))
            Box(Modifier.size(40.dp).clip(CircleShape).clickable(onClick = onOpen), contentAlignment = Alignment.Center) { EyeIcon(ink) }
            Box(Modifier.size(40.dp).clip(CircleShape).clickable(onClick = onShare), contentAlignment = Alignment.Center) { ShareIcon(ink) }
            Box {
                Box(Modifier.size(40.dp).clip(CircleShape).clickable { menu = true }, contentAlignment = Alignment.Center) { MoreIcon(ink) }
                DropdownMenu(expanded = menu, onDismissRequest = { menu = false }) {
                    DropdownMenuItem(text = { Text("Alat PDF…") }, onClick = { menu = false; onTools() })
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
