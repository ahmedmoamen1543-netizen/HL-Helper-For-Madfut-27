package app.hlhelper

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Intent
import android.content.pm.ServiceInfo
import android.graphics.Bitmap
import android.graphics.PixelFormat
import android.hardware.display.DisplayManager
import android.hardware.display.VirtualDisplay
import android.media.ImageReader
import android.media.projection.MediaProjection
import android.media.projection.MediaProjectionManager
import android.os.Build
import android.os.Handler
import android.os.HandlerThread
import android.os.IBinder
import android.os.Looper
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.text.Text
import com.google.mlkit.vision.text.TextRecognition
import com.google.mlkit.vision.text.latin.TextRecognizerOptions
import java.util.concurrent.atomic.AtomicBoolean

/**
 * Looks at the screen about once a second, reads the Higher or Lower question and the card's stat,
 * and shows the odds in a floating panel. It only reads. It never taps or changes anything in the game.
 */
class CaptureService : Service() {
    private var projection: MediaProjection? = null
    private var display: VirtualDisplay? = null
    private var reader: ImageReader? = null
    private var overlay: OverlayPanel? = null
    private val recognizer = TextRecognition.getClient(TextRecognizerOptions.DEFAULT_OPTIONS)
    private val thread = HandlerThread("hl-capture").apply { start() }
    private val bg = Handler(thread.looper)
    private val main = Handler(Looper.getMainLooper())
    private val busy = AtomicBoolean(false)
    private var db: CardDb? = null
    private var lastKey: String? = null
    private var stableCount = 0
    private var w = 0
    private var h = 0

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (intent?.action == ACTION_STOP) { stopSelf(); return START_NOT_STICKY }
        val code = intent?.getIntExtra(EXTRA_CODE, 0) ?: 0
        @Suppress("DEPRECATION")
        val data = intent?.getParcelableExtra<Intent>(EXTRA_DATA)
        if (data == null) { stopSelf(); return START_NOT_STICKY }

        startAsForeground()
        val mgr = getSystemService(MediaProjectionManager::class.java)
        val mp = mgr.getMediaProjection(code, data)
        projection = mp
        mp.registerCallback(object : MediaProjection.Callback() {
            override fun onStop() { main.post { stopSelf() } }
        }, main)

        val m = resources.displayMetrics
        w = m.widthPixels; h = m.heightPixels
        val ir = ImageReader.newInstance(w, h, PixelFormat.RGBA_8888, 2)
        reader = ir
        display = mp.createVirtualDisplay(
            "hl-capture", w, h, m.densityDpi,
            DisplayManager.VIRTUAL_DISPLAY_FLAG_AUTO_MIRROR, ir.surface, null, null,
        )

        overlay = OverlayPanel(this).also { it.show() }
        bg.post { db = CardLoader.load(this); loop() }
        return START_NOT_STICKY
    }

    private fun loop() {
        grabAndRead()
        bg.postDelayed({ loop() }, 700)
    }

    private fun grabAndRead() {
        val database = db ?: return
        if (!busy.compareAndSet(false, true)) return
        val bmp = latestBitmap()
        if (bmp == null) { busy.set(false); return }
        recognizer.process(InputImage.fromBitmap(bmp, 0))
            .addOnSuccessListener { text -> handle(text, bmp.width, bmp.height, database) }
            .addOnCompleteListener { bmp.recycle(); busy.set(false) }
    }

    private fun latestBitmap(): Bitmap? {
        val img = reader?.acquireLatestImage() ?: return null
        try {
            val plane = img.planes[0]
            val rowPad = plane.rowStride - plane.pixelStride * w
            val padded = Bitmap.createBitmap(w + rowPad / plane.pixelStride, h, Bitmap.Config.ARGB_8888)
            padded.copyPixelsFromBuffer(plane.buffer)
            val out = Bitmap.createBitmap(padded, 0, 0, w, h)
            if (out !== padded) padded.recycle()
            return out
        } finally { img.close() }
    }

    private fun handle(text: Text, width: Int, height: Int, database: CardDb) {
        val items = ArrayList<Item>()
        for (b in text.textBlocks) for (l in b.lines) for (e in l.elements) {
            val r = e.boundingBox ?: continue
            items.add(Item(e.text, r.left, r.top, r.right, r.bottom))
        }
        val reading = ScreenParser.parse(text.text, items, width, height)
        if (reading == null) {
            lastKey = null; stableCount = 0
            main.post { overlay?.waiting() }
            return
        }
        // Act only after two identical reads in a row, so one bad read does not flash a wrong answer.
        if (reading.key == lastKey) stableCount++ else { lastKey = reading.key; stableCount = 1 }
        if (stableCount < 2) return
        val posFilter = if (reading.goalkeeper) "GK" else reading.nextPos
        val odds = OddsEngine.odds(database, reading.statIdx, reading.value, posFilter)
        main.post { overlay?.update(reading, odds) }
    }

    private fun startAsForeground() {
        val nm = getSystemService(NotificationManager::class.java)
        nm.createNotificationChannel(NotificationChannel(CHANNEL, "HL Helper", NotificationManager.IMPORTANCE_LOW))
        val stop = PendingIntent.getService(
            this, 0, Intent(this, CaptureService::class.java).setAction(ACTION_STOP), PendingIntent.FLAG_IMMUTABLE,
        )
        val n = Notification.Builder(this, CHANNEL)
            .setContentTitle("HL Helper is reading the screen")
            .setContentText("Tap Stop to turn it off")
            .setSmallIcon(android.R.drawable.ic_menu_view)
            .addAction(Notification.Action.Builder(null, "Stop", stop).build())
            .setOngoing(true)
            .build()
        if (Build.VERSION.SDK_INT >= 29) startForeground(1, n, ServiceInfo.FOREGROUND_SERVICE_TYPE_MEDIA_PROJECTION)
        else startForeground(1, n)
    }

    override fun onDestroy() {
        bg.removeCallbacksAndMessages(null)
        thread.quitSafely()
        overlay?.remove()
        display?.release()
        reader?.close()
        projection?.stop()
        recognizer.close()
        super.onDestroy()
    }

    companion object {
        const val EXTRA_CODE = "code"
        const val EXTRA_DATA = "data"
        const val ACTION_STOP = "app.hlhelper.STOP"
        private const val CHANNEL = "hl"
    }
}
