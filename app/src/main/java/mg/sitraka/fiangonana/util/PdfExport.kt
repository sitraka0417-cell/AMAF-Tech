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
data class PdfSection(val heading: String, val lines: List<PdfLine>, val color: Int = 0)

/** Pejy PDF iray (na maromaro raha tsy ampy toerana) */
data class PdfPageSpec(val title: String, val subtitle: String, val sections: List<PdfSection>, val extra: String? = null)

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

    private class Ctx(val doc: PdfDocument, val logo: Bitmap?, val name: String) {
        var page: PdfDocument.Page? = null
        var canvas: Canvas? = null
        var no = 0
        var y = 0f
        var top = 0f
        var extra: String? = null
    }

    private fun startPage(c: Ctx, title: String, subtitle: String, hh0: Float = HEADER, extra0: String? = null) {
        val extra = extra0 ?: c.extra
        val compact = hh0 < 130f
        val tx = if (c.logo != null) M + 74f else M
        val maxW = W - tx - M
        var size = if (compact) 22f else 26f
        var tl = wrap(title, paint(0xFFFFFFFF.toInt(), size, true), maxW)
        if (tl.size > 1 && !compact) {
            size = 17f
            tl = wrap(title, paint(0xFFFFFFFF.toInt(), size, true), maxW).take(3)
        } else if (tl.size > 1) {
            tl = listOf(fit(title, paint(0xFFFFFFFF.toInt(), size, true), maxW))
        }
        val multi = tl.size > 1 && !compact
        val hh = if (multi) 176f else hh0

        c.no += 1
        val page = c.doc.startPage(PdfDocument.PageInfo.Builder(W, H, c.no).create())
        c.page = page
        val cv = page.canvas
        c.canvas = cv
        val p = Paint(Paint.ANTI_ALIAS_FLAG)
        p.shader = LinearGradient(0f, 0f, 0f, H.toFloat(), 0xFFDCEAFF.toInt(), 0xFFF6F9FF.toInt(), Shader.TileMode.CLAMP)
        cv.drawRect(0f, 0f, W.toFloat(), H.toFloat(), p)
        val body = Path().apply {
            moveTo(0f, 0f); lineTo(W.toFloat(), 0f); lineTo(W.toFloat(), hh - 36f)
            cubicTo(W * 0.72f, hh, W * 0.34f, hh - 66f, 0f, hh - 22f); close()
        }
        p.shader = LinearGradient(0f, 0f, W.toFloat(), hh, intArrayOf(navy, royal, 0xFF0E2F8C.toInt()), null, Shader.TileMode.CLAMP)
        cv.drawPath(body, p)
        p.shader = null
        p.color = 0x22FFFFFF
        cv.drawCircle(W * 0.95f, -20f, 120f, p)
        val goldLine = Path().apply {
            moveTo(0f, hh - 14f)
            cubicTo(W * 0.34f, hh - 58f, W * 0.72f, hh + 8f, W.toFloat(), hh - 28f)
        }
        val gp = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE; strokeWidth = 3.5f; strokeCap = Paint.Cap.ROUND
            shader = LinearGradient(0f, 0f, W.toFloat(), 0f, intArrayOf(gold, goldLight, gold), null, Shader.TileMode.CLAMP)
        }
        cv.drawPath(goldLine, gp)
        c.logo?.let { cv.drawBitmap(it, M, if (compact) 20f else 34f, null) }
        val tp = paint(0xFFFFFFFF.toInt(), size, true)
        val gap = size + 4f
        val base = if (compact) 50f else if (multi) 42f else 66f
        tl.forEachIndexed { i, t -> cv.drawText(t, tx, base + i * gap, tp) }
        var yy = base + (tl.size - 1) * gap + (if (compact) 22f else 24f)
        val sp = paint(goldLight, if (multi) 14f else 13f, multi)
        cv.drawText(fit(subtitle, sp, maxW), tx, yy, sp)
        if (!compact) {
            yy += 20f
            val ep = paint(0xFFFFFFFF.toInt(), if (extra != null) 14f else 11f, extra != null, extra == null)
            cv.drawText(fit(extra ?: c.name, ep, maxW), tx, yy, ep)
        }
        c.y = hh + 10f
        c.top = c.y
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
        cv.drawText(c.name, M, H - 18f, fp)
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
                if (c.y <= c.top + 1f) {
                    // tsy mahazo na dia amin'ny pejy vaovao aza: alefa foana mba tsy hiverimberina
                    used += lineHeight(s.lines[j], cardW)
                    j += 1
                } else {
                    endPage(c); startPage(c, title, subtitle)
                    continue
                }
            }
            val cv = c.canvas!!
            val rect = RectF(M, c.y, M + cardW, c.y + used)
            val fill = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = 0xFFFFFFFF.toInt() }
            cv.drawRoundRect(rect, 16f, 16f, fill)
            val border = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.STROKE; strokeWidth = 1f; color = 0xFFC9D8F5.toInt() }
            cv.drawRoundRect(rect, 16f, 16f, border)
            val bar = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                if (s.color != 0) color = s.color
                else shader = LinearGradient(0f, rect.top, 0f, rect.bottom, intArrayOf(goldLight, gold, goldLight), null, Shader.TileMode.CLAMP)
            }
            cv.drawRoundRect(RectF(M + 1f, c.y + 12f, M + 6f, c.y + used - 12f), 3f, 3f, bar)
            val heading = if (first) s.heading else s.heading + " (tohiny)"
            val hpaint = if (s.color != 0) paint(s.color, 15f, true) else headP
            cv.drawText(fit(heading, hpaint, cardW - 40f), M + 20f, c.y + 25f, hpaint)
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

    // ------------------------------------------------------------ TABLEAUX (pejy iray)
    class PdfCellLine(val text: String, val kind: Int = 0, val label: String? = null)
    class PdfCell(val title: String, val color: Int, val lines: List<PdfCellLine>, val cols: Int = 1)

    private val scales = listOf(1.0f, 0.93f, 0.86f, 0.8f, 0.74f, 0.69f, 0.64f, 0.6f, 0.56f, 0.52f, 0.48f)
    private const val PAD = 9f

    private fun lighten(color: Int, f: Float): Int {
        val r = (color shr 16 and 0xFF); val g = (color shr 8 and 0xFF); val b = (color and 0xFF)
        fun mix(v: Int) = (v + (255 - v) * f).toInt().coerceIn(0, 255)
        return (0xFF shl 24) or (mix(r) shl 16) or (mix(g) shl 8) or mix(b)
    }

    private fun lineHeightT(l: PdfCellLine, textW: Float, s: Float): Float {
        val tp = paint(0xFF14203F.toInt(), 10.5f * s, true)
        val lp = paint(0xFF55607A.toInt(), 10f * s)
        return if (l.label != null) {
            val n = wrap(l.text.ifBlank { "—" }, tp, textW * 0.56f).size
            val m = wrap(l.label, lp, textW * 0.40f).size
            maxOf(n, m) * 12.6f * s + 3f * s
        } else {
            val tpn = paint(0xFF14203F.toInt(), 10.5f * s)
            wrap(l.text, tpn, textW - 12f * s).size * 12.6f * s + 2.2f * s
        }
    }

    private fun colHeights(cell: PdfCell, w: Float, s: Float): List<Float> {
        val cols = cell.cols.coerceAtLeast(1)
        val textW = (w - 2 * PAD * s) / cols - (if (cols > 1) 6f * s else 0f)
        val per = (cell.lines.size + cols - 1) / cols
        return (0 until cols).map { c ->
            cell.lines.drop(c * per).take(per).sumOf { lineHeightT(it, textW, s).toDouble() }.toFloat()
        }
    }

    private fun cellHeight(cell: PdfCell, w: Float, s: Float): Float =
        26f * s + 8f * s + (colHeights(cell, w, s).maxOrNull() ?: 0f) + 6f * s

    private fun drawCell(cv: Canvas, cell: PdfCell, x: Float, y: Float, w: Float, h: Float, s: Float) {
        val rect = RectF(x, y, x + w, y + h)
        cv.drawRoundRect(rect, 10f * s, 10f * s, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = 0xFFFFFFFF.toInt() })
        cv.drawRoundRect(rect, 10f * s, 10f * s, Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE; strokeWidth = 1.2f; color = lighten(cell.color, 0.55f)
        })
        // bandeau coloré
        val head = RectF(x, y, x + w, y + 26f * s)
        val hp = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = LinearGradient(x, y, x + w, y, cell.color, lighten(cell.color, 0.25f), Shader.TileMode.CLAMP)
        }
        val path = Path().apply {
            addRoundRect(head, floatArrayOf(10f * s, 10f * s, 10f * s, 10f * s, 0f, 0f, 0f, 0f), Path.Direction.CW)
        }
        cv.drawPath(path, hp)
        val tp = paint(0xFFFFFFFF.toInt(), 12.5f * s, true)
        cv.drawText(fit(cell.title, tp, w - 2 * PAD * s), x + PAD * s + 2f, y + 17.5f * s, tp)
        val cols = cell.cols.coerceAtLeast(1)
        val colW = (w - 2 * PAD * s) / cols
        val textW = colW - (if (cols > 1) 6f * s else 0f)
        val per = (cell.lines.size + cols - 1) / cols
        val tpv = paint(0xFF14203F.toInt(), 10.5f * s, true)
        val tpn = paint(0xFF14203F.toInt(), 10.5f * s)
        val lp = paint(0xFF55607A.toInt(), 10f * s)
        val dot = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = cell.color }
        for (c in 0 until cols) {
            var yy = y + 26f * s + 8f * s
            val x0 = x + PAD * s + c * colW
            for (l in cell.lines.drop(c * per).take(per)) {
                if (l.label != null) {
                    val lab = wrap(l.label, lp, textW * 0.40f)
                    val vals = wrap(l.text.ifBlank { "—" }, tpv, textW * 0.56f)
                    lab.forEachIndexed { n, t -> cv.drawText(t, x0, yy + 9.5f * s + n * 12.6f * s, lp) }
                    vals.forEachIndexed { n, t -> cv.drawText(t, x0 + textW * 0.42f, yy + 9.5f * s + n * 12.6f * s, tpv) }
                    yy += maxOf(lab.size, vals.size) * 12.6f * s + 3f * s
                } else {
                    val ws = wrap(l.text, tpn, textW - 12f * s)
                    val by = yy + 6.3f * s
                    if (l.kind == 1) {
                        val tri = Path().apply {
                            moveTo(x0, by - 3.2f * s); lineTo(x0 + 5.4f * s, by); lineTo(x0, by + 3.2f * s); close()
                        }
                        cv.drawPath(tri, dot)
                    } else {
                        cv.drawCircle(x0 + 2.4f * s, by, 2.1f * s, dot)
                    }
                    ws.forEachIndexed { n, t -> cv.drawText(t, x0 + 11f * s, yy + 9.5f * s + n * 12.6f * s, tpn) }
                    yy += ws.size * 12.6f * s + 2.2f * s
                }
            }
        }
    }

    private const val GAP = 9f

    private fun newDoc(ctx: Context): Ctx {
        val logo = try {
            BitmapFactory.decodeResource(ctx.resources, R.drawable.app_logo)?.let { Bitmap.createScaledBitmap(it, 52, 52, true) }
        } catch (e: Exception) {
            null
        }
        return Ctx(PdfDocument(), logo, ctx.getString(R.string.app_name))
    }

    private fun saveDoc(ctx: Context, c: Ctx, fileName: String): File {
        val dir = File(ctx.cacheDir, "pdf").also { it.mkdirs() }
        val f = File(dir, fileName)
        f.outputStream().use { c.doc.writeTo(it) }
        c.doc.close()
        return f
    }

    private fun areaH(hh: Float) = H - FOOTER - 6f - (hh + 10f)

    // ---- grille (rangées de 1 ou 2 cellules): tableau tahaka ny taratasy
    private fun gridTotal(rows: List<List<PdfCell>>, s: Float): Float {
        val w = W - 2 * M
        var t = 0f
        rows.forEach { r ->
            val cw = if (r.size == 1) w else (w - GAP) / 2
            t += (r.maxOfOrNull { cellHeight(it, cw, s) } ?: 0f) + GAP
        }
        return t
    }

    private fun paginateRows(rows: List<List<PdfCell>>, area: Float): List<List<List<PdfCell>>> {
        val fits = scales.any { gridTotal(rows, it) <= area }
        return if (fits || rows.size <= 1) listOf(rows)
        else paginateRows(rows.take(rows.size / 2), area) + paginateRows(rows.drop(rows.size / 2), area)
    }

    fun writeGrid(ctx: Context, fileName: String, title: String, subtitle: String, rows: List<List<PdfCell>>): File {
        val c = newDoc(ctx)
        val hh = 112f
        for (chunk in paginateRows(rows, areaH(hh))) {
            startPage(c, title, subtitle, hh)
            val s = scales.firstOrNull { gridTotal(chunk, it) <= areaH(hh) } ?: scales.last()
            val w = W - 2 * M
            val cv = c.canvas!!
            var y = c.y
            for (r in chunk) {
                val cw = if (r.size == 1) w else (w - GAP) / 2
                val rh = r.maxOfOrNull { cellHeight(it, cw, s) } ?: 0f
                r.forEachIndexed { i, cell -> drawCell(cv, cell, M + i * (cw + GAP), y, cw, rh, s) }
                y += rh + GAP
            }
            endPage(c)
        }
        return saveDoc(ctx, c, fileName)
    }

    // ---- masonry (2 colonnes): fandaharana mpitarika amin'ny volana
    private fun masonryHeights(cells: List<PdfCell>, s: Float): Pair<List<Int>, Float> {
        val w = (W - 2 * M - GAP) / 2
        val h = floatArrayOf(0f, 0f)
        val col = mutableListOf<Int>()
        cells.forEach {
            val k = if (h[0] <= h[1]) 0 else 1
            col += k
            h[k] += cellHeight(it, w, s) + GAP
        }
        return col to maxOf(h[0], h[1])
    }

    private fun paginateCells(cells: List<PdfCell>, area: Float): List<List<PdfCell>> {
        val fits = scales.any { masonryHeights(cells, it).second <= area }
        return if (fits || cells.size <= 1) listOf(cells)
        else paginateCells(cells.take(cells.size / 2), area) + paginateCells(cells.drop(cells.size / 2), area)
    }

    fun writeMasonry(ctx: Context, fileName: String, title: String, subtitle: String, cells: List<PdfCell>): File {
        val c = newDoc(ctx)
        val hh = 112f
        for (chunk in paginateCells(cells, areaH(hh))) {
            startPage(c, title, subtitle, hh)
            val s = scales.firstOrNull { masonryHeights(chunk, it).second <= areaH(hh) } ?: scales.last()
            val w = (W - 2 * M - GAP) / 2
            val cv = c.canvas!!
            val (cols, _) = masonryHeights(chunk, s)
            val y0 = c.y
            val ys = floatArrayOf(y0, y0)
            chunk.forEachIndexed { i, cell ->
                val k = cols[i]
                val ch = cellHeight(cell, w, s)
                drawCell(cv, cell, M + k * (w + GAP), ys[k], w, ch, s)
                ys[k] += ch + GAP
            }
            endPage(c)
        }
        return saveDoc(ctx, c, fileName)
    }

    /** Mamorona ny PDF ao amin'ny cache ary mamerina ny fichier */
    fun write(ctx: Context, fileName: String, pages: List<PdfPageSpec>): File {
        val doc = PdfDocument()
        val logo = try {
            BitmapFactory.decodeResource(ctx.resources, R.drawable.app_logo)?.let { Bitmap.createScaledBitmap(it, 60, 60, true) }
        } catch (e: Exception) {
            null
        }
        val c = Ctx(doc, logo, ctx.getString(R.string.app_name))
        for (spec in pages) {
            c.extra = spec.extra
            startPage(c, spec.title, spec.subtitle, HEADER)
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
