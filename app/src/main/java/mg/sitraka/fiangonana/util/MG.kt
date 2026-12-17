package mg.sitraka.fiangonana.util

import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId

/** Daty sy ora amin'ny teny malagasy */
object MG {
    private val days = listOf("Alatsinainy", "Talata", "Alarobia", "Alakamisy", "Zoma", "Sabata", "Alahady")
    private val months = listOf(
        "janoary", "febroary", "martsa", "aprily", "mey", "jona",
        "jolay", "aogositra", "septambra", "oktobra", "novambra", "desambra"
    )
    val monthsTitle = months.map { it.replaceFirstChar { c -> c.uppercase() } }
    val daysShort = listOf("Alt", "Tal", "Alr", "Alk", "Zom", "Sab", "Alh")

    fun dayName(d: LocalDate) = days[d.dayOfWeek.value - 1]
    fun full(d: LocalDate) = "${dayName(d)} ${d.dayOfMonth} ${months[d.monthValue - 1]} ${d.year}"
    fun parse(s: String): LocalDate? = try { LocalDate.parse(s) } catch (e: Exception) { null }

    fun hm(ms: Long, zone: ZoneId = ZoneId.systemDefault()): String {
        val t = Instant.ofEpochMilli(ms).atZone(zone)
        return "%02d:%02d".format(t.hour, t.minute)
    }

    fun dateTime(ms: Long): String {
        val t = Instant.ofEpochMilli(ms).atZone(ZoneId.systemDefault())
        return "${t.dayOfMonth} ${months[t.monthValue - 1]} ${t.year} · " + "%02d:%02d".format(t.hour, t.minute)
    }
}
