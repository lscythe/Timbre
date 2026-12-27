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

package dev.lscythe.app.timbre.ui

import androidx.compose.animation.ContentTransform
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.slideOutVertically
import androidx.compose.ui.unit.IntOffset
import dev.lscythe.app.timbre.core.designsystem.motion.TimbreMotion
import dev.lscythe.app.timbre.core.navigation.ALBUM_DETAIL_CONTENT_KEY_PREFIX
import dev.lscythe.app.timbre.core.navigation.ARTIST_ALBUMS_CONTENT_KEY_PREFIX
import dev.lscythe.app.timbre.core.navigation.ARTIST_DETAIL_CONTENT_KEY_PREFIX
import dev.lscythe.app.timbre.core.navigation.ARTIST_SONGS_CONTENT_KEY_PREFIX
import dev.lscythe.app.timbre.core.navigation.LIBRARY_ALL_ALBUMS_CONTENT_KEY_PREFIX
import dev.lscythe.app.timbre.core.navigation.LIBRARY_ALL_ARTISTS_CONTENT_KEY_PREFIX
import dev.lscythe.app.timbre.core.navigation.LIBRARY_ALL_SONGS_CONTENT_KEY_PREFIX
import dev.lscythe.app.timbre.core.navigation.LIBRARY_HISTORY_CONTENT_KEY_PREFIX
import dev.lscythe.app.timbre.core.navigation.LIKED_SONGS_CONTENT_KEY_PREFIX
import dev.lscythe.app.timbre.core.navigation.PLAYLIST_DETAIL_CONTENT_KEY_PREFIX
import dev.lscythe.app.timbre.core.navigation.RADIO_CONTENT_KEY_PREFIX
import dev.lscythe.app.timbre.core.navigation.SEARCH_CONTENT_KEY_PREFIX
import dev.lscythe.app.timbre.core.navigation.SETTINGS_SUB_CONTENT_KEY_PREFIX
import dev.lscythe.app.timbre.feature.player.NOW_PLAYING_CONTENT_KEY

private const val NOW_PLAYING_SHEET_TRANSITION_MS = TimbreMotion.SHEET_TRANSITION_MS
private const val DETAIL_ENTER_TRANSITION_MS = 280
private const val DETAIL_EXIT_TRANSITION_MS = 220
private const val SEARCH_ENTER_TRANSITION_MS = 320
private const val SEARCH_EXIT_TRANSITION_MS = 240
private const val ROUTE_FADE_ENTER_MS = 180
private const val ROUTE_FADE_ENTER_DELAY_MS = 30
private const val ROUTE_FADE_EXIT_MS = 120
private const val HOLD_UNDERLAY_ALPHA = 0.99f
private const val DETAIL_SLIDE_DIVISOR = 12

private val DetailSceneKeyPrefixes =
    listOf(
        ARTIST_DETAIL_CONTENT_KEY_PREFIX,
        ARTIST_SONGS_CONTENT_KEY_PREFIX,
        ARTIST_ALBUMS_CONTENT_KEY_PREFIX,
        ALBUM_DETAIL_CONTENT_KEY_PREFIX,
        PLAYLIST_DETAIL_CONTENT_KEY_PREFIX,
        LIKED_SONGS_CONTENT_KEY_PREFIX,
        LIBRARY_ALL_SONGS_CONTENT_KEY_PREFIX,
        LIBRARY_ALL_ALBUMS_CONTENT_KEY_PREFIX,
        LIBRARY_ALL_ARTISTS_CONTENT_KEY_PREFIX,
        LIBRARY_HISTORY_CONTENT_KEY_PREFIX,
        RADIO_CONTENT_KEY_PREFIX,
        SETTINGS_SUB_CONTENT_KEY_PREFIX,
    )

internal fun timbreForwardTransition(
    targetKey: Any,
    targetZIndex: Float,
): ContentTransform =
    when {
        targetKey == NOW_PLAYING_CONTENT_KEY -> {
            val slideSpec =
                tween<IntOffset>(NOW_PLAYING_SHEET_TRANSITION_MS, easing = FastOutSlowInEasing)
            val exitFade =
                fadeOut(tween(NOW_PLAYING_SHEET_TRANSITION_MS), targetAlpha = HOLD_UNDERLAY_ALPHA)
            ContentTransform(
                targetContentEnter = slideInVertically(slideSpec) { fullHeight -> fullHeight },
                initialContentExit = exitFade,
                targetContentZIndex = targetZIndex,
            )
        }
        targetKey is String && targetKey.startsWith(SEARCH_CONTENT_KEY_PREFIX) -> {
            val fadeSpec = tween<Float>(SEARCH_ENTER_TRANSITION_MS, easing = FastOutSlowInEasing)
            ContentTransform(
                targetContentEnter = fadeIn(fadeSpec),
                initialContentExit =
                    fadeOut(tween(SEARCH_ENTER_TRANSITION_MS), targetAlpha = HOLD_UNDERLAY_ALPHA),
                targetContentZIndex = targetZIndex,
            )
        }
        isDetailSceneKey(targetKey) -> {
            val slideSpec =
                tween<IntOffset>(DETAIL_ENTER_TRANSITION_MS, easing = FastOutSlowInEasing)
            val fadeSpec = tween<Float>(DETAIL_ENTER_TRANSITION_MS, easing = FastOutSlowInEasing)
            ContentTransform(
                targetContentEnter =
                    slideInHorizontally(slideSpec) { width -> width / DETAIL_SLIDE_DIVISOR } +
                        fadeIn(fadeSpec),
                initialContentExit =
                    fadeOut(tween(DETAIL_ENTER_TRANSITION_MS), targetAlpha = HOLD_UNDERLAY_ALPHA),
                targetContentZIndex = targetZIndex,
            )
        }
        else -> {
            routeFadeTransition(targetZIndex)
        }
    }

internal fun timbrePopTransition(
    initialKey: Any,
    targetZIndex: Float,
): ContentTransform =
    when {
        initialKey == NOW_PLAYING_CONTENT_KEY -> {
            val spec =
                tween<IntOffset>(NOW_PLAYING_SHEET_TRANSITION_MS, easing = FastOutSlowInEasing)
            ContentTransform(
                targetContentEnter = EnterTransition.None,
                initialContentExit = slideOutVertically(spec) { fullHeight -> fullHeight },
                targetContentZIndex = targetZIndex,
            )
        }
        initialKey is String && initialKey.startsWith(SEARCH_CONTENT_KEY_PREFIX) -> {
            val fadeSpec = tween<Float>(SEARCH_EXIT_TRANSITION_MS, easing = FastOutSlowInEasing)
            ContentTransform(
                targetContentEnter = EnterTransition.None,
                initialContentExit = fadeOut(fadeSpec),
                targetContentZIndex = targetZIndex,
            )
        }
        isDetailSceneKey(initialKey) -> {
            val slideSpec =
                tween<IntOffset>(DETAIL_EXIT_TRANSITION_MS, easing = FastOutSlowInEasing)
            val fadeSpec = tween<Float>(DETAIL_EXIT_TRANSITION_MS, easing = FastOutSlowInEasing)
            ContentTransform(
                targetContentEnter = EnterTransition.None,
                initialContentExit =
                    slideOutHorizontally(slideSpec) { fullWidth ->
                        fullWidth / DETAIL_SLIDE_DIVISOR
                    } + fadeOut(fadeSpec),
                targetContentZIndex = targetZIndex,
            )
        }
        else -> {
            routeFadeTransition(targetZIndex)
        }
    }

private fun routeFadeTransition(targetZIndex: Float): ContentTransform =
    ContentTransform(
        targetContentEnter =
            fadeIn(
                tween(
                    durationMillis = ROUTE_FADE_ENTER_MS,
                    delayMillis = ROUTE_FADE_ENTER_DELAY_MS,
                    easing = FastOutSlowInEasing,
                ),
            ),
        initialContentExit =
            fadeOut(tween(durationMillis = ROUTE_FADE_EXIT_MS, easing = FastOutSlowInEasing)),
        targetContentZIndex = targetZIndex,
    )

private fun isDetailSceneKey(sceneKey: Any): Boolean =
    sceneKey is String && DetailSceneKeyPrefixes.any(sceneKey::startsWith)
