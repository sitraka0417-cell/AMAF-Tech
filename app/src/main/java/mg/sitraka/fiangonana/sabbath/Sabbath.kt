package mg.sitraka.fiangonana.sabbath

import android.Manifest
import android.annotation.SuppressLint
import android.content.Context
import android.content.pm.PackageManager
import android.location.Location
import android.location.LocationListener
import android.location.LocationManager
import android.os.Bundle
import android.os.Looper
import java.time.DayOfWeek
import java.time.Instant
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId
import java.time.ZoneOffset
import kotlin.math.acos
import kotlin.math.asin
import kotlin.math.atan
import kotlin.math.cos
import kotlin.math.floor
import kotlin.math.sin
import kotlin.math.tan

/** Kajy ny filentehan'ny masoandro sy ny fanombohan'ny Sabata (tsy mila internet) */
object Sabbath {
    data class State(
        val inSabbath: Boolean,
        val start: Long,      // fanombohan'ny Sabata ankehitriny / ho avy
        val end: Long,        // faran'ny Sabata ankehitriny / ho avy
        val progress: Float,  // 0..1
        val target: Long      // ora iandrasana (fiafaran'ny Sabata raha ao, fanombohany raha tsy ao)
    )

    private fun rad(d: Double) = Math.toRadians(d)
    private fun deg(r: Double) = Math.toDegrees(r)
    private fun norm(x: Double, m: Double): Double {
        var v = x % m
        if (v < 0) v += m
        return v
    }

    /** Filentehan'ny masoandro (epoch ms) amin'ny daty [date] ao amin'ny [zone] */
    fun sunset(date: LocalDate, lat: Double, lng: Double, zone: ZoneId): Long {
        val n = date.dayOfYear
        val lngHour = lng / 15.0
        val t = n + ((18 - lngHour) / 24)
        val m = (0.9856 * t) - 3.289
        val l = norm(m + (1.916 * sin(rad(m))) + (0.020 * sin(rad(2 * m))) + 282.634, 360.0)
        var ra = norm(deg(atan(0.91764 * tan(rad(l)))), 360.0)
        val lq = floor(l / 90) * 90
        val rq = floor(ra / 90) * 90
        ra = (ra + (lq - rq)) / 15
        val sinDec = 0.39782 * sin(rad(l))
        val cosDec = cos(asin(sinDec))
        val cosH = (cos(rad(90.833)) - (sinDec * sin(rad(lat)))) / (cosDec * cos(rad(lat)))
        if (cosH > 1 || cosH < -1) {
            return date.atTime(LocalTime.of(18, 0)).atZone(zone).toInstant().toEpochMilli()
        }
        val h = deg(acos(cosH)) / 15
        val tt = h + ra - (0.06571 * t) - 6.622
        val ut = norm(tt - lngHour, 24.0)
        var ms = date.atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli() + (ut * 3_600_000).toLong()
        val local = Instant.ofEpochMilli(ms).atZone(zone).toLocalDate()
        if (local.isBefore(date)) ms += 86_400_000L
        if (local.isAfter(date)) ms -= 86_400_000L
        return ms
    }

    private fun frac(a: Long, b: Long, now: Long): Float =
        if (b <= a) 1f else ((now - a).toDouble() / (b - a).toDouble()).coerceIn(0.0, 1.0).toFloat()

    fun compute(now: Long, lat: Double, lng: Double, zone: ZoneId): State {
        val today = Instant.ofEpochMilli(now).atZone(zone).toLocalDate()
        val back = (today.dayOfWeek.value - DayOfWeek.FRIDAY.value + 7) % 7
        val fri = today.minusDays(back.toLong())
        val start = sunset(fri, lat, lng, zone)
        val end = sunset(fri.plusDays(1), lat, lng, zone)
        if (now < start) {
            val prevEnd = sunset(fri.minusDays(6), lat, lng, zone)
            return State(false, start, end, frac(prevEnd, start, now), start)
        }
        if (now <= end) return State(true, start, end, frac(start, end, now), end)
        val nfri = fri.plusDays(7)
        val nstart = sunset(nfri, lat, lng, zone)
        val nend = sunset(nfri.plusDays(1), lat, lng, zone)
        return State(false, nstart, nend, frac(end, nstart, now), nstart)
    }

    /** Fanombohan'ny Sabata manaraka aorian'ny [now] */
    fun upcomingStart(now: Long, lat: Double, lng: Double, zone: ZoneId): Long {
        val s = compute(now, lat, lng, zone)
        if (!s.inSabbath) return s.start
        val fri = Instant.ofEpochMilli(s.start).atZone(zone).toLocalDate()
        return sunset(fri.plusDays(7), lat, lng, zone)
    }
}

/** Safidy kely (synchrone) ampiasain'ny receivers */
object Flags {
    private fun sp(ctx: Context) = ctx.getSharedPreferences("amaf_flags", Context.MODE_PRIVATE)
    fun sabbathNotif(ctx: Context) = sp(ctx).getBoolean("sabbath_notif", true)
    fun setSabbathNotif(ctx: Context, v: Boolean) = sp(ctx).edit().putBoolean("sabbath_notif", v).apply()
    fun sabbathAlarm(ctx: Context) = sp(ctx).getBoolean("sabbath_alarm", true)
    fun setSabbathAlarm(ctx: Context, v: Boolean) = sp(ctx).edit().putBoolean("sabbath_alarm", v).apply()
}

/** Toerana: ampiasaina ho an'ny filentehan'ny masoandro ihany. Default: Antananarivo */
object Loc {
    data class P(val lat: Double, val lng: Double, val isDefault: Boolean, val place: String?)

    private const val DEF_LAT = -18.8792
    private const val DEF_LNG = 47.5079

    /** Miova isaky ny voatahiry toerana vaovao (na anarana) mba hanavaozana ny UI */
    val updates = kotlinx.coroutines.flow.MutableStateFlow(0)
    private fun bump() { updates.value = updates.value + 1 }

    private fun sp(ctx: Context) = ctx.getSharedPreferences("amaf_loc", Context.MODE_PRIVATE)

    private fun granted(ctx: Context, perm: String) =
        androidx.core.content.ContextCompat.checkSelfPermission(ctx, perm) == PackageManager.PERMISSION_GRANTED

    fun hasPermission(ctx: Context) =
        granted(ctx, Manifest.permission.ACCESS_COARSE_LOCATION) || granted(ctx, Manifest.permission.ACCESS_FINE_LOCATION)

    fun get(ctx: Context): P {
        fromSystem(ctx)
        val s = sp(ctx)
        val lat = s.getString("lat", null)?.toDoubleOrNull()
        val lng = s.getString("lng", null)?.toDoubleOrNull()
        return if (lat != null && lng != null) P(lat, lng, false, s.getString("place", null))
        else P(DEF_LAT, DEF_LNG, true, "Antananarivo")
    }

    private fun save(ctx: Context, l: Location) {
        val s = sp(ctx)
        val stored = s.getLong("time", 0L)
        // tsy soloina toerana taloha kokoa ny toerana voatahiry
        if (l.time in 1 until stored) return
        val oldLat = s.getString("lat", null)?.toDoubleOrNull()
        val oldLng = s.getString("lng", null)?.toDoubleOrNull()
        val moved = oldLat == null || oldLng == null ||
            Math.abs(oldLat - l.latitude) > 0.05 || Math.abs(oldLng - l.longitude) > 0.05
        s.edit()
            .putString("lat", l.latitude.toString())
            .putString("lng", l.longitude.toString())
            .putLong("time", if (l.time > 0) l.time else System.currentTimeMillis())
            .apply { if (moved) remove("place") }
            .apply()
        bump()
        if (moved || s.getString("place", null) == null) resolvePlace(ctx.applicationContext, l.latitude, l.longitude)
    }

    /** Anaran'ny toerana (mila internet indraindray ny Geocoder; tehirizina rehefa azo) */
    @Suppress("DEPRECATION")
    private fun resolvePlace(app: Context, lat: Double, lng: Double) {
        Thread {
            try {
                if (!android.location.Geocoder.isPresent()) return@Thread
                val list = android.location.Geocoder(app, java.util.Locale.getDefault()).getFromLocation(lat, lng, 1)
                val a = list?.firstOrNull() ?: return@Thread
                val name = listOfNotNull(a.locality ?: a.subAdminArea ?: a.adminArea, a.countryName)
                    .distinct().joinToString(", ")
                if (name.isNotBlank()) {
                    sp(app).edit().putString("place", name).apply()
                    bump()
                }
            } catch (_: Exception) {
            }
        }.start()
    }

    @SuppressLint("MissingPermission")
    private fun fromSystem(ctx: Context) {
        if (!hasPermission(ctx)) return
        try {
            val lm = ctx.getSystemService(Context.LOCATION_SERVICE) as LocationManager
            var best: Location? = null
            for (p in lm.getProviders(true)) {
                val l = try { lm.getLastKnownLocation(p) } catch (e: Exception) { null } ?: continue
                if (best == null || l.time > best.time) best = l
            }
            best?.let { save(ctx, it) }
        } catch (_: Exception) {
        }
    }

    /** Mangataka toerana vaovao amin'ny provider rehetra azo (GPS / réseau). [onDone] = true raha voaray */
    @SuppressLint("MissingPermission")
    fun requestUpdate(ctx: Context, onDone: ((Boolean) -> Unit)? = null) {
        if (!hasPermission(ctx)) {
            onDone?.invoke(false)
            return
        }
        val app = ctx.applicationContext
        val lm = app.getSystemService(Context.LOCATION_SERVICE) as LocationManager
        val listeners = mutableListOf<LocationListener>()
        var finished = false
        fun finish(ok: Boolean) {
            if (finished) return
            finished = true
            listeners.forEach { try { lm.removeUpdates(it) } catch (_: Exception) {} }
            if (ok) SabbathAlarms.scheduleAll(app)
            onDone?.invoke(ok)
        }
        for (provider in listOf(LocationManager.NETWORK_PROVIDER, LocationManager.GPS_PROVIDER)) {
            try {
                if (!lm.isProviderEnabled(provider)) continue
                val l = object : LocationListener {
                    override fun onLocationChanged(location: Location) {
                        save(app, location)
                        finish(true)
                    }

                    @Deprecated("Deprecated in Java")
                    override fun onStatusChanged(provider: String?, status: Int, extras: Bundle?) {}
                    override fun onProviderEnabled(provider: String) {}
                    override fun onProviderDisabled(provider: String) {}
                }
                lm.requestLocationUpdates(provider, 0L, 0f, l, Looper.getMainLooper())
                listeners += l
            } catch (_: Exception) {
            }
        }
        if (listeners.isEmpty()) {
            onDone?.invoke(false)
            return
        }
        android.os.Handler(Looper.getMainLooper()).postDelayed({ finish(false) }, 35_000)
    }

    /** Mangataka toerana vaovao raha efa lany andro (> 15 min) */
    fun refreshIfStale(ctx: Context, maxAgeMs: Long = 15 * 60_000L) {
        if (!hasPermission(ctx)) return
        if (System.currentTimeMillis() - sp(ctx).getLong("time", 0L) > maxAgeMs) requestUpdate(ctx)
    }

    /** Ho an'ny bokotra "Havaozina": misy toast fanazavana */
    fun refreshNow(ctx: Context) {
        val app = ctx.applicationContext
        android.widget.Toast.makeText(app, "Mitady ny toerana...", android.widget.Toast.LENGTH_SHORT).show()
        requestUpdate(ctx) { ok ->
            android.widget.Toast.makeText(
                app,
                if (ok) "Voaray ny toerana vaovao." else "Tsy azo ny toerana. Alefaso ny localisation (GPS) ao amin'ny finday dia avereno.",
                android.widget.Toast.LENGTH_LONG
            ).show()
        }
    }
}
