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

package dev.lscythe.app.timbre.core.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.SheetValue
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

private const val SHEET_CONFIRM_LETTER_SPACING_SP = 0.8f

private val ConfirmSheetCornerRadius = 28.dp
private val ConfirmSheetHorizontalPadding = 24.dp
private val ConfirmSheetBottomPadding = 24.dp
private val ConfirmSheetHandleWidth = 36.dp
private val ConfirmSheetHandleHeight = 4.dp
private val ConfirmSheetHandleTopPadding = 12.dp
private val ConfirmSheetHandleBottomPadding = 8.dp
private val ConfirmSheetButtonShape = RoundedCornerShape(22.dp)
private val ConfirmSheetButtonHeight = 54.dp
private val ConfirmSheetContentSpacing = 16.dp
private val ConfirmSheetHeaderGap = 12.dp
private val ConfirmSheetButtonTopSpacing = 24.dp

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TimbreConfirmSheet(
    title: String,
    body: String,
    confirmLabel: String,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
    isDestructive: Boolean = false,
    headerContent: (@Composable () -> Unit)? = null,
) {
    val colorScheme = MaterialTheme.colorScheme
    val sheetState =
        rememberBottomSheetState(
            initialValue = SheetValue.Hidden,
            enabledValues = setOf(SheetValue.Hidden, SheetValue.Expanded),
        )
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        shape =
            RoundedCornerShape(
                topStart = ConfirmSheetCornerRadius,
                topEnd = ConfirmSheetCornerRadius,
            ),
        containerColor = colorScheme.surfaceContainerLow,
        dragHandle = { ConfirmSheetDragHandle() },
        modifier = modifier,
    ) {
        Column(
            modifier =
                Modifier.fillMaxWidth()
                    .navigationBarsPadding()
                    .padding(
                        start = ConfirmSheetHorizontalPadding,
                        end = ConfirmSheetHorizontalPadding,
                        bottom = ConfirmSheetBottomPadding,
                    ),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(ConfirmSheetHeaderGap),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = title.uppercase(),
                    style = MaterialTheme.typography.titleLarge,
                    color = colorScheme.onSurface,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f),
                )
                SheetCloseButton(onClick = onDismiss)
            }
            if (headerContent != null) {
                Spacer(modifier = Modifier.height(ConfirmSheetContentSpacing))
                headerContent()
            }
            Spacer(modifier = Modifier.height(ConfirmSheetContentSpacing))
            Text(
                text = body,
                style = MaterialTheme.typography.bodyLarge,
                color = colorScheme.onSurfaceVariant,
            )
            Spacer(modifier = Modifier.height(ConfirmSheetButtonTopSpacing))
            Surface(
                onClick = onConfirm,
                shape = ConfirmSheetButtonShape,
                color = if (isDestructive) colorScheme.error else colorScheme.onSurface,
                contentColor = if (isDestructive) colorScheme.onError else colorScheme.surface,
                modifier =
                    Modifier.fillMaxWidth().defaultMinSize(minHeight = ConfirmSheetButtonHeight),
            ) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier.padding(horizontal = 20.dp, vertical = 14.dp),
                ) {
                    Text(
                        text = confirmLabel.uppercase(),
                        style =
                            MaterialTheme.typography.labelLarge.copy(
                                fontWeight = FontWeight.Bold,
                                letterSpacing = SHEET_CONFIRM_LETTER_SPACING_SP.sp,
                            ),
                    )
                }
            }
        }
    }
}

@Composable
private fun ConfirmSheetDragHandle() {
    Box(
        modifier =
            Modifier.padding(
                    top = ConfirmSheetHandleTopPadding,
                    bottom = ConfirmSheetHandleBottomPadding,
                )
                .width(ConfirmSheetHandleWidth)
                .height(ConfirmSheetHandleHeight)
                .clip(CircleShape)
                .background(MaterialTheme.colorScheme.outlineVariant),
    )
}
