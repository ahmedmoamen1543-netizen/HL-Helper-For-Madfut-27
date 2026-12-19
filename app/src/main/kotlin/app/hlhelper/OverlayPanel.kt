package app.hlhelper

import android.content.Context
import android.graphics.Color
import android.graphics.PixelFormat
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.view.Gravity
import android.view.WindowManager
import android.widget.LinearLayout
import android.widget.TextView

/** A small panel at the bottom of the screen. It cannot be touched, so every tap goes to the game. */
class OverlayPanel(private val ctx: Context) {
    private val wm = ctx.getSystemService(Context.WINDOW_SERVICE) as WindowManager
    private val dp = ctx.resources.displayMetrics.density

    private val call = TextView(ctx).apply {
        textSize = 34f; typeface = Typeface.DEFAULT_BOLD; gravity = Gravity.CENTER
        setTextColor(Color.WHITE)
    }
    private val detail = TextView(ctx).apply {
        textSize = 13f; gravity = Gravity.CENTER; setTextColor(Color.parseColor("#C9D3CF"))
    }
    private val read = TextView(ctx).apply {
        textSize = 11f; gravity = Gravity.CENTER; setTextColor(Color.parseColor("#8FA19A"))
    }
    private val root = LinearLayout(ctx).apply {
        orientation = LinearLayout.VERTICAL
        setPadding((16 * dp).toInt(), (8 * dp).toInt(), (16 * dp).toInt(), (8 * dp).toInt())
        background = GradientDrawable().apply {
            setColor(Color.parseColor("#E6101815")); cornerRadius = 14 * dp
        }
        addView(call); addView(detail); addView(read)
    }
    private var shown = false

    fun show() {
        if (shown) return
        val lp = WindowManager.LayoutParams(
            (300 * dp).toInt(), WindowManager.LayoutParams.WRAP_CONTENT,
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
                WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE or
                WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN,
            PixelFormat.TRANSLUCENT,
        ).apply { gravity = Gravity.BOTTOM or Gravity.CENTER_HORIZONTAL; y = (28 * dp).toInt() }
        wm.addView(root, lp)
        shown = true
        waiting()
    }

    fun waiting() {
        call.text = "Waiting"; call.setTextColor(Color.parseColor("#8FA19A"))
        detail.text = "Open a Higher or Lower round"; read.text = ""
    }

    fun update(r: Reading, o: Odds?) {
        if (o == null) { call.text = "No data"; call.setTextColor(Color.parseColor("#8FA19A")); detail.text = "No cards in this pool"; return }
        val c = OddsEngine.call(o)
        call.text = c
        call.setTextColor(
            when (c) { "HIGHER" -> Color.parseColor("#3FD093"); "LOWER" -> Color.parseColor("#FF8D6E"); else -> Color.parseColor("#F0B24A") }
        )
        detail.text = "Higher %.0f%%  ·  Same %.0f%%  ·  Lower %.0f%%".format(o.higher, o.same, o.lower)
        read.text = "read ${r.label.lowercase()} ${r.value}" +
            (r.nextPos?.let { ", next card $it" } ?: ", no position hint") + " · ${o.n} cards"
    }

    fun remove() {
        if (shown) { runCatching { wm.removeView(root) }; shown = false }
    }
}
