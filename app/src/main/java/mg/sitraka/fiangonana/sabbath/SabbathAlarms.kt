package mg.sitraka.fiangonana.sabbath

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.os.Build
import android.os.Bundle
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Text
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.app.NotificationManagerCompat
import mg.sitraka.fiangonana.MainActivity
import mg.sitraka.fiangonana.R
import mg.sitraka.fiangonana.util.MG
import java.time.ZoneId

object SabbathAlarms {
    const val ACTION_PRE = "mg.sitraka.fiangonana.SABBATH_PRE"
    const val ACTION_START = "mg.sitraka.fiangonana.SABBATH_START"
    private const val REQ_PRE = 1001
    private const val REQ_START = 1002

    /** Mametraka ny alarme 3h talohan'ny Sabata sy ny alarme "Tonga ny Sabata" */
    fun scheduleAll(ctx: Context) {
        try {
            val app = ctx.applicationContext
            val loc = Loc.get(app)
            val now = System.currentTimeMillis() + 60_000
            val start = Sabbath.upcomingStart(now, loc.lat, loc.lng, ZoneId.systemDefault())
            val pre = start - 3 * 3_600_000L
            val am = app.getSystemService(Context.ALARM_SERVICE) as AlarmManager
            if (pre > System.currentTimeMillis()) {
                val pi = pending(app, ACTION_PRE, REQ_PRE)
                setSmart(am, pre, pi)
            }
            val show = PendingIntent.getActivity(
                app, 1003,
                Intent(app, MainActivity::class.java).putExtra("target", "sabbath"),
                PendingIntent.FLAG_UPDATE_CURRENT or immutableFlag()
            )
            am.setAlarmClock(AlarmManager.AlarmClockInfo(start, show), pending(app, ACTION_START, REQ_START))
        } catch (_: Exception) {
        }
    }

    /** Alarme exact raha azo, raha tsy inexact */
    fun setSmart(am: AlarmManager, at: Long, pi: PendingIntent) {
        try {
            when {
                Build.VERSION.SDK_INT >= 31 && !am.canScheduleExactAlarms() ->
                    am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, at, pi)
                Build.VERSION.SDK_INT >= 23 -> am.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, at, pi)
                else -> am.setExact(AlarmManager.RTC_WAKEUP, at, pi)
            }
        } catch (e: SecurityException) {
            am.set(AlarmManager.RTC_WAKEUP, at, pi)
        }
    }

    fun immutableFlag(): Int = if (Build.VERSION.SDK_INT >= 23) PendingIntent.FLAG_IMMUTABLE else 0

    private fun pending(ctx: Context, action: String, req: Int): PendingIntent =
        PendingIntent.getBroadcast(
            ctx, req,
            Intent(ctx, SabbathReceiver::class.java).setAction(action),
            PendingIntent.FLAG_UPDATE_CURRENT or immutableFlag()
        )
}

class SabbathReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        when (intent.action) {
            SabbathAlarms.ACTION_PRE -> {
                if (!Flags.sabbathNotif(context)) return
                val loc = Loc.get(context)
                val start = Sabbath.upcomingStart(System.currentTimeMillis(), loc.lat, loc.lng, ZoneId.systemDefault())
                mg.sitraka.fiangonana.work.Notifier.sabbathPre(context, MG.hm(start))
            }
            SabbathAlarms.ACTION_START -> {
                if (Flags.sabbathAlarm(context)) mg.sitraka.fiangonana.work.Notifier.sabbathStart(context)
                SabbathAlarms.scheduleAll(context)
            }
        }
    }
}

class BootReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        SabbathAlarms.scheduleAll(context)
        mg.sitraka.fiangonana.work.BackgroundJobs.schedule(context)
        mg.sitraka.fiangonana.work.ReminderAlarms.scheduleAll(context)
    }
}

/** Alarme "Tonga ny Sabata" : miseho amin'ny écran feno na dia mihidy aza ny téléphone */
class AlarmActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        if (Build.VERSION.SDK_INT >= 27) {
            setShowWhenLocked(true)
            setTurnScreenOn(true)
        } else {
            @Suppress("DEPRECATION")
            window.addFlags(
                WindowManager.LayoutParams.FLAG_SHOW_WHEN_LOCKED or WindowManager.LayoutParams.FLAG_TURN_SCREEN_ON
            )
        }
        window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        setContent {
            Column(
                Modifier
                    .fillMaxSize()
                    .background(Brush.verticalGradient(listOf(Color(0xFF2A57C9), Color(0xFF0A1C4F))))
                    .padding(32.dp),
                verticalArrangement = Arrangement.Center,
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Image(painterResource(R.drawable.app_logo), contentDescription = null, modifier = Modifier.size(180.dp))
                Text(
                    "Tonga ny Sabata",
                    color = Color.White, fontSize = 36.sp, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center,
                    modifier = Modifier.padding(top = 24.dp)
                )
                Text(
                    "Sabata masina ho anao sy ny havanao!",
                    color = Color(0xFFFFD666), fontSize = 20.sp, textAlign = TextAlign.Center,
                    modifier = Modifier.padding(top = 12.dp, bottom = 48.dp)
                )
                Button(
                    onClick = { dismiss() },
                    modifier = Modifier.fillMaxWidth().height(60.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFF7B834), contentColor = Color(0xFF1B2F7A))
                ) {
                    Text("Hanidy", fontSize = 20.sp, fontWeight = FontWeight.Bold)
                }
            }
        }
    }

    private fun dismiss() {
        NotificationManagerCompat.from(this).cancel(mg.sitraka.fiangonana.work.Notifier.ID_ALARM)
        finish()
    }
}
