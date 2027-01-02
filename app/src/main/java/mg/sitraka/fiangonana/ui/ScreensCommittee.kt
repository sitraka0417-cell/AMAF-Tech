package mg.sitraka.fiangonana.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.launch
import mg.sitraka.fiangonana.data.Doc
import mg.sitraka.fiangonana.data.blocks
import mg.sitraka.fiangonana.util.MG
import java.time.LocalDate

private const val FORMAL = "ara-potoana"
private const val INFORMAL = "tsy-ara-potoana"
private fun typeLabel(t: String) = if (t == INFORMAL) "Komity tsy ara-potoana" else "Komity ara-potoana"
private fun amt(s: String): Long? = s.filter { it.isDigit() || it == '-' }.toLongOrNull()
private fun fmt(n: Long): String = "%,d".format(java.util.Locale.US, n).replace(',', ' ') + " Ar"

@Composable
fun CommitteeScreen(vm: AppViewModel) {
    val list by vm.committees.collectAsState()
    val cm by vm.committeeMembers.collectAsState()
    val members by vm.members.collectAsState()
    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()
    var editing by remember { mutableStateOf<Doc?>(null) }
    var creating by remember { mutableStateOf(false) }
    var deleting by remember { mutableStateOf<Doc?>(null) }
    var showMembers by remember { mutableStateOf(false) }

    fun nextNumber(type: String): Int =
        (list.filter { (it.str("type") != INFORMAL) == (type != INFORMAL) }.maxOfOrNull { it.long("number") } ?: 0L).toInt() + 1

    Box(Modifier.fillMaxSize()) {
        LazyColumn(
            contentPadding = PaddingValues(16.dp, 8.dp, 16.dp, 180.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
            modifier = Modifier.fillMaxSize()
        ) {
            item {
                OutlinedButton(onClick = { showMembers = true }, modifier = Modifier.fillMaxWidth()) {
                    Icon(Icons.Filled.Groups, null); HSpace(8); Text("Mpikambana komity (${cm.size})")
                }
            }
            if (list.isEmpty()) {
                item { Text("Tsy mbola misy komity voasoratra. Tsindrio ny + hanampy.", color = MaterialTheme.colorScheme.outline) }
            }
            items(list, key = { it.id }) { c ->
                val formal = c.str("type") != INFORMAL
                val present = c.list("present")
                val absent = c.list("absent")
                val ref = Exports.committeeRef(c.str("type"), c.str("date"), c.long("number"))
                ItemCard {
                    Row(verticalAlignment = Alignment.Top) {
                        IconBubble(Icons.Filled.Gavel, if (formal) Color(0xFF1546C8) else Color(0xFFD9770F))
                        HSpace(12)
                        Column(Modifier.weight(1f)) {
                            Text(ref, style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.primary)
                            Text(
                                MG.parse(c.str("date"))?.let { MG.full(it) } ?: c.str("date"),
                                fontSize = 14.sp, color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text(
                                typeLabel(c.str("type")), color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.Bold,
                                modifier = Modifier
                                    .padding(top = 4.dp)
                                    .background(if (formal) Color(0xFF1546C8) else Color(0xFFD9770F), RoundedCornerShape(50))
                                    .padding(horizontal = 10.dp, vertical = 2.dp)
                            )
                        }
                    }
                    if (c.str("chair").isNotBlank()) Text("Mpitarika: ${c.str("chair")}", fontWeight = FontWeight.SemiBold, modifier = Modifier.padding(top = 10.dp))
                    if (c.str("prayer").isNotBlank()) Text("Nitarika ny fotoam-bavaka: ${c.str("prayer")}", fontSize = 14.sp)
                    val agenda = c.list("agenda")
                    if (agenda.isNotEmpty()) {
                        Text("Laha-dinika", fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.secondary, modifier = Modifier.padding(top = 10.dp))
                        agenda.forEachIndexed { i, a -> Text("${i + 1}. $a", fontSize = 15.sp) }
                    }
                    if (c.bool("fin")) {
                        Text("Tatitra ara-bola", fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.tertiary, modifier = Modifier.padding(top = 10.dp))
                        listOf("Vola ambiny" to "finOpen", "Vola niditra" to "finIn", "Vola nivoala" to "finOut", "Sisa an-tanana" to "finCash").forEach { (lab, k) ->
                            val v = c.str(k)
                            if (v.isNotBlank()) Text("$lab: " + (amt(v)?.let { fmt(it) } ?: v), fontSize = 15.sp)
                        }
                    }
                    BlocksView(c.blocks("blocks"))
                    Text("Tonga (${present.size})", fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.tertiary, modifier = Modifier.padding(top = 12.dp))
                    Text(if (present.isEmpty()) "—" else present.joinToString(", "), fontSize = 14.sp)
                    if (absent.isNotEmpty()) {
                        Text("Tsy tonga (${absent.size})", fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.error, modifier = Modifier.padding(top = 8.dp))
                        Text(absent.joinToString(", "), fontSize = 14.sp)
                    }
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End, verticalAlignment = Alignment.CenterVertically) {
                        IconButton(onClick = {
                            scope.launch {
                                try {
                                    Exports.exportAndShare(ctx, ref.replace('/', '-') + ".pdf", Exports.committeePages(ctx, c))
                                } catch (e: Exception) {
                                    Exports.toast(ctx, "Tsy vita ny PDF.")
                                }
                            }
                        }) { Icon(Icons.Filled.PictureAsPdf, "PDF", tint = Color(0xFFD82B1E)) }
                        AdminActions({ editing = c }, { deleting = c })
                    }
                }
            }
        }
        AddFab { creating = true }
    }

    if (showMembers) {
        val st = rememberMulti(cm)
        FullScreenForm(
            title = "Mpikambana komity",
            onClose = { showMembers = false },
            onSave = {
                vm.save("committees", "members_list", mapOf("names" to st.all()), "Voatahiry ny mpikambana komity")
                showMembers = false
            }
        ) {
            Text(
                "Ireto no hita ho lisitra fisafidianana (tonga / tsy tonga) isaky ny komity.",
                fontSize = 14.sp, color = MaterialTheme.colorScheme.outline
            )
            MultiField("Anarana (afaka maromaro)", st, members)
        }
    }

    if (creating || editing != null) {
        val init = editing
        var date by remember { mutableStateOf(init?.str("date")?.ifBlank { null } ?: LocalDate.now().toString()) }
        var type by remember { mutableStateOf(init?.str("type")?.ifBlank { null } ?: FORMAL) }
        var numberText by remember {
            mutableStateOf((init?.long("number")?.takeIf { it > 0 }?.toInt() ?: nextNumber(FORMAL)).toString())
        }
        var numberEdited by remember { mutableStateOf(init != null) }
        LaunchedEffect(type) { if (init == null && !numberEdited) numberText = nextNumber(type).toString() }
        val chair = rememberMulti(listOfNotNull(init?.str("chair")?.ifBlank { null }))
        val prayer = rememberMulti(listOfNotNull(init?.str("prayer")?.ifBlank { null }))
        val agenda = remember {
            mutableStateListOf<String>().also { l ->
                l.addAll(init?.list("agenda") ?: emptyList())
                if (l.isEmpty()) l.add("")
            }
        }
        var hasFin by remember { mutableStateOf(init?.bool("fin") ?: false) }
        var finOpen by remember { mutableStateOf(init?.str("finOpen") ?: "") }
        var finIn by remember { mutableStateOf(init?.str("finIn") ?: "") }
        var finOut by remember { mutableStateOf(init?.str("finOut") ?: "") }
        var finCash by remember { mutableStateOf(init?.str("finCash") ?: "") }
        val blocks = remember {
            mutableStateListOf<BlockState>().also { l -> l.addAll(init?.blocks("blocks")?.toStates() ?: emptyList()) }
        }
        val initPresent = init?.list("present") ?: emptyList()
        val checked = remember { mutableStateMapOf<String, Boolean>().also { m -> cm.forEach { m[it] = it in initPresent } } }
        val extra = rememberMulti(initPresent.filter { it !in cm })
        val numberInt = numberText.toIntOrNull() ?: 1
        val calcCash: Long? = if (amt(finOpen) != null || amt(finIn) != null || amt(finOut) != null)
            (amt(finOpen) ?: 0L) + (amt(finIn) ?: 0L) - (amt(finOut) ?: 0L) else null
        val duplicate = list.any {
            it.id != init?.id && (it.str("type") != INFORMAL) == (type != INFORMAL) && it.long("number").toInt() == numberInt
        }

        FullScreenForm(
            title = if (init == null) "Komity vaovao" else "Hanova komity",
            onClose = { creating = false; editing = null },
            onSave = {
                val id = init?.id ?: vm.newId("committees")
                val presentList = cm.filter { checked[it] == true } + extra.all()
                val absentList = cm.filter { checked[it] != true }
                val data = mutableMapOf<String, Any?>(
                    "date" to date, "type" to type, "number" to numberInt.toLong(),
                    "chair" to (chair.all().firstOrNull() ?: ""), "prayer" to (prayer.all().firstOrNull() ?: ""),
                    "agenda" to agenda.map { it.trim() }.filter { it.isNotEmpty() },
                    "fin" to hasFin,
                    "blocks" to blocks.toMaps(),
                    "present" to presentList, "absent" to absentList,
                    "createdAt" to (init?.long("createdAt")?.takeIf { it > 0 } ?: System.currentTimeMillis())
                )
                if (hasFin) {
                    data["finOpen"] = finOpen.trim()
                    data["finIn"] = finIn.trim()
                    data["finOut"] = finOut.trim()
                    data["finCash"] = finCash.trim().ifBlank { calcCash?.toString() ?: "" }
                }
                vm.save("committees", id, data)
                creating = false; editing = null
            }
        ) {
            DateField("Daty", date) { date = it }
            SpinnerField("Karazana", listOf(typeLabel(FORMAL), typeLabel(INFORMAL)), typeLabel(type)) {
                type = if (it == typeLabel(INFORMAL)) INFORMAL else FORMAL
            }
            OutlinedTextField(
                value = numberText,
                onValueChange = { v -> numberText = v.filter { it.isDigit() }.take(4); numberEdited = true },
                label = { Text("Laharan'ny fivoriana (isaky ny karazana)") },
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(14.dp)
            )
            Text(
                "Laharana: " + Exports.committeeRef(type, date, numberInt.toLong()),
                fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary
            )
            if (duplicate) {
                Text("Efa misy komity manana io laharana io ho an'ity karazana ity.", color = MaterialTheme.colorScheme.error, fontSize = 13.sp)
            }
            MultiField("Mpitarika ny fivoriana", chair, members, single = true)

            SectionTitle("Présence · Ny tonga nivory")
            if (cm.isEmpty()) {
                Text(
                    "Mbola tsy misy lisitry ny mpikambana komity (bokotra \"Mpikambana komity\" eo ambony). Azonao soratana etsy ambany ny tonga.",
                    fontSize = 13.sp, color = MaterialTheme.colorScheme.outline
                )
            }
            cm.forEach { name ->
                Row(
                    Modifier.fillMaxWidth().clickable { checked[name] = checked[name] != true },
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Checkbox(checked = checked[name] == true, onCheckedChange = { checked[name] = it })
                    Text(name, style = MaterialTheme.typography.bodyLarge)
                }
            }
            MultiField(
                if (cm.isEmpty()) "Tonga (afaka maromaro)" else "Hafa tonga (tsy ao amin'ny lisitry ny komity)",
                extra, members
            )
            MultiField("Nitarika ny fotoam-bavaka", prayer, members, single = true)

            SectionTitle("Laha-dinika")
            AgendaEditor(agenda)

            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("Tatitra ara-bola (tsy voatery)", Modifier.weight(1f), style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.primary)
                Switch(checked = hasFin, onCheckedChange = { hasFin = it })
            }
            if (hasFin) {
                val kb = KeyboardOptions(keyboardType = KeyboardType.Number)
                AppTextField("Vola ambiny", finOpen, { finOpen = it }, keyboardOptions = kb)
                AppTextField("Vola niditra", finIn, { finIn = it }, keyboardOptions = kb)
                AppTextField("Vola nivoala", finOut, { finOut = it }, keyboardOptions = kb)
                AppTextField("Sisa an-tanana", finCash, { finCash = it }, keyboardOptions = kb)
                if (calcCash != null) {
                    Text(
                        "Kajy (ambiny + niditra - nivoala): ${fmt(calcCash)}" + if (finCash.isBlank()) " (ampiasaina raha avela foana ny sisa)" else "",
                        fontSize = 13.sp, color = MaterialTheme.colorScheme.outline
                    )
                }
            }

            SectionTitle("Fivoriana (sous-titre + votoatiny)")
            BlockEditor(blocks, "Hanampy sous-titre / votoatiny")
            if (agenda.any { it.isNotBlank() }) {
                OutlinedButton(onClick = {
                    agenda.filter { it.isNotBlank() }.forEach { a ->
                        if (blocks.none { it.sub == a }) blocks.add(BlockState(a, blocks.size % NOTE_COLORS.size))
                    }
                }) { Text("Mamorona sous-titre avy amin'ny laha-dinika") }
            }
        }
    }
    deleting?.let { d -> ConfirmDialog("Hofafana ve ity komity ity?", { vm.remove("committees", d.id) }) { deleting = null } }
}
