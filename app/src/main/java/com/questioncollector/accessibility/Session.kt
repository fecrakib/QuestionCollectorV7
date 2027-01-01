package com.questioncollector.accessibility

import android.app.*
import android.content.*
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

enum class Status { IDLE, RUNNING, PAUSED }

data class SessionState(
    val connected: Boolean = false,
    val status: Status = Status.IDLE,
    val preview: List<String> = emptyList(),
)

/** In memory only: a killed process always comes back stopped. */
object Session {
    private const val CHANNEL = "collection"
    private const val NOTE_ID = 1
    private val _state = MutableStateFlow(SessionState())
    val state = _state.asStateFlow()

    fun setConnected(context: Context, connected: Boolean) {
        if (!connected) stop(context)
        _state.update { it.copy(connected = connected) }
    }

    fun canNotify(context: Context): Boolean {
        val manager = context.getSystemService(NotificationManager::class.java)
        manager.createNotificationChannel(
            NotificationChannel(CHANNEL, "Collection session", NotificationManager.IMPORTANCE_LOW))
        return manager.areNotificationsEnabled() &&
            manager.getNotificationChannel(CHANNEL).importance != NotificationManager.IMPORTANCE_NONE
    }

    fun start(context: Context) {
        if (!state.value.connected || !canNotify(context)) return
        _state.update { it.copy(status = Status.RUNNING, preview = emptyList()) }
        showNotification(context)
    }

    fun togglePause(context: Context) {
        _state.update {
            when (it.status) {
                Status.RUNNING -> it.copy(status = Status.PAUSED)
                Status.PAUSED -> it.copy(status = Status.RUNNING)
                Status.IDLE -> it
            }
        }
        if (state.value.status != Status.IDLE) showNotification(context)
    }

    fun stop(context: Context) {
        _state.update { it.copy(status = Status.IDLE) }
        context.getSystemService(NotificationManager::class.java).cancel(NOTE_ID)
    }

    fun capture(context: Context, lines: List<String>) {
        _state.update { if (it.status == Status.RUNNING) it.copy(preview = lines) else it }
        showNotification(context) // restores it if the user swiped it away
    }

    private fun showNotification(context: Context) {
        val stop = PendingIntent.getBroadcast(context, 0,
            Intent(context, StopReceiver::class.java), PendingIntent.FLAG_IMMUTABLE)
        val title = if (state.value.status == Status.PAUSED) "Collection paused" else "Collecting text"
        val note = Notification.Builder(context, CHANNEL)
            .setSmallIcon(android.R.drawable.ic_menu_edit)
            .setContentTitle(title)
            .setOngoing(true)
            .setOnlyAlertOnce(true)
            .addAction(Notification.Action.Builder(null, "Stop", stop).build())
            .build()
        context.getSystemService(NotificationManager::class.java).notify(NOTE_ID, note)
    }
}

class StopReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) = Session.stop(context)
}

object Allowlist {
    private fun prefs(c: Context) = c.getSharedPreferences("sources", Context.MODE_PRIVATE)
    fun get(c: Context): Set<String> = prefs(c).getStringSet("packages", null)?.toSet().orEmpty()
    fun set(c: Context, packages: Set<String>) =
        prefs(c).edit().putStringSet("packages", packages).apply()
}
