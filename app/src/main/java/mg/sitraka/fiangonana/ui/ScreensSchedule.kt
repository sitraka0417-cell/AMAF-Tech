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
    fun exportLeaders() {
        val cells = Exports.leaderCells(month, entries, rot)
        if (cells.isEmpty()) {
            Exports.toast(ctx, "Tsy misy fandaharana amin'ity volana ity.")
            return
        }
        scope.launch {
            try {
                Exports.exportMasonry(
                    ctx, "Mpitarika-$month.pdf",
                    "Mpitarika · ${MG.monthsTitle[month.monthValue - 1]} ${month.year}", "Fitarihana fotoana", cells
                )
            } catch (e: Exception) {
                Exports.toast(ctx, "Tsy vita ny PDF.")
            }
        }
    }
    fun exportDeacons() {
        scope.launch {
            try {
                Exports.exportAndShare(ctx, "Diakona-miasa-$month.pdf", listOf(Exports.deaconPage(month, byId, rot)))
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
                    onClick = { exportLeaders() },
                    modifier = Modifier.weight(1f)
                ) { Icon(Icons.Filled.PictureAsPdf, null); HSpace(6); Text("PDF Mpitarika") }
                OutlinedButton(
                    onClick = { exportDeacons() },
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
            date = d, doc = byId[d.toString()], rot = rot, members = members, deptNames = depts.map { it.name }, allDocs = docs,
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
    date: LocalDate, doc: Doc?, rot: Doc?, members: List<String>, deptNames: List<String>, allDocs: List<Doc>,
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
            MultiField("Mpandrindra ny fotoana", coordinator, members, single = true)
        } else {
            val dupes = weekDuplicates(date, sections, multis, allDocs, rot)
            if (dupes.isNotEmpty()) DuplicateWarning(dupes)
            var lastGroup: String? = null
            sections.forEach { s ->
                if (s.group != null && s.group != lastGroup) {
                    lastGroup = s.group
                    Text(s.group, fontWeight = FontWeight.Bold, fontSize = 20.sp, color = MaterialTheme.colorScheme.secondary, modifier = Modifier.padding(top = 10.dp))
                    HorizontalDivider()
                }
                SectionTitle(s.title)
                s.fields.forEach { f -> EditorField(Schedule.key(s, f), f.label, f.kind, f.multi, singles, multis, members, deptNames) {
                    if (f.theme) Text("Lohahevitra amin'ity Sabata ity: ${Schedule.auto(rot, "theme", date)}", fontSize = 13.sp, color = MaterialTheme.colorScheme.outline)
                    if (f.auto != null) Text("Mandeha ho azy araka ny rotation (azo ovaina).", fontSize = 12.sp, color = MaterialTheme.colorScheme.outline)
                } }
                if (s.hasOthers) {
                    SectionTitle("Hafa")
                    others.forEachIndexed { i, o ->
                        ItemCard {
                            AppTextField("Fandaharana", o.program, { o.program = it })
                            VSpace(8)
                            MultiField("Anarana", o.persons, members, single = true)
                            TextButton(onClick = { others.removeAt(i) }) { Text("Esory", color = MaterialTheme.colorScheme.error) }
                        }
                    }
                    OutlinedButton(onClick = { others.add(OtherState("", emptyList())) }) {
                        Icon(Icons.Filled.Add, null); HSpace(6); Text("Hanampy fandaharana hafa")
                    }
                }
                s.lastFields.forEach { f -> EditorField(Schedule.key(s, f), f.label, f.kind, f.multi, singles, multis, members, deptNames) {} }
            }
        }
    }
}

@Composable
private fun EditorField(
    key: String, label: String, kind: Kind, multi: Boolean,
    singles: MutableMap<String, String>, multis: Map<String, MultiState>,
    members: List<String>, deptNames: List<String>,
    footer: @Composable () -> Unit
) {
    when (kind) {
        Kind.TEXT -> AppTextField(label, singles[key].orEmpty(), { singles[key] = it })
        Kind.NAME -> multis[key]?.let { MultiField(label, it, members, single = !multi) }
        Kind.DEPTS -> multis[key]?.let { MultiField(label, it, deptNames, placeholder = "Soraty eto ny sampana") }
    }
    footer()
}

private fun roleLabel(s: mg.sitraka.fiangonana.data.SectionDef, f: mg.sitraka.fiangonana.data.FieldDef) =
    if (f.key == "leader") "Mpitarika ${s.title}" else "${f.label} (${s.title})"

/** Anarana miverina in-2 na maromaro tanatin'ny herinandro iray (miaraka amin'ny andraikitra sy andro) */
private fun weekDuplicates(
    date: LocalDate,
    sections: List<mg.sitraka.fiangonana.data.SectionDef>,
    multis: Map<String, MultiState>,
    allDocs: List<Doc>,
    rot: Doc?
): List<Pair<String, List<String>>> {
    val weekStart = date.minusDays((date.dayOfWeek.value - 1).toLong())
    val weekEnd = weekStart.plusDays(6)
    class Hit(val name: String, val role: String, val date: LocalDate)
    val hits = mutableListOf<Hit>()
    for (d in allDocs) {
        val dd = MG.parse(d.id) ?: continue
        if (dd == date || dd.isBefore(weekStart) || dd.isAfter(weekEnd)) continue
        for (s in Schedule.sections(dd.dayOfWeek)) {
            for (f in s.fields + s.lastFields) {
                if (f.kind != Kind.NAME) continue
                Schedule.values(d, s, f, dd, rot).forEach { hits += Hit(it, roleLabel(s, f), dd) }
            }
        }
    }
    for (s in sections) {
        for (f in s.fields + s.lastFields) {
            if (f.kind != Kind.NAME) continue
            multis[Schedule.key(s, f)]?.all().orEmpty().forEach { hits += Hit(it, roleLabel(s, f), date) }
        }
    }
    val groups = mutableListOf<MutableList<Hit>>()
    for (h in hits) {
        val g = groups.firstOrNull { mg.sitraka.fiangonana.util.NameMatch.same(it[0].name, h.name) }
        if (g != null) g += h else groups += mutableListOf(h)
    }
    return groups
        .filter { it.size >= 2 && it.any { h -> h.date == date } }
        .map { g -> g[0].name to g.map { "${it.role} · ${MG.dayName(it.date)} ${it.date.dayOfMonth}" } }
}

@Composable
private fun DuplicateWarning(items: List<Pair<String, List<String>>>) {
    Surface(color = MaterialTheme.colorScheme.errorContainer, shape = androidx.compose.foundation.shape.RoundedCornerShape(18.dp)) {
        Column(Modifier.fillMaxWidth().padding(14.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Filled.Warning, null, tint = MaterialTheme.colorScheme.error)
                HSpace(8)
                Text("Miverina in-2 tanatin'ny herinandro", fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onErrorContainer)
            }
            items.forEach { (name, roles) ->
                Spacer(Modifier.height(6.dp))
                Text(name, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onErrorContainer)
                roles.forEach { Text("• $it", fontSize = 14.sp, color = MaterialTheme.colorScheme.onErrorContainer) }
            }
        }
    }
}
