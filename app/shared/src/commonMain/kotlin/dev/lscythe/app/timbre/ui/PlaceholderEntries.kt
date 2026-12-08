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

package dev.lscythe.app.timbre.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Card
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import dev.lscythe.app.timbre.core.common.BuildCapabilities
import dev.lscythe.app.timbre.core.model.ArtworkDisplayStyle
import dev.lscythe.app.timbre.core.model.AudioDeviceCapabilities
import dev.lscythe.app.timbre.core.model.AudioQuality
import dev.lscythe.app.timbre.core.model.AudioStreamInfo
import dev.lscythe.app.timbre.core.model.DecoderKind
import dev.lscythe.app.timbre.core.model.EffectiveQualityResolver
import dev.lscythe.app.timbre.core.model.SourceId
import dev.lscythe.app.timbre.core.model.StreamInfoTokenFormatter
import dev.lscythe.app.timbre.core.navigation.DiscoverRoute
import dev.lscythe.app.timbre.core.navigation.EntryProviderInstaller
import dev.lscythe.app.timbre.core.navigation.HomeRoute
import dev.lscythe.app.timbre.core.navigation.SettingsRoute
import dev.lscythe.app.timbre.core.preferences.TimbreSettings
import dev.lscythe.app.timbre.core.preferences.TimbreSettingsRepository
import kotlinx.coroutines.launch

private val PreviewDeviceCapabilities =
    AudioDeviceCapabilities(
        nativeCodecs = setOf("audio/flac", "audio/mp4a-latm", "audio/opus"),
        maxNativeSampleRateHz = 48_000,
        isDolbyAtmosSupported = false,
        isBuiltinFfmpegAvailable = true,
    )

private val PreviewStreamInfo =
    AudioStreamInfo(
        codec = "FLAC",
        sampleRateHz = 96_000,
        bitrateKbps = 2_845,
        bitDepth = 24,
        fileSizeBytes = 44_669_337L,
        quality = AudioQuality.HI_RES_LOSSLESS,
        decoderKind = DecoderKind.BUILTIN_FFMPEG,
        sourceId = SourceId("builtin.local"),
    )

internal fun corePlaceholderEntries(
    settingsRepository: TimbreSettingsRepository,
    buildCapabilities: BuildCapabilities,
): EntryProviderInstaller = { _ ->
    entry<HomeRoute> { PlaceholderDestinationScreen("Home", "Recent listening and quick resumes") }
    entry<DiscoverRoute> {
        PlaceholderDestinationScreen("Discover", "Radio, genre exploration, and Local Rewind")
    }
    entry<SettingsRoute> {
        SettingsPreviewScreen(
            settingsRepository = settingsRepository,
            buildCapabilities = buildCapabilities,
        )
    }
}

@Composable
private fun PlaceholderDestinationScreen(
    title: String,
    subtitle: String,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier.fillMaxSize().padding(24.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Text(text = title, style = MaterialTheme.typography.headlineMedium)
        Text(
            text = subtitle,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun SettingsPreviewScreen(
    settingsRepository: TimbreSettingsRepository,
    buildCapabilities: BuildCapabilities,
    modifier: Modifier = Modifier,
) {
    val settings by settingsRepository.settings.collectAsStateWithLifecycle(TimbreSettings())
    val coroutineScope = rememberCoroutineScope()
    val effectiveQuality =
        remember(settings.audioQuality) {
            EffectiveQualityResolver.resolve(settings.audioQuality, PreviewDeviceCapabilities)
        }
    val formattedBadge =
        remember(settings.streamInfoBadgeTemplate) {
            StreamInfoTokenFormatter.format(settings.streamInfoBadgeTemplate, PreviewStreamInfo)
        }

    Column(
        modifier = modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(24.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        Text(text = "Settings", style = MaterialTheme.typography.headlineMedium)
        Text(
            text = "Streaming Quality (Effective: ${effectiveQuality.displayLabel})",
            style = MaterialTheme.typography.titleMedium,
        )
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            AudioQuality.entries.forEach { quality ->
                FilterChip(
                    selected = settings.audioQuality.streamingQuality == quality,
                    onClick = {
                        coroutineScope.launch {
                            settingsRepository.update { current ->
                                current.copy(
                                    audioQuality =
                                        current.audioQuality.copy(streamingQuality = quality),
                                )
                            }
                        }
                    },
                    label = { Text(quality.displayLabel) },
                )
            }
        }
        SettingsToggleRow(
            label = "Data Saver (caps Lossless/Hi-Res to High)",
            isChecked = settings.audioQuality.isDataSaverEnabled,
            onCheckedChange = { enabled ->
                coroutineScope.launch {
                    settingsRepository.update { current ->
                        current.copy(
                            audioQuality = current.audioQuality.copy(isDataSaverEnabled = enabled),
                        )
                    }
                }
            },
        )
        Text(
            text = "Artwork Style",
            style = MaterialTheme.typography.titleMedium,
        )
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            ArtworkDisplayStyle.entries.forEach { style ->
                FilterChip(
                    selected = settings.artworkDisplayStyle == style,
                    onClick = {
                        coroutineScope.launch {
                            settingsRepository.update { current ->
                                current.copy(artworkDisplayStyle = style)
                            }
                        }
                    },
                    label = {
                        Text(
                            text =
                                when (style) {
                                    ArtworkDisplayStyle.COVER -> "Cover"
                                    ArtworkDisplayStyle.DOTS -> "Dots"
                                },
                        )
                    },
                )
            }
        }
        Card(modifier = Modifier.fillMaxWidth()) {
            val isExternalSupported = buildCapabilities.isExternalExtensionsSupported
            val distributionSummary =
                "Distribution: ${buildCapabilities.distribution.name} · " +
                    "External Extensions: $isExternalSupported"
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Text(text = "Stream Badge Preview", style = MaterialTheme.typography.labelLarge)
                Text(text = formattedBadge, style = MaterialTheme.typography.bodyLarge)
                Text(
                    text = distributionSummary,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

@Composable
private fun SettingsToggleRow(
    label: String,
    isChecked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium,
            modifier = Modifier.weight(1f),
        )
        Switch(checked = isChecked, onCheckedChange = onCheckedChange)
    }
}
