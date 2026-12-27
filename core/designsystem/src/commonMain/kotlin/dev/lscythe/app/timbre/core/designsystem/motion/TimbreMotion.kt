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

package dev.lscythe.app.timbre.core.designsystem.motion

import androidx.compose.animation.AnimatedContentTransitionScope
import androidx.compose.animation.ContentTransform
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith

object TimbreMotion {
    const val SHEET_TRANSITION_MS: Int = 260
    const val SKELETON_FADE_OUT_MS: Int = 120
    const val SKELETON_FADE_DELAY_MS: Int = 50
    const val CONTENT_FADE_IN_MS: Int = 200
}

fun <S> skeletonToContentTransitionSpec():
    AnimatedContentTransitionScope<S>.() -> ContentTransform = {
    fadeIn(
        tween(
            durationMillis = TimbreMotion.CONTENT_FADE_IN_MS,
            delayMillis = TimbreMotion.SKELETON_FADE_DELAY_MS,
            easing = FastOutSlowInEasing,
        ),
    ) togetherWith
        fadeOut(
            tween(
                durationMillis = TimbreMotion.SKELETON_FADE_OUT_MS,
                easing = FastOutSlowInEasing,
            ),
        )
}
