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

package dev.lscythe.app.timbre.core.ui.playlist

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.foundation.text.input.rememberTextFieldState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.SheetValue
import androidx.compose.material3.Text
import androidx.compose.material3.rememberBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import dev.lscythe.app.timbre.core.designsystem.shape.PlaylistArtworkSpec
import dev.lscythe.app.timbre.core.designsystem.shape.PlaylistArtworkUriCodec
import dev.lscythe.app.timbre.core.designsystem.shape.PlaylistCoverColor
import dev.lscythe.app.timbre.core.designsystem.shape.PlaylistCoverPattern
import dev.lscythe.app.timbre.core.designsystem.shape.PlaylistCoverShape
import dev.lscythe.app.timbre.core.designsystem.shape.PlaylistCoverTile
import dev.lscythe.app.timbre.core.resources.icons.Close
import dev.lscythe.app.timbre.core.resources.icons.TimbreIcons

private const val DEFAULT_COVER_PREVIEW_SEED = "LATE BUS HOME"
private const val DISABLED_LABEL_ALPHA = 0.7f
private val SheetTopCorner = 28.dp
private val CloseButtonSize = 44.dp
private val CloseIconSize = 18.dp
private val CoverPreviewSize = 176.dp
private val FooterButtonHeight = 52.dp

@Immutable
data class PlaylistFormDraft(
    val name: String,
    val description: String?,
    val artworkSpec: PlaylistArtworkSpec,
    val primaryGenre: String? = null,
    val subgenre: String? = null,
) {
    /** Serialized `timbre://playlist-art?...` URI ready for persistence. */
    val artworkUri: String
        get() = PlaylistArtworkUriCodec.encode(artworkSpec)
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CreateEditPlaylistSheet(
    onDismiss: () -> Unit,
    onSubmit: (PlaylistFormDraft) -> Unit,
    modifier: Modifier = Modifier,
    isEditMode: Boolean = false,
    initialName: String = "",
    initialDescription: String = "",
    initialArtworkUri: String? = null,
    initialPrimaryGenre: String? = null,
    initialSubgenre: String? = null,
) {
    val initialSpec =
        PlaylistArtworkUriCodec.decode(initialArtworkUri)
            ?: if (isEditMode) {
                PlaylistArtworkSpec.defaultFor(initialName)
            } else {
                PlaylistArtworkSpec()
            }
    val nameState = rememberTextFieldState(initialName)
    val descriptionState = rememberTextFieldState(initialDescription)
    var shapeToken by
        rememberSaveable(initialSpec.shape.token) { mutableStateOf(initialSpec.shape.token) }
    var patternToken by
        rememberSaveable(initialSpec.pattern.token) { mutableStateOf(initialSpec.pattern.token) }
    var colorToken by
        rememberSaveable(initialSpec.color.token) { mutableStateOf(initialSpec.color.token) }
    var isPinnedToHome by
        rememberSaveable(initialSpec.isPinnedToHome) { mutableStateOf(initialSpec.isPinnedToHome) }

    val artworkSpec =
        PlaylistArtworkSpec(
            shape = PlaylistCoverShape.fromToken(shapeToken),
            pattern = PlaylistCoverPattern.fromToken(patternToken),
            color = PlaylistCoverColor.fromToken(colorToken),
            isPinnedToHome = isPinnedToHome,
        )
    val sheetState =
        rememberBottomSheetState(
            initialValue = SheetValue.Hidden,
            enabledValues = setOf(SheetValue.Hidden, SheetValue.Expanded),
        )
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surface,
        contentColor = MaterialTheme.colorScheme.onSurface,
        shape = RoundedCornerShape(topStart = SheetTopCorner, topEnd = SheetTopCorner),
        dragHandle = null,
        modifier = modifier,
    ) {
        CreateEditPlaylistSheetBody(
            isEditMode = isEditMode,
            artworkSpec = artworkSpec,
            nameState = nameState,
            descriptionState = descriptionState,
            onDismiss = onDismiss,
            onShapeSelect = { shapeToken = it.token },
            onPatternSelect = { patternToken = it.token },
            onColorSelect = { colorToken = it.token },
            onPinnedChange = { isPinnedToHome = it },
            onSubmit = {
                val trimmedName = nameState.text.trim().toString()
                if (trimmedName.isNotEmpty()) {
                    onSubmit(
                        PlaylistFormDraft(
                            name = trimmedName,
                            description = descriptionState.text.trim().toString().ifEmpty { null },
                            artworkSpec = artworkSpec,
                            primaryGenre = initialPrimaryGenre,
                            subgenre = initialSubgenre,
                        ),
                    )
                }
            },
        )
    }
}

@Composable
private fun CreateEditPlaylistSheetBody(
    isEditMode: Boolean,
    artworkSpec: PlaylistArtworkSpec,
    nameState: TextFieldState,
    descriptionState: TextFieldState,
    onDismiss: () -> Unit,
    onShapeSelect: (PlaylistCoverShape) -> Unit,
    onPatternSelect: (PlaylistCoverPattern) -> Unit,
    onColorSelect: (PlaylistCoverColor) -> Unit,
    onPinnedChange: (Boolean) -> Unit,
    onSubmit: () -> Unit,
) {
    Column(modifier = Modifier.fillMaxWidth()) {
        CreateEditPlaylistFormContent(
            title = if (isEditMode) "EDIT PLAYLIST" else "NEW PLAYLIST",
            artworkSpec = artworkSpec,
            nameState = nameState,
            descriptionState = descriptionState,
            onDismiss = onDismiss,
            onShapeSelect = onShapeSelect,
            onPatternSelect = onPatternSelect,
            onColorSelect = onColorSelect,
            onPinnedChange = onPinnedChange,
            modifier = Modifier.weight(1f, fill = false),
        )
        PlaylistSheetActionFooter(
            primaryLabel = if (isEditMode) "SAVE" else "CREATE",
            isPrimaryEnabled = nameState.text.isNotBlank(),
            onCancel = onDismiss,
            onConfirm = onSubmit,
        )
    }
}

@Composable
private fun CreateEditPlaylistFormContent(
    title: String,
    artworkSpec: PlaylistArtworkSpec,
    nameState: TextFieldState,
    descriptionState: TextFieldState,
    onDismiss: () -> Unit,
    onShapeSelect: (PlaylistCoverShape) -> Unit,
    onPatternSelect: (PlaylistCoverPattern) -> Unit,
    onColorSelect: (PlaylistCoverColor) -> Unit,
    onPinnedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier =
            modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(top = 20.dp, bottom = 20.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        CreateEditPlaylistHeader(title = title, onDismiss = onDismiss)
        Box(
            modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
            contentAlignment = Alignment.Center,
        ) {
            PlaylistCoverTile(
                spec = artworkSpec,
                seed = nameState.text.toString().ifBlank { DEFAULT_COVER_PREVIEW_SEED },
                modifier = Modifier.size(CoverPreviewSize),
            )
        }
        PlaylistFormNameCard(nameState = nameState)
        PlaylistFormDescriptionCard(descriptionState = descriptionState)
        PlaylistShapePickerSection(
            selectedShape = artworkSpec.shape,
            onSelectShape = onShapeSelect,
        )
        PlaylistPatternPickerSection(
            selectedPattern = artworkSpec.pattern,
            onSelectPattern = onPatternSelect,
        )
        PlaylistColorPickerSection(
            selectedColor = artworkSpec.color,
            onSelectColor = onColorSelect,
        )
        PlaylistPinToHomeCard(
            isPinnedToHome = artworkSpec.isPinnedToHome,
            onPinnedChange = onPinnedChange,
        )
    }
}

@Composable
private fun CreateEditPlaylistHeader(
    title: String,
    onDismiss: () -> Unit,
) {
    val colorScheme = MaterialTheme.colorScheme
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(14.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            modifier =
                Modifier.size(CloseButtonSize)
                    .clip(CircleShape)
                    .border(1.dp, colorScheme.outline, CircleShape)
                    .clickable(role = Role.Button, onClick = onDismiss),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = TimbreIcons.Close,
                contentDescription = "Close",
                tint = colorScheme.onSurface,
                modifier = Modifier.size(CloseIconSize),
            )
        }
        Text(
            text = title,
            style = MaterialTheme.typography.displayMedium,
            color = colorScheme.onSurface,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
internal fun PlaylistSheetActionFooter(
    primaryLabel: String,
    isPrimaryEnabled: Boolean,
    onCancel: () -> Unit,
    onConfirm: () -> Unit,
    modifier: Modifier = Modifier,
    useAccentPrimaryFill: Boolean = false,
) {
    val colorScheme = MaterialTheme.colorScheme
    val enabledFill = if (useAccentPrimaryFill) colorScheme.primary else colorScheme.onSurface
    val enabledText =
        if (useAccentPrimaryFill) colorScheme.onPrimary else colorScheme.surfaceContainerLowest
    val primaryFill = if (isPrimaryEnabled) enabledFill else colorScheme.surfaceContainerHighest
    val primaryText =
        if (isPrimaryEnabled) {
            enabledText
        } else {
            colorScheme.onSurfaceVariant.copy(alpha = DISABLED_LABEL_ALPHA)
        }

    Column(modifier = modifier.fillMaxWidth().background(colorScheme.surface)) {
        HorizontalDivider(color = colorScheme.outlineVariant)
        Row(
            modifier =
                Modifier.fillMaxWidth()
                    .navigationBarsPadding()
                    .padding(horizontal = 20.dp, vertical = 14.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                modifier =
                    Modifier.weight(0.38f)
                        .height(FooterButtonHeight)
                        .clip(CircleShape)
                        .background(colorScheme.surfaceContainerHigh)
                        .clickable(role = Role.Button, onClick = onCancel),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = "CANCEL",
                    style = MaterialTheme.typography.labelLarge,
                    letterSpacing = 0.8.sp,
                    color = colorScheme.onSurface,
                )
            }
            Box(
                modifier =
                    Modifier.weight(0.62f)
                        .height(FooterButtonHeight)
                        .clip(CircleShape)
                        .background(primaryFill)
                        .clickable(
                            enabled = isPrimaryEnabled,
                            role = Role.Button,
                            onClick = onConfirm,
                        ),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = primaryLabel,
                    style = MaterialTheme.typography.labelLarge,
                    letterSpacing = 0.8.sp,
                    color = primaryText,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}
