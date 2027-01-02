package mg.sitraka.fiangonana.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.launch
import mg.sitraka.fiangonana.R

@Composable
fun AppRoot(vm: AppViewModel, target: MutableState<String?>) {
    val scope = rememberCoroutineScope()
    val drawerState = rememberDrawerState(DrawerValue.Closed)
    var screen by rememberSaveable { mutableStateOf("home") }
    var showSplash by rememberSaveable { mutableStateOf(true) }
    val showAdmin by vm.showAdmin.collectAsState()
    val isAdminAccount by vm.isAdminAccount.collectAsState()
    val pending by vm.pending.collectAsState()
    val members by vm.members.collectAsState()
    val rot by vm.rotations.collectAsState()
    val depts by vm.departments.collectAsState()
    val userName by vm.userName.collectAsState()
    val snack = remember { SnackbarHostState() }

    var showLogin by remember { mutableStateOf(false) }
    var showChangePw by remember { mutableStateOf(false) }
    var showMembers by remember { mutableStateOf(false) }
    var showRotation by remember { mutableStateOf(false) }
    var showName by remember { mutableStateOf(false) }

    LaunchedEffect(target.value) {
        target.value?.let { screen = it; target.value = null }
    }
    LaunchedEffect(Unit) { vm.events.collect { snack.showSnackbar(it) } }
    LaunchedEffect(showAdmin, screen) {
        if (!showAdmin && (screen == "registre" || screen == "notes" || screen == "committee")) screen = "home"
    }
    BackHandler(drawerState.isOpen) { scope.launch { drawerState.close() } }
    BackHandler(!drawerState.isOpen && screen != "home") { screen = "home" }

    fun go(key: String) {
        screen = key
        scope.launch { drawerState.close() }
    }

    Box(Modifier.fillMaxSize()) {
        ModalNavigationDrawer(
            drawerState = drawerState,
            drawerContent = { AppDrawer(vm = vm, showAdmin = showAdmin, screen = screen, onNavigate = { go(it) }) }
        ) {
            ScreenBackground {
                Column(Modifier.fillMaxSize()) {
                    ProTopBar(
                        title = when (screen) {
                            "home" -> stringResource(R.string.app_name)
                            "settings" -> "Kirakira"
                            else -> MENU.firstOrNull { it.key == screen }?.title ?: ""
                        },
                        navigation = {
                            IconButton(onClick = { scope.launch { drawerState.open() } }) { Icon(Icons.Filled.Menu, "Menu", tint = Color.White) }
                        },
                        actions = {
                            if (showAdmin) {
                                Icon(Icons.Filled.AdminPanelSettings, "Admin", tint = Pal.GoldLight, modifier = Modifier.padding(horizontal = 4.dp))
                            }
                            if (screen != "home") {
                                IconButton(onClick = { screen = "home" }) { Icon(Icons.Filled.Home, "Fandraisana", tint = Color.White) }
                            } else {
                                LogoMark(34)
                                Spacer(Modifier.width(8.dp))
                            }
                        }
                    )
                    if (pending.isNotEmpty()) {
                        Surface(color = MaterialTheme.colorScheme.errorContainer, modifier = Modifier.fillMaxWidth()) {
                            Row(Modifier.padding(horizontal = 16.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Filled.Warning, null, tint = MaterialTheme.colorScheme.error)
                                Spacer(Modifier.width(8.dp))
                                Text(
                                    "Tsy lasa ny fanovana ${pending.size} (tsy misy internet?).",
                                    Modifier.weight(1f), color = MaterialTheme.colorScheme.onErrorContainer, fontSize = 14.sp
                                )
                                Button(onClick = { vm.retry() }) { Text("Averina") }
                            }
                        }
                    }
                    Box(Modifier.weight(1f)) {
                        when (screen) {
                            "ann" -> AnnouncementsScreen(vm, showAdmin)
                            "sched" -> ScheduleScreen(vm, showAdmin)
                            "dept" -> DepartmentsScreen(vm, showAdmin)
                            "urgent" -> UrgentScreen(vm, showAdmin)
                            "sabbath" -> SabbathScreen()
                            "prayer" -> PrayerScreen(vm, showAdmin)
                            "elders" -> EldersScreen(vm, showAdmin)
                            "contacts" -> ContactsScreen(vm, showAdmin)
                            "msg" -> MessagesScreen(vm, showAdmin)
                            "registre" -> RegistreScreen()
                            "notes" -> NotesScreen(vm)
                            "committee" -> CommitteeScreen(vm)
                            "settings" -> SettingsScreen(
                                vm, showAdmin, isAdminAccount, userName,
                                onEditName = { showName = true }, onLogin = { showLogin = true },
                                onChangePw = { showChangePw = true }, onMembers = { showMembers = true },
                                onRotation = { showRotation = true }
                            )
                            else -> HomeScreen(vm, showAdmin) { screen = it }
                        }
                    }
                }
                SnackbarHost(snack, Modifier.align(Alignment.BottomCenter).padding(bottom = 96.dp))
            }
        }
        if (showSplash) AnimatedSplash { showSplash = false }
    }

    if (showLogin) LoginDialog(vm) { showLogin = false }
    if (showChangePw) ChangePasswordDialog(vm) { showChangePw = false }
    if (showMembers) MembersDialog(vm) { showMembers = false }
    if (showRotation) RotationDialog(vm, rot, members, depts.map { it.name }) { showRotation = false }
    if (showName) NameDialog(userName, members, { vm.setUserName(it) }) { showName = false }
}

@Composable
private fun AppDrawer(vm: AppViewModel, showAdmin: Boolean, screen: String, onNavigate: (String) -> Unit) {
    val unreadAnn by vm.unreadAnn.collectAsState()
    val unreadUrg by vm.unreadUrgent.collectAsState()
    val unreadMsg by vm.unreadMsg.collectAsState()
    val badges = mapOf("ann" to unreadAnn, "urgent" to unreadUrg, "msg" to unreadMsg)
    val itemMod = Modifier.padding(horizontal = 12.dp)
    val itemColors = NavigationDrawerItemDefaults.colors(
        selectedContainerColor = Pal.GoldLight,
        selectedIconColor = Pal.Navy,
        selectedTextColor = Pal.Navy,
        unselectedContainerColor = Color.Transparent
    )

    ModalDrawerSheet {
        Column(Modifier.verticalScroll(rememberScrollState())) {
            WaveHeader {
                Row(
                    Modifier.padding(start = 20.dp, end = 20.dp, top = 40.dp, bottom = 6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Image(painterResource(R.drawable.app_logo), null, Modifier.size(64.dp))
                    Spacer(Modifier.width(12.dp))
                    Column {
                        Text(stringResource(R.string.app_name), color = Color.White, fontSize = 20.sp, fontWeight = FontWeight.Bold)
                        Text(if (showAdmin) "Mode Admin" else "Mode mpampiasa", color = Pal.GoldLight, fontSize = 14.sp)
                    }
                }
            }
            Spacer(Modifier.height(4.dp))
            NavigationDrawerItem(
                label = { Text("Fandraisana", fontWeight = FontWeight.SemiBold) }, icon = { Icon(Icons.Filled.Home, null) },
                selected = screen == "home", onClick = { onNavigate("home") }, modifier = itemMod, colors = itemColors
            )
            MENU.filter { !it.adminOnly || showAdmin }.forEach { m ->
                NavigationDrawerItem(
                    label = { Text(m.title, fontWeight = FontWeight.SemiBold) }, icon = { Icon(m.icon, null) },
                    selected = screen == m.key, onClick = { onNavigate(m.key) },
                    badge = { CountBadge(badges[m.key] ?: 0) },
                    modifier = itemMod, colors = itemColors
                )
            }
            HorizontalDivider(Modifier.padding(vertical = 8.dp))
            NavigationDrawerItem(
                label = { Text("Kirakira", fontWeight = FontWeight.SemiBold) }, icon = { Icon(Icons.Filled.Settings, null) },
                selected = screen == "settings", onClick = { onNavigate("settings") }, modifier = itemMod, colors = itemColors
            )
            Spacer(Modifier.height(16.dp))
            Text(
                "Nataon'i Sitraka Nambinintsoa",
                Modifier.padding(horizontal = 20.dp), fontSize = 13.sp, color = MaterialTheme.colorScheme.outline
            )
            Spacer(Modifier.height(24.dp))
        }
    }
}
