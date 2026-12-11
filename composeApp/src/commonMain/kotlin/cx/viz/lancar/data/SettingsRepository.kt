package cx.viz.lancar.data

import cx.viz.lancar.db.LancarDatabase
import cx.viz.lancar.domain.DEFAULT_REMINDER_MINUTES

class SettingsRepository(db: LancarDatabase) {
    private val q = db.settingsQueries

    private fun get(key: String): String? = q.get(key).executeAsOneOrNull()
    private fun put(key: String, value: String) = q.upsert(key = key, value = value)

    fun displayName(): String? = get(KEY_NAME)?.takeIf { it.isNotBlank() }
    fun setDisplayName(name: String?) = put(KEY_NAME, name?.trim().orEmpty())

    fun onboardingSeen(): Boolean = get(KEY_ONBOARDED) == "true"
    fun markOnboardingSeen() = put(KEY_ONBOARDED, "true")

    fun accentName(): String? = get(KEY_ACCENT)
    fun setAccentName(name: String) = put(KEY_ACCENT, name)

    fun showListenText(): Boolean = get(KEY_LISTEN_TEXT) == "true"
    fun setShowListenText(on: Boolean) = put(KEY_LISTEN_TEXT, if (on) "true" else "false")

    fun autoPlayAudio(): Boolean = get(KEY_AUTOPLAY) != "false"
    fun setAutoPlayAudio(on: Boolean) = put(KEY_AUTOPLAY, if (on) "true" else "false")

    fun reminderEnabled(): Boolean = get(KEY_REMINDER) == "true"
    fun setReminderEnabled(on: Boolean) = put(KEY_REMINDER, if (on) "true" else "false")

    fun reminderMinutes(): Int =
        get(KEY_REMINDER_MINUTES)?.toIntOrNull()?.takeIf { it in 0..1439 } ?: DEFAULT_REMINDER_MINUTES
    fun setReminderMinutes(minutes: Int) = put(KEY_REMINDER_MINUTES, minutes.toString())

    fun lastStudiedDay(): Long? = get(KEY_LAST_STUDIED)?.toLongOrNull()
    fun setLastStudiedDay(day: Long) = put(KEY_LAST_STUDIED, day.toString())

    private companion object {
        const val KEY_NAME = "display_name"
        const val KEY_ONBOARDED = "onboarding_seen"
        const val KEY_ACCENT = "accent"
        const val KEY_LISTEN_TEXT = "listen_show_text"
        const val KEY_AUTOPLAY = "autoplay_audio"
        const val KEY_REMINDER = "reminder_enabled"
        const val KEY_REMINDER_MINUTES = "reminder_minutes"
        const val KEY_LAST_STUDIED = "last_studied_day"
    }
}
