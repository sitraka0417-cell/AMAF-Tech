package mg.sitraka.fiangonana.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
    BackHandler(drawerState.isOpen) { scope.launch { drawerState.close() } }
    BackHandler(!drawerState.isOpen && screen != "home") { screen = "home" }

    fun go(key: String) {
        screen = key
        scope.launch { drawerState.close() }
    }

    ModalNavigationDrawer(
        drawerState = drawerState,
        drawerContent = {
            AppDrawer(
                vm = vm, showAdmin = showAdmin, isAdminAccount = isAdminAccount, screen = screen, userName = userName,
                onNavigate = { go(it) },
                onLogin = { scope.launch { drawerState.close() }; showLogin = true },
                onChangePw = { scope.launch { drawerState.close() }; showChangePw = true },
                onMembers = { scope.launch { drawerState.close() }; showMembers = true },
                onRotation = { scope.launch { drawerState.close() }; showRotation = true },
                onEditName = { scope.launch { drawerState.close() }; showName = true },
                onClose = { scope.launch { drawerState.close() } }
            )
        }
    ) {
        ScreenBackground {
            Column(Modifier.fillMaxSize()) {
                ProTopBar(
                    title = if (screen == "home") "AMAF Imamo Tech" else (MENU.firstOrNull { it.key == screen }?.title ?: ""),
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
                        else -> HomeScreen(vm, showAdmin) { screen = it }
                    }
                }
            }
            SnackbarHost(snack, Modifier.align(Alignment.BottomCenter).padding(bottom = 96.dp))
        }
    }

    if (showLogin) LoginDialog(vm) { showLogin = false }
    if (showChangePw) ChangePasswordDialog(vm) { showChangePw = false }
    if (showMembers) MembersDialog(vm) { showMembers = false }
    if (showRotation) RotationDialog(vm, rot, members, depts.map { it.name }) { showRotation = false }
    if (showName) NameDialog(userName, members, { vm.setUserName(it) }) { showName = false }
}

@Composable
private fun AppDrawer(
    vm: AppViewModel, showAdmin: Boolean, isAdminAccount: Boolean, screen: String, userName: String,
    onNavigate: (String) -> Unit, onLogin: () -> Unit, onChangePw: () -> Unit,
    onMembers: () -> Unit, onRotation: () -> Unit, onEditName: () -> Unit, onClose: () -> Unit
) {
    val scope = rememberCoroutineScope()
    val theme by vm.theme.collectAsState()
    val scale by vm.textScale.collectAsState()
    val unreadAnn by vm.unreadAnn.collectAsState()
    val unreadUrg by vm.unreadUrgent.collectAsState()
    val unreadMsg by vm.unreadMsg.collectAsState()
    val badges = mapOf("ann" to unreadAnn, "urgent" to unreadUrg, "msg" to unreadMsg)
    var sliderValue by remember(scale) { mutableStateOf(scale) }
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
                        Text("AMAF Imamo Tech", color = Color.White, fontSize = 20.sp, fontWeight = FontWeight.Bold)
                        Text(if (showAdmin) "Mode Admin" else "Mode mpampiasa", color = Pal.GoldLight, fontSize = 14.sp)
                    }
                }
            }
            Spacer(Modifier.height(4.dp))
            NavigationDrawerItem(
                label = { Text("Fandraisana", fontWeight = FontWeight.SemiBold) }, icon = { Icon(Icons.Filled.Home, null) },
                selected = screen == "home", onClick = { onNavigate("home") }, modifier = itemMod, colors = itemColors
            )
            MENU.forEach { m ->
                NavigationDrawerItem(
                    label = { Text(m.title, fontWeight = FontWeight.SemiBold) }, icon = { Icon(m.icon, null) },
                    selected = screen == m.key, onClick = { onNavigate(m.key) },
                    badge = { CountBadge(badges[m.key] ?: 0) },
                    modifier = itemMod, colors = itemColors
                )
            }
            HorizontalDivider(Modifier.padding(vertical = 8.dp))

            // Ny anarako (misy crayon hanovana)
            Row(
                Modifier.fillMaxWidth().clickable { onEditName() }.padding(start = 20.dp, end = 8.dp, top = 6.dp, bottom = 6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconBubble(Icons.Filled.Person, Pal.Royal, 40)
                Spacer(Modifier.width(12.dp))
                Column(Modifier.weight(1f)) {
                    Text("Ny anarako", fontSize = 12.sp, color = MaterialTheme.colorScheme.outline)
                    Text(
                        userName.ifBlank { "Tsy mbola voasoratra" },
                        fontWeight = FontWeight.Bold, fontSize = 16.sp,
                        color = if (userName.isBlank()) MaterialTheme.colorScheme.outline else MaterialTheme.colorScheme.onSurface
                    )
                }
                IconButton(onClick = onEditName) { Icon(Icons.Filled.Edit, "Hanova ny anarako", tint = MaterialTheme.colorScheme.primary) }
            }
            Text(
                "Ampiasaina hampahatsiahivana anao ny andraikitrao (andro iray mialoha sy ny andro mihitsy).",
                Modifier.padding(horizontal = 20.dp), fontSize = 12.sp, color = MaterialTheme.colorScheme.outline
            )
            HorizontalDivider(Modifier.padding(vertical = 12.dp))

            // Kirakira
            Column(Modifier.padding(horizontal = 20.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Filled.Settings, null, tint = MaterialTheme.colorScheme.primary)
                    Spacer(Modifier.width(8.dp))
                    Text("Kirakira", style = MaterialTheme.typography.titleMedium)
                }
                Row {
                    BorderedChip("Mazava", theme == "light") { vm.setTheme("light") }
                    BorderedChip("Maizina", theme == "dark") { vm.setTheme("dark") }
                    BorderedChip("Fitaovana", theme == "system") { vm.setTheme("system") }
                }
                Text("Haben'ny soratra: ${(sliderValue * 100).toInt()}%", fontSize = 14.sp)
                Slider(
                    value = sliderValue, onValueChange = { sliderValue = it },
                    onValueChangeFinished = { vm.setTextScale(sliderValue) },
                    valueRange = 0.8f..1.5f
                )
            }
            HorizontalDivider(Modifier.padding(vertical = 12.dp))

            // Admin
            Column(Modifier.padding(horizontal = 12.dp)) {
                if (showAdmin) {
                    NavigationDrawerItem(
                        label = { Text("Hiditra amin'ny maha-mpampiasa") }, icon = { Icon(Icons.Filled.Person, null) },
                        selected = false, onClick = { vm.setAdminMode(false); onClose() }
                    )
                    NavigationDrawerItem(
                        label = { Text("Lisitry ny mpivavaka (.txt)") }, icon = { Icon(Icons.Filled.UploadFile, null) },
                        selected = false, onClick = onMembers
                    )
                    NavigationDrawerItem(
                        label = { Text("Rotation fixe Sabata") }, icon = { Icon(Icons.Filled.CalendarMonth, null) },
                        selected = false, onClick = onRotation
                    )
                    NavigationDrawerItem(
                        label = { Text("Hanova teny miafina") }, icon = { Icon(Icons.Filled.Lock, null) },
                        selected = false, onClick = onChangePw
                    )
                } else if (isAdminAccount) {
                    NavigationDrawerItem(
                        label = { Text("Hiditra amin'ny maha-Admin") }, icon = { Icon(Icons.Filled.AdminPanelSettings, null) },
                        selected = false, onClick = { vm.setAdminMode(true); onClose() }
                    )
                } else {
                    NavigationDrawerItem(
                        label = { Text("Hiditra amin'ny maha-Admin") }, icon = { Icon(Icons.Filled.AdminPanelSettings, null) },
                        selected = false, onClick = onLogin
                    )
                }
                if (isAdminAccount) {
                    NavigationDrawerItem(
                        label = { Text("Hiala amin'ny compte admin") }, icon = { Icon(Icons.Filled.Close, null) },
                        selected = false, onClick = { scope.launch { vm.adminLogout() }; onClose() }
                    )
                }
            }
            Spacer(Modifier.height(16.dp))
            Text(
                "Nataon'i Sitraka Nambinintsoa",
                Modifier.padding(horizontal = 20.dp), fontSize = 13.sp, color = MaterialTheme.colorScheme.outline
            )
            Spacer(Modifier.height(24.dp))
        }
    }
}
