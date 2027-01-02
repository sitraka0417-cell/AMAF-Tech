package mg.sitraka.fiangonana.ui

import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.snapshots.SnapshotStateList
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import mg.sitraka.fiangonana.data.Block

val NOTE_COLORS = listOf(0xFF1546C8, 0xFFD82B1E, 0xFF1E9A52, 0xFFD9770F, 0xFF6B3FD0, 0xFFD63D8A, 0xFF0E9F94, 0xFF64748B)

fun noteColorInt(i: Int): Int = NOTE_COLORS[i.coerceIn(0, NOTE_COLORS.lastIndex)].toInt()

@Composable
fun noteColor(i: Int): Color {
    val c = Color(noteColorInt(i))
    return if (isDark()) lerp(c, Color.White, 0.3f) else c
}

class BlockState(sub: String = "", color: Int = 0, text: String = "") {
    var sub by mutableStateOf(sub)
    var color by mutableStateOf(color)
    var text by mutableStateOf(text)
}

fun List<Block>.toStates(): List<BlockState> = map { BlockState(it.sub, it.color, it.text) }

fun List<BlockState>.toMaps(): List<Map<String, Any>> =
    filter { it.sub.isNotBlank() || it.text.isNotBlank() }
        .map { mapOf("sub" to it.sub.trim(), "color" to it.color, "text" to it.text.trim()) }

/** Fampiasana: lisitry ny sous-titre (loko) + votoatiny, azo ampiana / ovaina / afindra / fafana */
@Composable
fun BlockEditor(blocks: SnapshotStateList<BlockState>, addLabel: String, subLabel: String = "Sous-titre") {
    blocks.forEachIndexed { i, b ->
        ItemCard {
            AppTextField(subLabel, b.sub, { b.sub = it })
            VSpace(8)
            Row(Modifier.horizontalScroll(rememberScrollState()), verticalAlignment = Alignment.CenterVertically) {
                NOTE_COLORS.forEachIndexed { ci, _ ->
                    val sel = b.color == ci
                    Box(
                        Modifier
                            .padding(end = 10.dp)
                            .size(30.dp)
                            .background(Color(noteColorInt(ci)), CircleShape)
                            .then(if (sel) Modifier.border(3.dp, MaterialTheme.colorScheme.onSurface, CircleShape) else Modifier)
                            .clickable { b.color = ci }
                    )
                }
            }
            VSpace(8)
            AppTextField("Votoaty", b.text, { b.text = it }, singleLine = false, minLines = 3)
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = { if (i > 0) { val t = blocks.removeAt(i); blocks.add(i - 1, t) } }) {
                    Icon(Icons.Filled.KeyboardArrowUp, "Ambony")
                }
                IconButton(onClick = { if (i < blocks.lastIndex) { val t = blocks.removeAt(i); blocks.add(i + 1, t) } }) {
                    Icon(Icons.Filled.KeyboardArrowDown, "Ambany")
                }
                Spacer(Modifier.weight(1f))
                TextButton(onClick = { blocks.removeAt(i) }) { Text("Esory", color = MaterialTheme.colorScheme.error) }
            }
        }
    }
    OutlinedButton(onClick = { blocks.add(BlockState(color = blocks.size % NOTE_COLORS.size)) }) {
        Icon(Icons.Filled.Add, null); HSpace(6); Text(addLabel)
    }
}

/** Fampisehoana: sous-titre misy loko + votoatiny */
@Composable
fun BlocksView(blocks: List<Block>) {
    blocks.forEach { b ->
        Spacer(Modifier.height(10.dp))
        if (b.sub.isNotBlank()) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.width(5.dp).height(22.dp).background(noteColor(b.color), RoundedCornerShape(3.dp)))
                HSpace(8)
                Text(b.sub, fontWeight = FontWeight.Bold, color = noteColor(b.color), fontSize = 17.sp)
            }
        }
        if (b.text.isNotBlank()) Text(b.text, style = MaterialTheme.typography.bodyLarge, modifier = Modifier.padding(top = 2.dp))
    }
}

/** Lisitry ny laha-dinika (ordre du jour): andalana soratra, azo afindra sy fafana */
@Composable
fun AgendaEditor(items: SnapshotStateList<String>) {
    items.forEachIndexed { i, v ->
        Row(Modifier.padding(bottom = 8.dp), verticalAlignment = Alignment.CenterVertically) {
            OutlinedTextField(
                value = v, onValueChange = { items[i] = it },
                label = { Text("Laha-dinika ${i + 1}") },
                modifier = Modifier.weight(1f), shape = RoundedCornerShape(14.dp)
            )
            Column {
                IconButton(onClick = { if (i > 0) { val t = items.removeAt(i); items.add(i - 1, t) } }, modifier = Modifier.size(34.dp)) {
                    Icon(Icons.Filled.KeyboardArrowUp, "Ambony", Modifier.size(22.dp))
                }
                IconButton(onClick = { if (i < items.lastIndex) { val t = items.removeAt(i); items.add(i + 1, t) } }, modifier = Modifier.size(34.dp)) {
                    Icon(Icons.Filled.KeyboardArrowDown, "Ambany", Modifier.size(22.dp))
                }
            }
            IconButton(onClick = { items.removeAt(i) }) { Icon(Icons.Filled.Close, "Esory", tint = MaterialTheme.colorScheme.error) }
        }
    }
    OutlinedButton(onClick = { items.add("") }) { Icon(Icons.Filled.Add, null); HSpace(6); Text("Hanampy laha-dinika") }
}
