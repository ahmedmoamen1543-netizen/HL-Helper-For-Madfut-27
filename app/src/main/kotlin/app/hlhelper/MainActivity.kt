package app.hlhelper

import android.Manifest
import android.app.Activity
import android.content.Intent
import android.content.pm.PackageManager
import android.media.projection.MediaProjectionManager
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import android.view.Gravity
import android.widget.Button
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.result.contract.ActivityResultContracts

class MainActivity : ComponentActivity() {
    private val notifPermission =
        registerForActivityResult(ActivityResultContracts.RequestPermission()) { askCapture() }

    private val capture =
        registerForActivityResult(ActivityResultContracts.StartActivityForResult()) { res ->
            val data = res.data
            if (res.resultCode == Activity.RESULT_OK && data != null) {
                startForegroundService(
                    Intent(this, CaptureService::class.java)
                        .putExtra(CaptureService.EXTRA_CODE, res.resultCode)
                        .putExtra(CaptureService.EXTRA_DATA, data)
                )
                moveTaskToBack(true) // go back to the home screen, then open the game
            } else Toast.makeText(this, "Screen capture was not allowed", Toast.LENGTH_SHORT).show()
        }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val pad = (24 * resources.displayMetrics.density).toInt()
        val col = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL; gravity = Gravity.CENTER; setPadding(pad, pad, pad, pad)
        }
        col.addView(TextView(this).apply {
            text = "HL Helper"; textSize = 30f; gravity = Gravity.CENTER
        })
        col.addView(TextView(this).apply {
            text = "Reads the Higher or Lower screen and shows the odds in a small panel.\n\n" +
                "It only looks. It never taps or changes anything in the game, and it has no internet access.\n\n" +
                "1. Tap Start and allow the two permissions.\n2. Open the game and play a round.\n" +
                "3. Stop it from the notification when you are done."
            textSize = 15f; setPadding(0, pad, 0, pad)
        })
        col.addView(Button(this).apply { text = "Start"; setOnClickListener { begin() } })
        setContentView(col)
    }

    private fun begin() {
        if (!Settings.canDrawOverlays(this)) {
            Toast.makeText(this, "Allow \"Display over other apps\", then press Start again", Toast.LENGTH_LONG).show()
            startActivity(Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION, Uri.parse("package:$packageName")))
            return
        }
        if (Build.VERSION.SDK_INT >= 33 &&
            checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
        ) { notifPermission.launch(Manifest.permission.POST_NOTIFICATIONS); return }
        askCapture()
    }

    private fun askCapture() {
        val mgr = getSystemService(MediaProjectionManager::class.java)
        capture.launch(mgr.createScreenCaptureIntent())
    }
}
