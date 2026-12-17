package mg.sitraka.fiangonana.ui

import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.launch
import mg.sitraka.fiangonana.R
import mg.sitraka.fiangonana.data.Contact
import mg.sitraka.fiangonana.util.Links
import mg.sitraka.fiangonana.util.MG
import java.time.LocalDate

// ======================= VAVAKA =======================
private val DAY_KEYS = listOf("alahady", "alatsinainy", "talata", "alarobia", "alakamisy", "zoma", "sabata")
private val DAY_TITLES = listOf("Alahady", "Alatsinainy", "Talata", "Alarobia", "Alakamisy", "Zoma", "Sabata")

@Composable
fun PrayerScreen(vm: AppViewModel, admin: Boolean) {
    val docs by vm.prayerDocs.collectAsState()
    var tab by remember { mutableStateOf(LocalDate.now().dayOfWeek.value % 7) }
    val doc = docs.firstOrNull { it.id == DAY_KEYS[tab] }

    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()
    Column(Modifier.fillMaxSize()) {
        Row(Modifier.fillMaxWidth().padding(horizontal = 16.dp), horizontalArrangement = Arrangement.End) {
            OutlinedButton(onClick = {
                val pages = Exports.prayerPages(docs)
                if (pages.isEmpty()) Exports.toast(ctx, "Tsy mbola misy lisitra vavaka.")
                else scope.launch {
                    try { Exports.exportAndShare(ctx, "Vavaka.pdf", pages) } catch (e: Exception) { Exports.toast(ctx, "Tsy vita ny PDF.") }
                }
            }) { Icon(Icons.Filled.PictureAsPdf, null); HSpace(6); Text("PDF Vavaka") }
        }
        Row(
            Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(start = 16.dp, top = 6.dp, bottom = 10.dp)
        ) {
            DAY_TITLES.forEachIndexed { i, t -> BorderedChip(t, tab == i) { tab = i } }
        }
        Column(
            Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(start = 16.dp, end = 16.dp, bottom = 130.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            if (admin) {
                key(tab, doc?.data) {
                    var names by remember { mutableStateOf((doc?.strList("names") ?: emptyList()).joinToString("\n")) }
                    var others by remember { mutableStateOf((doc?.strList("others") ?: emptyList()).joinToString("\n")) }
                    ItemCard {
                        Text("Soraty isaky ny andalana ny anarana / zavatra tsirairay.", color = MaterialTheme.colorScheme.outline)
                        VSpace(8)
                        AppTextField("Anarana entina am-bavaka", names, { names = it }, singleLine = false, minLines = 6)
                        VSpace(10)
                        AppTextField("Zavatra hafa entina am-bavaka", others, { others = it }, singleLine = false, minLines = 6)
                        VSpace(12)
                        Button(onClick = {
                            vm.save("prayer", DAY_KEYS[tab], mapOf(
                                "names" to names.lines().map { it.trim() }.filter { it.isNotEmpty() },
                                "others" to others.lines().map { it.trim() }.filter { it.isNotEmpty() }
                            ))
                        }, modifier = Modifier.fillMaxWidth()) { Text("Tehirizina ny ${DAY_TITLES[tab]}") }
                    }
                }
            } else {
                val names = doc?.strList("names") ?: emptyList()
                val others = doc?.strList("others") ?: emptyList()
                if (names.isEmpty() && others.isEmpty()) {
                    EmptyState(Icons.Filled.VolunteerActivism, "Tsy mbola misy lisitra ho an'ny ${DAY_TITLES[tab]}.", Modifier.height(260.dp))
                }
                if (names.isNotEmpty()) PrayerList("Anarana entina am-bavaka", names, Icons.Filled.Groups)
                if (others.isNotEmpty()) PrayerList("Zavatra hafa entina am-bavaka", others, Icons.Filled.VolunteerActivism)
            }
        }
    }
}

@Composable
private fun PrayerList(title: String, items: List<String>, icon: androidx.compose.ui.graphics.vector.ImageVector) {
    ItemCard {
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconBubble(icon, Color(0xFFD63D8A), 42)
            HSpace(10)
            Text(title, style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.primary)
        }
        Spacer(Modifier.height(10.dp))
        items.forEach {
            Row(Modifier.padding(vertical = 4.dp), verticalAlignment = Alignment.Top) {
                Box(Modifier.padding(top = 9.dp, end = 12.dp).size(10.dp).background(Pal.Gold, CircleShape))
                Text(it, style = MaterialTheme.typography.bodyLarge)
            }
        }
    }
}

// ======================= FIFANDRAISANA =======================
@Composable
private fun ContactRow(res: Int, value: String, caption: String, onClick: () -> Unit) {
    Row(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .clickable(onClick = onClick)
            .padding(vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        BrandImage(res, size = 42)
        Spacer(Modifier.width(14.dp))
        Column(Modifier.weight(1f)) {
            Text(value, fontWeight = FontWeight.Bold, style = MaterialTheme.typography.bodyLarge)
            Text(caption, fontSize = 12.sp, color = MaterialTheme.colorScheme.outline)
        }
        Icon(Icons.Filled.KeyboardArrowRight, null, tint = MaterialTheme.colorScheme.outline)
    }
}

@Composable
fun ContactsScreen(vm: AppViewModel, admin: Boolean) {
    val list by vm.contacts.collectAsState()
    val members by vm.members.collectAsState()
    val ctx = LocalContext.current
    var editing by remember { mutableStateOf<Contact?>(null) }
    var creating by remember { mutableStateOf(false) }
    var deleting by remember { mutableStateOf<Contact?>(null) }

    Box(Modifier.fillMaxSize()) {
        if (list.isEmpty()) {
            EmptyState(Icons.Filled.Contacts, "Tsy mbola misy fifandraisana voasoratra.")
        } else {
            LazyColumn(
                contentPadding = PaddingValues(16.dp, 8.dp, 16.dp, 180.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                items(list, key = { it.id }) { c ->
                    ItemCard {
                        Row(verticalAlignment = Alignment.Top) {
                            Column(Modifier.weight(1f)) {
                                if (c.role.isNotBlank()) Text(c.role, color = MaterialTheme.colorScheme.secondary, fontWeight = FontWeight.Bold)
                                Text(c.name, style = MaterialTheme.typography.titleLarge)
                            }
                            if (admin) AdminActions({ editing = c }, { deleting = c })
                        }
                        Spacer(Modifier.height(6.dp))
                        if (c.phone.isNotBlank()) ContactRow(R.drawable.ic_phone, c.phone, "Antso") { Links.dial(ctx, c.phone) }
                        if (c.whatsapp.isNotBlank()) ContactRow(R.drawable.ic_whatsapp, c.whatsapp, "WhatsApp") { Links.whatsapp(ctx, c.whatsapp) }
                        if (c.email.isNotBlank()) ContactRow(R.drawable.ic_gmail, c.email, "Email (Gmail)") { Links.email(ctx, c.email) }
                        if (c.fbLink.isNotBlank()) ContactRow(
                            R.drawable.ic_facebook, c.fbName.ifBlank { "Facebook" }, "Messenger / Facebook"
                        ) { Links.messenger(ctx, c.fbLink) }
                    }
                }
            }
        }
        if (admin) AddFab { creating = true }
    }

    if (creating || editing != null) {
        val init = editing
        var role by remember { mutableStateOf(init?.role ?: "") }
        var name by remember { mutableStateOf(init?.name ?: "") }
        var phone by remember { mutableStateOf(init?.phone ?: "") }
        var wa by remember { mutableStateOf(init?.whatsapp ?: "") }
        var email by remember { mutableStateOf(init?.email ?: "") }
        var fbName by remember { mutableStateOf(init?.fbName ?: "") }
        var fbLink by remember { mutableStateOf(init?.fbLink ?: "") }
        FullScreenForm(
            title = if (init == null) "Fifandraisana vaovao" else "Hanova fifandraisana",
            onClose = { creating = false; editing = null },
            saveEnabled = name.isNotBlank(),
            onSave = {
                val id = init?.id ?: vm.newId("contacts")
                vm.save("contacts", id, mapOf(
                    "role" to role.trim(), "name" to name.trim(), "phone" to phone.trim(), "whatsapp" to wa.trim(),
                    "email" to email.trim(), "fbName" to fbName.trim(), "fbLink" to fbLink.trim(),
                    "createdAt" to (init?.createdAt ?: System.currentTimeMillis())
                ))
                creating = false; editing = null
            }
        ) {
            AppTextField("Andraikitra (oh: Loholona)", role, { role = it })
            NameField("Anarana", name, { name = it }, members)
            AppTextField("Laharana finday (antso)", phone, { phone = it })
            AppTextField("Laharana WhatsApp", wa, { wa = it })
            Text("Ny laharana manomboka amin'ny 0 dia ovaina ho +261 ho azy.", fontSize = 13.sp, color = MaterialTheme.colorScheme.outline)
            AppTextField("Email", email, { email = it })
            AppTextField("Anarana Facebook", fbName, { fbName = it })
            AppTextField("Rohy Facebook (lien du profil)", fbLink, { fbLink = it })
        }
    }
    deleting?.let { d -> ConfirmDialog("Hofafana ve ${d.name}?", { vm.remove("contacts", d.id) }) { deleting = null } }
}

// ======================= HAFATRA =======================
@Composable
fun MessagesScreen(vm: AppViewModel, admin: Boolean) {
    if (admin) AdminMessages(vm) else UserMessageForm(vm)
}

@Composable
private fun UserMessageForm(vm: AppViewModel) {
    val savedName by vm.userName.collectAsState()
    var sender by remember(savedName) { mutableStateOf(savedName) }
    var content by remember { mutableStateOf("") }
    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 130.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        ItemCard {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconBubble(Icons.Filled.Forum, Color(0xFF3F4FB8))
                HSpace(12)
                Text(
                    "Mandefasa hafatra ho an'ny mpitantana. Tsy voatery manoratra ny anaranao.",
                    style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            VSpace(12)
            AppTextField("Anaranao (tsy voatery)", sender, { sender = it })
            VSpace(10)
            AppTextField("Hafatra", content, { if (it.length <= 2000) content = it }, singleLine = false, minLines = 8)
            Text("${content.length}/2000", fontSize = 12.sp, color = MaterialTheme.colorScheme.outline)
            VSpace(10)
            Button(
                onClick = {
                    vm.save(
                        "messages", vm.newId("messages"),
                        mapOf(
                            "sender" to sender.trim().ifBlank { "Tsy fantatra" },
                            "content" to content.trim(), "read" to false, "createdAt" to System.currentTimeMillis()
                        ),
                        "Lasa ny hafatrao. Misaotra!"
                    )
                    content = ""
                },
                enabled = content.isNotBlank(),
                modifier = Modifier.fillMaxWidth().height(54.dp)
            ) {
                Icon(Icons.Filled.Send, null)
                HSpace(8)
                Text("Alefa", fontSize = 18.sp)
            }
        }
    }
}

@Composable
private fun AdminMessages(vm: AppViewModel) {
    val list by vm.messages.collectAsState()
    var deleting by remember { mutableStateOf<String?>(null) }
    val latest by rememberUpdatedState(list)
    DisposableEffect(Unit) { onDispose { vm.markMsgRead(latest.filter { !it.read }.map { it.id }) } }

    if (list.isEmpty()) {
        EmptyState(Icons.Filled.Forum, "Tsy mbola misy hafatra azo.")
    } else {
        LazyColumn(
            contentPadding = PaddingValues(16.dp, 8.dp, 16.dp, 140.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp), modifier = Modifier.fillMaxSize()
        ) {
            items(list, key = { it.id }) { m ->
                ItemCard(highlight = !m.read) {
                    Row(verticalAlignment = Alignment.Top) {
                        IconBubble(Icons.Filled.Person, Color(0xFF3F4FB8), 40)
                        HSpace(10)
                        Column(Modifier.weight(1f)) {
                            Text(m.sender.ifBlank { "Tsy fantatra" }, style = MaterialTheme.typography.titleMedium)
                            Text(MG.dateTime(m.createdAt), fontSize = 13.sp, color = MaterialTheme.colorScheme.outline)
                        }
                        if (!m.read) NewPill()
                        IconButton(onClick = { deleting = m.id }) { Icon(Icons.Filled.Delete, "Hamafa", tint = MaterialTheme.colorScheme.error) }
                    }
                    Spacer(Modifier.height(8.dp))
                    Text(m.content, style = MaterialTheme.typography.bodyLarge)
                }
            }
        }
    }
    deleting?.let { id -> ConfirmDialog("Hofafana ve ity hafatra ity?", { vm.remove("messages", id) }) { deleting = null } }
}
