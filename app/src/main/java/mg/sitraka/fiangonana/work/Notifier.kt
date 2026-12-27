package mg.sitraka.fiangonana.work

import android.Manifest
import android.annotation.SuppressLint
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.media.AudioAttributes
import android.media.RingtoneManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import mg.sitraka.fiangonana.MainActivity
import mg.sitraka.fiangonana.R
import mg.sitraka.fiangonana.sabbath.AlarmActivity

object Notifier {
    const val CH_MAIKA = "maika2"
    const val CH_SABBATH = "sabbath"
    const val CH_ALARM = "sabbath_alarm"
    const val CH_REMINDER = "reminder"
    const val ID_PRE = 3001
    const val ID_ALARM = 3002
    const val ID_REMINDER = 3003

    fun createChannels(ctx: Context) {
        if (Build.VERSION.SDK_INT < 26) return
        val nm = ctx.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        nm.createNotificationChannel(
            NotificationChannel(CH_MAIKA, "Filazana maika", NotificationManager.IMPORTANCE_HIGH).apply {
                description = "Filazana maika avy amin'ny admin"
                enableVibration(true)
                vibrationPattern = longArrayOf(0, 500, 200, 500, 200, 900)
                enableLights(true)
                lightColor = 0xFFFF2020.toInt()
                setShowBadge(true)
                lockscreenVisibility = Notification.VISIBILITY_PUBLIC
            }
        )
        nm.createNotificationChannel(
            NotificationChannel(CH_SABBATH, "Fampahatsiahivana Sabata", NotificationManager.IMPORTANCE_HIGH).apply {
                description = "Fampandrenesana ora telo alohan'ny Sabata"
            }
        )
        nm.createNotificationChannel(
            NotificationChannel(CH_REMINDER, "Andraikitro rahampitso", NotificationManager.IMPORTANCE_DEFAULT).apply {
                description = "Fampahatsiahivana andro iray mialoha ny andraikitrao amin'ny fotoana"
            }
        )
        val alarmUri = RingtoneManager.getDefaultUri(RingtoneManager.TYPE_ALARM)
            ?: RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION)
        val attrs = AudioAttributes.Builder()
            .setUsage(AudioAttributes.USAGE_ALARM)
            .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
            .build()
        nm.createNotificationChannel(
            NotificationChannel(CH_ALARM, "Alarme Sabata", NotificationManager.IMPORTANCE_HIGH).apply {
                description = "Alarme rehefa tonga ny Sabata"
                setSound(alarmUri, attrs)
                enableVibration(true)
                vibrationPattern = longArrayOf(0, 700, 400, 700, 400, 700)
                lockscreenVisibility = Notification.VISIBILITY_PUBLIC
            }
        )
    }

    fun openApp(ctx: Context, target: String?, req: Int): PendingIntent {
        val i = Intent(ctx, MainActivity::class.java)
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP)
        if (target != null) i.putExtra("target", target)
        return PendingIntent.getActivity(ctx, req, i, PendingIntent.FLAG_UPDATE_CURRENT or mg.sitraka.fiangonana.sabbath.SabbathAlarms.immutableFlag())
    }

    @SuppressLint("MissingPermission")
    private fun post(ctx: Context, id: Int, n: Notification) {
        if (Build.VERSION.SDK_INT >= 33 &&
            androidx.core.content.ContextCompat.checkSelfPermission(ctx, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
        ) return
        try {
            NotificationManagerCompat.from(ctx).notify(id, n)
        } catch (_: Exception) {
        }
    }

    fun urgent(ctx: Context, key: String, title: String, body: String) {
        val logo = try {
            android.graphics.BitmapFactory.decodeResource(ctx.resources, R.drawable.app_logo)
        } catch (e: Exception) {
            null
        }
        val head = "\uD83D\uDEA8 " + title
        val n = NotificationCompat.Builder(ctx, CH_MAIKA)
            .setSmallIcon(R.drawable.ic_stat)
            .setColor(0xFFD82B1E.toInt())
            .setLargeIcon(logo)
            .setContentTitle(head)
            .setContentText(body)
            .setSubText(ctx.getString(R.string.app_name) + " · MAIKA")
            .setTicker(head)
            .setStyle(NotificationCompat.BigTextStyle().bigText(body).setBigContentTitle(head).setSummaryText("Filazana maika"))
            .setPriority(NotificationCompat.PRIORITY_MAX)
            .setCategory(NotificationCompat.CATEGORY_MESSAGE)
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            .setDefaults(NotificationCompat.DEFAULT_SOUND)
            .setVibrate(longArrayOf(0, 500, 200, 500, 200, 900))
            .setLights(0xFFFF2020.toInt(), 600, 400)
            .setAutoCancel(true)
            .setContentIntent(openApp(ctx, "urgent", 11))
            .build()
        post(ctx, key.hashCode(), n)
    }

    fun info(ctx: Context, title: String, text: String) {
        val n = NotificationCompat.Builder(ctx, CH_REMINDER)
            .setSmallIcon(R.drawable.ic_stat)
            .setContentTitle(title)
            .setContentText(text)
            .setStyle(NotificationCompat.BigTextStyle().bigText(text))
            .setAutoCancel(true)
            .setContentIntent(openApp(ctx, "settings", 15))
            .build()
        post(ctx, ID_REMINDER + 2, n)
    }

    fun reminder(ctx: Context, lines: List<String>, isToday: Boolean) {
        val text = lines.joinToString("\n")
        val n = NotificationCompat.Builder(ctx, CH_REMINDER)
            .setSmallIcon(R.drawable.ic_stat)
            .setContentTitle(if (isToday) "Andraikitrao anio" else "Andraikitrao rahampitso")
            .setContentText(lines.first())
            .setStyle(NotificationCompat.BigTextStyle().bigText(text))
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setDefaults(NotificationCompat.DEFAULT_ALL)
            .setAutoCancel(true)
            .setContentIntent(openApp(ctx, "sched", 12))
            .build()
        post(ctx, if (isToday) ID_REMINDER else ID_REMINDER + 1, n)
    }

    fun sabbathPre(ctx: Context, startAt: String) {
        val n = NotificationCompat.Builder(ctx, CH_SABBATH)
            .setSmallIcon(R.drawable.ic_stat)
            .setContentTitle("Sabata afaka ora telo (3h)")
            .setContentText("Miomàna ho amin'ny Sabata. Manomboka amin'ny $startAt ny Sabata.")
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setDefaults(NotificationCompat.DEFAULT_ALL)
            .setAutoCancel(true)
            .setContentIntent(openApp(ctx, "sabbath", 13))
            .build()
        post(ctx, ID_PRE, n)
    }

    fun sabbathStart(ctx: Context) {
        val full = PendingIntent.getActivity(
            ctx, 14,
            Intent(ctx, AlarmActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP),
            PendingIntent.FLAG_UPDATE_CURRENT or mg.sitraka.fiangonana.sabbath.SabbathAlarms.immutableFlag()
        )
        val n = NotificationCompat.Builder(ctx, CH_ALARM)
            .setSmallIcon(R.drawable.ic_stat)
            .setContentTitle("Tonga ny Sabata")
            .setContentText("Sabata masina ho anao sy ny havanao!")
            .setPriority(NotificationCompat.PRIORITY_MAX)
            .setCategory(NotificationCompat.CATEGORY_ALARM)
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            .setSound(RingtoneManager.getDefaultUri(RingtoneManager.TYPE_ALARM), android.media.AudioManager.STREAM_ALARM)
            .setVibrate(longArrayOf(0, 700, 400, 700, 400, 700))
            .setFullScreenIntent(full, true)
            .setContentIntent(full)
            .setAutoCancel(true)
            .build()
        n.flags = n.flags or Notification.FLAG_INSISTENT
        post(ctx, ID_ALARM, n)
    }
}
