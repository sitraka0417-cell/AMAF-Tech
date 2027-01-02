package mg.sitraka.fiangonana.ui

import android.content.Context
import android.widget.Toast
import mg.sitraka.fiangonana.data.Doc
import mg.sitraka.fiangonana.data.Schedule
import mg.sitraka.fiangonana.data.blocks
import mg.sitraka.fiangonana.data.others
import mg.sitraka.fiangonana.util.MG
import mg.sitraka.fiangonana.util.PdfExport
import mg.sitraka.fiangonana.util.PdfLine
import mg.sitraka.fiangonana.util.PdfPageSpec
import mg.sitraka.fiangonana.util.PdfSection
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.YearMonth

/** Fanamboarana ny pejy PDF avy amin'ny angona */
object Exports {
    private val PRAYER_KEYS = listOf("alahady", "alatsinainy", "talata", "alarobia", "alakamisy", "zoma", "sabata")
    private val PRAYER_TITLES = listOf("Alahady", "Alatsinainy", "Talata", "Alarobia", "Alakamisy", "Zoma", "Sabata")

    private fun scheduleSections(date: LocalDate, doc: Doc, rot: Doc?): List<PdfSection> {
        if (doc.bool("special")) {
            return listOf(
                PdfSection(
                    "Sabata manokana",
                    listOf(
                        PdfLine("Ho an'ny", doc.list("specialFor").joinToString(", ")),
                        PdfLine("Mpandrindra ny fotoana", doc.list("coordinator").joinToString(", "))
                    )
                )
            )
        }
        val out = mutableListOf<PdfSection>()
        Schedule.sections(date.dayOfWeek).forEach { s ->
            val lines = mutableListOf<PdfLine>()
            s.fields.forEach { f ->
                val v = Schedule.values(doc, s, f, date, rot)
                if (v.isNotEmpty()) {
                    lines += PdfLine(f.label, v.joinToString(", "))
                    if (f.theme) {
                        val t = Schedule.auto(rot, "theme", date)
                        if (t.isNotBlank()) lines += PdfLine("Lohahevitra", t)
                    }
                }
            }
            if (s.hasOthers) {
                doc.others().forEach {
                    if (it.program.isNotBlank() || it.persons.isNotEmpty()) {
                        lines += PdfLine(it.program.ifBlank { "Hafa" }, it.persons.joinToString(", "))
                    }
                }
            }
            s.lastFields.forEach { f ->
                val v = Schedule.values(doc, s, f, date, rot)
                if (v.isNotEmpty()) lines += PdfLine(f.label, v.joinToString(", "))
            }
            if (lines.isNotEmpty()) out += PdfSection(if (s.group != null) "${s.group} · ${s.title}" else s.title, lines)
        }
        return out
    }

    /** Pejy iray isaky ny daty amin'ny volana */
    fun schedulePages(month: YearMonth, entries: List<Pair<LocalDate, Doc>>, rot: Doc?): List<PdfPageSpec> =
        entries.filter { YearMonth.from(it.first) == month }.map { (d, doc) ->
            PdfPageSpec(MG.full(d), "Fitarihana fotoana", scheduleSections(d, doc, rot))
        }

    /** Pejy iray: diakona miasa isaky ny Sabata amin'ny volana + rotation fixe */
    fun deaconPage(month: YearMonth, byId: Map<String, Doc>, rot: Doc?): PdfPageSpec {
        val sec = Schedule.sections(DayOfWeek.SATURDAY).first { it.key == "wor" }
        val f = sec.fields.first { it.key == "deacon" }
        val lines = mutableListOf<PdfLine>()
        for (d in 1..month.lengthOfMonth()) {
            val date = month.atDay(d)
            if (date.dayOfWeek == DayOfWeek.SATURDAY) {
                val v = Schedule.values(byId[date.toString()], sec, f, date, rot)
                lines += PdfLine("${MG.full(date)} (Sabata faha-${Schedule.sabbathIndex(date)})", v.joinToString(", "))
            }
        }
        val rotLines = (1..5).map { i -> PdfLine("Sabata faha-$i amin'ny volana", rot?.list("deacon_$i").orEmpty().joinToString(", ")) }
        return PdfPageSpec(
            "Diakona miasa", "${MG.monthsTitle[month.monthValue - 1]} ${month.year}",
            listOf(PdfSection("Sabata ao amin'ity volana ity", lines), PdfSection("Rotation fixe isaky ny Sabata", rotLines))
        )
    }

    /** Pejy iray isaky ny andro ao amin'ny Vavaka (Alahady → Sabata) */
    fun prayerPages(docs: List<Doc>): List<PdfPageSpec> =
        PRAYER_KEYS.mapIndexedNotNull { i, key ->
            val doc = docs.firstOrNull { it.id == key } ?: return@mapIndexedNotNull null
            val names = doc.strList("names")
            val others = doc.strList("others")
            if (names.isEmpty() && others.isEmpty()) return@mapIndexedNotNull null
            val secs = mutableListOf<PdfSection>()
            if (names.isNotEmpty()) secs += PdfSection("Anarana entina am-bavaka", names.map { PdfLine("•  $it", "", wide = true) })
            if (others.isNotEmpty()) secs += PdfSection("Zavatra hafa entina am-bavaka", others.map { PdfLine("•  $it", "", wide = true) })
            PdfPageSpec("Vavaka · ${PRAYER_TITLES[i]}", "Lisitry ny vavaka", secs)
        }

    private val DAY_COLORS = listOf(0xFFD9770F, 0xFF1546C8, 0xFF0E9F94, 0xFF6B3FD0, 0xFFD63D8A, 0xFF1E9A52, 0xFF0B2A78)

    /** Tableau tahaka ny taratasy: Alahady|Alatsinainy, Talata|Alarobia, Alakamisy|Zoma, Sabata (sakany feno) */
    fun prayerRows(docs: List<Doc>): List<List<PdfExport.PdfCell>> {
        fun cell(i: Int, cols: Int = 1): PdfExport.PdfCell {
            val doc = docs.firstOrNull { it.id == PRAYER_KEYS[i] }
            val lines = doc?.strList("names").orEmpty().map { PdfExport.PdfCellLine(it, 0) } +
                doc?.strList("others").orEmpty().map { PdfExport.PdfCellLine(it, 1) }
            return PdfExport.PdfCell(PRAYER_TITLES[i].uppercase(), DAY_COLORS[i].toInt(), lines, cols)
        }
        return listOf(listOf(cell(0), cell(1)), listOf(cell(2), cell(3)), listOf(cell(4), cell(5)), listOf(cell(6, 2)))
    }

    private fun shortTitle(key: String) = when (key) {
        "pro" -> "Faminaniana"
        "ss" -> "Sekoly Sabata"
        "wor" -> "Fanompoam."
        "eve" -> "Hariva"
        else -> key
    }

    /** Karatra isaky ny daty amin'ny volana: mpitarika sy andraikitra rehetra (pejy iray) */
    fun leaderCells(month: YearMonth, entries: List<Pair<LocalDate, Doc>>, rot: Doc?): List<PdfExport.PdfCell> =
        entries.filter { YearMonth.from(it.first) == month }.map { (d, doc) ->
            val color = when {
                doc.bool("special") -> 0xFF1546C8
                d.dayOfWeek == DayOfWeek.WEDNESDAY -> 0xFF0E9F94
                d.dayOfWeek == DayOfWeek.FRIDAY -> 0xFF6B3FD0
                else -> 0xFFD9770F
            }
            val lines = mutableListOf<PdfExport.PdfCellLine>()
            if (doc.bool("special")) {
                lines += PdfExport.PdfCellLine(doc.list("specialFor").joinToString(", "), label = "Sabata manokana ho an'ny")
                lines += PdfExport.PdfCellLine(doc.list("coordinator").joinToString(", "), label = "Mpandrindra")
            } else {
                Schedule.sections(d.dayOfWeek).forEach { s ->
                    (s.fields + s.lastFields).forEach { f ->
                        if (f.kind == mg.sitraka.fiangonana.data.Kind.TEXT) return@forEach
                        val v = Schedule.values(doc, s, f, d, rot)
                        if (v.isNotEmpty()) {
                            val label = if (s.group == null) f.label else "${shortTitle(s.key)} · ${f.label}"
                            lines += PdfExport.PdfCellLine(v.joinToString(", "), label = label)
                        }
                    }
                    if (s.hasOthers) {
                        doc.others().forEach {
                            if (it.program.isNotBlank() || it.persons.isNotEmpty()) {
                                lines += PdfExport.PdfCellLine(it.persons.joinToString(", "), label = it.program.ifBlank { "Hafa" })
                            }
                        }
                    }
                }
            }
            PdfExport.PdfCell(MG.full(d), color.toInt(), lines)
        }

    suspend fun exportMasonry(ctx: Context, fileName: String, title: String, subtitle: String, cells: List<PdfExport.PdfCell>) {
        val f = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
            PdfExport.writeMasonry(ctx, fileName, title, subtitle, cells)
        }
        PdfExport.share(ctx, f)
    }

    suspend fun exportPrayer(ctx: Context, docs: List<Doc>) {
        val f = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
            PdfExport.writeGrid(
                ctx, "Vavaka.pdf", "Tokantrano entina am-bavaka isan'andro",
                "Lisitry ny vavaka · " + ctx.getString(mg.sitraka.fiangonana.R.string.app_name), prayerRows(docs)
            )
        }
        PdfExport.share(ctx, f)
    }

    private fun para(text: String): List<PdfLine> =
        text.split("\n").map { it.trim() }.filter { it.isNotEmpty() }.map { PdfLine(it, "", wide = true) }
            .ifEmpty { listOf(PdfLine("—", "", wide = true)) }

    private fun fmtAmt(s: String): String {
        val n = s.filter { it.isDigit() || it == '-' }.toLongOrNull() ?: return s
        return "%,d".format(java.util.Locale.US, n).replace(',', ' ') + " Ar"
    }

    fun committeeRef(type: String, date: String, number: Long): String =
        (if (type == "tsy-ara-potoana") "CE" else "CO") + "/" + date.replace('-', '_') + "/" + number.coerceAtLeast(1).toString().padStart(3, '0')

    fun notePages(doc: Doc): List<PdfPageSpec> {
        val d = MG.parse(doc.str("date"))
        val secs = mutableListOf<PdfSection>()
        val att = doc.list("attendees")
        if (att.isNotEmpty()) secs += PdfSection("Mpanatrika", att.map { PdfLine("•  $it", "", wide = true) }, 0xFF1546C8.toInt())
        doc.blocks("blocks").forEach { b ->
            secs += PdfSection(b.sub.ifBlank { "Votoaty" }, para(b.text), noteColorInt(b.color))
        }
        return listOf(PdfPageSpec(doc.str("title").ifBlank { "Naoty" }, d?.let { MG.full(it) } ?: doc.str("date"), secs))
    }

    /** Entête fiangonana + laharana CO/CE + mpitarika + tonga + fotoam-bavaka + laha-dinika + tatitra ara-bola + fivoriana */
    fun committeePages(ctx: Context, doc: Doc): List<PdfPageSpec> {
        val date = doc.str("date")
        val d = MG.parse(date)
        val type = doc.str("type")
        val informal = type == "tsy-ara-potoana"
        val ref = committeeRef(type, date, doc.long("number"))
        val royal = 0xFF1546C8.toInt()
        val secs = mutableListOf<PdfSection>()

        if (doc.str("chair").isNotBlank()) secs += PdfSection("Mpitarika ny fivoriana", listOf(PdfLine(doc.str("chair"), "", wide = true)), royal)
        val present = doc.list("present")
        secs += PdfSection(
            "Ny tonga nivory (${present.size})",
            if (present.isEmpty()) listOf(PdfLine("—", "", wide = true)) else present.map { PdfLine("•  $it", "", wide = true) },
            0xFF1E9A52.toInt()
        )
        if (doc.str("prayer").isNotBlank()) {
            secs += PdfSection("Nitarika ny fotoam-bavaka", listOf(PdfLine(doc.str("prayer"), "", wide = true)), 0xFF6B3FD0.toInt())
        }
        val agenda = doc.list("agenda")
        if (agenda.isNotEmpty()) {
            secs += PdfSection("Laha-dinika", agenda.mapIndexed { i, a -> PdfLine("${i + 1}.  $a", "", wide = true) }, 0xFFD9770F.toInt())
        }
        if (doc.bool("fin")) {
            val lines = listOf(
                "Vola ambiny" to doc.str("finOpen"), "Vola niditra" to doc.str("finIn"),
                "Vola nivoala" to doc.str("finOut"), "Sisa an-tanana" to doc.str("finCash")
            ).filter { it.second.isNotBlank() }.map { PdfLine(it.first, fmtAmt(it.second)) }
            if (lines.isNotEmpty()) secs += PdfSection("Tatitra ara-bola", lines, 0xFF0E9F94.toInt())
        }
        doc.blocks("blocks").forEach { b ->
            secs += PdfSection(b.sub.ifBlank { "Fivoriana" }, para(b.text), noteColorInt(b.color))
        }
        return listOf(
            PdfPageSpec(
                ctx.getString(mg.sitraka.fiangonana.R.string.church_name),
                "Daty: " + (d?.let { MG.full(it) } ?: date),
                secs,
                extra = (if (informal) "Komity tsy ara-potoana (CE)" else "Komity ara-potoana (CO)") + " · " + ref
            )
        )
    }

    fun toast(ctx: Context, text: String) = Toast.makeText(ctx, text, Toast.LENGTH_SHORT).show()

    suspend fun exportAndShare(ctx: Context, fileName: String, pages: List<PdfPageSpec>) {
        val f = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) { PdfExport.write(ctx, fileName, pages) }
        PdfExport.share(ctx, f)
    }
}
