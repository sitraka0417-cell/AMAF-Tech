package mg.sitraka.fiangonana.util

import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import androidx.core.content.FileProvider
import mg.sitraka.fiangonana.R
import java.io.File
import java.time.LocalDate

data class PdfLine(val label: String, val value: String, val sub: Boolean = false, val wide: Boolean = false)
data class PdfSection(val heading: String, val lines: List<PdfLine>)

/** Pejy PDF iray (na maromaro raha tsy ampy toerana) */
data class PdfPageSpec(val title: String, val subtitle: String, val sections: List<PdfSection>)

/** PDF modern (A4): bandeau manga + onja volamena, cartes mazava, pejy iray isaky ny lohateny */
object PdfExport {
    private const val W = 595
    private const val H = 842
    private const val M = 32f
    private const val HEADER = 150f
    private const val FOOTER = 46f

    private val navy = 0xFF0B2A78.toInt()
    private val royal = 0xFF1546C8.toInt()
    private val gold = 0xFFF2B632.toInt()
    private val goldLight = 0xFFFFE08A.toInt()

    private fun paint(color: Int, size: Float, bold: Boolean = false, italic: Boolean = false) = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        this.color = color
        textSize = size
        typeface = Typeface.create(Typeface.SANS_SERIF, when {
            bold && italic -> Typeface.BOLD_ITALIC
            bold -> Typeface.BOLD
            italic -> Typeface.ITALIC
            else -> Typeface.NORMAL
        })
    }

    private fun wrap(text: String, p: Paint, maxW: Float): List<String> {
        val out = mutableListOf<String>()
        for (para in text.split("\n")) {
            var line = ""
            for (word in para.split(" ")) {
                val t = if (line.isEmpty()) word else "$line $word"
                if (p.measureText(t) <= maxW) line = t
                else {
                    if (line.isNotEmpty()) out.add(line)
                    line = word
                }
            }
            out.add(line)
        }
        return out
    }

    private class Ctx(val doc: PdfDocument, val logo: Bitmap?) {
        var page: PdfDocument.Page? = null
        var canvas: Canvas? = null
        var no = 0
        var y = 0f
    }

    private fun startPage(c: Ctx, title: String, subtitle: String) {
        c.no += 1
        val page = c.doc.startPage(PdfDocument.PageInfo.Builder(W, H, c.no).create())
        c.page = page
        val cv = page.canvas
        c.canvas = cv
        val p = Paint(Paint.ANTI_ALIAS_FLAG)
        // fond ciel
        p.shader = LinearGradient(0f, 0f, 0f, H.toFloat(), 0xFFDCEAFF.toInt(), 0xFFF6F9FF.toInt(), Shader.TileMode.CLAMP)
        cv.drawRect(0f, 0f, W.toFloat(), H.toFloat(), p)
        // bandeau
        val body = Path().apply {
            moveTo(0f, 0f); lineTo(W.toFloat(), 0f); lineTo(W.toFloat(), HEADER - 36f)
            cubicTo(W * 0.72f, HEADER, W * 0.34f, HEADER - 66f, 0f, HEADER - 22f); close()
        }
        p.shader = LinearGradient(0f, 0f, W.toFloat(), HEADER, intArrayOf(navy, royal, 0xFF0E2F8C.toInt()), null, Shader.TileMode.CLAMP)
        cv.drawPath(body, p)
        p.shader = null
        p.color = 0x22FFFFFF
        cv.drawCircle(W * 0.95f, -20f, 120f, p)
        val goldLine = Path().apply {
            moveTo(0f, HEADER - 14f)
            cubicTo(W * 0.34f, HEADER - 58f, W * 0.72f, HEADER + 8f, W.toFloat(), HEADER - 28f)
        }
        val gp = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE; strokeWidth = 3.5f; strokeCap = Paint.Cap.ROUND
            shader = LinearGradient(0f, 0f, W.toFloat(), 0f, intArrayOf(gold, goldLight, gold), null, Shader.TileMode.CLAMP)
        }
        cv.drawPath(goldLine, gp)
        // logo + titres
        c.logo?.let { cv.drawBitmap(it, M, 34f, null) }
        val tx = if (c.logo != null) M + 74f else M
        cv.drawText(fit(title, paint(0xFFFFFFFF.toInt(), 26f, true), W - tx - M), tx, 66f, paint(0xFFFFFFFF.toInt(), 26f, true))
        cv.drawText(fit(subtitle, paint(goldLight, 13f), W - tx - M), tx, 90f, paint(goldLight, 13f))
        cv.drawText("AMAF Imamo Tech", tx, 110f, paint(0xFFDCE7FF.toInt(), 11f, italic = true))
        c.y = HEADER + 12f
    }

    private fun fit(text: String, p: Paint, maxW: Float): String {
        if (p.measureText(text) <= maxW) return text
        var t = text
        while (t.length > 3 && p.measureText("$t…") > maxW) t = t.dropLast(1)
        return "$t…"
    }

    private fun endPage(c: Ctx) {
        val cv = c.canvas ?: return
        val fp = paint(0xFF6B7690.toInt(), 10f)
        val gp = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = gold; strokeWidth = 1.5f }
        cv.drawLine(M, H - FOOTER + 8f, W - M, H - FOOTER + 8f, gp)
        cv.drawText("AMAF Imamo Tech", M, H - 18f, fp)
        val d = LocalDate.now()
        val right = "${MG.full(d)} · pejy ${c.no}"
        cv.drawText(right, W - M - fp.measureText(right), H - 18f, fp)
        c.doc.finishPage(c.page)
        c.page = null
        c.canvas = null
    }

    private val labelP = paint(0xFF55607A.toInt(), 11.5f)
    private val valueP = paint(0xFF14203F.toInt(), 12.5f, true)
    private val subP = paint(0xFF00696F.toInt(), 12.5f, true)
    private val headP = paint(royal, 15f, true)
    private val labelW = 170f
    private const val LINE = 17f

    private fun lineHeight(l: PdfLine, cardW: Float): Float {
        if (l.sub) return 24f
        if (l.wide) return wrap(l.label, valueP, cardW - 40f).size * LINE + 5f
        val n = wrap(l.value.ifBlank { "—" }, valueP, cardW - 40f - labelW).size
        val m = wrap(l.label, labelP, labelW - 8f).size
        return maxOf(n, m) * LINE + 5f
    }

    private fun drawSection(c: Ctx, s: PdfSection, title: String, subtitle: String) {
        val cardW = W - 2 * M
        var i = 0
        var first = true
        while (i < s.lines.size || first) {
            val avail = H - FOOTER - 8f - c.y
            val head = 38f
            var used = head + 10f
            var j = i
            while (j < s.lines.size && used + lineHeight(s.lines[j], cardW) <= avail) {
                used += lineHeight(s.lines[j], cardW); j++
            }
            if (j == i && s.lines.isNotEmpty()) {
                // tsy mahazo na dia iray aza: pejy vaovao
                endPage(c); startPage(c, title, subtitle)
                continue
            }
            val cv = c.canvas!!
            val rect = RectF(M, c.y, M + cardW, c.y + used)
            val fill = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = 0xFFFFFFFF.toInt() }
            cv.drawRoundRect(rect, 16f, 16f, fill)
            val border = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.STROKE; strokeWidth = 1f; color = 0xFFC9D8F5.toInt() }
            cv.drawRoundRect(rect, 16f, 16f, border)
            val bar = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                shader = LinearGradient(0f, rect.top, 0f, rect.bottom, intArrayOf(goldLight, gold, goldLight), null, Shader.TileMode.CLAMP)
            }
            cv.drawRoundRect(RectF(M + 1f, c.y + 12f, M + 6f, c.y + used - 12f), 3f, 3f, bar)
            val heading = if (first) s.heading else s.heading + " (tohiny)"
            cv.drawText(fit(heading, headP, cardW - 40f), M + 20f, c.y + 25f, headP)
            var yy = c.y + head
            for (k in i until j) {
                val l = s.lines[k]
                if (l.sub) {
                    cv.drawText(l.label, M + 20f, yy + 12f, subP)
                    yy += 24f
                } else if (l.wide) {
                    val ws = wrap(l.label, valueP, cardW - 40f)
                    ws.forEachIndexed { n, t -> cv.drawText(t, M + 20f, yy + 11f + n * LINE, valueP) }
                    yy += ws.size * LINE + 5f
                } else {
                    val lab = wrap(l.label, labelP, labelW - 8f)
                    val vals = wrap(l.value.ifBlank { "—" }, valueP, cardW - 40f - labelW)
                    lab.forEachIndexed { n, t -> cv.drawText(t, M + 20f, yy + 11f + n * LINE, labelP) }
                    vals.forEachIndexed { n, t -> cv.drawText(t, M + 20f + labelW, yy + 11f + n * LINE, valueP) }
                    yy += maxOf(lab.size, vals.size) * LINE + 5f
                }
            }
            c.y += used + 12f
            i = j
            first = false
            if (j >= s.lines.size) break
            // mbola misy sisa: pejy vaovao
            endPage(c); startPage(c, title, subtitle)
        }
    }

    /** Mamorona ny PDF ao amin'ny cache ary mamerina ny fichier */
    fun write(ctx: Context, fileName: String, pages: List<PdfPageSpec>): File {
        val doc = PdfDocument()
        val logo = try {
            BitmapFactory.decodeResource(ctx.resources, R.drawable.app_logo)?.let { Bitmap.createScaledBitmap(it, 60, 60, true) }
        } catch (e: Exception) {
            null
        }
        val c = Ctx(doc, logo)
        for (spec in pages) {
            startPage(c, spec.title, spec.subtitle)
            for (s in spec.sections) drawSection(c, s, spec.title, spec.subtitle)
            endPage(c)
        }
        val dir = File(ctx.cacheDir, "pdf").also { it.mkdirs() }
        val f = File(dir, fileName)
        f.outputStream().use { doc.writeTo(it) }
        doc.close()
        return f
    }

    fun share(ctx: Context, file: File, chooserTitle: String = "Zarao na tehirizo ny PDF") {
        val uri = FileProvider.getUriForFile(ctx, "${ctx.packageName}.fileprovider", file)
        val send = Intent(Intent.ACTION_SEND).apply {
            type = "application/pdf"
            putExtra(Intent.EXTRA_STREAM, uri)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        val chooser = Intent.createChooser(send, chooserTitle).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        ctx.startActivity(chooser)
    }
}
