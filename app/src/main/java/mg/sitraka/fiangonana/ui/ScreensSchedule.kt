package mg.sitraka.fiangonana.ui

import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import mg.sitraka.fiangonana.data.Doc
import mg.sitraka.fiangonana.data.Kind
import mg.sitraka.fiangonana.data.Schedule
import mg.sitraka.fiangonana.data.others
import androidx.compose.ui.platform.LocalContext
import kotlinx.coroutines.launch
import mg.sitraka.fiangonana.util.MG
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.YearMonth

@Composable
fun ScheduleScreen(vm: AppViewModel, admin: Boolean) {
    val docs by vm.scheduleDocs.collectAsState()
    val rot by vm.rotations.collectAsState()
    val members by vm.members.collectAsState()
    val depts by vm.departments.collectAsState()
    var month by remember { mutableStateOf(YearMonth.now()) }
    var editDate by remember { mutableStateOf<LocalDate?>(null) }
    var detail by remember { mutableStateOf<LocalDate?>(null) }
    var delDate by remember { mutableStateOf<LocalDate?>(null) }
    var showPast by remember { mutableStateOf(false) }
    val today = remember { LocalDate.now() }
    val byId = remember(docs) { docs.associateBy { it.id } }
    val entries = remember(docs) {
        docs.mapNotNull { d -> MG.parse(d.id)?.let { it to d } }.sortedBy { it.first }
    }
    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()
    fun exportPdf(pages: List<mg.sitraka.fiangonana.util.PdfPageSpec>, name: String) {
        if (pages.isEmpty()) {
            Exports.toast(ctx, "Tsy misy fandaharana amin'ity volana ity.")
            return
        }
        scope.launch {
            try {
                Exports.exportAndShare(ctx, name, pages)
            } catch (e: Exception) {
                Exports.toast(ctx, "Tsy vita ny PDF.")
            }
        }
    }
    val upcoming = entries.filter { !it.first.isBefore(today) }
    val past = entries.filter { it.first.isBefore(today) }.reversed()

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp, 8.dp, 16.dp, 140.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedButton(
                    onClick = { exportPdf(Exports.schedulePages(month, entries, rot), "Fitarihana-${month}.pdf") },
                    modifier = Modifier.weight(1f)
                ) { Icon(Icons.Filled.PictureAsPdf, null); HSpace(6); Text("PDF fandaharana") }
                OutlinedButton(
                    onClick = { exportPdf(listOf(Exports.deaconPage(month, byId, rot)), "Diakona-miasa-${month}.pdf") },
                    modifier = Modifier.weight(1f)
                ) { Icon(Icons.Filled.PictureAsPdf, null); HSpace(6); Text("PDF Diakona") }
            }
        }
        item {
            CalendarCard(
                month = month, today = today, marked = byId.keys, admin = admin,
                onPrev = { month = month.minusMonths(1) }, onNext = { month = month.plusMonths(1) }
            ) { date ->
                if (admin) {
                    if (Schedule.editable(date)) editDate = date
                } else if (byId.containsKey(date.toString())) detail = date
            }
        }
        if (admin) {
            item {
                Text(
                    "Tsindrio ny daty Alarobia, Zoma na Sabata mba hameno na hanova ny fandaharana.",
                    color = MaterialTheme.colorScheme.outline
                )
            }
        }
        item { SectionTitle("Fandaharana ho avy") }
        if (upcoming.isEmpty()) {
            item { Text("Tsy mbola misy fandaharana voasoratra.", color = MaterialTheme.colorScheme.outline) }
        }
        items(upcoming, key = { it.second.id }) { (d, doc) ->
            ScheduleCard(d, doc, rot, admin, { editDate = d }, { delDate = d })
        }
        if (past.isNotEmpty()) {
            item {
                TextButton(onClick = { showPast = !showPast }) {
                    Text(if (showPast) "Afeno ny efa lasa" else "Hijery ny efa lasa (${past.size})")
                }
            }
        }
        if (showPast) {
            items(past, key = { "p" + it.second.id }) { (d, doc) ->
                ScheduleCard(d, doc, rot, admin, { editDate = d }, { delDate = d })
            }
        }
    }

    editDate?.let { d ->
        ScheduleEditor(
            date = d, doc = byId[d.toString()], rot = rot, members = members, deptNames = depts.map { it.name },
            onClose = { editDate = null },
            onSave = { data ->
                if (data == null) {
                    if (byId.containsKey(d.toString())) vm.remove("schedule", d.toString())
                } else vm.save("schedule", d.toString(), data)
                editDate = null
            }
        )
    }
    detail?.let { d ->
        val doc = byId[d.toString()]
        if (doc != null) {
            AlertDialog(
                onDismissRequest = { detail = null },
                title = { Text(MG.full(d)) },
                text = { Column(Modifier.verticalScroll(rememberScrollState())) { ScheduleBody(d, doc, rot) } },
                confirmButton = { TextButton(onClick = { detail = null }) { Text("Akatona") } }
            )
        }
    }
    delDate?.let { d ->
        ConfirmDialog("Hofafana ve ny fandaharana amin'ny ${MG.full(d)}?", { vm.remove("schedule", d.toString()) }) { delDate = null }
    }
}

@Composable
private fun CalendarCard(
    month: YearMonth, today: LocalDate, marked: Set<String>, admin: Boolean,
    onPrev: () -> Unit, onNext: () -> Unit, onPick: (LocalDate) -> Unit
) {
    ItemCard {
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onPrev) { Icon(Icons.Filled.KeyboardArrowLeft, "Volana taloha") }
            Text(
                "${MG.monthsTitle[month.monthValue - 1]} ${month.year}",
                Modifier.weight(1f), textAlign = TextAlign.Center, style = MaterialTheme.typography.titleMedium
            )
            IconButton(onClick = onNext) { Icon(Icons.Filled.KeyboardArrowRight, "Volana manaraka") }
        }
        Row {
            MG.daysShort.forEach {
                Text(
                    it, Modifier.weight(1f), textAlign = TextAlign.Center, fontSize = 12.sp,
                    color = MaterialTheme.colorScheme.outline, fontWeight = FontWeight.SemiBold
                )
            }
        }
        val offset = month.atDay(1).dayOfWeek.value - 1
        val total = month.lengthOfMonth()
        val rows = (offset + total + 6) / 7
        for (r in 0 until rows) {
            Row {
                for (c in 0 until 7) {
                    val day = r * 7 + c - offset + 1
                    if (day in 1..total) {
                        val date = month.atDay(day)
                        val isMarked = marked.contains(date.toString())
                        DayCell(
                            date, isMarked, date == today,
                            active = if (admin) Schedule.editable(date) else isMarked,
                            onClick = { onPick(date) }
                        )
                    } else {
                        Spacer(Modifier.weight(1f).height(48.dp))
                    }
                }
            }
        }
    }
}

@Composable
private fun RowScope.DayCell(date: LocalDate, marked: Boolean, isToday: Boolean, active: Boolean, onClick: () -> Unit) {
    val c = MaterialTheme.colorScheme
    Box(
        Modifier
            .weight(1f)
            .height(48.dp)
            .padding(2.dp)
            .clip(CircleShape)
            .background(
                when {
                    isToday -> Pal.Royal
                    active -> c.primaryContainer.copy(alpha = 0.55f)
                    else -> Color.Transparent
                }
            )
            .clickable(enabled = active, onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Text(
            date.dayOfMonth.toString(),
            color = when {
                isToday -> Color.White
                active -> c.onSurface
                else -> c.outline.copy(alpha = 0.6f)
            },
            fontWeight = if (active || isToday) FontWeight.Bold else FontWeight.Normal
        )
        if (marked) {
            Box(
                Modifier
                    .align(Alignment.BottomCenter)
                    .padding(bottom = 5.dp)
                    .size(6.dp)
                    .background(Pal.Gold, CircleShape)
            )
        }
    }
}

@Composable
private fun ScheduleCard(
    date: LocalDate, doc: Doc, rot: Doc?, admin: Boolean, onEdit: () -> Unit, onDelete: () -> Unit
) {
    ItemCard {
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconBubble(Icons.Filled.CalendarMonth, Color(0xFF0E9F94), 40)
            HSpace(10)
            Text(MG.full(date), Modifier.weight(1f), style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.primary)
            if (admin) AdminActions(onEdit, onDelete)
        }
        Spacer(Modifier.height(6.dp))
        ScheduleBody(date, doc, rot)
    }
}

@Composable
private fun InfoLine(label: String, values: List<String>) {
    if (values.isEmpty()) return
    Row(Modifier.padding(vertical = 3.dp)) {
        Text("$label:", Modifier.weight(0.42f), color = MaterialTheme.colorScheme.onSurfaceVariant)
        Column(Modifier.weight(0.58f)) { values.forEach { Text(it, fontWeight = FontWeight.Bold) } }
    }
}

@Composable
fun ScheduleBody(date: LocalDate, doc: Doc, rot: Doc?) {
    if (doc.bool("special")) {
        Text("Sabata manokana", fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.secondary)
        InfoLine("Ho an'ny", doc.list("specialFor"))
        InfoLine("Mpandrindra ny fotoana", doc.list("coordinator"))
        return
    }
    var lastGroup: String? = null
    Schedule.sections(date.dayOfWeek).forEach { s ->
        val lines = s.fields.map { f -> f to Schedule.values(doc, s, f, date, rot) }.filter { it.second.isNotEmpty() }
        val others = if (s.hasOthers) doc.others().filter { it.program.isNotBlank() || it.persons.isNotEmpty() } else emptyList()
        val tail = s.lastFields.map { f -> f to Schedule.values(doc, s, f, date, rot) }.filter { it.second.isNotEmpty() }
        if (lines.isEmpty() && others.isEmpty() && tail.isEmpty()) return@forEach
        if (s.group != null && s.group != lastGroup) {
            lastGroup = s.group
            Spacer(Modifier.height(8.dp))
            Text(s.group, fontWeight = FontWeight.Bold, fontSize = 18.sp, color = MaterialTheme.colorScheme.secondary)
            HorizontalDivider(Modifier.padding(vertical = 4.dp))
        }
        Text(s.title, Modifier.padding(top = 6.dp), fontWeight = FontWeight.SemiBold, color = MaterialTheme.colorScheme.tertiary)
        lines.forEach { (f, v) ->
            InfoLine(f.label, v)
            if (f.theme) {
                val t = Schedule.auto(rot, "theme", date)
                if (t.isNotBlank()) Text("Lohahevitra: $t", fontSize = 13.sp, fontStyle = FontStyle.Italic, color = MaterialTheme.colorScheme.outline)
            }
        }
        others.forEach { InfoLine(it.program.ifBlank { "Hafa" }, it.persons) }
        tail.forEach { (f, v) -> InfoLine(f.label, v) }
    }
}

private class OtherState(program: String, persons: List<String>) {
    var program by mutableStateOf(program)
    val persons = MultiState(persons)
}

@Composable
private fun ScheduleEditor(
    date: LocalDate, doc: Doc?, rot: Doc?, members: List<String>, deptNames: List<String>,
    onClose: () -> Unit, onSave: (Map<String, Any?>?) -> Unit
) {
    val sections = remember(date) { Schedule.sections(date.dayOfWeek) }
    val multis = remember {
        HashMap<String, MultiState>().also { m ->
            sections.forEach { s ->
                (s.fields + s.lastFields).forEach { f ->
                    if (f.kind != Kind.TEXT) m[Schedule.key(s, f)] = MultiState(Schedule.values(doc, s, f, date, rot))
                }
            }
        }
    }
    val singles = remember {
        mutableStateMapOf<String, String>().also { m ->
            sections.forEach { s ->
                (s.fields + s.lastFields).forEach { f ->
                    if (f.kind == Kind.TEXT) m[Schedule.key(s, f)] = doc?.str(Schedule.key(s, f)).orEmpty()
                }
            }
        }
    }
    val isSaturday = date.dayOfWeek == DayOfWeek.SATURDAY
    var special by remember { mutableStateOf(doc?.bool("special") ?: false) }
    val specialFor = rememberMulti(doc?.list("specialFor") ?: emptyList())
    val coordinator = rememberMulti(doc?.list("coordinator") ?: emptyList())
    val others = remember {
        mutableStateListOf<OtherState>().also { l -> doc?.others()?.forEach { l.add(OtherState(it.program, it.persons)) } }
    }

    FullScreenForm(
        title = MG.full(date),
        onClose = onClose,
        onSave = {
            val data = mutableMapOf<String, Any?>()
            if (special && isSaturday) {
                data["special"] = true
                data["specialFor"] = specialFor.all()
                data["coordinator"] = coordinator.all()
            } else {
                sections.forEach { s ->
                    (s.fields + s.lastFields).forEach { f ->
                        val k = Schedule.key(s, f)
                        if (f.kind == Kind.TEXT) {
                            val v = singles[k].orEmpty().trim()
                            if (v.isNotEmpty()) data[k] = v
                        } else {
                            val l = multis[k]?.all().orEmpty()
                            val autoV = if (f.auto != null) Schedule.autoList(rot, f.auto, date) else emptyList()
                            if (l.isNotEmpty() && l != autoV) data[k] = l
                        }
                    }
                }
                val o = others
                    .map { mapOf("program" to it.program.trim(), "persons" to it.persons.all()) }
                    .filter { (it["program"] as String).isNotEmpty() || (it["persons"] as List<*>).isNotEmpty() }
                if (o.isNotEmpty()) data["others"] = o
            }
            if (data.isEmpty()) onSave(null) else {
                data["date"] = date.toString()
                onSave(data)
            }
        }
    ) {
        if (isSaturday) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("Sabata manokana", Modifier.weight(1f), style = MaterialTheme.typography.titleMedium)
                Switch(checked = special, onCheckedChange = { special = it })
            }
        }
        if (special && isSaturday) {
            MultiField("Sabata manokana ho an'ny", specialFor, deptNames, placeholder = "Soraty eto")
            MultiField("Mpandrindra ny fotoana", coordinator, members)
        } else {
            var lastGroup: String? = null
            sections.forEach { s ->
                if (s.group != null && s.group != lastGroup) {
                    lastGroup = s.group
                    Text(s.group, fontWeight = FontWeight.Bold, fontSize = 20.sp, color = MaterialTheme.colorScheme.secondary, modifier = Modifier.padding(top = 10.dp))
                    HorizontalDivider()
                }
                SectionTitle(s.title)
                s.fields.forEach { f -> EditorField(Schedule.key(s, f), f.label, f.kind, singles, multis, members, deptNames) {
                    if (f.theme) Text("Lohahevitra amin'ity Sabata ity: ${Schedule.auto(rot, "theme", date)}", fontSize = 13.sp, color = MaterialTheme.colorScheme.outline)
                    if (f.auto != null) Text("Mandeha ho azy araka ny rotation (azo ovaina).", fontSize = 12.sp, color = MaterialTheme.colorScheme.outline)
                } }
                if (s.hasOthers) {
                    SectionTitle("Hafa")
                    others.forEachIndexed { i, o ->
                        ItemCard {
                            AppTextField("Fandaharana", o.program, { o.program = it })
                            VSpace(8)
                            MultiField("Anarana", o.persons, members)
                            TextButton(onClick = { others.removeAt(i) }) { Text("Esory", color = MaterialTheme.colorScheme.error) }
                        }
                    }
                    OutlinedButton(onClick = { others.add(OtherState("", emptyList())) }) {
                        Icon(Icons.Filled.Add, null); HSpace(6); Text("Hanampy fandaharana hafa")
                    }
                }
                s.lastFields.forEach { f -> EditorField(Schedule.key(s, f), f.label, f.kind, singles, multis, members, deptNames) {} }
            }
        }
    }
}

@Composable
private fun EditorField(
    key: String, label: String, kind: Kind,
    singles: MutableMap<String, String>, multis: Map<String, MultiState>,
    members: List<String>, deptNames: List<String>,
    footer: @Composable () -> Unit
) {
    when (kind) {
        Kind.TEXT -> AppTextField(label, singles[key].orEmpty(), { singles[key] = it })
        Kind.NAME -> multis[key]?.let { MultiField(label, it, members) }
        Kind.DEPTS -> multis[key]?.let { MultiField(label, it, deptNames, placeholder = "Soraty eto ny sampana") }
    }
    footer()
}
