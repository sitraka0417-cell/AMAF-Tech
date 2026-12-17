package mg.sitraka.fiangonana

import android.app.Application
import com.google.firebase.messaging.FirebaseMessaging
import mg.sitraka.fiangonana.sabbath.SabbathAlarms
import mg.sitraka.fiangonana.work.BackgroundJobs
import mg.sitraka.fiangonana.work.ReminderAlarms
import mg.sitraka.fiangonana.work.Notifier

class App : Application() {
    override fun onCreate() {
        super.onCreate()
        Notifier.createChannels(this)
        try {
            FirebaseMessaging.getInstance().subscribeToTopic("maika")
        } catch (_: Exception) {
        }
        BackgroundJobs.schedule(this)
        SabbathAlarms.scheduleAll(this)
        ReminderAlarms.scheduleAll(this)
    }
}
