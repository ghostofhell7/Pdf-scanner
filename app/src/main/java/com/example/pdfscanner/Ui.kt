package com.example.pdfscanner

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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

val DarkScheme = darkColorScheme(
    primary = Color(0xFF8B5CF6),
    onPrimary = Color.White,
    secondary = Color(0xFF38BDF8),
    background = Color(0xFF0B0F1E),
    onBackground = Color(0xFFEAEFFF),
    surface = Color(0xFF121830),
    onSurface = Color(0xFFEAEFFF),
    surfaceVariant = Color(0xFF1B2340),
    onSurfaceVariant = Color(0xFFA9B4D6)
)

val LightScheme = lightColorScheme(
    primary = Color(0xFF5B3FD0),
    onPrimary = Color.White,
    secondary = Color(0xFF0284C7),
    background = Color(0xFFF4F6FF),
    onBackground = Color(0xFF111827),
    surface = Color.White,
    onSurface = Color(0xFF111827),
    surfaceVariant = Color(0xFFE9EDFF),
    onSurfaceVariant = Color(0xFF4B5563)
)

class BgPreset(val name: String, val dark: List<Color>, val light: List<Color>)

val BG_PRESETS = listOf(
    BgPreset("Biru malam", listOf(Color(0xFF16285A), Color(0xFF0B0F1E), Color(0xFF0B0F1E)), listOf(Color(0xFFD9E4FF), Color(0xFFF4F6FF), Color(0xFFF4F6FF))),
    BgPreset("Ungu", listOf(Color(0xFF2E1A5E), Color(0xFF0F0B1E), Color(0xFF0F0B1E)), listOf(Color(0xFFE6DDFF), Color(0xFFF7F4FF), Color(0xFFF7F4FF))),
    BgPreset("Hijau", listOf(Color(0xFF0F3D2E), Color(0xFF07130E), Color(0xFF07130E)), listOf(Color(0xFFD7F5E6), Color(0xFFF3FBF7), Color(0xFFF3FBF7))),
    BgPreset("Merah marun", listOf(Color(0xFF4A1426), Color(0xFF14070C), Color(0xFF14070C)), listOf(Color(0xFFFFDDE5), Color(0xFFFFF4F6), Color(0xFFFFF4F6))),
    BgPreset("Polos", listOf(Color(0xFF0B0F1E), Color(0xFF0B0F1E), Color(0xFF0B0F1E)), listOf(Color(0xFFF4F6FF), Color(0xFFF4F6FF), Color(0xFFF4F6FF)))
)

class TileSpec(val emoji: String, val title: String, val sub: String, val color: Color, val onClick: () -> Unit)

@Composable
fun TileGrid(specs: List<TileSpec>, columns: Int) {
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        specs.chunked(columns).forEach { row ->
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                row.forEach { s ->
                    HomeTile(Modifier.weight(1f), s)
                }
                repeat(columns - row.size) { Spacer(Modifier.weight(1f)) }
            }
        }
    }
}

@Composable
fun HomeTile(modifier: Modifier, s: TileSpec) {
    Card(
        modifier = modifier.clickable(onClick = s.onClick),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
    ) {
        Column(
            Modifier.fillMaxWidth().padding(horizontal = 6.dp, vertical = 12.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Box(
                Modifier.size(46.dp).clip(RoundedCornerShape(14.dp)).background(s.color.copy(alpha = 0.22f)),
                contentAlignment = Alignment.Center
            ) { Text(s.emoji, fontSize = 22.sp) }
            Spacer(Modifier.height(6.dp))
            Text(s.title, fontSize = 12.sp, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center, maxLines = 2)
            Text(
                s.sub,
                fontSize = 10.sp,
                textAlign = TextAlign.Center,
                maxLines = 2,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
fun SectionTitle(text: String) {
    Text(text, fontSize = 18.sp, fontWeight = FontWeight.Bold)
}

@Composable
fun HeroCard(onClick: () -> Unit) {
    Box(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(24.dp))
            .background(Brush.linearGradient(listOf(Color(0xFF1E88E5), Color(0xFF5B3FD0))))
            .clickable(onClick = onClick)
            .padding(horizontal = 20.dp, vertical = 22.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text("📄", fontSize = 40.sp)
            Spacer(Modifier.width(14.dp))
            Column(Modifier.weight(1f)) {
                Text("Scan Sekarang", fontSize = 22.sp, fontWeight = FontWeight.Bold, color = Color.White)
                Text("Dokumen → PDF", fontSize = 13.sp, color = Color.White.copy(alpha = 0.85f))
            }
            Box(
                Modifier.size(44.dp).clip(CircleShape).background(Color.White),
                contentAlignment = Alignment.Center
            ) { Text("➜", fontSize = 20.sp, color = Color(0xFF5B3FD0), fontWeight = FontWeight.Bold) }
        }
    }
}

@Composable
fun PdfBadge() {
    Box(
        Modifier.size(44.dp).clip(RoundedCornerShape(10.dp)).background(Color(0xFFE53935)),
        contentAlignment = Alignment.Center
    ) { Text("PDF", color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.Bold) }
}

@Composable
fun BottomBar(tab: Int, onTab: (Int) -> Unit, onCamera: () -> Unit) {
    Surface(tonalElevation = 6.dp, color = MaterialTheme.colorScheme.surface) {
        Row(Modifier.fillMaxWidth().padding(vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
            NavItem(Modifier.weight(1f), "🏠", "Home", tab == 0) { onTab(0) }
            NavItem(Modifier.weight(1f), "📁", "File", tab == 1) { onTab(1) }
            Box(Modifier.weight(1f), contentAlignment = Alignment.Center) {
                Box(
                    Modifier
                        .size(58.dp)
                        .clip(CircleShape)
                        .background(Brush.linearGradient(listOf(Color(0xFF8B5CF6), Color(0xFF6D3FE0))))
                        .clickable(onClick = onCamera),
                    contentAlignment = Alignment.Center
                ) { Text("📷", fontSize = 26.sp) }
            }
            NavItem(Modifier.weight(1f), "🧰", "Tools", tab == 2) { onTab(2) }
            NavItem(Modifier.weight(1f), "⚙️", "Setting", tab == 3) { onTab(3) }
        }
    }
}

@Composable
fun NavItem(modifier: Modifier, emoji: String, label: String, selected: Boolean, onClick: () -> Unit) {
    Column(
        modifier.clickable(onClick = onClick).padding(vertical = 4.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(emoji, fontSize = 20.sp, modifier = Modifier.alpha(if (selected) 1f else 0.55f))
        Text(
            label,
            fontSize = 11.sp,
            fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal,
            color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
fun FolderChip(label: String, selected: Boolean, onClick: () -> Unit) {
    if (selected) Button(onClick = onClick) { Text(label) }
    else OutlinedButton(onClick = onClick) { Text(label) }
}

@Composable
fun SettingGroup(title: String, content: @Composable ColumnScope.() -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text(title, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary, fontSize = 13.sp)
        Card(
            shape = RoundedCornerShape(18.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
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
                                else MaterialTheme.colorScheme.surfaceVariant
                            )
                            .clickable { onSelect(i) }
                    )
                }
            }
        }
    }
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
    Card(
        Modifier.fillMaxWidth().clickable { onOpen() },
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
    ) {
        Row(
            Modifier.padding(start = 12.dp, top = 10.dp, bottom = 10.dp, end = 4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            PdfBadge()
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text(f.name, maxLines = 2, fontWeight = FontWeight.Medium)
                Text(
                    "$date • ${fmtSize(f.length())}$where",
                    fontSize = 12.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Box {
                TextButton(onClick = { menu = true }) { Text("⋮", fontSize = 20.sp) }
                DropdownMenu(expanded = menu, onDismissRequest = { menu = false }) {
                    DropdownMenuItem(text = { Text("Alat PDF…") }, onClick = { menu = false; onTools() })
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
