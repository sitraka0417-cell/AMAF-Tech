package mg.sitraka.fiangonana.work

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import androidx.work.Constraints
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.NetworkType
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.Query
import com.google.firebase.firestore.Source
import com.google.firebase.messaging.FirebaseMessagingService
import com.google.firebase.messaging.RemoteMessage
import kotlinx.coroutines.tasks.await
import mg.sitraka.fiangonana.data.Doc
import mg.sitraka.fiangonana.data.Prefs
import mg.sitraka.fiangonana.data.Schedule
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.ZoneId
import java.time.ZonedDateTime
import mg.sitraka.fiangonana.sabbath.SabbathAlarms
import java.util.concurrent.TimeUnit

object BackgroundJobs {
    fun schedule(ctx: Context) {
        val wm = WorkManager.getInstance(ctx.applicationContext)
        val net = Constraints.Builder().setRequiredNetworkType(NetworkType.CONNECTED).build()
        wm.enqueueUniquePeriodicWork(
            "urgent_poll", ExistingPeriodicWorkPolicy.KEEP,
            PeriodicWorkRequestBuilder<UrgentWorker>(15, TimeUnit.MINUTES).setConstraints(net).build()
        )
        wm.enqueueUniquePeriodicWork(
            "reminders", ExistingPeriodicWorkPolicy.KEEP,
            PeriodicWorkRequestBuilder<ReminderWorker>(3, TimeUnit.HOURS).build()
        )
    }
}

private suspend fun ensureAuth() {
    val auth = FirebaseAuth.getInstance()
    if (auth.currentUser == null) auth.signInAnonymously().await()
}

/** Manamarina ny filazana maika rehefa misy internet (na dia tsy misokatra aza ny apps) */
class UrgentWorker(ctx: Context, params: WorkerParameters) : CoroutineWorker(ctx, params) {
    override suspend fun doWork(): Result {
        val prefs = Prefs(applicationContext)
        return try {
            ensureAuth()
            val snap = FirebaseFirestore.getInstance().collection("urgent")
                .orderBy("createdAt", Query.Direction.DESCENDING)
                .limit(5)
                .get(Source.SERVER)
                .await()
            val items = snap.documents.map { Doc(it.id, it.data ?: emptyMap<String, Any?>()) }
                .sortedBy { it.long("createdAt") }
            val last = prefs.lastUrgent()
            val newest = items.maxOfOrNull { it.long("createdAt") } ?: 0L
            if (last == 0L) {
                // voalohany : tsy mampandre ny filazana taloha
                prefs.setLastUrgent(if (newest > 0) newest else System.currentTimeMillis())
                return Result.success()
            }
            if (!prefs.adminModeNow()) {
                items.filter { it.long("createdAt") > last }.forEach {
                    Notifier.urgent(applicationContext, it.id, it.str("reason").ifBlank { "Filazana maika" }, it.str("content"))
                }
            }
            if (newest > last) prefs.setLastUrgent(newest)
            Result.success()
        } catch (e: Exception) {
            Result.retry()
        }
    }
}

/** Fampahatsiahivana : andro iray mialoha (>=16h) sy ny andro mihitsy (>=6h) ho an'ny anaran'ny mpampiasa */
class ReminderWorker(ctx: Context, params: WorkerParameters) : CoroutineWorker(ctx, params) {

    private suspend fun fetchDoc(db: FirebaseFirestore, col: String, id: String): Doc? {
        val ref = db.collection(col).document(id)
        val snap = try {
            ref.get(Source.SERVER).await()
        } catch (e: Exception) {
            try { ref.get(Source.CACHE).await() } catch (e2: Exception) { null }
        }
        return if (snap != null && snap.exists()) Doc(snap.id, snap.data ?: emptyMap<String, Any?>()) else null
    }

    override suspend fun doWork(): Result {
        val prefs = Prefs(applicationContext)
        val name = prefs.userNameNow()
        val force = inputData.getBoolean("force", false)
        if (name.isBlank()) {
            if (force) Notifier.info(applicationContext, "Fanandramana fampahatsiahivana", "Soraty aloha ny anaranao ao amin'ny Kirakira.")
            return Result.success()
        }
        val now = LocalDateTime.now()
        val today = now.toLocalDate()
        val tomorrow = today.plusDays(1)
        val done = prefs.reminded()
        val wantToday = Schedule.editable(today) && (force || (now.hour >= 6 && "today-$today" !in done))
        val wantTomorrow = Schedule.editable(tomorrow) && (force || (now.hour >= 16 && "tomorrow-$tomorrow" !in done))
        if (!wantToday && !wantTomorrow) {
            if (force) Notifier.info(applicationContext, "Fanandramana fampahatsiahivana", "Tsy misy fandaharana (Alarobia, Zoma, Sabata) anio na rahampitso.")
            return Result.success()
        }
        return try {
            ensureAuth()
            val db = FirebaseFirestore.getInstance()
            val rot = fetchDoc(db, "settings", "rotations")
            var posted = false
            if (wantToday) posted = check(db, rot, name, today, "anio", "today-$today", true, prefs) || posted
            if (wantTomorrow) posted = check(db, rot, name, tomorrow, "rahampitso", "tomorrow-$tomorrow", false, prefs) || posted
            if (force && !posted) {
                Notifier.info(
                    applicationContext, "Fanandramana fampahatsiahivana",
                    "Tsy hita ao amin'ny fandaharana anio na rahampitso ny anarana \"$name\". Hamarino ny fanoratana azy."
                )
            }
            Result.success()
        } catch (e: Exception) {
            Result.retry()
        }
    }

    private suspend fun check(
        db: FirebaseFirestore, rot: Doc?, name: String, date: LocalDate,
        whenWord: String, key: String, isToday: Boolean, prefs: Prefs
    ): Boolean {
        val doc = fetchDoc(db, "schedule", date.toString()) ?: return false
        val lines = Schedule.reminders(doc, rot, name, date, whenWord)
        if (lines.isEmpty()) return false
        Notifier.reminder(applicationContext, lines, isToday)
        prefs.addReminded(key)
        return true
    }
}

/** Alarme isan'andro (07:00 sy 17:00) mba tsy hiankina amin'ny WorkManager irery */
object ReminderAlarms {
    const val ACTION = "mg.sitraka.fiangonana.REMINDER"

    fun scheduleAll(ctx: Context) {
        try {
            val app = ctx.applicationContext
            val am = app.getSystemService(Context.ALARM_SERVICE) as AlarmManager
            for ((req, hour) in listOf(3101 to 7, 3102 to 17)) {
                val pi = PendingIntent.getBroadcast(
                    app, req,
                    Intent(app, ReminderReceiver::class.java).setAction(ACTION),
                    PendingIntent.FLAG_UPDATE_CURRENT or SabbathAlarms.immutableFlag()
                )
                SabbathAlarms.setSmart(am, nextAt(hour), pi)
            }
        } catch (_: Exception) {
        }
    }

    private fun nextAt(hour: Int): Long {
        val z = ZoneId.systemDefault()
        val now = ZonedDateTime.now(z)
        var t = now.toLocalDate().atTime(hour, 0).atZone(z)
        if (!t.isAfter(now.plusMinutes(1))) t = t.plusDays(1)
        return t.toInstant().toEpochMilli()
    }

    fun runNow(ctx: Context, force: Boolean = false) {
        val req = OneTimeWorkRequestBuilder<ReminderWorker>()
            .setInputData(androidx.work.workDataOf("force" to force))
            .build()
        WorkManager.getInstance(ctx.applicationContext).enqueue(req)
    }
}

class ReminderReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        ReminderAlarms.runNow(context)
        ReminderAlarms.scheduleAll(context)
    }
}

/** Notification instantanée (raha apetraka ny Cloud Function fakana ao amin'ny README) */
class FcmService : FirebaseMessagingService() {
    override fun onMessageReceived(message: RemoteMessage) {
        val d = message.data
        val body = d["body"] ?: message.notification?.body ?: return
        val title = d["title"] ?: message.notification?.title ?: "Filazana maika"
        val id = d["id"] ?: body
        Notifier.urgent(applicationContext, id, title, body)
        val created = d["createdAt"]?.toLongOrNull()
        if (created != null) {
            kotlinx.coroutines.runBlocking {
                val p = Prefs(applicationContext)
                if (created > p.lastUrgent()) p.setLastUrgent(created)
            }
        }
    }
}
