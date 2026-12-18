package mg.sitraka.fiangonana.data

import mg.sitraka.fiangonana.util.NameMatch
import java.time.DayOfWeek
import java.time.LocalDate

/** NAME = anarana maromaro (azo misafidy avy amin'ny lisitra na manoratra); TEXT = soratra tokana; DEPTS = sampana maromaro */
enum class Kind { NAME, TEXT, DEPTS }

data class FieldDef(
    val key: String,
    val label: String,
    val kind: Kind = Kind.NAME,
    val auto: String? = null,
    val phrase: String? = null,   // "Mitarika ny Dimy minitra" : ampiarahina amin'ny "ianao rahampitso / anio"
    val theme: Boolean = false,
    val multi: Boolean = false     // NAME: azo misy olona maromaro (diakona miasa); DEPTS: foana maromaro
)

data class SectionDef(
    val key: String,
    val title: String,
    val group: String?,
    val fields: List<FieldDef>,
    val hasOthers: Boolean = false,
    val lastFields: List<FieldDef> = emptyList()
)

object Schedule {
    val DEFAULT_THEMES = listOf("Asa Fitoriana", "Fanambinana", "Fandrosoana", "Tsingerintaona", "Mpamangy")

    fun editable(d: LocalDate) =
        d.dayOfWeek == DayOfWeek.WEDNESDAY || d.dayOfWeek == DayOfWeek.FRIDAY || d.dayOfWeek == DayOfWeek.SATURDAY

    fun sections(dow: DayOfWeek): List<SectionDef> = when (dow) {
        DayOfWeek.WEDNESDAY -> listOf(
            SectionDef("wed", "Alarobia", null, listOf(
                FieldDef("leader", "Mpitarika"),
                FieldDef("holder", "Mpitondra ny boky", phrase = "Mitondra ny boky"),
                FieldDef("book", "Anaran'ny boky vakiana", Kind.TEXT),
                FieldDef("chapter", "Toko vakiana", Kind.TEXT)
            ))
        )
        DayOfWeek.FRIDAY -> listOf(
            SectionDef("fri", "Zoma", null, listOf(
                FieldDef("leader", "Mpitarika"),
                FieldDef("exhorter", "Mpanao fampaherezana", phrase = "Mpanao fampaherezana")
            ))
        )
        DayOfWeek.SATURDAY -> listOf(
            SectionDef("pro", "Fanahin'ny Faminaniana", "Sabata maraina", listOf(
                FieldDef("leader", "Mpitarika"),
                FieldDef("holder", "Mpitondra ny boky", phrase = "Mitondra ny boky"),
                FieldDef("book", "Boky vakiana", Kind.TEXT),
                FieldDef("chapter", "Toko ao amin'ny boky", Kind.TEXT)
            )),
            SectionDef("ss", "Sekoly Sabata", "Sabata maraina", listOf(
                FieldDef("leader", "Mpitarika"),
                FieldDef("report", "Tatitra manerantany", phrase = "Mandray ny Tatitra manerantany"),
                FieldDef("five", "Dimy minitra", phrase = "Mitarika ny Dimy minitra", theme = true)
            )),
            SectionDef("wor", "Fanompoam-pivavahana", "Sabata maraina", listOf(
                FieldDef("leader", "Mpitarika"),
                FieldDef("reader", "Vakiteny", phrase = "Manao vakiteny"),
                FieldDef("offering", "Fanentanana Fanatitra", phrase = "Manentana ny Fanatitra"),
                FieldDef("kneel", "Vavaka mandohalika", phrase = "Mitarika ny vavaka mandohalika"),
                FieldDef("sermon", "Toriteny", phrase = "Mitoriteny"),
                FieldDef("deacon", "Diakona miasa", auto = "deacon", phrase = "Diakona miasa", multi = true)
            )),
            SectionDef("eve", "Sabata hariva", "Sabata hariva", listOf(
                FieldDef("leader", "Mpitarika"),
                FieldDef("dept", "Sampana mandray anjara", Kind.DEPTS, auto = "dept"),
                FieldDef("faith", "Foto-pinoana", phrase = "Manana anjara amin'ny Foto-pinoana"),
                FieldDef("rules", "Fitsipika mifehy ny Fiangonana", phrase = "Manana anjara amin'ny Fitsipika mifehy ny Fiangonana")
            ), hasOthers = true, lastFields = listOf(
                FieldDef("temp", "Vatsim-panahy", phrase = "Manana anjara amin'ny Vatsim-panahy")
            ))
        )
        else -> emptyList()
    }

    fun key(s: SectionDef, f: FieldDef) = "${s.key}_${f.key}"

    fun sabbathIndex(d: LocalDate) = (d.dayOfMonth - 1) / 7 + 1

    /** Lohahevitra "Dimy minitra" araka ny rotation */
    fun auto(rot: Doc?, kind: String, d: LocalDate): String {
        val idx = sabbathIndex(d)
        val v = rot?.str("${kind}_$idx").orEmpty()
        if (v.isNotBlank()) return v
        return if (kind == "theme") DEFAULT_THEMES.getOrElse(idx - 1) { "" } else ""
    }

    fun autoList(rot: Doc?, kind: String, d: LocalDate): List<String> =
        rot?.list("${kind}_${sabbathIndex(d)}").orEmpty()

    /** Soatoavina mba hampiseho (rehefa tsy misy: rotation) */
    fun values(doc: Doc?, s: SectionDef, f: FieldDef, d: LocalDate, rot: Doc?): List<String> {
        val v = doc?.list(key(s, f)).orEmpty()
        if (v.isNotEmpty()) return v
        return if (f.auto != null) autoList(rot, f.auto, d) else emptyList()
    }

    /** Fampahatsiahivana ho an'ny [name] amin'ny fandaharana [d]. [whenWord] = "rahampitso" na "anio" */
    fun reminders(doc: Doc, rot: Doc?, name: String, d: LocalDate, whenWord: String): List<String> {
        if (name.isBlank()) return emptyList()
        fun hit(list: List<String>) = list.any { NameMatch.same(it, name) }
        if (doc.bool("special")) {
            return if (hit(doc.list("coordinator"))) listOf("Mpandrindra ny fotoana ianao $whenWord (Sabata manokana)") else emptyList()
        }
        val out = mutableListOf<String>()
        for (s in sections(d.dayOfWeek)) {
            for (f in s.fields + s.lastFields) {
                if (f.kind != Kind.NAME) continue
                if (hit(values(doc, s, f, d, rot))) {
                    val base = f.phrase ?: if (f.key == "leader") "Mitarika ${s.title}" else "${f.label} (${s.title})"
                    out += "$base ianao $whenWord"
                }
            }
            if (s.hasOthers) {
                doc.others().forEach {
                    if (hit(it.persons)) out += "Manana andraikitra ianao $whenWord: ${it.program}"
                }
            }
        }
        return out
    }
}
