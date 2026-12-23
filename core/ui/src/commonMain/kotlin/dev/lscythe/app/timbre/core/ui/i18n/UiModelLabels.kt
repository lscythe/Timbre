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

package dev.lscythe.app.timbre.core.ui.i18n

import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import dev.lscythe.app.timbre.core.designsystem.shape.PlaylistCoverColor
import dev.lscythe.app.timbre.core.designsystem.shape.PlaylistCoverPattern
import dev.lscythe.app.timbre.core.designsystem.shape.PlaylistCoverShape
import dev.lscythe.app.timbre.core.designsystem.theme.TimbreBrandAccent
import dev.lscythe.app.timbre.core.i18n.I18nRes
import dev.lscythe.app.timbre.core.i18n.UiText
import dev.lscythe.app.timbre.core.i18n.common_artwork_style_cover
import dev.lscythe.app.timbre.core.i18n.common_artwork_style_dots
import dev.lscythe.app.timbre.core.i18n.common_playlist_color_blush
import dev.lscythe.app.timbre.core.i18n.common_playlist_color_crimson
import dev.lscythe.app.timbre.core.i18n.common_playlist_color_navy
import dev.lscythe.app.timbre.core.i18n.common_playlist_color_obsidian
import dev.lscythe.app.timbre.core.i18n.common_playlist_color_paper
import dev.lscythe.app.timbre.core.i18n.common_playlist_color_stone
import dev.lscythe.app.timbre.core.i18n.common_playlist_color_violet
import dev.lscythe.app.timbre.core.i18n.common_playlist_pattern_eq
import dev.lscythe.app.timbre.core.i18n.common_playlist_pattern_grid
import dev.lscythe.app.timbre.core.i18n.common_playlist_pattern_halftone
import dev.lscythe.app.timbre.core.i18n.common_playlist_pattern_rings
import dev.lscythe.app.timbre.core.i18n.common_playlist_pattern_spiral
import dev.lscythe.app.timbre.core.i18n.common_playlist_shape_arch
import dev.lscythe.app.timbre.core.i18n.common_playlist_shape_cookie_12
import dev.lscythe.app.timbre.core.i18n.common_playlist_shape_cookie_6
import dev.lscythe.app.timbre.core.i18n.common_playlist_shape_cookie_9
import dev.lscythe.app.timbre.core.i18n.common_playlist_shape_ghostish
import dev.lscythe.app.timbre.core.i18n.common_playlist_shape_pixel_circle
import dev.lscythe.app.timbre.core.i18n.common_playlist_shape_square
import dev.lscythe.app.timbre.core.i18n.common_playlist_shape_sunny
import dev.lscythe.app.timbre.core.i18n.common_quality_auto
import dev.lscythe.app.timbre.core.i18n.common_quality_dolby_atmos
import dev.lscythe.app.timbre.core.i18n.common_quality_hi_res_lossless
import dev.lscythe.app.timbre.core.i18n.common_quality_high
import dev.lscythe.app.timbre.core.i18n.common_quality_lossless
import dev.lscythe.app.timbre.core.i18n.common_quality_low
import dev.lscythe.app.timbre.core.i18n.common_quality_medium
import dev.lscythe.app.timbre.core.i18n.resolve
import dev.lscythe.app.timbre.core.model.ArtworkDisplayStyle
import dev.lscythe.app.timbre.core.model.AudioQuality
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.rememberResourceEnvironment

fun AudioQuality.labelRes(): StringResource =
    when (this) {
        AudioQuality.AUTO -> I18nRes.string.common_quality_auto
        AudioQuality.LOW -> I18nRes.string.common_quality_low
        AudioQuality.MEDIUM -> I18nRes.string.common_quality_medium
        AudioQuality.HIGH -> I18nRes.string.common_quality_high
        AudioQuality.LOSSLESS -> I18nRes.string.common_quality_lossless
        AudioQuality.HI_RES_LOSSLESS -> I18nRes.string.common_quality_hi_res_lossless
        AudioQuality.DOLBY_ATMOS -> I18nRes.string.common_quality_dolby_atmos
    }

fun ArtworkDisplayStyle.labelRes(): StringResource =
    when (this) {
        ArtworkDisplayStyle.COVER -> I18nRes.string.common_artwork_style_cover
        ArtworkDisplayStyle.DOTS -> I18nRes.string.common_artwork_style_dots
    }

fun PlaylistCoverShape.labelRes(): StringResource =
    when (this) {
        PlaylistCoverShape.COOKIE_6 -> I18nRes.string.common_playlist_shape_cookie_6
        PlaylistCoverShape.COOKIE_9 -> I18nRes.string.common_playlist_shape_cookie_9
        PlaylistCoverShape.GHOSTISH -> I18nRes.string.common_playlist_shape_ghostish
        PlaylistCoverShape.COOKIE_12 -> I18nRes.string.common_playlist_shape_cookie_12
        PlaylistCoverShape.SUNNY -> I18nRes.string.common_playlist_shape_sunny
        PlaylistCoverShape.PIXEL_CIRCLE -> I18nRes.string.common_playlist_shape_pixel_circle
        PlaylistCoverShape.ARCH -> I18nRes.string.common_playlist_shape_arch
        PlaylistCoverShape.SQUARE -> I18nRes.string.common_playlist_shape_square
    }

fun PlaylistCoverPattern.labelRes(): StringResource =
    when (this) {
        PlaylistCoverPattern.RINGS -> I18nRes.string.common_playlist_pattern_rings
        PlaylistCoverPattern.GRID -> I18nRes.string.common_playlist_pattern_grid
        PlaylistCoverPattern.SPIRAL -> I18nRes.string.common_playlist_pattern_spiral
        PlaylistCoverPattern.HALFTONE -> I18nRes.string.common_playlist_pattern_halftone
        PlaylistCoverPattern.EQ -> I18nRes.string.common_playlist_pattern_eq
    }

fun PlaylistCoverColor.labelRes(brandAccent: TimbreBrandAccent): StringResource =
    when (this) {
        PlaylistCoverColor.OBSIDIAN -> I18nRes.string.common_playlist_color_obsidian
        PlaylistCoverColor.CRIMSON ->
            when (brandAccent) {
                TimbreBrandAccent.RED -> I18nRes.string.common_playlist_color_crimson
                TimbreBrandAccent.PURPLE -> I18nRes.string.common_playlist_color_violet
            }
        PlaylistCoverColor.NAVY -> I18nRes.string.common_playlist_color_navy
        PlaylistCoverColor.STONE -> I18nRes.string.common_playlist_color_stone
        PlaylistCoverColor.BLUSH -> I18nRes.string.common_playlist_color_blush
        PlaylistCoverColor.PAPER -> I18nRes.string.common_playlist_color_paper
    }

/**
 * Remembers a callback that resolves [UiText] against the current Compose resource environment and
 * displays it in [snackbarHostState], replacing any currently visible snackbar.
 */
@Composable
fun rememberUiTextMessageShower(snackbarHostState: SnackbarHostState): (UiText) -> Unit {
    val coroutineScope = rememberCoroutineScope()
    val latestEnvironment = rememberUpdatedState(rememberResourceEnvironment())
    return remember(snackbarHostState, coroutineScope) {
        { uiText ->
            coroutineScope.launch {
                val message = uiText.resolve(latestEnvironment.value)
                snackbarHostState.currentSnackbarData?.dismiss()
                snackbarHostState.showSnackbar(message)
            }
        }
    }
}
