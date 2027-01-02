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

package dev.lscythe.app.timbre.feature.player.lyrics

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.MaterialShapes
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.toShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import dev.lscythe.app.timbre.core.designsystem.component.loading.SkeletonBar
import dev.lscythe.app.timbre.core.designsystem.component.loading.SkeletonWaveScope
import dev.lscythe.app.timbre.core.designsystem.glyph.GlyphCanvas
import dev.lscythe.app.timbre.core.designsystem.glyph.NameGlyphGenerator
import dev.lscythe.app.timbre.core.designsystem.theme.TimbreSpacing
import dev.lscythe.app.timbre.core.i18n.I18nRes
import dev.lscythe.app.timbre.core.i18n.lyrics_consent_body
import dev.lscythe.app.timbre.core.i18n.lyrics_consent_eyebrow
import dev.lscythe.app.timbre.core.i18n.lyrics_consent_hint
import dev.lscythe.app.timbre.core.i18n.lyrics_consent_title
import dev.lscythe.app.timbre.core.i18n.lyrics_failed_body
import dev.lscythe.app.timbre.core.i18n.lyrics_failed_tag
import dev.lscythe.app.timbre.core.i18n.lyrics_failed_title
import dev.lscythe.app.timbre.core.i18n.lyrics_instrumental_tag
import dev.lscythe.app.timbre.core.i18n.lyrics_instrumental_title
import dev.lscythe.app.timbre.core.i18n.lyrics_list_and
import dev.lscythe.app.timbre.core.i18n.lyrics_list_comma
import dev.lscythe.app.timbre.core.i18n.lyrics_loading
import dev.lscythe.app.timbre.core.i18n.lyrics_look_again
import dev.lscythe.app.timbre.core.i18n.lyrics_lookup_off_body
import dev.lscythe.app.timbre.core.i18n.lyrics_lookup_off_tag
import dev.lscythe.app.timbre.core.i18n.lyrics_lookup_off_title
import dev.lscythe.app.timbre.core.i18n.lyrics_not_found_body
import dev.lscythe.app.timbre.core.i18n.lyrics_not_found_tag
import dev.lscythe.app.timbre.core.i18n.lyrics_not_found_title
import dev.lscythe.app.timbre.core.i18n.lyrics_not_now
import dev.lscythe.app.timbre.core.i18n.lyrics_try_again
import dev.lscythe.app.timbre.core.i18n.lyrics_turn_on
import dev.lscythe.app.timbre.core.model.LyricsSource
import kotlinx.collections.immutable.ImmutableList
import kotlinx.coroutines.delay
import org.jetbrains.compose.resources.stringResource

private const val SKELETON_DELAY_MS = 500L
private val SkeletonWidths = listOf(0.86f, 0.62f, 0.94f, 0.54f, 0.78f, 0.66f, 0.9f)
private val SkeletonHeight = 24.dp
private val ArtSize = 132.dp
private val PrimaryButtonHeight = 56.dp
private val SecondaryButtonHeight = 48.dp

@Composable
internal fun LyricsLoading(modifier: Modifier = Modifier) {
    val isSlow by
        produceState(initialValue = false) {
            delay(SKELETON_DELAY_MS)
            value = true
        }
    AnimatedVisibility(visible = isSlow, modifier = modifier, enter = fadeIn(tween(LINE_FADE_MS))) {
        Column(
            modifier = Modifier.fillMaxSize().padding(top = TimbreSpacing.Large),
            verticalArrangement = Arrangement.spacedBy(TimbreSpacing.MediumLarge),
        ) {
            MessageTag(stringResource(I18nRes.string.lyrics_loading))
            SkeletonWaveScope {
                SkeletonWidths.forEachIndexed { index, width ->
                    SkeletonBar(
                        modifier = Modifier.fillMaxWidth(width).height(SkeletonHeight),
                        staggerIndex = index,
                    )
                }
            }
        }
    }
}

@Composable
internal fun LyricsInstrumental() {
    LyricsMessage(
        tag = stringResource(I18nRes.string.lyrics_instrumental_tag),
        title = stringResource(I18nRes.string.lyrics_instrumental_title),
    )
}

@Composable
internal fun LyricsNotFound(isLookupOffered: Boolean, actions: LyricsActions) {
    if (isLookupOffered) {
        LyricsMessage(
            tag = stringResource(I18nRes.string.lyrics_lookup_off_tag),
            title = stringResource(I18nRes.string.lyrics_lookup_off_title),
            body = stringResource(I18nRes.string.lyrics_lookup_off_body),
            primary =
                stringResource(I18nRes.string.lyrics_turn_on) to
                    {
                        actions.onSetOnlineLookup(true)
                    },
        )
    } else {
        LyricsMessage(
            tag = stringResource(I18nRes.string.lyrics_not_found_tag),
            title = stringResource(I18nRes.string.lyrics_not_found_title),
            body = stringResource(I18nRes.string.lyrics_not_found_body),
            primary = stringResource(I18nRes.string.lyrics_look_again) to actions.onRetry,
        )
    }
}

@Composable
internal fun LyricsFailed(onRetry: () -> Unit) {
    LyricsMessage(
        tag = stringResource(I18nRes.string.lyrics_failed_tag),
        title = stringResource(I18nRes.string.lyrics_failed_title),
        body = stringResource(I18nRes.string.lyrics_failed_body),
        primary = stringResource(I18nRes.string.lyrics_try_again) to onRetry,
    )
}

@Composable
internal fun LyricsConsent(
    services: ImmutableList<LyricsSource>,
    onSetOnlineLookup: (Boolean) -> Unit,
) {
    LyricsMessage(
        tag = stringResource(I18nRes.string.lyrics_consent_eyebrow),
        title = stringResource(I18nRes.string.lyrics_consent_title),
        body = stringResource(I18nRes.string.lyrics_consent_body, joinedNames(services)),
        primary = stringResource(I18nRes.string.lyrics_turn_on) to { onSetOnlineLookup(true) },
        secondary = stringResource(I18nRes.string.lyrics_not_now) to { onSetOnlineLookup(false) },
        hint = stringResource(I18nRes.string.lyrics_consent_hint),
    )
}

@Composable
private fun joinedNames(sources: ImmutableList<LyricsSource>): String {
    val names = sources.map { source -> stringResource(source.titleRes) }
    if (names.size < 2) return names.joinToString()
    val head =
        names.dropLast(1).reduce { joined, name ->
            stringResource(I18nRes.string.lyrics_list_comma, joined, name)
        }
    return stringResource(I18nRes.string.lyrics_list_and, head, names.last())
}

@Composable
private fun MessageTag(text: String) {
    Text(
        text = text.uppercase(),
        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        textAlign = TextAlign.Center,
    )
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun LyricsMessage(
    tag: String,
    title: String,
    modifier: Modifier = Modifier,
    body: String? = null,
    primary: Pair<String, () -> Unit>? = null,
    secondary: Pair<String, () -> Unit>? = null,
    hint: String? = null,
) {
    val muted = MaterialTheme.colorScheme.onSurfaceVariant
    Column(
        modifier = modifier.fillMaxSize().verticalScroll(rememberScrollState()),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement =
            Arrangement.spacedBy(TimbreSpacing.Compact, Alignment.CenterVertically),
    ) {
        GlyphCanvas(
            pattern = remember(tag) { NameGlyphGenerator.generate(tag) },
            modifier = Modifier.size(ArtSize).clip(MaterialShapes.Cookie9Sided.toShape()),
        )
        MessageTag(tag)
        Text(
            text = title,
            style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
            textAlign = TextAlign.Center,
        )
        if (body != null) {
            Text(
                text = body,
                style = MaterialTheme.typography.bodyMedium,
                color = muted,
                textAlign = TextAlign.Center,
            )
        }
        if (primary != null) {
            Button(
                onClick = primary.second,
                modifier = Modifier.fillMaxWidth().heightIn(min = PrimaryButtonHeight),
            ) {
                Text(primary.first)
            }
        }
        if (secondary != null) {
            TextButton(
                onClick = secondary.second,
                modifier = Modifier.fillMaxWidth().heightIn(min = SecondaryButtonHeight),
            ) {
                Text(secondary.first)
            }
        }
        if (hint != null) {
            Text(
                text = hint,
                style = MaterialTheme.typography.bodySmall,
                color = muted,
                textAlign = TextAlign.Center,
            )
        }
    }
}
