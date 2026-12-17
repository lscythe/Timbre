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

package dev.lscythe.app.timbre.feature.home

import androidx.compose.runtime.Immutable
import dev.lscythe.app.timbre.core.i18n.I18nRes
import dev.lscythe.app.timbre.core.i18n.UiText
import dev.lscythe.app.timbre.core.i18n.home_album_filter_new
import dev.lscythe.app.timbre.core.i18n.home_album_filter_revisit
import dev.lscythe.app.timbre.core.i18n.home_album_filter_saved
import dev.lscythe.app.timbre.core.i18n.home_greeting_afternoon
import dev.lscythe.app.timbre.core.i18n.home_greeting_evening
import dev.lscythe.app.timbre.core.i18n.home_greeting_morning
import dev.lscythe.app.timbre.core.i18n.home_greeting_night
import dev.lscythe.app.timbre.core.i18n.home_mood_calm_subtitle
import dev.lscythe.app.timbre.core.i18n.home_mood_calm_title
import dev.lscythe.app.timbre.core.i18n.home_mood_energy_subtitle
import dev.lscythe.app.timbre.core.i18n.home_mood_energy_title
import dev.lscythe.app.timbre.core.i18n.home_mood_focus_subtitle
import dev.lscythe.app.timbre.core.i18n.home_mood_focus_title
import dev.lscythe.app.timbre.core.i18n.home_mood_late_night_subtitle
import dev.lscythe.app.timbre.core.i18n.home_mood_late_night_title
import dev.lscythe.app.timbre.core.i18n.home_mood_move_subtitle
import dev.lscythe.app.timbre.core.i18n.home_mood_move_title
import dev.lscythe.app.timbre.core.i18n.home_mood_warm_subtitle
import dev.lscythe.app.timbre.core.i18n.home_mood_warm_title
import dev.lscythe.app.timbre.core.i18n.home_mood_wind_down_subtitle
import dev.lscythe.app.timbre.core.i18n.home_mood_wind_down_title
import dev.lscythe.app.timbre.core.i18n.home_quick_picks_badge_on_repeat
import dev.lscythe.app.timbre.core.i18n.home_quick_picks_badge_revisit
import dev.lscythe.app.timbre.core.i18n.home_suggested_eyebrow_afternoon
import dev.lscythe.app.timbre.core.i18n.home_suggested_eyebrow_evening
import dev.lscythe.app.timbre.core.i18n.home_suggested_eyebrow_morning
import dev.lscythe.app.timbre.core.i18n.home_suggested_eyebrow_night
import dev.lscythe.app.timbre.core.i18n.home_suggested_reason_new_from
import dev.lscythe.app.timbre.core.i18n.home_suggested_reason_similar_to
import dev.lscythe.app.timbre.core.i18n.home_suggested_title_afternoon
import dev.lscythe.app.timbre.core.i18n.home_suggested_title_evening
import dev.lscythe.app.timbre.core.i18n.home_suggested_title_morning
import dev.lscythe.app.timbre.core.i18n.home_suggested_title_night
import dev.lscythe.app.timbre.core.model.TrackId
import dev.lscythe.app.timbre.core.ui.model.AlbumUi
import dev.lscythe.app.timbre.core.ui.model.ArtistUi
import dev.lscythe.app.timbre.core.ui.model.PlaylistUi
import dev.lscythe.app.timbre.core.ui.model.TrackUi
import dev.lscythe.app.timbre.domain.library.curation.AlbumRecommendationReason
import dev.lscythe.app.timbre.domain.library.curation.HomeAlbumFilter
import dev.lscythe.app.timbre.domain.library.curation.ListeningMood
import dev.lscythe.app.timbre.domain.library.curation.QuickPickReason
import dev.lscythe.app.timbre.domain.library.curation.TimeOfDayBucket
import kotlinx.collections.immutable.ImmutableList
import kotlinx.collections.immutable.persistentListOf
import org.jetbrains.compose.resources.StringResource

/** Immutable UI snapshot rendered by the Home destination. */
@Immutable
data class HomeUiState(
    val isLoading: Boolean = true,
    val isCatalogEmpty: Boolean = false,
    val timeOfDayBucket: TimeOfDayBucket = TimeOfDayBucket.MORNING,
    val greeting: UiText = TimeOfDayBucket.MORNING.greetingText(),
    val suggestedSectionTitle: UiText = TimeOfDayBucket.MORNING.suggestedTitleText(),
    val suggestedSectionEyebrow: UiText = TimeOfDayBucket.MORNING.suggestedEyebrowText(),
    val speedDial: ImmutableList<SpeedDialTileUi> = persistentListOf(),
    val quickPicks: ImmutableList<QuickPickRowUi> = persistentListOf(),
    val dailyMixes: ImmutableList<DailyMixCardUi> = persistentListOf(),
    val suggestedMood: SuggestedMoodCardUi? = null,
    val albumRecommendations: ImmutableList<AlbumRecommendationUi> = persistentListOf(),
    val yourArtists: ImmutableList<ArtistUi> = persistentListOf(),
    val selectedAlbumFilter: HomeAlbumFilter = HomeAlbumFilter.NEW,
    val albums: ImmutableList<AlbumUi> = persistentListOf(),
    val currentlyPlayingTrackId: TrackId? = null,
    val isPlaybackActive: Boolean = false,
)

/** Quick-access tile rendered in the Home Speed Dial grid. */
@Immutable
sealed interface SpeedDialTileUi {
    val stableKey: String

    @Immutable
    data class LikedSongs(val trackCount: Int) : SpeedDialTileUi {
        override val stableKey: String = "liked_songs"
    }

    @Immutable
    data class PlaylistTile(val playlist: PlaylistUi) : SpeedDialTileUi {
        override val stableKey: String = "playlist:${playlist.id.value}"
    }

    @Immutable
    data class AlbumTile(val album: AlbumUi) : SpeedDialTileUi {
        override val stableKey: String = "album:${album.id.value}"
    }

    @Immutable
    data class ArtistTile(val artist: ArtistUi) : SpeedDialTileUi {
        override val stableKey: String = "artist:${artist.id.value}"
    }
}

/** Curated track row rendered in the Home Quick Picks shelf. */
@Immutable
data class QuickPickRowUi(
    val track: TrackUi,
    val reason: QuickPickReason,
    val badgeText: UiText? = reason.badgeText(),
)

/** Deterministic Daily Mix card rendered in the Home Daily Mix shelf. */
@Immutable
data class DailyMixCardUi(
    val id: String,
    val index: Int,
    val indexLabel: String,
    val title: UiText,
    val subtitle: UiText,
    val artworkUri: String?,
    val trackCount: Int,
)

/** Hero mood set card aligned to the active time-of-day bucket and rotation offset. */
@Immutable
data class SuggestedMoodCardUi(
    val bucket: TimeOfDayBucket,
    val mood: ListeningMood,
    val title: UiText,
    val subtitle: UiText,
    val trackCount: Int,
)

/** Recommended album card paired with its contextual recommendation reason. */
@Immutable
data class AlbumRecommendationUi(
    val album: AlbumUi,
    val reason: AlbumRecommendationReason,
    val reasonText: UiText,
    val referenceLabel: String,
)

fun TimeOfDayBucket.greetingText(): UiText =
    UiText.Resource(
        when (this) {
            TimeOfDayBucket.MORNING -> I18nRes.string.home_greeting_morning
            TimeOfDayBucket.AFTERNOON -> I18nRes.string.home_greeting_afternoon
            TimeOfDayBucket.EVENING -> I18nRes.string.home_greeting_evening
            TimeOfDayBucket.NIGHT -> I18nRes.string.home_greeting_night
        },
    )

fun TimeOfDayBucket.suggestedTitleText(): UiText =
    UiText.Resource(
        when (this) {
            TimeOfDayBucket.MORNING -> I18nRes.string.home_suggested_title_morning
            TimeOfDayBucket.AFTERNOON -> I18nRes.string.home_suggested_title_afternoon
            TimeOfDayBucket.EVENING -> I18nRes.string.home_suggested_title_evening
            TimeOfDayBucket.NIGHT -> I18nRes.string.home_suggested_title_night
        },
    )

fun TimeOfDayBucket.suggestedEyebrowText(): UiText =
    UiText.Resource(
        when (this) {
            TimeOfDayBucket.MORNING -> I18nRes.string.home_suggested_eyebrow_morning
            TimeOfDayBucket.AFTERNOON -> I18nRes.string.home_suggested_eyebrow_afternoon
            TimeOfDayBucket.EVENING -> I18nRes.string.home_suggested_eyebrow_evening
            TimeOfDayBucket.NIGHT -> I18nRes.string.home_suggested_eyebrow_night
        },
    )

fun ListeningMood.titleText(): UiText =
    UiText.Resource(
        when (this) {
            ListeningMood.WIND_DOWN -> I18nRes.string.home_mood_wind_down_title
            ListeningMood.CALM -> I18nRes.string.home_mood_calm_title
            ListeningMood.FOCUS -> I18nRes.string.home_mood_focus_title
            ListeningMood.LATE_NIGHT -> I18nRes.string.home_mood_late_night_title
            ListeningMood.ENERGY -> I18nRes.string.home_mood_energy_title
            ListeningMood.WARM -> I18nRes.string.home_mood_warm_title
            ListeningMood.MOVE -> I18nRes.string.home_mood_move_title
        },
    )

fun ListeningMood.subtitleText(): UiText =
    UiText.Resource(
        when (this) {
            ListeningMood.WIND_DOWN -> I18nRes.string.home_mood_wind_down_subtitle
            ListeningMood.CALM -> I18nRes.string.home_mood_calm_subtitle
            ListeningMood.FOCUS -> I18nRes.string.home_mood_focus_subtitle
            ListeningMood.LATE_NIGHT -> I18nRes.string.home_mood_late_night_subtitle
            ListeningMood.ENERGY -> I18nRes.string.home_mood_energy_subtitle
            ListeningMood.WARM -> I18nRes.string.home_mood_warm_subtitle
            ListeningMood.MOVE -> I18nRes.string.home_mood_move_subtitle
        },
    )

fun QuickPickReason.badgeText(): UiText? =
    when (this) {
        QuickPickReason.ON_REPEAT ->
            UiText.Resource(I18nRes.string.home_quick_picks_badge_on_repeat)
        QuickPickReason.LONG_TIME_NO_HEAR ->
            UiText.Resource(I18nRes.string.home_quick_picks_badge_revisit)
        QuickPickReason.NONE -> null
    }

fun HomeAlbumFilter.labelRes(): StringResource =
    when (this) {
        HomeAlbumFilter.NEW -> I18nRes.string.home_album_filter_new
        HomeAlbumFilter.SAVED -> I18nRes.string.home_album_filter_saved
        HomeAlbumFilter.REVISIT -> I18nRes.string.home_album_filter_revisit
    }

fun AlbumRecommendationReason.reasonText(referenceLabel: String): UiText =
    when (this) {
        AlbumRecommendationReason.NEW_FROM_ARTIST ->
            UiText.Resource(I18nRes.string.home_suggested_reason_new_from, referenceLabel)
        AlbumRecommendationReason.SIMILAR_TO_ALBUM ->
            UiText.Resource(I18nRes.string.home_suggested_reason_similar_to, referenceLabel)
    }
