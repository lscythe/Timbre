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

package dev.lscythe.app.timbre.feature.detail.common.component

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import dev.lscythe.app.timbre.core.designsystem.component.PixelIcon
import dev.lscythe.app.timbre.core.designsystem.motion.TimbreMotion
import dev.lscythe.app.timbre.core.i18n.I18nRes
import dev.lscythe.app.timbre.core.i18n.detail_action_filter
import dev.lscythe.app.timbre.core.i18n.detail_cd_grid_view
import dev.lscythe.app.timbre.core.i18n.detail_cd_list_view
import dev.lscythe.app.timbre.core.resources.icons.Filter
import dev.lscythe.app.timbre.core.resources.icons.TimbreIcons
import dev.lscythe.app.timbre.core.resources.icons.ViewGrid
import dev.lscythe.app.timbre.core.resources.icons.ViewList
import org.jetbrains.compose.resources.stringResource

private const val TITLE_CROSSFADE_MS = 180
private const val VIEW_MODE_ENTER_MS = 200
private const val VIEW_MODE_EXIT_MS = 130
private const val VIEW_MODE_SCALE = 0.97f
private val ViewToggleButtonSize = 38.dp

enum class CatalogViewMode {
    GRID,
    LIST,
}

@Composable
internal fun CatalogTopBarTitle(
    title: String,
    subtitle: String,
    modifier: Modifier = Modifier,
    isVisible: Boolean = true,
) {
    Crossfade(
        targetState = isVisible,
        animationSpec = tween(durationMillis = TITLE_CROSSFADE_MS, easing = FastOutSlowInEasing),
        label = "catalog_top_bar_title",
        modifier = modifier,
    ) { shown ->
        if (shown) {
            Column(verticalArrangement = Arrangement.spacedBy(1.dp)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                if (subtitle.isNotBlank()) {
                    Text(
                        text = subtitle.uppercase(),
                        style = MaterialTheme.typography.labelSmall.copy(letterSpacing = 1.sp),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        } else {
            Spacer(modifier = Modifier.fillMaxWidth())
        }
    }
}

@Composable
internal fun CatalogViewModeContent(
    viewMode: CatalogViewMode,
    modifier: Modifier = Modifier,
    isLoading: Boolean = false,
    content: @Composable (CatalogViewMode) -> Unit,
) {
    AnimatedContent(
        targetState = isLoading to viewMode,
        transitionSpec = {
            if (initialState.first != targetState.first) {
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
            } else {
                (fadeIn(tween(VIEW_MODE_ENTER_MS, easing = FastOutSlowInEasing)) +
                        scaleIn(
                            initialScale = VIEW_MODE_SCALE,
                            animationSpec = tween(VIEW_MODE_ENTER_MS, easing = FastOutSlowInEasing),
                        ))
                    .togetherWith(
                        fadeOut(tween(VIEW_MODE_EXIT_MS, easing = FastOutSlowInEasing)) +
                            scaleOut(
                                targetScale = VIEW_MODE_SCALE,
                                animationSpec =
                                    tween(VIEW_MODE_EXIT_MS, easing = FastOutSlowInEasing),
                            ),
                    )
            }
        },
        label = "catalog_view_mode",
        modifier = modifier,
    ) { (_, targetMode) ->
        content(targetMode)
    }
}

@Composable
internal fun CatalogFilterButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    hasActiveFilter: Boolean = false,
) {
    Surface(
        onClick = onClick,
        shape = CircleShape,
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
        contentColor = MaterialTheme.colorScheme.onSurface,
        modifier = modifier,
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            PixelIcon(
                imageVector = TimbreIcons.Filter,
                contentDescription = null,
                modifier = Modifier.size(15.dp),
            )
            Text(
                text = stringResource(I18nRes.string.detail_action_filter),
                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
            )
            if (hasActiveFilter) {
                Box(
                    modifier =
                        Modifier.size(6.dp)
                            .clip(CircleShape)
                            .background(MaterialTheme.colorScheme.primary),
                )
            }
        }
    }
}

@Composable
internal fun CatalogOutlineChip(
    label: String,
    isSelected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    leadingDotColor: Color? = null,
) {
    val containerColor = if (isSelected) MaterialTheme.colorScheme.onSurface else Color.Transparent
    val contentColor =
        if (isSelected) MaterialTheme.colorScheme.surface else MaterialTheme.colorScheme.onSurface
    val border =
        if (isSelected) null else BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)

    Surface(
        onClick = onClick,
        shape = CircleShape,
        color = containerColor,
        contentColor = contentColor,
        border = border,
        modifier = modifier,
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 9.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            if (leadingDotColor != null) {
                Box(modifier = Modifier.size(6.dp).clip(CircleShape).background(leadingDotColor))
            }
            Text(
                text = label,
                style =
                    MaterialTheme.typography.labelSmall.copy(
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 0.8.sp,
                    ),
                maxLines = 1,
            )
        }
    }
}

@Composable
internal fun CatalogViewModeToggle(
    viewMode: CatalogViewMode,
    onSelectViewMode: (CatalogViewMode) -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(modifier = modifier, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        ViewModeToggleButton(
            isSelected = viewMode == CatalogViewMode.GRID,
            isGrid = true,
            contentDescription = stringResource(I18nRes.string.detail_cd_grid_view),
            onClick = { onSelectViewMode(CatalogViewMode.GRID) },
        )
        ViewModeToggleButton(
            isSelected = viewMode == CatalogViewMode.LIST,
            isGrid = false,
            contentDescription = stringResource(I18nRes.string.detail_cd_list_view),
            onClick = { onSelectViewMode(CatalogViewMode.LIST) },
        )
    }
}

@Composable
private fun ViewModeToggleButton(
    isSelected: Boolean,
    isGrid: Boolean,
    contentDescription: String,
    onClick: () -> Unit,
) {
    val containerColor =
        if (isSelected) {
            MaterialTheme.colorScheme.onSurface
        } else {
            MaterialTheme.colorScheme.surfaceContainerHigh
        }
    val glyphColor =
        if (isSelected) MaterialTheme.colorScheme.surface else MaterialTheme.colorScheme.onSurface

    Surface(
        onClick = onClick,
        shape = if (isSelected) CircleShape else RoundedCornerShape(12.dp),
        color = containerColor,
        contentColor = glyphColor,
        modifier =
            Modifier.size(ViewToggleButtonSize).semantics {
                this.contentDescription = contentDescription
                selected = isSelected
            },
    ) {
        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            PixelIcon(
                imageVector = if (isGrid) TimbreIcons.ViewGrid else TimbreIcons.ViewList,
                contentDescription = null,
                modifier = Modifier.size(18.dp),
            )
        }
    }
}
