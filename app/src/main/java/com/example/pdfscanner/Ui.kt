package com.example.pdfscanner

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/** Ikon duotone yang otomatis mengikuti tema aktif. */
@Composable
fun ThemedIcon(def: IconDef, size: androidx.compose.ui.unit.Dp = 28.dp, modifier: Modifier = Modifier) {
    val t = LocalAppTheme.current
    DuoIcon(def, ink = t.ink, accent = t.accent(def.accent), modifier = modifier, size = size)
}

// ---------------------------------------------------------------- Ubin

class TileSpec(val icon: IconDef, val title: String, val sub: String, val onClick: () -> Unit)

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
            Box(Modifier.fillMaxWidth().height(60.dp), contentAlignment = Alignment.Center) {
                ThemedIcon(s.icon, 54.dp)
            }
            Spacer(Modifier.height(6.dp))
            Text(s.title, fontSize = 12.sp, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    s.sub,
                    fontSize = 10.sp,
                    maxLines = 2,
                    modifier = Modifier.weight(1f),
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Box(
                    Modifier.size(22.dp).clip(CircleShape).background(MaterialTheme.colorScheme.primary.copy(alpha = 0.14f)),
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
    val t = LocalAppTheme.current
    val shape = RoundedCornerShape(28.dp)
    Box(
        Modifier
            .fillMaxWidth()
            .shadow(10.dp, shape, ambientColor = t.primary, spotColor = t.primary)
            .clip(shape)
            .background(Brush.horizontalGradient(t.hero))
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
                        .background(Brush.horizontalGradient(t.fab))
                        .padding(horizontal = 16.dp, vertical = 11.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    DuoIcon(AppIcons.scan, Color.White, Color.White, size = 20.dp)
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
    val t = LocalAppTheme.current
    DuoIcon(AppIcons.pdf, ink = t.ink, accent = t.accent(AppIcons.pdf.accent), size = 46.dp)
}

// ---------------------------------------------------------------- Bar bawah

@Composable
fun BottomBar(tab: Int, onTab: (Int) -> Unit, onCamera: () -> Unit) {
    val t = LocalAppTheme.current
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
                NavItem(Modifier.weight(1f), AppIcons.home, "Home", tab == 0) { onTab(0) }
                NavItem(Modifier.weight(1f), AppIcons.folder, "File", tab == 1) { onTab(1) }
                Spacer(Modifier.weight(1f))
                NavItem(Modifier.weight(1f), AppIcons.tools, "Tools", tab == 2) { onTab(2) }
                NavItem(Modifier.weight(1f), AppIcons.settings, "Setting", tab == 3) { onTab(3) }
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
                    .background(Brush.linearGradient(t.fab))
                    .clickable(onClick = onCamera),
                contentAlignment = Alignment.Center
            ) {
                DuoIcon(AppIcons.scan, Color.White, Color.White, size = 32.dp)
            }
        }
    }
}

@Composable
fun NavItem(modifier: Modifier, icon: IconDef, label: String, selected: Boolean, onClick: () -> Unit) {
    val col = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.70f)
    Column(
        modifier.clickable(onClick = onClick).padding(vertical = 4.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        DuoIcon(icon, ink = col, accent = col, size = 26.dp)
        Text(label, fontSize = 12.sp, fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium, color = col)
        Box(
            Modifier.padding(top = 3.dp).width(32.dp).height(3.dp).clip(RoundedCornerShape(2.dp))
                .background(if (selected) MaterialTheme.colorScheme.primary else Color.Transparent)
        )
    }
}

@Composable
fun FolderChip(label: String, selected: Boolean, onClick: () -> Unit) {
    if (selected) Button(onClick = onClick) { Text(label) }
    else OutlinedButton(onClick = onClick) { Text(label) }
}

// ---------------------------------------------------------------- Pengaturan

@Composable
fun ThemePicker(selected: Int, onSelect: (Int) -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text("Tema aplikasi", fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary, fontSize = 13.sp)
        Card(
            shape = RoundedCornerShape(20.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
            elevation = CardDefaults.cardElevation(defaultElevation = 3.dp)
        ) {
            Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                THEMES.chunked(2).forEachIndexed { r, row ->
                    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        row.forEachIndexed { c, th ->
                            val i = r * 2 + c
                            val sel = i == selected
                            Column(
                                Modifier.weight(1f).clickable { onSelect(i) },
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Box(
                                    Modifier
                                        .fillMaxWidth()
                                        .height(68.dp)
                                        .clip(RoundedCornerShape(16.dp))
                                        .background(Brush.linearGradient(listOf(th.bg[0], th.bg[1], th.bg[2])))
                                        .border(
                                            if (sel) 2.5.dp else 1.dp,
                                            if (sel) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.12f),
                                            RoundedCornerShape(16.dp)
                                        )
                                ) {
                                    Row(
                                        Modifier.align(Alignment.BottomStart).padding(10.dp),
                                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                                    ) {
                                        Box(Modifier.width(26.dp).height(7.dp).clip(RoundedCornerShape(4.dp)).background(th.primary))
                                        Box(Modifier.width(14.dp).height(7.dp).clip(RoundedCornerShape(4.dp)).background(th.ink.copy(alpha = 0.6f)))
                                    }
                                    if (sel) {
                                        Box(
                                            Modifier.align(Alignment.TopEnd).padding(7.dp).size(22.dp).clip(CircleShape)
                                                .background(MaterialTheme.colorScheme.primary),
                                            contentAlignment = Alignment.Center
                                        ) { Text("✓", color = MaterialTheme.colorScheme.onPrimary, fontSize = 13.sp, fontWeight = FontWeight.Bold) }
                                    }
                                }
                                Text(th.name, fontSize = 13.sp, fontWeight = FontWeight.Bold, modifier = Modifier.padding(top = 5.dp))
                                Text("(${th.sub})", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                        repeat(2 - row.size) { Spacer(Modifier.weight(1f)) }
                    }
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
            Box(Modifier.size(40.dp).clip(CircleShape).clickable(onClick = onOpen), contentAlignment = Alignment.Center) {
                ThemedIcon(AppIcons.eye, 22.dp)
            }
            Box(Modifier.size(40.dp).clip(CircleShape).clickable(onClick = onShare), contentAlignment = Alignment.Center) {
                ThemedIcon(AppIcons.share, 22.dp)
            }
            Box {
                Box(Modifier.size(40.dp).clip(CircleShape).clickable { menu = true }, contentAlignment = Alignment.Center) {
                    ThemedIcon(AppIcons.more, 22.dp)
                }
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
