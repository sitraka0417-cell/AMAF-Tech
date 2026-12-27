package mg.sitraka.fiangonana.ui

import android.Manifest
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import kotlinx.coroutines.launch
import mg.sitraka.fiangonana.sabbath.Loc

private fun openSystem(ctx: Context, intent: Intent) {
    try {
        ctx.startActivity(intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
    } catch (e: Exception) {
        Exports.toast(ctx, "Tsy azo sokafana ny paramètres.")
    }
}

@Composable
private fun CardTitle(icon: androidx.compose.ui.graphics.vector.ImageVector, title: String, color: androidx.compose.ui.graphics.Color = Pal.Royal) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        IconBubble(icon, color, 40)
        HSpace(12)
        Text(title, style = MaterialTheme.typography.titleMedium)
    }
    Spacer(Modifier.height(10.dp))
}

@Composable
fun SettingsScreen(
    vm: AppViewModel, showAdmin: Boolean, isAdminAccount: Boolean, userName: String,
    onEditName: () -> Unit, onLogin: () -> Unit, onChangePw: () -> Unit, onMembers: () -> Unit, onRotation: () -> Unit
) {
    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()
    val theme by vm.theme.collectAsState()
    val scale by vm.textScale.collectAsState()
    var sliderValue by remember(scale) { mutableStateOf(scale) }
    var notifGranted by remember {
        mutableStateOf(
            Build.VERSION.SDK_INT < 33 ||
                ContextCompat.checkSelfPermission(ctx, Manifest.permission.POST_NOTIFICATIONS) == android.content.pm.PackageManager.PERMISSION_GRANTED
        )
    }
    val notifLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { notifGranted = it }
    var locGranted by remember { mutableStateOf(Loc.hasPermission(ctx)) }
    val locLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) { res ->
        locGranted = res.values.any { it }
        if (locGranted) Loc.refreshNow(ctx)
    }
    val locVer by Loc.updates.collectAsState()
    val place = remember(locGranted, locVer) { Loc.get(ctx) }
    val version = remember {
        try { ctx.packageManager.getPackageInfo(ctx.packageName, 0).versionName ?: "" } catch (e: Exception) { "" }
    }

    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState())
            .padding(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 130.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // --- Ny anarako
        ItemCard {
            CardTitle(Icons.Filled.Person, "Ny anarako")
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text(
                        userName.ifBlank { "Tsy mbola voasoratra" },
                        fontWeight = FontWeight.Bold, fontSize = 18.sp,
                        color = if (userName.isBlank()) MaterialTheme.colorScheme.outline else MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        "Ampiasaina hampahatsiahivana anao ny andraikitrao (17:00 andro iray mialoha, ary 07:00 ny andro mihitsy).",
                        fontSize = 12.sp, color = MaterialTheme.colorScheme.outline
                    )
                }
                IconButton(onClick = onEditName) { Icon(Icons.Filled.Edit, "Hanova ny anarako", tint = MaterialTheme.colorScheme.primary) }
            }
            Spacer(Modifier.height(8.dp))
            OutlinedButton(onClick = {
                vm.testReminder()
                Exports.toast(ctx, "Mandeha ny fanandramana... jereo ny notification afaka segondra vitsy.")
            }) { Icon(Icons.Filled.Notifications, null); HSpace(6); Text("Andramo ny fampahatsiahivana") }
        }

        // --- Endrika
        ItemCard {
            CardTitle(Icons.Filled.Settings, "Endrika")
            Row {
                BorderedChip("Mazava", theme == "light") { vm.setTheme("light") }
                BorderedChip("Maizina", theme == "dark") { vm.setTheme("dark") }
                BorderedChip("Fitaovana", theme == "system") { vm.setTheme("system") }
            }
            Spacer(Modifier.height(6.dp))
            Text("Haben'ny soratra: ${(sliderValue * 100).toInt()}%", fontSize = 14.sp)
            Slider(
                value = sliderValue, onValueChange = { sliderValue = it },
                onValueChangeFinished = { vm.setTextScale(sliderValue) },
                valueRange = 0.8f..1.5f
            )
        }

        // --- Fampandrenesana
        ItemCard {
            CardTitle(Icons.Filled.NotificationsActive, "Fampandrenesana sy batterie", Color(0xFFE59A0A))
            Text(
                if (notifGranted) "Avela ny notification." else "Tsy avela ny notification.",
                fontWeight = FontWeight.SemiBold,
                color = if (notifGranted) MaterialTheme.colorScheme.tertiary else MaterialTheme.colorScheme.error
            )
            if (!notifGranted) {
                Spacer(Modifier.height(6.dp))
                Button(onClick = {
                    if (Build.VERSION.SDK_INT >= 33) notifLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                    else openSystem(ctx, Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.parse("package:${ctx.packageName}")))
                }) { Text("Avela ny notification") }
            }
            Spacer(Modifier.height(8.dp))
            Text(
                "Mba hahatonga ny fampahatsiahivana sy ny alarme Sabata hiasa tsara (indrindra amin'ny Tecno, Infinix, Xiaomi, Samsung...), avelao tsy voafetra ny batterie ny app.",
                fontSize = 13.sp, color = MaterialTheme.colorScheme.outline
            )
            Spacer(Modifier.height(6.dp))
            OutlinedButton(onClick = { openSystem(ctx, Intent(Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS)) }) {
                Text("Fampiasana batterie")
            }
            OutlinedButton(onClick = {
                openSystem(ctx, Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.parse("package:${ctx.packageName}")))
            }) { Text("Paramètres an'ny app") }
        }

        // --- Toerana
        ItemCard {
            CardTitle(Icons.Filled.LocationOn, "Toerana (ho an'ny filentehan'ny masoandro)", Color(0xFF0E9F94))
            Text(place.place ?: "%.3f, %.3f".format(place.lat, place.lng), fontWeight = FontWeight.Bold, fontSize = 16.sp)
            Text(
                if (place.isDefault) "Tsy voafaritra ny toerana misy anao (Antananarivo no ampiasaina)." else "Araka ny toerana misy anao.",
                fontSize = 12.sp, color = MaterialTheme.colorScheme.outline
            )
            Spacer(Modifier.height(6.dp))
            Button(onClick = {
                if (locGranted) Loc.refreshNow(ctx)
                else locLauncher.launch(arrayOf(Manifest.permission.ACCESS_COARSE_LOCATION, Manifest.permission.ACCESS_FINE_LOCATION))
            }) { Text(if (locGranted) "Havaozina ny toerana" else "Ampiasao ny toerako") }
        }

        // --- Admin
        ItemCard {
            CardTitle(Icons.Filled.AdminPanelSettings, if (showAdmin) "Admin (mode Admin)" else "Admin", Color(0xFF6B3FD0))
            if (showAdmin) {
                OutlinedButton(onClick = { vm.setAdminMode(false) }, modifier = Modifier.fillMaxWidth()) {
                    Icon(Icons.Filled.Person, null); HSpace(8); Text("Hiditra amin'ny maha-mpampiasa")
                }
                OutlinedButton(onClick = onMembers, modifier = Modifier.fillMaxWidth()) {
                    Icon(Icons.Filled.UploadFile, null); HSpace(8); Text("Lisitry ny mpivavaka (.txt)")
                }
                OutlinedButton(onClick = onRotation, modifier = Modifier.fillMaxWidth()) {
                    Icon(Icons.Filled.CalendarMonth, null); HSpace(8); Text("Rotation fixe Sabata")
                }
                OutlinedButton(onClick = onChangePw, modifier = Modifier.fillMaxWidth()) {
                    Icon(Icons.Filled.Lock, null); HSpace(8); Text("Hanova teny miafina")
                }
            } else if (isAdminAccount) {
                Button(onClick = { vm.setAdminMode(true) }, modifier = Modifier.fillMaxWidth()) {
                    Icon(Icons.Filled.AdminPanelSettings, null); HSpace(8); Text("Hiditra amin'ny maha-Admin")
                }
            } else {
                Button(onClick = onLogin, modifier = Modifier.fillMaxWidth()) {
                    Icon(Icons.Filled.AdminPanelSettings, null); HSpace(8); Text("Hiditra amin'ny maha-Admin")
                }
            }
            if (isAdminAccount) {
                TextButton(onClick = { scope.launch { vm.adminLogout() } }) {
                    Text("Hiala amin'ny compte admin", color = MaterialTheme.colorScheme.error)
                }
            }
        }

        // --- Momba ny app
        ItemCard {
            CardTitle(Icons.Filled.Info, "Momba ny app", Color(0xFF3F4FB8))
            Text(stringResource(mg.sitraka.fiangonana.R.string.app_name) + if (version.isNotBlank()) " · v$version" else "", fontWeight = FontWeight.Bold)
            Text("Nataon'i Sitraka Nambinintsoa", color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}
