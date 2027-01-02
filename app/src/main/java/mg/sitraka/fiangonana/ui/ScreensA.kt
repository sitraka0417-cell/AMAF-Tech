package mg.sitraka.fiangonana.ui

import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.*
import androidx.compose.foundation.lazy.grid.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import mg.sitraka.fiangonana.data.Announcement
import mg.sitraka.fiangonana.data.Department
import mg.sitraka.fiangonana.data.Elder
import mg.sitraka.fiangonana.data.Role
import mg.sitraka.fiangonana.data.Urgent
import mg.sitraka.fiangonana.util.MG
import java.time.LocalDate

data class MenuItem(val key: String, val title: String, val icon: ImageVector, val colors: List<Color>, val adminOnly: Boolean = false)

val MENU = listOf(
    MenuItem("ann", "Filazan-draharaha", Icons.Filled.Campaign, listOf(Color(0xFF2F6BFF), Color(0xFF0B2A9C))),
    MenuItem("sched", "Fitarihana fotoana", Icons.Filled.CalendarMonth, listOf(Color(0xFF22C7B8), Color(0xFF0A6F7C))),
    MenuItem("dept", "Sampana", Icons.Filled.Groups, listOf(Color(0xFF9B6BFF), Color(0xFF4B2A9E))),
    MenuItem("urgent", "Maika", Icons.Filled.NotificationsActive, listOf(Color(0xFFFF6A4D), Color(0xFFBE1E14))),
    MenuItem("sabbath", "Sabata", Icons.Filled.WbTwilight, listOf(Color(0xFFFFC23D), Color(0xFFD9770F))),
    MenuItem("prayer", "Vavaka", Icons.Filled.VolunteerActivism, listOf(Color(0xFFF0509A), Color(0xFF9A1F63))),
    MenuItem("elders", "Loholona", Icons.Filled.SupervisorAccount, listOf(Color(0xFF4CCB6F), Color(0xFF16733C))),
    MenuItem("contacts", "Fifandraisana", Icons.Filled.Contacts, listOf(Color(0xFF39B8F5), Color(0xFF0F5BA8))),
    MenuItem("msg", "Hafatra", Icons.Filled.Forum, listOf(Color(0xFF7A86E0), Color(0xFF2B3792))),
    MenuItem("registre", "Registre en ligne", Icons.Filled.Language, listOf(Color(0xFF2F8CFF), Color(0xFF0A4DA2)), true),
    MenuItem("notes", "Naoty", Icons.Filled.Description, listOf(Color(0xFF8E7CF0), Color(0xFF4B34B0)), true),
    MenuItem("committee", "Komity", Icons.Filled.Gavel, listOf(Color(0xFF26B38A), Color(0xFF0B6B52)), true)
)

@Composable
fun BoxScope.AddFab(onClick: () -> Unit) {
    FloatingActionButton(
        onClick = onClick,
        modifier = Modifier.align(Alignment.BottomEnd).padding(end = 20.dp, bottom = 96.dp),
        shape = androidx.compose.foundation.shape.CircleShape,
        containerColor = Pal.Royal,
        contentColor = Color.White
    ) { Icon(Icons.Filled.Add, "Hanampy", Modifier.size(30.dp)) }
}

// ======================= ACCUEIL =======================
@Composable
fun HomeScreen(vm: AppViewModel, admin: Boolean, onOpen: (String) -> Unit) {
    val unreadAnn by vm.unreadAnn.collectAsState()
    val unreadUrg by vm.unreadUrgent.collectAsState()
    val unreadMsg by vm.unreadMsg.collectAsState()
    val tick = rememberSabbathTick()
    val badges = mapOf("ann" to unreadAnn, "urgent" to unreadUrg, "msg" to unreadMsg)

    LazyVerticalGrid(
        columns = GridCells.Fixed(2),
        contentPadding = PaddingValues(16.dp, 8.dp, 16.dp, 120.dp),
        horizontalArrangement = Arrangement.spacedBy(14.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
        modifier = Modifier.fillMaxSize()
    ) {
        item(span = { GridItemSpan(maxLineSpan) }) {
            val shape = RoundedCornerShape(28.dp)
            Box(
                Modifier
                    .fillMaxWidth()
                    .shadow(14.dp, shape, ambientColor = Pal.Navy, spotColor = Pal.Navy)
                    .clip(shape)
                    .background(Brush.linearGradient(listOf(Pal.Navy, Color(0xFF123BA8), Pal.Royal)))
                    .drawBehind {
                        drawCircle(Color(0x33FFD666), radius = size.height * 0.95f, center = Offset(size.width * 0.98f, size.height * 0.05f))
                        drawCircle(Color(0x22FFFFFF), radius = size.height * 0.55f, center = Offset(size.width * 0.85f, size.height * 0.95f))
                    }
                    .padding(18.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    LogoMark(76)
                    Spacer(Modifier.width(14.dp))
                    Column {
                        Text(stringResource(mg.sitraka.fiangonana.R.string.app_name), color = Color.White, fontSize = 24.sp, fontWeight = FontWeight.Bold)
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Filled.LocationOn, null, tint = Pal.GoldLight, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text(
                                tick.loc.place ?: "%.2f, %.2f".format(tick.loc.lat, tick.loc.lng),
                                color = Color(0xFFDCE7FF), fontSize = 13.sp, maxLines = 1
                            )
                        }
                        Text(MG.full(LocalDate.now()), color = Color(0xFFDCE7FF), fontSize = 15.sp, fontStyle = FontStyle.Italic)
                        Spacer(Modifier.height(8.dp))
                        Text(
                            (if (tick.st.inSabbath) "Sabata mifarana afaka " else "Sabata afaka ") + fmtShort(tick.st.target - tick.now),
                            color = Color(0xFF3A2A00), fontSize = 14.sp, fontWeight = FontWeight.Bold,
                            modifier = Modifier
                                .background(Brush.horizontalGradient(listOf(Pal.GoldLight, Pal.Gold)), RoundedCornerShape(50))
                                .padding(horizontal = 12.dp, vertical = 5.dp)
                        )
                        if (admin) {
                            Text(
                                "Mode Admin", color = Color.White, fontSize = 13.sp,
                                modifier = Modifier
                                    .padding(top = 8.dp)
                                    .background(Color(0x33FFFFFF), RoundedCornerShape(50))
                                    .padding(horizontal = 10.dp, vertical = 2.dp)
                            )
                        }
                    }
                }
            }
        }
        items(MENU.filter { !it.adminOnly || admin }) { m ->
            MenuCard(m.title, m.icon, m.colors, badges[m.key] ?: 0, Modifier.fillMaxWidth().height(112.dp)) { onOpen(m.key) }
        }
    }
}

// ======================= FILAZAN-DRAHARAHA =======================
private val FROM_OPTIONS = listOf("Foibe manerantany", "Division", "Union", "FMC", "Région", "District", "Secteur", "Fiangonana")
private val DEPT_TYPES = listOf("Sampana", "Departemanta")

@Composable
fun AnnouncementsScreen(vm: AppViewModel, admin: Boolean) {
    val list by vm.announcements.collectAsState()
    val read by vm.readAnn.collectAsState()
    var editing by remember { mutableStateOf<Announcement?>(null) }
    var creating by remember { mutableStateOf(false) }
    var deleting by remember { mutableStateOf<Announcement?>(null) }
    val latest by rememberUpdatedState(list)
    DisposableEffect(admin) { onDispose { if (!admin) vm.markAnnRead(latest.map { it.id }) } }

    Box(Modifier.fillMaxSize()) {
        if (list.isEmpty()) {
            EmptyState(Icons.Filled.Campaign, "Tsy mbola misy filazana.")
        } else {
            LazyColumn(contentPadding = PaddingValues(16.dp, 8.dp, 16.dp, 180.dp)) {
                itemsIndexed(list, key = { _, a -> a.id }) { i, a ->
                    if (i > 0) {
                        if (list[i - 1].date != a.date) {
                            Box(
                                Modifier.fillMaxWidth().padding(vertical = 14.dp).height(3.dp).clip(RoundedCornerShape(50))
                                    .background(Brush.horizontalGradient(listOf(Color.Transparent, Pal.Gold, Color.Transparent)))
                            )
                        } else Spacer(Modifier.height(12.dp))
                    }
                    val isNew = !admin && a.id !in read
                    ItemCard(highlight = isNew) {
                        Row(verticalAlignment = Alignment.Top) {
                            IconBubble(Icons.Filled.Campaign)
                            Spacer(Modifier.width(12.dp))
                            Column(Modifier.weight(1f)) {
                                Text(
                                    MG.parse(a.date)?.let { MG.full(it) } ?: a.date,
                                    style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.primary
                                )
                                if (a.from.isNotBlank()) Text(
                                    "Filazana avy amin'ny ${a.from}",
                                    color = MaterialTheme.colorScheme.tertiary, fontWeight = FontWeight.SemiBold
                                )
                                if (a.deptName.isNotBlank()) Text(
                                    "${a.deptType} ${a.deptName}",
                                    color = MaterialTheme.colorScheme.secondary, fontWeight = FontWeight.Bold
                                )
                            }
                            if (isNew) NewPill()
                            if (admin) AdminActions({ editing = a }, { deleting = a })
                        }
                        Spacer(Modifier.height(10.dp))
                        Text(a.content, style = MaterialTheme.typography.bodyLarge)
                    }
                }
            }
        }
        if (admin) AddFab { creating = true }
    }

    if (creating || editing != null) {
        val init = editing
        var date by remember { mutableStateOf(init?.date ?: LocalDate.now().toString()) }
        var from by remember { mutableStateOf(init?.from?.ifBlank { null } ?: "FMC") }
        var type by remember { mutableStateOf(init?.deptType?.ifBlank { null } ?: "Sampana") }
        var dept by remember { mutableStateOf(init?.deptName ?: "") }
        var content by remember { mutableStateOf(init?.content ?: "") }
        FullScreenForm(
            title = if (init == null) "Filazana vaovao" else "Hanova filazana",
            onClose = { creating = false; editing = null },
            saveEnabled = content.isNotBlank(),
            onSave = {
                val id = init?.id ?: vm.newId("announcements")
                vm.save("announcements", id, mapOf(
                    "date" to date, "from" to from, "deptType" to type, "deptName" to dept.trim(),
                    "content" to content.trim(), "createdAt" to (init?.createdAt ?: System.currentTimeMillis())
                ))
                creating = false; editing = null
            }
        ) {
            DateField("Daty", date) { date = it }
            SpinnerField("Filazana avy amin'ny", FROM_OPTIONS, from) { from = it }
            SpinnerField("Karazana", DEPT_TYPES, type) { type = it }
            AppTextField("Anaran'ny ${type.lowercase()} (tsy voatery)", dept, { dept = it })
            AppTextField("Votoaty", content, { content = it }, singleLine = false, minLines = 6)
        }
    }
    deleting?.let { d -> ConfirmDialog("Hofafana ve ity filazana ity?", { vm.remove("announcements", d.id) }) { deleting = null } }
}

// ======================= MAIKA =======================
@Composable
fun UrgentScreen(vm: AppViewModel, admin: Boolean) {
    val list by vm.urgent.collectAsState()
    val read by vm.readUrg.collectAsState()
    var editing by remember { mutableStateOf<Urgent?>(null) }
    var creating by remember { mutableStateOf(false) }
    var deleting by remember { mutableStateOf<Urgent?>(null) }
    val latest by rememberUpdatedState(list)
    DisposableEffect(admin) { onDispose { if (!admin) vm.markUrgRead(latest.map { it.id }) } }

    Box(Modifier.fillMaxSize()) {
        if (list.isEmpty()) {
            EmptyState(Icons.Filled.NotificationsActive, "Tsy misy filazana maika ankehitriny.")
        } else {
            LazyColumn(
                contentPadding = PaddingValues(16.dp, 8.dp, 16.dp, 180.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                items(list, key = { it.id }) { u ->
                    val isNew = !admin && u.id !in read
                    ItemCard(highlight = isNew) {
                        Row(verticalAlignment = Alignment.Top) {
                            IconBubble(Icons.Filled.Warning, Color(0xFFD82B1E))
                            Spacer(Modifier.width(12.dp))
                            Column(Modifier.weight(1f)) {
                                Text(u.reason.ifBlank { "Filazana maika" }, fontWeight = FontWeight.Bold, color = Color(0xFFC2271D), fontSize = 18.sp)
                                Text(MG.dateTime(u.createdAt), color = MaterialTheme.colorScheme.outline, fontSize = 13.sp)
                            }
                            if (isNew) NewPill()
                            if (admin) AdminActions({ editing = u }, { deleting = u })
                        }
                        Spacer(Modifier.height(8.dp))
                        Text(u.content, style = MaterialTheme.typography.bodyLarge)
                    }
                }
            }
        }
        if (admin) AddFab { creating = true }
    }

    if (creating || editing != null) {
        val init = editing
        var reason by remember { mutableStateOf(init?.reason ?: "") }
        var content by remember { mutableStateOf(init?.content ?: "") }
        FullScreenForm(
            title = if (init == null) "Filazana maika vaovao" else "Hanova filazana maika",
            onClose = { creating = false; editing = null },
            saveEnabled = content.isNotBlank(),
            saveLabel = if (init == null) "Alefa" else "Tehirizina",
            onSave = {
                val id = init?.id ?: vm.newId("urgent")
                vm.save("urgent", id, mapOf(
                    "reason" to reason.trim(), "content" to content.trim(),
                    "createdAt" to (init?.createdAt ?: System.currentTimeMillis())
                ), if (init == null) "Lasa ny filazana maika" else "Voatahiry")
                creating = false; editing = null
            }
        ) {
            AppTextField("Antony / lohateny", reason, { reason = it })
            AppTextField("Votoaty", content, { content = it }, singleLine = false, minLines = 5)
            Text(
                "Ho tonga amin'ny mpampiasa rehetra ho notification rehefa misy internet ny finday.",
                color = MaterialTheme.colorScheme.outline
            )
        }
    }
    deleting?.let { d -> ConfirmDialog("Hofafana ve ity filazana maika ity?", { vm.remove("urgent", d.id) }) { deleting = null } }
}

// ======================= SAMPANA =======================
private class RoleState(role: String, names: List<String>) {
    var role by mutableStateOf(role)
    val names = MultiState(names)
}

@Composable
fun DepartmentsScreen(vm: AppViewModel, admin: Boolean) {
    val list by vm.departments.collectAsState()
    val members by vm.members.collectAsState()
    var editing by remember { mutableStateOf<Department?>(null) }
    var creating by remember { mutableStateOf(false) }
    var deleting by remember { mutableStateOf<Department?>(null) }

    Box(Modifier.fillMaxSize()) {
        if (list.isEmpty()) {
            EmptyState(Icons.Filled.Groups, "Tsy mbola misy sampana voasoratra.")
        } else {
            LazyColumn(
                contentPadding = PaddingValues(16.dp, 8.dp, 16.dp, 180.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                items(list, key = { it.id }) { d ->
                    var open by remember { mutableStateOf(false) }
                    ItemCard(onClick = { open = !open }) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            IconBubble(Icons.Filled.Groups, Color(0xFF6B3FD0))
                            HSpace(12)
                            Text(d.name, Modifier.weight(1f), style = MaterialTheme.typography.titleMedium)
                            if (admin) AdminActions({ editing = d }, { deleting = d })
                            Icon(if (open) Icons.Filled.ExpandLess else Icons.Filled.ExpandMore, null)
                        }
                        if (open) {
                            Spacer(Modifier.height(8.dp))
                            if (d.roles.isEmpty()) Text("Tsy mbola misy mpitantana voasoratra.", color = MaterialTheme.colorScheme.outline)
                            d.roles.forEach { r ->
                                Row(Modifier.padding(vertical = 5.dp)) {
                                    Text(r.role, Modifier.weight(0.42f), color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    Column(Modifier.weight(0.58f)) {
                                        r.names.forEach { Text(it, fontWeight = FontWeight.Bold) }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
        if (admin) AddFab { creating = true }
    }

    if (creating || editing != null) {
        val init = editing
        var name by remember { mutableStateOf(init?.name ?: "") }
        val roles = remember {
            mutableStateListOf<RoleState>().also { l ->
                (init?.roles ?: listOf(Role("", emptyList()))).forEach { l.add(RoleState(it.role, it.names)) }
            }
        }
        FullScreenForm(
            title = if (init == null) "Sampana vaovao" else "Hanova sampana",
            onClose = { creating = false; editing = null },
            saveEnabled = name.isNotBlank(),
            onSave = {
                val id = init?.id ?: vm.newId("departments")
                vm.save("departments", id, mapOf(
                    "name" to name.trim(),
                    "roles" to roles.map { mapOf("role" to it.role.trim(), "names" to it.names.all()) }
                        .filter { (it["role"] as String).isNotEmpty() || (it["names"] as List<*>).isNotEmpty() },
                    "createdAt" to (init?.createdAt ?: System.currentTimeMillis())
                ))
                creating = false; editing = null
            }
        ) {
            AppTextField("Anaran'ny sampana", name, { name = it })
            SectionTitle("Andraikitra sy anarana")
            roles.forEachIndexed { i, r ->
                ItemCard {
                    AppTextField("Andraikitra (oh: Filoha)", r.role, { r.role = it })
                    VSpace(8)
                    MultiField("Anarana (afaka maromaro)", r.names, members)
                    TextButton(onClick = { roles.removeAt(i) }) { Text("Esory ity andraikitra ity", color = MaterialTheme.colorScheme.error) }
                }
            }
            OutlinedButton(onClick = { roles.add(RoleState("", emptyList())) }) {
                Icon(Icons.Filled.Add, null); HSpace(6); Text("Hanampy andraikitra")
            }
        }
    }
    deleting?.let { d -> ConfirmDialog("Hofafana ve ny sampana ${d.name}?", { vm.remove("departments", d.id) }) { deleting = null } }
}

// ======================= LOHOLONA =======================
@Composable
fun EldersScreen(vm: AppViewModel, admin: Boolean) {
    val list by vm.elders.collectAsState()
    val members by vm.members.collectAsState()
    val depts by vm.departments.collectAsState()
    var editing by remember { mutableStateOf<Elder?>(null) }
    var creating by remember { mutableStateOf(false) }
    var deleting by remember { mutableStateOf<Elder?>(null) }

    Box(Modifier.fillMaxSize()) {
        if (list.isEmpty()) {
            EmptyState(Icons.Filled.SupervisorAccount, "Tsy mbola misy loholona voasoratra.")
        } else {
            LazyColumn(
                contentPadding = PaddingValues(16.dp, 8.dp, 16.dp, 180.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                items(list, key = { it.id }) { e ->
                    ItemCard(highlight = e.first) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            IconBubble(if (e.first) Icons.Filled.Star else Icons.Filled.Person, if (e.first) Color(0xFFE59A0A) else Color(0xFF1E9A52))
                            HSpace(12)
                            Column(Modifier.weight(1f)) {
                                Text(e.name, style = MaterialTheme.typography.titleMedium)
                                if (e.depts.isNotEmpty()) Text(
                                    (if (e.depts.size > 1) "Sampana: " else "Sampana: ") + e.depts.joinToString(", "),
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                if (e.first) Text("Loholona voalohany", color = MaterialTheme.colorScheme.secondary, fontWeight = FontWeight.Bold)
                            }
                            if (admin) AdminActions({ editing = e }, { deleting = e })
                        }
                    }
                }
            }
        }
        if (admin) AddFab { creating = true }
    }

    if (creating || editing != null) {
        val init = editing
        var name by remember { mutableStateOf(init?.name ?: "") }
        val deptState = rememberMulti(init?.depts ?: emptyList())
        var first by remember { mutableStateOf(init?.first ?: false) }
        FullScreenForm(
            title = if (init == null) "Loholona vaovao" else "Hanova loholona",
            onClose = { creating = false; editing = null },
            saveEnabled = name.isNotBlank(),
            onSave = {
                val id = init?.id ?: vm.newId("elders")
                if (first) {
                    list.filter { it.first && it.id != id }.forEach { o ->
                        vm.save("elders", o.id, mapOf("name" to o.name, "depts" to o.depts, "first" to false, "createdAt" to o.createdAt))
                    }
                }
                vm.save("elders", id, mapOf(
                    "name" to name.trim(), "depts" to deptState.all(), "first" to first,
                    "createdAt" to (init?.createdAt ?: System.currentTimeMillis())
                ))
                creating = false; editing = null
            }
        ) {
            NameField("Anarana", name, { name = it }, members)
            MultiField("Sampana iandraiketany (afaka maromaro)", deptState, depts.map { it.name }, placeholder = "Soraty eto ny sampana")
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("Loholona voalohany", Modifier.weight(1f), style = MaterialTheme.typography.bodyLarge)
                Switch(checked = first, onCheckedChange = { first = it })
            }
        }
    }
    deleting?.let { d -> ConfirmDialog("Hofafana ve ${d.name}?", { vm.remove("elders", d.id) }) { deleting = null } }
}
