package cx.viz.lancar

import android.Manifest
import android.content.pm.PackageManager
import android.graphics.Color
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.content.ContextCompat
import cx.viz.lancar.data.ContentRepository
import cx.viz.lancar.data.DriverFactory
import cx.viz.lancar.data.ProgressRepository
import cx.viz.lancar.data.SettingsRepository
import cx.viz.lancar.db.LancarDatabase
import cx.viz.lancar.platform.Analytics
import cx.viz.lancar.platform.AndroidAudioPlayer
import cx.viz.lancar.platform.AndroidReminderScheduler
import cx.viz.lancar.platform.AndroidSpeechRecognizer
import cx.viz.lancar.platform.AndroidSpeechSynthesizer
import cx.viz.lancar.ui.App
import cx.viz.lancar.ui.AppModule
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlin.coroutines.resume

class MainActivity : ComponentActivity() {

    // Bridges the ActivityResult callback back to the suspending caller in [requestPermission].
    private var pendingPermission: ((Boolean) -> Unit)? = null

    // Must be registered before the activity is STARTED — a member field satisfies that.
    private val permissionLauncher =
        registerForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
            pendingPermission?.invoke(granted)
            pendingPermission = null
        }

    /** Shows the runtime prompt for [permission] if not already granted; suspends until the user decides. */
    private suspend fun requestPermission(permission: String): Boolean {
        if (ContextCompat.checkSelfPermission(this, permission) == PackageManager.PERMISSION_GRANTED) return true
        return suspendCancellableCoroutine { cont ->
            pendingPermission = { granted -> cont.resume(granted) }
            cont.invokeOnCancellation { pendingPermission = null }
            permissionLauncher.launch(permission)
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        Analytics.enabled = true
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.light(Color.TRANSPARENT, Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.light(Color.TRANSPARENT, Color.TRANSPARENT),
        )
        val db = LancarDatabase(DriverFactory(applicationContext).createDriver())
        val appModule = AppModule(
            content = ContentRepository(),
            progress = ProgressRepository(db),
            settings = SettingsRepository(db),
            audio = AndroidAudioPlayer(applicationContext),
            tts = AndroidSpeechSynthesizer(applicationContext),
            stt = AndroidSpeechRecognizer(applicationContext) { requestPermission(Manifest.permission.RECORD_AUDIO) },
            reminders = AndroidReminderScheduler(applicationContext) {
                requestPermission(Manifest.permission.POST_NOTIFICATIONS)
            },
        )
        setContent { App(appModule) }
    }
}
