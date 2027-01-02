package mg.sitraka.fiangonana.data

/** Sous-titre misy loko + votoatiny (ampiasaina amin'ny Naoty sy ny Laha-dinika ao amin'ny Komity) */
data class Block(val sub: String, val color: Int, val text: String)

fun Doc.blocks(key: String): List<Block> =
    (data[key] as? List<*>)?.mapNotNull { e ->
        (e as? Map<*, *>)?.let { m ->
            Block(m["sub"]?.toString().orEmpty(), (m["color"] as? Number)?.toInt() ?: 0, m["text"]?.toString().orEmpty())
        }
    } ?: emptyList()
