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

package dev.lscythe.app.timbre.core.navigation

import androidx.compose.animation.AnimatedVisibilityScope
import androidx.compose.animation.SharedTransitionScope
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.navigation3.ui.LocalNavAnimatedContentScope

private const val SHARED_ARTWORK_TRANSITION_MS = 320
private const val SHARED_SEARCH_FADE_MS = 180

internal const val SEARCH_BAR_SHARED_KEY: String = "search_bar_container"

internal fun artistSharedArtworkKey(artistId: String): String = "artist_artwork_$artistId"

internal fun albumSharedArtworkKey(albumId: String): String = "album_artwork_$albumId"

internal fun playlistSharedArtworkKey(playlistId: String): String = "playlist_artwork_$playlistId"

/**
 * Holds Compose shared-element scopes and the active transition key filter so only the single
 * tapped artwork participates in a forward/pop morph transition.
 */
@Stable
class SharedTransitionHost(
    val sharedTransitionScope: SharedTransitionScope,
    val animatedVisibilityScope: AnimatedVisibilityScope,
    private val activeKeyProvider: () -> String?,
) {
    fun isKeyActive(key: String): Boolean = activeKeyProvider() == key
}

@Composable
fun rememberSharedTransitionHost(navigator: Navigator): SharedTransitionHost? {
    val scope = navigator.sharedTransitionScope ?: return null
    val animatedContentScope = LocalNavAnimatedContentScope.current
    val navState = navigator.state
    return remember(scope, animatedContentScope, navState) {
        SharedTransitionHost(
            sharedTransitionScope = scope,
            animatedVisibilityScope = animatedContentScope,
            activeKeyProvider = { navState.activeSharedArtworkKey },
        )
    }
}

@Composable
fun Modifier.sharedArtistArtwork(
    artistId: String,
    host: SharedTransitionHost?,
): Modifier {
    val key = artistSharedArtworkKey(artistId)
    if (host == null || !host.isKeyActive(key)) return this
    return with(host.sharedTransitionScope) {
        this@sharedArtistArtwork.sharedElement(
            sharedContentState = rememberSharedContentState(key = key),
            animatedVisibilityScope = host.animatedVisibilityScope,
            boundsTransform = { _, _ ->
                tween(durationMillis = SHARED_ARTWORK_TRANSITION_MS, easing = FastOutSlowInEasing)
            },
        )
    }
}

@Composable
fun Modifier.sharedAlbumArtwork(
    albumId: String,
    host: SharedTransitionHost?,
): Modifier {
    val key = albumSharedArtworkKey(albumId)
    if (host == null || !host.isKeyActive(key)) return this
    return with(host.sharedTransitionScope) {
        this@sharedAlbumArtwork.sharedElement(
            sharedContentState = rememberSharedContentState(key = key),
            animatedVisibilityScope = host.animatedVisibilityScope,
            boundsTransform = { _, _ ->
                tween(durationMillis = SHARED_ARTWORK_TRANSITION_MS, easing = FastOutSlowInEasing)
            },
        )
    }
}

@Composable
fun Modifier.sharedPlaylistArtwork(
    playlistId: String,
    host: SharedTransitionHost?,
): Modifier {
    val key = playlistSharedArtworkKey(playlistId)
    if (host == null || !host.isKeyActive(key)) return this
    return with(host.sharedTransitionScope) {
        this@sharedPlaylistArtwork.sharedElement(
            sharedContentState = rememberSharedContentState(key = key),
            animatedVisibilityScope = host.animatedVisibilityScope,
            boundsTransform = { _, _ ->
                tween(durationMillis = SHARED_ARTWORK_TRANSITION_MS, easing = FastOutSlowInEasing)
            },
        )
    }
}

@Composable
fun Modifier.sharedSearchBar(host: SharedTransitionHost?): Modifier {
    if (host == null || !host.isKeyActive(SEARCH_BAR_SHARED_KEY)) return this
    return with(host.sharedTransitionScope) {
        this@sharedSearchBar.sharedBounds(
            sharedContentState = rememberSharedContentState(key = SEARCH_BAR_SHARED_KEY),
            animatedVisibilityScope = host.animatedVisibilityScope,
            enter = fadeIn(tween(SHARED_SEARCH_FADE_MS)),
            exit = fadeOut(tween(SHARED_SEARCH_FADE_MS)),
            boundsTransform = { _, _ ->
                tween(durationMillis = SHARED_ARTWORK_TRANSITION_MS, easing = FastOutSlowInEasing)
            },
            resizeMode = SharedTransitionScope.ResizeMode.RemeasureToBounds,
            clipInOverlayDuringTransition = OverlayClip(CircleShape),
        )
    }
}
