package dev.lyricstap

import android.app.NotificationManager
import android.content.ComponentName
import android.content.Context
import android.media.MediaMetadata
import android.media.session.MediaController
import android.media.session.MediaSessionManager
import android.media.session.PlaybackState
import android.os.Handler
import android.os.Looper
import android.service.notification.NotificationListenerService

class MediaAccess : NotificationListenerService() {
    override fun onListenerConnected() { changed?.invoke() }
    override fun onListenerDisconnected() { changed?.invoke() }
    companion object { internal var changed: (() -> Unit)? = null }
}

internal class SpotifySource(private val context: Context, private val emit: (Track?) -> Unit) {
    private val manager = context.getSystemService(MediaSessionManager::class.java)
    private val notificationManager = context.getSystemService(NotificationManager::class.java)
    private val component = ComponentName(context, MediaAccess::class.java)
    private val handler = Handler(Looper.getMainLooper())
    private var controller: MediaController? = null
    private var running = false
    private var registered = false
    private var released = false
    private val sessionsListener = MediaSessionManager.OnActiveSessionsChangedListener { if (running) pick(it.orEmpty()) }
    private val controllerListener = object : MediaController.Callback() {
        override fun onMetadataChanged(metadata: MediaMetadata?) { if (running) publish() }
        override fun onPlaybackStateChanged(state: PlaybackState?) { if (running) pick(sessions()) }
        override fun onSessionDestroyed() {
            if (!running) return
            released = true
            publish()
            handler.postDelayed({ if (running) refresh() }, 350)
        }
    }

    fun hasAccess(): Boolean =
        if (android.os.Build.VERSION.SDK_INT >= 27) notificationManager?.isNotificationListenerAccessGranted(component) == true
        else android.provider.Settings.Secure.getString(context.contentResolver, "enabled_notification_listeners")
            .orEmpty().split(':').any { ComponentName.unflattenFromString(it) == component }

    fun start() {
        running = true
        MediaAccess.changed = { handler.post { if (running) refresh() } }
        refresh()
        handler.postDelayed({ if (running) refresh() }, 850)
    }

    fun stop() {
        running = false
        MediaAccess.changed = null
        handler.removeCallbacksAndMessages(null)
        if (registered) manager?.removeOnActiveSessionsChangedListener(sessionsListener)
        registered = false
        controller?.unregisterCallback(controllerListener)
        controller = null
        released = false
    }

    private fun refresh() {
        if (!hasAccess()) {
            if (registered) manager?.removeOnActiveSessionsChangedListener(sessionsListener)
            registered = false
            pick(emptyList())
            return
        }
        if (!registered) {
            try {
                manager?.addOnActiveSessionsChangedListener(sessionsListener, component, handler)
                registered = manager != null
            } catch (_: SecurityException) { /* Android has not bound the listener yet. */ }
        }
        pick(sessions())
    }
    private fun sessions(): List<MediaController> =
        try { manager?.getActiveSessions(component).orEmpty() }
        catch (_: SecurityException) { emptyList() }

    private fun pick(sessions: List<MediaController>) {
        val spotify = sessions.filter { it.packageName == "com.spotify.music" }
        val next = spotify.firstOrNull { it.playbackState?.state == PlaybackState.STATE_PLAYING } ?: spotify.firstOrNull()
        if (controller?.sessionToken != next?.sessionToken) {
            controller?.unregisterCallback(controllerListener)
            controller = next
            released = false
            controller?.registerCallback(controllerListener, handler)
        }
        publish()
    }

    private fun publish() {
        val md = if (released) null else controller?.metadata
        val title = md?.getString(MediaMetadata.METADATA_KEY_TITLE)?.trim().orEmpty()
        val artist = md?.getString(MediaMetadata.METADATA_KEY_ARTIST)?.trim().orEmpty()
        emit(if (title.isEmpty() || artist.isEmpty() || md == null) null else Track(
            title, artist,
            md.getString(MediaMetadata.METADATA_KEY_ALBUM).orEmpty(),
            md.getLong(MediaMetadata.METADATA_KEY_DURATION),
            md.getString(MediaMetadata.METADATA_KEY_MEDIA_ID).orEmpty()
        ))
    }
}
