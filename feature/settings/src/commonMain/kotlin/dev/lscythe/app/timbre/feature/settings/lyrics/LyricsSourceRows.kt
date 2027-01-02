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

package dev.lscythe.app.timbre.feature.settings.lyrics

import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import dev.lscythe.app.timbre.core.designsystem.component.PixelIcon
import dev.lscythe.app.timbre.core.designsystem.theme.LocalTimbreDarkTheme
import dev.lscythe.app.timbre.core.designsystem.theme.TimbreRadius
import dev.lscythe.app.timbre.core.designsystem.theme.TimbreSpacing
import dev.lscythe.app.timbre.core.designsystem.theme.timbreFloatShadow
import dev.lscythe.app.timbre.core.i18n.I18nRes
import dev.lscythe.app.timbre.core.i18n.lyrics_lookup_off_tag
import dev.lscythe.app.timbre.core.i18n.lyrics_source_better
import dev.lscythe.app.timbre.core.i18n.lyrics_source_lrclib
import dev.lscythe.app.timbre.core.i18n.lyrics_source_own
import dev.lscythe.app.timbre.core.i18n.lyrics_source_unison
import dev.lscythe.app.timbre.core.i18n.settings_lyrics_cd_reorder
import dev.lscythe.app.timbre.core.i18n.settings_lyrics_default_badge
import dev.lscythe.app.timbre.core.i18n.settings_lyrics_detail_better
import dev.lscythe.app.timbre.core.i18n.settings_lyrics_detail_lrclib
import dev.lscythe.app.timbre.core.i18n.settings_lyrics_detail_own
import dev.lscythe.app.timbre.core.i18n.settings_lyrics_detail_unison
import dev.lscythe.app.timbre.core.i18n.settings_lyrics_move_down
import dev.lscythe.app.timbre.core.i18n.settings_lyrics_move_up
import dev.lscythe.app.timbre.core.i18n.settings_lyrics_unofficial_badge
import dev.lscythe.app.timbre.core.model.LyricsSource
import dev.lscythe.app.timbre.core.resources.icons.DragHandle
import dev.lscythe.app.timbre.core.resources.icons.TimbreIcons
import dev.lscythe.app.timbre.feature.settings.hub.SettingsMonochromeSwitch
import kotlinx.collections.immutable.ImmutableList
import org.jetbrains.compose.resources.stringResource

private const val LOOKUP_OFF_ALPHA = 0.55f
private val RowMinHeight = 68.dp
private val RowGap = 4.dp
private val RowVerticalPadding = 10.dp
private val InnerCorner = 6.dp
private val HeldRowShape = RoundedCornerShape(16.dp)
private val HandleSize = 48.dp
private val HandleIconSize = 20.dp
private val BadgeCorner = 7.dp
private val BadgeShape = RoundedCornerShape(BadgeCorner)
private val BadgeHorizontalPadding = 6.dp
private val BadgeVerticalPadding = 2.dp
private val BadgeBorderWidth = 1.5.dp
private val BadgeDash = 3.dp

@Composable
internal fun LyricsSourceRows(
    rows: ImmutableList<LyricsSourcePrefUi>,
    actions: LyricsSettingsActions,
) {
    val order = remember(rows) { SourceOrderState(rows) }
    val gap = with(LocalDensity.current) { RowGap.roundToPx() }
    Column(verticalArrangement = Arrangement.spacedBy(RowGap)) {
        order.rows.forEachIndexed { index, row ->
            key(row.source) {
                val shape = order.shapeOf(row.source, index)
                LyricsSourceRow(
                    row = row,
                    shape = shape,
                    onToggle = { isEnabled -> actions.onSetSourceEnabled(row.source, isEnabled) },
                    modifier =
                        Modifier.onSizeChanged { size ->
                                order.setStep(row.source, size.height + gap)
                            }
                            .then(order.liftOf(row.source, shape, LocalTimbreDarkTheme.current)),
                ) {
                    ReorderHandle(
                        title = stringResource(row.source.titleRes),
                        isUpAllowed = index > 0,
                        isDownAllowed = index < order.rows.lastIndex,
                        onMoveBy = { steps -> actions.onMoveSource(row.source, index + steps) },
                        onDrag = { amount -> order.dragBy(row.source, amount) },
                        onDrop = {
                            order.drop()?.let { target -> actions.onMoveSource(row.source, target) }
                        },
                        onCancel = order::cancel,
                    )
                }
            }
        }
    }
}

private fun SourceOrderState.shapeOf(source: LyricsSource, index: Int): RoundedCornerShape {
    if (held == source) return HeldRowShape
    val top = if (index == 0) TimbreRadius.Large else InnerCorner
    val bottom = if (index == rows.lastIndex) TimbreRadius.Large else InnerCorner
    return RoundedCornerShape(top, top, bottom, bottom)
}

private fun SourceOrderState.liftOf(
    source: LyricsSource,
    shape: RoundedCornerShape,
    isDarkTheme: Boolean,
): Modifier {
    if (held != source) return Modifier
    return Modifier.zIndex(1f)
        .graphicsLayer { translationY = offset }
        .timbreFloatShadow(shape, isDarkTheme)
}

@Composable
private fun LyricsSourceRow(
    row: LyricsSourcePrefUi,
    shape: RoundedCornerShape,
    onToggle: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
    handle: @Composable () -> Unit,
) {
    val title = stringResource(row.source.titleRes)
    Surface(
        shape = shape,
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        modifier = modifier.fillMaxWidth(),
    ) {
        Row(
            modifier =
                Modifier.heightIn(min = RowMinHeight)
                    .padding(
                        start = TimbreSpacing.ExtraSmall,
                        end = TimbreSpacing.Medium,
                        top = RowVerticalPadding,
                        bottom = RowVerticalPadding,
                    ),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(TimbreSpacing.ExtraSmall),
        ) {
            handle()
            SourceLabel(
                title = title,
                row = row,
                modifier = Modifier.weight(1f).alpha(if (row.isLookupOff) LOOKUP_OFF_ALPHA else 1f),
            )
            SettingsMonochromeSwitch(
                isChecked = row.isEnabled && !row.isLookupOff,
                onCheckedChange = onToggle,
                isEnabled = !row.isLookupOff,
                modifier = Modifier.semantics { contentDescription = title },
            )
        }
    }
}

@Composable
private fun SourceLabel(title: String, row: LyricsSourcePrefUi, modifier: Modifier = Modifier) {
    Column(modifier = modifier) {
        FlowRow(
            itemVerticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(TimbreSpacing.Small),
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.SemiBold),
            )
            if (row.isDefault) DefaultBadge()
            if (row.source == LyricsSource.BETTER_LYRICS) UnofficialBadge()
        }
        Text(
            text =
                stringResource(
                    if (row.isLookupOff) {
                        I18nRes.string.lyrics_lookup_off_tag
                    } else {
                        row.source.detailRes
                    },
                ),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

@Composable
private fun DefaultBadge() {
    Surface(
        shape = BadgeShape,
        color = MaterialTheme.colorScheme.inverseSurface,
        contentColor = MaterialTheme.colorScheme.inverseOnSurface,
    ) {
        BadgeText(stringResource(I18nRes.string.settings_lyrics_default_badge))
    }
}

@Composable
private fun UnofficialBadge() {
    val borderColor = MaterialTheme.colorScheme.outline
    BadgeText(
        text = stringResource(I18nRes.string.settings_lyrics_unofficial_badge),
        modifier =
            Modifier.drawBehind {
                val dash = BadgeDash.toPx()
                drawRoundRect(
                    color = borderColor,
                    cornerRadius = CornerRadius(BadgeCorner.toPx()),
                    style =
                        Stroke(
                            width = BadgeBorderWidth.toPx(),
                            pathEffect = PathEffect.dashPathEffect(floatArrayOf(dash, dash)),
                        ),
                )
            },
    )
}

@Composable
private fun BadgeText(text: String, modifier: Modifier = Modifier) {
    Text(
        text = text,
        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
        maxLines = 1,
        modifier =
            modifier.padding(horizontal = BadgeHorizontalPadding, vertical = BadgeVerticalPadding),
    )
}

@Composable
private fun ReorderHandle(
    title: String,
    isUpAllowed: Boolean,
    isDownAllowed: Boolean,
    onMoveBy: (Int) -> Unit,
    onDrag: (Float) -> Unit,
    onDrop: () -> Unit,
    onCancel: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val latestOnDrag by rememberUpdatedState(onDrag)
    val latestOnDrop by rememberUpdatedState(onDrop)
    val latestOnCancel by rememberUpdatedState(onCancel)
    val moveUp = stringResource(I18nRes.string.settings_lyrics_move_up)
    val moveDown = stringResource(I18nRes.string.settings_lyrics_move_down)
    val reorder = stringResource(I18nRes.string.settings_lyrics_cd_reorder, title)
    Box(
        modifier =
            modifier
                .size(HandleSize)
                .pointerInput(Unit) {
                    detectVerticalDragGestures(
                        onDragCancel = { latestOnCancel() },
                        onDragEnd = { latestOnDrop() },
                    ) { change, amount ->
                        change.consume()
                        latestOnDrag(amount)
                    }
                }
                .semantics {
                    contentDescription = reorder
                    customActions =
                        listOfNotNull(
                            moveAction(moveUp) { onMoveBy(-1) }.takeIf { isUpAllowed },
                            moveAction(moveDown) { onMoveBy(1) }.takeIf { isDownAllowed },
                        )
                },
        contentAlignment = Alignment.Center,
    ) {
        PixelIcon(
            imageVector = TimbreIcons.DragHandle,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.size(HandleIconSize),
        )
    }
}

private fun moveAction(label: String, move: () -> Unit) =
    CustomAccessibilityAction(label) {
        move()
        true
    }

private val LyricsSource.titleRes
    get() =
        when (this) {
            LyricsSource.OWN -> I18nRes.string.lyrics_source_own
            LyricsSource.UNISON -> I18nRes.string.lyrics_source_unison
            LyricsSource.LRCLIB -> I18nRes.string.lyrics_source_lrclib
            LyricsSource.BETTER_LYRICS -> I18nRes.string.lyrics_source_better
        }

private val LyricsSource.detailRes
    get() =
        when (this) {
            LyricsSource.OWN -> I18nRes.string.settings_lyrics_detail_own
            LyricsSource.UNISON -> I18nRes.string.settings_lyrics_detail_unison
            LyricsSource.LRCLIB -> I18nRes.string.settings_lyrics_detail_lrclib
            LyricsSource.BETTER_LYRICS -> I18nRes.string.settings_lyrics_detail_better
        }
