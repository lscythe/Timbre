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

package dev.lscythe.app.timbre.core.designsystem.component.sheet

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.BottomSheetDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.SheetState
import androidx.compose.material3.SheetValue
import androidx.compose.material3.contentColorFor
import androidx.compose.material3.rememberBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.layout.findRootCoordinates
import androidx.compose.ui.layout.onPlaced
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.layout.positionInWindow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import kotlin.math.roundToInt

private const val FOOTER_DIVIDER_ALPHA = 0.5f
private val TimbreSheetCornerRadius = 28.dp
private val TimbreSheetFooterHorizontalPadding = 20.dp
private val TimbreSheetFooterVerticalPadding = 14.dp

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TimbreBottomSheet(
    onDismissRequest: () -> Unit,
    modifier: Modifier = Modifier,
    skipPartiallyExpanded: Boolean = true,
    sheetState: SheetState =
        rememberBottomSheetState(
            initialValue = SheetValue.Hidden,
            enabledValues =
                if (skipPartiallyExpanded) {
                    setOf(SheetValue.Hidden, SheetValue.Expanded)
                } else {
                    setOf(SheetValue.Hidden, SheetValue.PartiallyExpanded, SheetValue.Expanded)
                },
        ),
    shape: Shape =
        RoundedCornerShape(
            topStart = TimbreSheetCornerRadius,
            topEnd = TimbreSheetCornerRadius,
        ),
    containerColor: Color = MaterialTheme.colorScheme.surfaceContainerLow,
    contentColor: Color = contentColorFor(containerColor),
    sheetMaxWidth: Dp = BottomSheetDefaults.SheetMaxWidth,
    dragHandle: @Composable (() -> Unit)? = { PixelSheetDragHandle() },
    contentWindowInsets: @Composable () -> WindowInsets = { BottomSheetDefaults.modalWindowInsets },
    footer: (@Composable () -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit,
) {
    ModalBottomSheet(
        onDismissRequest = onDismissRequest,
        sheetState = sheetState,
        sheetMaxWidth = sheetMaxWidth,
        shape = shape,
        containerColor = containerColor,
        contentColor = contentColor,
        dragHandle = dragHandle,
        contentWindowInsets = contentWindowInsets,
        modifier = modifier,
    ) {
        if (footer == null) {
            content()
        } else {
            TimbreSheetWithFooter(
                sheetState = sheetState,
                containerColor = containerColor,
                footer = footer,
                content = content,
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun TimbreSheetWithFooter(
    sheetState: SheetState,
    containerColor: Color,
    footer: @Composable () -> Unit,
    content: @Composable ColumnScope.() -> Unit,
) {
    var contentHeight by remember { mutableIntStateOf(0) }
    var footerHeight by remember { mutableIntStateOf(0) }
    var rootHeight by remember { mutableIntStateOf(0) }
    var dragHandleHeight by remember { mutableIntStateOf(0) }

    Column(
        modifier =
            Modifier.fillMaxWidth().onPlaced { coords ->
                contentHeight = coords.size.height
                rootHeight = coords.findRootCoordinates().size.height
                val sheetTop = runCatching { sheetState.requireOffset() }.getOrNull()
                if (sheetTop != null) {
                    dragHandleHeight =
                        (coords.positionInWindow().y - sheetTop).roundToInt().coerceAtLeast(0)
                }
            },
    ) {
        Column(
            modifier = Modifier.fillMaxWidth().weight(1f, fill = false),
            content = content,
        )
        Column(
            modifier =
                Modifier.fillMaxWidth()
                    .onSizeChanged { size -> footerHeight = size.height }
                    .offset {
                        val sheetTop =
                            runCatching { sheetState.requireOffset() }.getOrNull()
                                ?: return@offset IntOffset.Zero
                        if (rootHeight <= 0 || contentHeight <= 0) return@offset IntOffset.Zero
                        val bottomInWindow = sheetTop + dragHandleHeight + contentHeight
                        val overflow = (bottomInWindow - rootHeight).coerceAtLeast(0f)
                        val maxShift = (contentHeight - footerHeight).coerceAtLeast(0)
                        IntOffset(0, -overflow.roundToInt().coerceAtMost(maxShift))
                    }
                    .background(containerColor),
        ) {
            HorizontalDivider(
                color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = FOOTER_DIVIDER_ALPHA),
            )
            Box(
                modifier =
                    Modifier.fillMaxWidth()
                        .navigationBarsPadding()
                        .padding(
                            horizontal = TimbreSheetFooterHorizontalPadding,
                            vertical = TimbreSheetFooterVerticalPadding,
                        ),
            ) {
                footer()
            }
        }
    }
}
