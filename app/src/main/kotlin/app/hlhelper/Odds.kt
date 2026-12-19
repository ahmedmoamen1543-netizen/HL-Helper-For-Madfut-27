package app.hlhelper

/** Card database held as flat arrays. Stat order: PAC, SHO, PAS, DRI, DEF, PHY (goalkeepers: DIV, HAN, KIC, REF, SPD, POS). */
class CardDb(val pos: Array<String>, val stats: Array<IntArray>) {
    val size: Int get() = pos.size
}

data class Odds(val higher: Double, val same: Double, val lower: Double, val n: Int)

object OddsEngine {
    /** Share of cards whose stat is above, equal to and below [value]. [posFilter] limits the pool to one position. */
    fun odds(db: CardDb, statIdx: Int, value: Int, posFilter: String?): Odds? {
        var hi = 0; var eq = 0; var lo = 0
        val col = db.stats[statIdx]
        for (i in 0 until db.size) {
            if (posFilter != null && db.pos[i] != posFilter) continue
            val v = col[i]
            if (v > value) hi++ else if (v == value) eq++ else lo++
        }
        val n = hi + eq + lo
        if (n == 0) return null
        return Odds(hi * 100.0 / n, eq * 100.0 / n, lo * 100.0 / n, n)
    }

    /** "HIGHER", "LOWER" or "COIN FLIP" when the two are within 2 points. */
    fun call(o: Odds): String = when {
        kotlin.math.abs(o.higher - o.lower) < 2.0 -> "COIN FLIP"
        o.higher > o.lower -> "HIGHER"
        else -> "LOWER"
    }
}
