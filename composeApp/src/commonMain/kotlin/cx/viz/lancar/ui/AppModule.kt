package cx.viz.lancar.ui

import cx.viz.lancar.data.ContentRepository
import cx.viz.lancar.data.CourseRepository
import cx.viz.lancar.data.ProgressRepository
import cx.viz.lancar.data.SettingsRepository
import cx.viz.lancar.domain.QuestionFactory
import cx.viz.lancar.domain.planReminders
import cx.viz.lancar.platform.AudioPlayer
import cx.viz.lancar.platform.NoopReminderScheduler
import cx.viz.lancar.platform.ReminderScheduler
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toLocalDateTime
import kotlin.coroutines.CoroutineContext
import kotlin.time.Clock
import kotlin.time.ExperimentalTime
import cx.viz.lancar.platform.NoopSpeechRecognizer
import cx.viz.lancar.platform.NoopSpeechSynthesizer
import cx.viz.lancar.platform.SpeechRecognizer
import cx.viz.lancar.platform.SpeechSynthesizer
import cx.viz.lancar.ui.theme.Accent
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

@OptIn(ExperimentalTime::class)
class AppModule(
    val content: ContentRepository,
    val progress: ProgressRepository,
    val settings: SettingsRepository,
    val audio: AudioPlayer,
    val tts: SpeechSynthesizer = NoopSpeechSynthesizer(),
    val stt: SpeechRecognizer = NoopSpeechRecognizer(),
    val questionFactory: QuestionFactory = QuestionFactory(),
    val course: CourseRepository = CourseRepository(progress.db),
    val reminders: ReminderScheduler = NoopReminderScheduler(),
    /** Where blocking DB reads run. UI tests pass Dispatchers.Unconfined: the Compose test clock cannot wait for a real thread. */
    val background: CoroutineContext = Dispatchers.Default,
    private val nowMinutes: () -> Int = {
        Clock.System.now().toLocalDateTime(TimeZone.currentSystemDefault()).let { it.hour * 60 + it.minute }
    },
) {

    /** Stamps today as studied. Cheap on purpose: runs on every answer; the queue is rebuilt in [refreshReminders]. */
    fun markStudied() = settings.setLastStudiedDay(progress.todayEpochDay())

    /** Rebuilds the reminder queue from current settings and due counts (or clears it when disabled). */
    fun refreshReminders() {
        if (!settings.reminderEnabled()) return reminders.replaceAll(emptyList())
        val today = progress.todayEpochDay()
        reminders.replaceAll(
            planReminders(
                today = today,
                nowMinutes = nowMinutes(),
                reminderMinutes = settings.reminderMinutes(),
                lastStudiedDay = settings.lastStudiedDay(),
                dueCountOn = { day -> progress.countDueWithin((day - today).toInt()) },
            ),
        )
    }

    /** Returns the resulting state: turning on fails (stays off) when the OS permission is denied. */
    // shortcut: permission revoked later in system settings is not detected (switch stays on, nothing fires); re-check on resume if users report it
    suspend fun setReminderEnabled(on: Boolean): Boolean {
        val enabled = on && reminders.requestPermission()
        settings.setReminderEnabled(enabled)
        refreshReminders()
        return enabled
    }

    fun setReminderMinutes(minutes: Int) {
        settings.setReminderMinutes(minutes)
        refreshReminders()
    }

    private val _accent = MutableStateFlow(Accent.fromName(settings.accentName()))
    val accent: StateFlow<Accent> = _accent.asStateFlow()

    fun setAccent(a: Accent) {
        settings.setAccentName(a.name)
        _accent.value = a
    }
}
