/*
 * Copyright (C) 2026 Lscythe
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU General Public License as published by
 * the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 *
 * This program is distributed in the hope that it will be useful,
 * but WITHOUT ANY WARRANTY; without even the implied warranty of
 * MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE.  See the
 * GNU General Public License for more details.
 *
 * You should have received a copy of the GNU General Public License
 * along with this program.  If not, see <https://www.gnu.org/licenses/>.
 */

package dev.lscythe.app.timbre.core.audio

import android.app.PendingIntent
import android.content.Intent
import androidx.annotation.OptIn as AndroidxOptIn
import androidx.media3.common.AudioAttributes
import androidx.media3.common.C
import androidx.media3.common.Player
import androidx.media3.common.util.BitmapLoader
import androidx.media3.common.util.UnstableApi
import androidx.media3.datasource.DataSource
import androidx.media3.datasource.DataSourceBitmapLoader
import androidx.media3.datasource.DefaultDataSource
import androidx.media3.datasource.okhttp.OkHttpDataSource
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.exoplayer.source.DefaultMediaSourceFactory
import androidx.media3.session.CacheBitmapLoader
import androidx.media3.session.MediaSession
import androidx.media3.session.MediaSessionService
import dev.lscythe.app.timbre.core.common.DefaultAppDispatchers
import dev.lscythe.app.timbre.core.model.PlainHttpPolicy
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel

/**
 * Android foreground Media3 service (`foregroundServiceType="mediaPlayback"`) hosting the shared
 * [ExoPlayer] and [MediaSession] for continuous user-initiated audio playback.
 *
 * The service enters the foreground only while audio is actively playing (managed by Media3
 * [MediaSessionService]), attaches a launch [PendingIntent] so tapping the system media
 * notification returns to Timbre, and stops itself in [onTaskRemoved] whenever playback is paused
 * or idle.
 */
class TimbrePlaybackService : MediaSessionService() {
    private val serviceScope = CoroutineScope(SupervisorJob() + DefaultAppDispatchers.io)
    private var mediaSession: MediaSession? = null

    @AndroidxOptIn(UnstableApi::class)
    override fun onCreate() {
        super.onCreate()
        val audioAttributes =
            AudioAttributes.Builder()
                .setUsage(C.USAGE_MEDIA)
                .setContentType(C.AUDIO_CONTENT_TYPE_MUSIC)
                .build()
        val dataSourceFactory = createDataSourceFactory()
        val player =
            ExoPlayer.Builder(this)
                .setMediaSourceFactory(
                    DefaultMediaSourceFactory(this).setDataSourceFactory(dataSourceFactory),
                )
                .setAudioAttributes(audioAttributes, true)
                .setHandleAudioBecomingNoisy(true)
                .build()
        val sessionBuilder = MediaSession.Builder(this, QueueForwardingPlayer(player))
        createSessionActivityPendingIntent()?.let(sessionBuilder::setSessionActivity)
        createArtworkBitmapLoader(dataSourceFactory)?.let(sessionBuilder::setBitmapLoader)
        mediaSession = sessionBuilder.build()
    }

    @AndroidxOptIn(UnstableApi::class)
    private fun createDataSourceFactory(): DataSource.Factory {
        val policyProvider =
            application as? PlainHttpPolicyProvider
                ?: PlainHttpPolicyProvider { PlainHttpPolicy.NEVER }
        val httpClient = createPlaybackHttpClient(policyProvider)
        return DefaultDataSource.Factory(this, OkHttpDataSource.Factory(httpClient))
    }

    @AndroidxOptIn(UnstableApi::class)
    private fun createArtworkBitmapLoader(dataSourceFactory: DataSource.Factory): BitmapLoader? {
        val resolver =
            (application as? PlaybackArtworkResolver.Provider)?.playbackArtworkResolver
                ?: return null
        return CacheBitmapLoader(
            PlaybackArtworkBitmapLoader(
                delegate =
                    DataSourceBitmapLoader.Builder(this)
                        .setDataSourceFactory(dataSourceFactory)
                        .build(),
                resolver = resolver,
                scope = serviceScope,
            ),
        )
    }

    override fun onGetSession(controllerInfo: MediaSession.ControllerInfo): MediaSession? =
        mediaSession

    override fun onTaskRemoved(rootIntent: Intent?) {
        val player = mediaSession?.player
        val isActivelyPlaying =
            player != null &&
                player.playWhenReady &&
                player.mediaItemCount > 0 &&
                player.playbackState != Player.STATE_ENDED
        if (!isActivelyPlaying) {
            stopSelf()
        }
    }

    override fun onDestroy() {
        mediaSession?.let { session ->
            session.player.release()
            session.release()
        }
        mediaSession = null
        serviceScope.cancel()
        super.onDestroy()
    }

    private fun createSessionActivityPendingIntent(): PendingIntent? {
        val launchIntent =
            packageManager.getLaunchIntentForPackage(packageName)?.apply {
                flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
            } ?: return null
        return PendingIntent.getActivity(
            this,
            SESSION_ACTIVITY_REQUEST_CODE,
            launchIntent,
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
        )
    }

    private companion object {
        const val SESSION_ACTIVITY_REQUEST_CODE = 0
    }
}
