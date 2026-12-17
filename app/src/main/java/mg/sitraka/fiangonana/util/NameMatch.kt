package mg.sitraka.fiangonana.util

import java.text.Normalizer

/** Famakafakana anarana mahay manaiky diso fanoratra kely, filaharana samihafa, sns. */
object NameMatch {
    private fun norm(s: String): String {
        val n = Normalizer.normalize(s.lowercase(), Normalizer.Form.NFD)
        return n.replace(Regex("\\p{M}+"), "").replace(Regex("[^a-z0-9]+"), " ").trim()
    }

    private fun lev(a: String, b: String): Int {
        if (a == b) return 0
        var prev = IntArray(b.length + 1) { it }
        for (i in 1..a.length) {
            val cur = IntArray(b.length + 1)
            cur[0] = i
            for (j in 1..b.length) {
                val cost = if (a[i - 1] == b[j - 1]) 0 else 1
                cur[j] = minOf(cur[j - 1] + 1, prev[j] + 1, prev[j - 1] + cost)
            }
            prev = cur
        }
        return prev[b.length]
    }

    private fun tokenEq(a: String, b: String): Boolean {
        if (a == b) return true
        if (minOf(a.length, b.length) < 4) return false
        val tol = if (maxOf(a.length, b.length) >= 8) 2 else 1
        return lev(a, b) <= tol
    }

    fun same(a: String, b: String): Boolean {
        val na = norm(a)
        val nb = norm(b)
        if (na.isEmpty() || nb.isEmpty()) return false
        if (na == nb) return true
        val ta = na.split(' ').filter { it.length >= 2 }
        val tb = nb.split(' ').filter { it.length >= 2 }
        if (ta.isEmpty() || tb.isEmpty()) return false
        val small = if (ta.size <= tb.size) ta else tb
        val big = if (ta.size <= tb.size) tb else ta
        if (small.size == 1) return big.size == 1 && tokenEq(small[0], big[0])
        val hits = small.count { s -> big.any { tokenEq(s, it) } }
        return hits == small.size
    }
}
