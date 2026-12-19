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

package dev.lscythe.app.timbre.core.ui.trackoptions

import dev.lscythe.app.timbre.core.i18n.I18nRes
import dev.lscythe.app.timbre.core.i18n.UiText
import dev.lscythe.app.timbre.core.i18n.common_message_merge_same_source
import dev.lscythe.app.timbre.core.i18n.common_message_track_split
import dev.lscythe.app.timbre.core.i18n.common_message_tracks_merged

object TrackMergeMessages {
    val Merged: UiText = UiText.Resource(I18nRes.string.common_message_tracks_merged)
    val SharesSource: UiText = UiText.Resource(I18nRes.string.common_message_merge_same_source)
    val Split: UiText = UiText.Resource(I18nRes.string.common_message_track_split)
}
