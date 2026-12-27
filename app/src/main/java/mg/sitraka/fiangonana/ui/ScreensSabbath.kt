package mg.sitraka.fiangonana.ui

import android.Manifest
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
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
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay
import mg.sitraka.fiangonana.data.Schedule
import mg.sitraka.fiangonana.sabbath.Flags
import mg.sitraka.fiangonana.sabbath.Loc
import mg.sitraka.fiangonana.sabbath.Sabbath
import mg.sitraka.fiangonana.sabbath.SabbathAlarms
import mg.sitraka.fiangonana.util.MG
import mg.sitraka.fiangonana.work.Notifier
import java.time.Instant
import java.time.ZoneId

data class SabbathTick(val now: Long, val st: Sabbath.State, val loc: Loc.P)

@Composable
fun rememberSabbathTick(): SabbathTick {
    val ctx = LocalContext.current
    var now by remember { mutableStateOf(System.currentTimeMillis()) }
    LaunchedEffect(Unit) {
        while (true) {
            now = System.currentTimeMillis()
            delay(1000)
        }
    }
    val ver by Loc.updates.collectAsState()
    LaunchedEffect(Unit) { Loc.refreshIfStale(ctx) }
    val loc = remember(now / 300_000, ver) { Loc.get(ctx) }
    val st = Sabbath.compute(now, loc.lat, loc.lng, ZoneId.systemDefault())
    return SabbathTick(now, st, loc)
}

fun fmtShort(ms: Long): String {
    val s = (ms / 1000).coerceAtLeast(0)
    val d = s / 86400
    val h = (s % 86400) / 3600
    val m = (s % 3600) / 60
    return buildString {
        if (d > 0) append("$d andro ")
        append("$h ora ")
        append("$m min")
    }
}

private fun fmtFull(ms: Long): String {
    val s = (ms / 1000).coerceAtLeast(0)
    val d = s / 86400
    val h = (s % 86400) / 3600
    val m = (s % 3600) / 60
    val sec = s % 60
    return buildString {
        if (d > 0) append("$d andro ")
        append("$h ora ")
        append("%02d min ".format(m))
        append("%02d s".format(sec))
    }
}

@Composable
private fun SunBar(progress: Float, track: Color) {
    Canvas(Modifier.fillMaxWidth().height(40.dp)) {
        val cy = size.height / 2
        val pad = 20.dp.toPx()
        val w = size.width - 2 * pad
        val stroke = 10.dp.toPx()
        drawLine(track, Offset(pad, cy), Offset(pad + w, cy), strokeWidth = stroke, cap = StrokeCap.Round)
        val x = pad + w * progress.coerceIn(0f, 1f)
        if (x > pad) {
            drawLine(
                Brush.horizontalGradient(listOf(Color(0xFFFFD666), Color(0xFFF7A21B))),
                Offset(pad, cy), Offset(x, cy), strokeWidth = stroke, cap = StrokeCap.Round
            )
        }
        drawCircle(Color(0x55F7B834), 18.dp.toPx(), Offset(x, cy))
        drawCircle(Color(0xFFF7B834), 12.dp.toPx(), Offset(x, cy))
        drawCircle(Color(0xFFFFE08A), 6.dp.toPx(), Offset(x, cy))
    }
}

@Composable
private fun TimeTile(modifier: Modifier, icon: androidx.compose.ui.graphics.vector.ImageVector, title: String, time: String, day: String) {
    ItemCard(modifier) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconBubble(icon, Pal.Royal, 40)
            HSpace(10)
            Column {
                Text(title, fontSize = 13.sp, color = MaterialTheme.colorScheme.outline)
                Text(time, fontSize = 24.sp, fontWeight = FontWeight.Bold)
                Text(day, fontSize = 13.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    }
}

@Composable
private fun SwitchRow(icon: androidx.compose.ui.graphics.vector.ImageVector, title: String, sub: String, checked: Boolean, onChange: (Boolean) -> Unit) {
    Row(Modifier.fillMaxWidth().padding(vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
        IconBubble(icon, Color(0xFFE59A0A), 42)
        HSpace(12)
        Column(Modifier.weight(1f)) {
            Text(title, fontWeight = FontWeight.Bold, style = MaterialTheme.typography.bodyLarge)
            Text(sub, fontSize = 13.sp, color = MaterialTheme.colorScheme.outline)
        }
        Switch(checked = checked, onCheckedChange = onChange)
    }
}

@Composable
fun SabbathScreen() {
    val ctx = LocalContext.current
    val tick = rememberSabbathTick()
    val st = tick.st
    val zone = ZoneId.systemDefault()
    val startDate = Instant.ofEpochMilli(st.start).atZone(zone).toLocalDate()
    val endDate = Instant.ofEpochMilli(st.end).atZone(zone).toLocalDate()
    var notifGranted by remember {
        mutableStateOf(Build.VERSION.SDK_INT < 33 ||
            androidx.core.content.ContextCompat.checkSelfPermission(ctx, Manifest.permission.POST_NOTIFICATIONS) == android.content.pm.PackageManager.PERMISSION_GRANTED)
    }
    var notifOn by remember { mutableStateOf(Flags.sabbathNotif(ctx)) }
    var alarmOn by remember { mutableStateOf(Flags.sabbathAlarm(ctx)) }
    val notifLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { notifGranted = it }
    val locLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) { res ->
        if (res.values.any { it }) Loc.refreshNow(ctx)
    }
    val remaining = (st.target - tick.now).coerceAtLeast(0) / 1000
    val days = remaining / 86400
    val hours = (remaining % 86400) / 3600
    val mins = (remaining % 3600) / 60
    val secs = remaining % 60

    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 130.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        val heroColors = if (st.inSabbath) listOf(Color(0xFFFFC23D), Color(0xFFD9770F)) else listOf(Pal.Navy, Color(0xFF123BA8), Pal.Royal)
        val shape = androidx.compose.foundation.shape.RoundedCornerShape(30.dp)
        Box(
            Modifier
                .fillMaxWidth()
                .shadow(16.dp, shape, ambientColor = Pal.Navy, spotColor = Pal.Navy)
                .clip(shape)
                .background(Brush.linearGradient(heroColors))
                .drawBehind {
                    drawCircle(Color(0x33FFE08A), radius = size.height * 0.8f, center = Offset(size.width * 0.5f, -size.height * 0.1f))
                    drawCircle(Color(0x18FFFFFF), radius = size.height * 0.5f, center = Offset(size.width * 0.05f, size.height * 0.95f))
                }
                .padding(22.dp)
        ) {
            Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
                Icon(Icons.Filled.WbTwilight, null, tint = Pal.GoldLight, modifier = Modifier.size(46.dp))
                Text(
                    if (st.inSabbath) "Ao anatin'ny Sabata isika" else "Sabata afaka",
                    color = Color.White, fontSize = 20.sp, fontWeight = FontWeight.SemiBold, textAlign = TextAlign.Center
                )
                Spacer(Modifier.height(4.dp))
                if (days > 0) {
                    Text("$days andro", color = Color.White, fontSize = 48.sp, fontWeight = FontWeight.ExtraBold, textAlign = TextAlign.Center)
                }
                Text(
                    "$hours ora ${"%02d".format(mins)} min ${"%02d".format(secs)} s",
                    color = Color.White, fontSize = if (days > 0) 28.sp else 38.sp, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center
                )
                Spacer(Modifier.height(6.dp))
                Text(
                    if (st.inSabbath) "hifarana amin'ny ${MG.hm(st.end)}" else "hanomboka amin'ny ${MG.hm(st.start)}",
                    color = Color.White.copy(alpha = 0.92f), fontSize = 16.sp
                )
                Spacer(Modifier.height(14.dp))
                SunBar(st.progress, Color.White.copy(alpha = 0.3f))
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text(if (st.inSabbath) "Fanombohana" else "Sabata lasa", color = Color.White.copy(alpha = 0.88f), fontSize = 13.sp)
                    Text(if (st.inSabbath) "Fifaranana" else "Sabata ho avy", color = Color.White.copy(alpha = 0.88f), fontSize = 13.sp)
                }
            }
        }

        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            TimeTile(Modifier.weight(1f), Icons.Filled.Schedule, "Fidirana", MG.hm(st.start), MG.dayName(startDate))
            TimeTile(Modifier.weight(1f), Icons.Filled.Flag, "Fiafarana", MG.hm(st.end), MG.dayName(endDate))
        }
        Text(
            "Sabata faha-${Schedule.sabbathIndex(endDate)} amin'ny volana · kajiana ao anaty finday (tsy mila internet), mety miova minitra vitsy.",
            fontSize = 13.sp, color = MaterialTheme.colorScheme.outline
        )

        ItemCard {
            SwitchRow(Icons.Filled.Notifications, "Ampahatsiahivo ahy", "Notification ora telo (3h) alohan'ny Sabata", notifOn) {
                notifOn = it
                Flags.setSabbathNotif(ctx, it)
            }
            SwitchRow(Icons.Filled.Alarm, "Alarme rehefa tonga ny Sabata", "Miseho amin'ny écran feno na dia mihidy aza ny finday", alarmOn) {
                alarmOn = it
                Flags.setSabbathAlarm(ctx, it)
            }
            if (!notifGranted) {
                Button(onClick = { if (Build.VERSION.SDK_INT >= 33) notifLauncher.launch(Manifest.permission.POST_NOTIFICATIONS) }) {
                    Text("Avela ny notification")
                }
            }
            OutlinedButton(onClick = { Notifier.sabbathStart(ctx) }) { Text("Andramo ny alarme") }
        }

        ItemCard {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconBubble(Icons.Filled.LocationOn, Color(0xFF0E9F94), 42)
                HSpace(12)
                Column(Modifier.weight(1f)) {
                    Text("Toerana", fontSize = 13.sp, color = MaterialTheme.colorScheme.outline)
                    Text(
                        tick.loc.place ?: "%.3f, %.3f".format(tick.loc.lat, tick.loc.lng),
                        style = MaterialTheme.typography.titleMedium
                    )
                    Text(
                        if (tick.loc.isDefault) "Tsy voafaritra ny toerana misy anao (Antananarivo no ampiasaina)"
                        else "Araka ny toerana misy anao (%.3f, %.3f)".format(tick.loc.lat, tick.loc.lng),
                        fontSize = 12.sp, color = MaterialTheme.colorScheme.outline
                    )
                }
            }
            if (!Loc.hasPermission(ctx) || tick.loc.isDefault) {
                Spacer(Modifier.height(8.dp))
                Button(onClick = {
                    if (Loc.hasPermission(ctx)) Loc.refreshNow(ctx)
                    else locLauncher.launch(arrayOf(Manifest.permission.ACCESS_COARSE_LOCATION, Manifest.permission.ACCESS_FINE_LOCATION))
                }) { Text("Ampiasao ny toerako") }
            } else {
                TextButton(onClick = { Loc.refreshNow(ctx) }) { Text("Havaozina ny toerana") }
            }
        }
    }
}
