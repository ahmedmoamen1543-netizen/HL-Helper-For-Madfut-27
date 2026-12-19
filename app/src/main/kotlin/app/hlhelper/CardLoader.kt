package app.hlhelper

import android.content.Context
import org.json.JSONArray

object CardLoader {
    /** Reads assets/cards.json: rows of [name, rating, position, type, PAC, SHO, PAS, DRI, DEF, PHY, itemId]. */
    fun load(ctx: Context): CardDb {
        val text = ctx.assets.open("cards.json").bufferedReader().use { it.readText() }
        val arr = JSONArray(text)
        val n = arr.length()
        val pos = Array(n) { "" }
        val stats = Array(6) { IntArray(n) }
        for (i in 0 until n) {
            val r = arr.getJSONArray(i)
            pos[i] = r.getString(2)
            for (k in 0..5) stats[k][i] = r.getInt(4 + k)
        }
        return CardDb(pos, stats)
    }
}
