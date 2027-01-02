package mg.sitraka.fiangonana.ui

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.launch
import mg.sitraka.fiangonana.data.Doc
import mg.sitraka.fiangonana.data.blocks
import mg.sitraka.fiangonana.util.MG
import java.time.LocalDate

@Composable
fun NotesScreen(vm: AppViewModel) {
    val notes by vm.notes.collectAsState()
    val members by vm.members.collectAsState()
    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()
    var editing by remember { mutableStateOf<Doc?>(null) }
    var creating by remember { mutableStateOf(false) }
    var deleting by remember { mutableStateOf<Doc?>(null) }

    Box(Modifier.fillMaxSize()) {
        if (notes.isEmpty()) {
            EmptyState(Icons.Filled.Description, "Tsy mbola misy naoty. Tsindrio ny + hanampy.")
        } else {
            LazyColumn(
                contentPadding = PaddingValues(16.dp, 8.dp, 16.dp, 180.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                items(notes, key = { it.id }) { n ->
                    ItemCard {
                        Row(verticalAlignment = Alignment.Top) {
                            IconBubble(Icons.Filled.Description, Color(0xFF3F4FB8))
                            HSpace(12)
                            Column(Modifier.weight(1f)) {
                                Text(
                                    MG.parse(n.str("date"))?.let { MG.full(it) } ?: n.str("date"),
                                    style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.primary
                                )
                                if (n.str("title").isNotBlank()) Text(n.str("title"), fontWeight = FontWeight.Bold, fontSize = 17.sp)
                            }
                        }
                        val att = n.list("attendees")
                        if (att.isNotEmpty()) {
                            Text(
                                "Mpanatrika: " + att.joinToString(", "), fontSize = 13.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(top = 6.dp)
                            )
                        }
                        BlocksView(n.blocks("blocks"))
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End, verticalAlignment = Alignment.CenterVertically) {
                            IconButton(onClick = {
                                scope.launch {
                                    try {
                                        Exports.exportAndShare(ctx, "Naoty-${n.str("date")}.pdf", Exports.notePages(n))
                                    } catch (e: Exception) {
                                        Exports.toast(ctx, "Tsy vita ny PDF.")
                                    }
                                }
                            }) { Icon(Icons.Filled.PictureAsPdf, "PDF", tint = Color(0xFFD82B1E)) }
                            AdminActions({ editing = n }, { deleting = n })
                        }
                    }
                }
            }
        }
        AddFab { creating = true }
    }

    if (creating || editing != null) {
        val init = editing
        var date by remember { mutableStateOf(init?.str("date")?.ifBlank { null } ?: LocalDate.now().toString()) }
        var title by remember { mutableStateOf(init?.str("title") ?: "") }
        val att = rememberMulti(init?.list("attendees") ?: emptyList())
        val blocks = remember {
            mutableStateListOf<BlockState>().also { l ->
                val b = init?.blocks("blocks")?.toStates()
                l.addAll(if (b.isNullOrEmpty()) listOf(BlockState()) else b)
            }
        }
        FullScreenForm(
            title = if (init == null) "Naoty vaovao" else "Hanova naoty",
            onClose = { creating = false; editing = null },
            saveEnabled = title.isNotBlank() || blocks.any { it.text.isNotBlank() || it.sub.isNotBlank() },
            onSave = {
                val id = init?.id ?: vm.newId("notes")
                vm.save("notes", id, mapOf(
                    "date" to date, "title" to title.trim(), "attendees" to att.all(),
                    "blocks" to blocks.toMaps(),
                    "createdAt" to (init?.long("createdAt")?.takeIf { it > 0 } ?: System.currentTimeMillis())
                ))
                creating = false; editing = null
            }
        ) {
            DateField("Daty", date) { date = it }
            AppTextField("Lohateny (tsy voatery)", title, { title = it })
            MultiField("Mpanatrika (tsy voatery, afaka maromaro)", att, members)
            SectionTitle("Votoatiny")
            BlockEditor(blocks, "Hanampy sous-titre / votoatiny")
        }
    }
    deleting?.let { d -> ConfirmDialog("Hofafana ve ity naoty ity?", { vm.remove("notes", d.id) }) { deleting = null } }
}
