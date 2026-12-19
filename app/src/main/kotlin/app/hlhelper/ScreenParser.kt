package app.hlhelper

/** One recognised word and its box in screenshot pixels. */
data class Item(val text: String, val left: Int, val top: Int, val right: Int, val bottom: Int) {
    val cx: Int get() = (left + right) / 2
    val cy: Int get() = (top + bottom) / 2
    val w: Int get() = right - left
    val h: Int get() = bottom - top
}

/** What the screen shows right now: the asked stat, the current card's value and the next card's position hint. */
data class Reading(val label: String, val statIdx: Int, val value: Int, val nextPos: String?, val goalkeeper: Boolean) {
    val key: String get() = "$label|$value|$nextPos"
}

object ScreenParser {
    private val LABELS = mapOf(
        "PAC" to 0, "SHO" to 1, "PAS" to 2, "DRI" to 3, "DEF" to 4, "PHY" to 5,
        "DIV" to 0, "HAN" to 1, "KIC" to 2, "REF" to 3, "SPD" to 4, "POS" to 5,
    )
    private val GK_LABELS = setOf("DIV", "HAN", "KIC", "REF", "SPD", "POS")
    private val POSITIONS = setOf("GK", "CB", "LB", "RB", "CDM", "CM", "CAM", "LM", "RM", "LW", "RW", "ST")
    private val QUESTION = Regex("NEXT\\s+([A-Z]{3})\\s+BE\\s+HIGHER")

    /**
     * Returns null unless a question round is on screen: the line "WILL THE NEXT xxx BE HIGHER OR LOWER?"
     * is visible and no CORRECT, WRONG or RESULTS banner is showing.
     * [fullText] is the whole recognised text, [items] the recognised words.
     */
    fun parse(fullText: String, items: List<Item>, width: Int, height: Int): Reading? {
        val flat = fullText.uppercase().replace('\n', ' ').replace(Regex("\\s+"), " ")
        if (flat.contains("CORRECT") || flat.contains("WRONG") || flat.contains("RESULTS")) return null
        val label = QUESTION.find(flat)?.groupValues?.get(1) ?: return null
        val statIdx = LABELS[label] ?: return null

        // Ignore the bottom of the screen, where the helper's own panel is drawn.
        val usable = items.filter { it.cy < height * 0.82 }

        val labels = usable.filter { it.text.uppercase() == label }
        var best: Pair<Int, Int>? = null // (score, value)
        for (l in labels) {
            for (n in usable) {
                val v = n.text.toIntOrNull() ?: continue
                if (v !in 0..99) continue
                val dy = n.top - l.bottom
                if (dy < -l.h / 2 || dy > l.h * 3) continue
                val dx = kotlin.math.abs(n.cx - l.cx)
                if (dx > kotlin.math.max(l.w, 24)) continue
                val score = dy.coerceAtLeast(0) + dx
                if (best == null || score < best.first) best = score to v
            }
        }
        val value = best?.second ?: return null

        // The next card's position is shown in the strip on the right edge.
        val nextPos = usable.filter { it.cx > width * 0.78 && it.text.uppercase() in POSITIONS }
            .maxByOrNull { it.cy }?.text?.uppercase()

        return Reading(label, statIdx, value, nextPos, label in GK_LABELS)
    }
}
