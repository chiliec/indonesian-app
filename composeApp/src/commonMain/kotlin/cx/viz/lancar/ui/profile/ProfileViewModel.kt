package cx.viz.lancar.ui.profile

import cx.viz.lancar.ui.AppModule
import cx.viz.lancar.ui.theme.Accent
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

data class ProfileUiState(
    val name: String,
    val accent: Accent,
    val showListenText: Boolean,
    val autoPlay: Boolean,
    val reminderEnabled: Boolean,
    val reminderMinutes: Int,
    val reminderDenied: Boolean = false,
)

class ProfileViewModel(private val module: AppModule) {
    private val _state = MutableStateFlow(
        ProfileUiState(
            name = module.settings.displayName().orEmpty(),
            accent = module.accent.value,
            showListenText = module.settings.showListenText(),
            autoPlay = module.settings.autoPlayAudio(),
            reminderEnabled = module.settings.reminderEnabled(),
            reminderMinutes = module.settings.reminderMinutes(),
        ),
    )
    val state: StateFlow<ProfileUiState> = _state.asStateFlow()

    fun setName(name: String) {
        module.settings.setDisplayName(name)
        _state.value = _state.value.copy(name = module.settings.displayName().orEmpty())
    }

    fun setAccent(a: Accent) {
        module.setAccent(a)
        _state.value = _state.value.copy(accent = a)
    }

    fun setShowListenText(on: Boolean) {
        module.settings.setShowListenText(on)
        _state.value = _state.value.copy(showListenText = on)
    }

    fun setAutoPlay(on: Boolean) {
        module.settings.setAutoPlayAudio(on)
        _state.value = _state.value.copy(autoPlay = on)
    }

    /** Suspends while the OS permission prompt is up; a refusal leaves the switch off and raises the hint. */
    suspend fun setReminderEnabled(on: Boolean) {
        val enabled = module.setReminderEnabled(on)
        _state.value = _state.value.copy(reminderEnabled = enabled, reminderDenied = on && !enabled)
    }

    fun setReminderMinutes(minutes: Int) {
        module.setReminderMinutes(minutes)
        _state.value = _state.value.copy(reminderMinutes = minutes)
    }

    fun resetProgress() {
        module.progress.reset()
        module.course.reset()
    }
}
