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

package dev.lscythe.app.timbre.feature.settings.sources

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.foundation.text.input.rememberTextFieldState
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import dev.lscythe.app.timbre.core.i18n.I18nRes
import dev.lscythe.app.timbre.core.i18n.asString
import dev.lscythe.app.timbre.core.i18n.settings_add_source_action_check
import dev.lscythe.app.timbre.core.i18n.settings_add_source_address_port_note
import dev.lscythe.app.timbre.core.i18n.settings_add_source_address_port_note_jellyfin
import dev.lscythe.app.timbre.core.i18n.settings_add_source_address_port_note_plex
import dev.lscythe.app.timbre.core.i18n.settings_add_source_badge_soon
import dev.lscythe.app.timbre.core.i18n.settings_add_source_config_url_label
import dev.lscythe.app.timbre.core.i18n.settings_add_source_demo_action
import dev.lscythe.app.timbre.core.i18n.settings_add_source_demo_subtitle
import dev.lscythe.app.timbre.core.i18n.settings_add_source_demo_title
import dev.lscythe.app.timbre.core.i18n.settings_add_source_from_link_note
import dev.lscythe.app.timbre.core.i18n.settings_add_source_from_link_section
import dev.lscythe.app.timbre.core.i18n.settings_add_source_jellyfin_demo_subtitle
import dev.lscythe.app.timbre.core.i18n.settings_add_source_jellyfin_demo_title
import dev.lscythe.app.timbre.core.i18n.settings_add_source_official_configs_empty
import dev.lscythe.app.timbre.core.i18n.settings_add_source_official_configs_section
import dev.lscythe.app.timbre.core.i18n.settings_add_source_plain_http_blocked
import dev.lscythe.app.timbre.core.i18n.settings_add_source_plain_http_required_notice
import dev.lscythe.app.timbre.core.i18n.settings_add_source_review_official_note
import dev.lscythe.app.timbre.core.i18n.settings_add_source_review_reaches_empty
import dev.lscythe.app.timbre.core.i18n.settings_add_source_review_reaches_section
import dev.lscythe.app.timbre.core.i18n.settings_add_source_review_unofficial_warning
import dev.lscythe.app.timbre.core.i18n.settings_add_source_search_label
import dev.lscythe.app.timbre.core.i18n.settings_add_source_server_address_label
import dev.lscythe.app.timbre.core.i18n.settings_plain_http_allow_subtitle
import dev.lscythe.app.timbre.core.i18n.settings_plain_http_allow_title
import dev.lscythe.app.timbre.core.i18n.settings_source_trust_built_in
import dev.lscythe.app.timbre.core.model.PlainHttpAvailability
import dev.lscythe.app.timbre.core.model.PlainHttpPolicy
import dev.lscythe.app.timbre.core.resources.icons.Link
import dev.lscythe.app.timbre.core.resources.icons.Lock
import dev.lscythe.app.timbre.core.resources.icons.TimbreIcons
import dev.lscythe.app.timbre.domain.server.ServerType
import dev.lscythe.app.timbre.feature.settings.hub.SettingsMonochromeSwitch
import kotlinx.collections.immutable.ImmutableList
import kotlinx.collections.immutable.toImmutableList
import org.jetbrains.compose.resources.stringResource

private const val TILES_PER_ROW = 2
private const val UNAVAILABLE_ALPHA = 0.55f
private val StepSpacing = 8.dp
private val SectionGap = 12.dp

@Composable
internal fun ServiceStep(
    upcoming: UpcomingSourcesUiState,
    configLink: TextFieldState,
    onPickService: (SourceService) -> Unit,
    onPickConfig: (ServiceConfigUi) -> Unit,
    onCheckLink: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val searchState = rememberTextFieldState()
    val query = searchState.text.toString().trim()
    val services =
        SourceService.entries.filter { service ->
            service.displayName.contains(query, ignoreCase = true) ||
                service.signInLabel.asString().contains(query, ignoreCase = true)
        }
    val officials =
        upcoming.officialConfigs.filter { config -> config.name.contains(query, ignoreCase = true) }

    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(StepSpacing)) {
        SourcesTextField(
            label = stringResource(I18nRes.string.settings_add_source_search_label),
            placeholder = "Navidrome, Jellyfin, Plex…",
            state = searchState,
            shape = groupedShape(0, 1),
        )
        SourcesSectionLabel(
            text = stringResource(I18nRes.string.settings_source_trust_built_in),
            modifier = Modifier.padding(top = SectionGap),
        )
        services.chunked(TILES_PER_ROW).forEach { rowServices ->
            ServiceTileRow(services = rowServices.toImmutableList(), onPickService = onPickService)
        }
        SourcesSectionLabel(
            text = stringResource(I18nRes.string.settings_add_source_official_configs_section),
            modifier = Modifier.padding(top = SectionGap),
        )
        if (officials.isEmpty()) {
            SourcesBodyNote(
                text = stringResource(I18nRes.string.settings_add_source_official_configs_empty),
            )
        }
        officials.forEachIndexed { index, config ->
            ServiceConfigRow(
                config = config,
                shape = groupedShape(index, officials.size),
                onClick = { onPickConfig(config) },
                showsUpdateRule = false,
            )
        }
        LinkSection(
            upcoming = upcoming,
            configLink = configLink,
            onPickConfig = onPickConfig,
            onCheckLink = onCheckLink,
        )
    }
}

@Composable
private fun ServiceTileRow(
    services: ImmutableList<SourceService>,
    onPickService: (SourceService) -> Unit,
) {
    Row(horizontalArrangement = Arrangement.spacedBy(StepSpacing)) {
        services.forEach { service ->
            ServiceTile(
                service = service,
                onClick = { onPickService(service) },
                modifier = Modifier.weight(1f),
            )
        }
        repeat(TILES_PER_ROW - services.size) { Spacer(modifier = Modifier.weight(1f)) }
    }
}

@Composable
private fun LinkSection(
    upcoming: UpcomingSourcesUiState,
    configLink: TextFieldState,
    onPickConfig: (ServiceConfigUi) -> Unit,
    onCheckLink: () -> Unit,
) {
    Column(
        modifier = Modifier.padding(top = SectionGap),
        verticalArrangement = Arrangement.spacedBy(StepSpacing),
    ) {
        SourcesSectionLabel(
            text = stringResource(I18nRes.string.settings_add_source_from_link_section),
        )
        Row(
            modifier = Modifier.height(IntrinsicSize.Min),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(StepSpacing),
        ) {
            SourcesTextField(
                label = stringResource(I18nRes.string.settings_add_source_config_url_label),
                placeholder = "https://…",
                state = configLink,
                shape = groupedShape(0, 1),
                keyboardType = KeyboardType.Uri,
                isMonospace = true,
                modifier = Modifier.weight(1f),
            )
            SourcesPillButton(
                text = stringResource(I18nRes.string.settings_add_source_action_check),
                onClick = onCheckLink,
                isProminent = true,
                isEnabled = configLink.text.isNotBlank(),
                modifier = Modifier.fillMaxHeight(),
            )
        }
        upcoming.linkCheckError?.let { error ->
            SourcesNotice(text = error.asString(), color = SourcesWarningToneOnDark)
        }
        upcoming.linkedConfig?.let { config ->
            ServiceConfigRow(
                config = config,
                shape = groupedShape(0, 1),
                onClick = { onPickConfig(config) },
                showsUpdateRule = false,
            )
        }
        SourcesBodyNote(
            text = stringResource(I18nRes.string.settings_add_source_from_link_note),
        )
    }
}

@Composable
private fun ServiceTile(
    service: SourceService,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        onClick = onClick,
        enabled = service.isAvailable,
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLowest,
        modifier = modifier,
    ) {
        Column(
            modifier =
                Modifier.fillMaxWidth().padding(14.dp).graphicsLayer {
                    alpha = if (service.isAvailable) 1f else UNAVAILABLE_ALPHA
                    compositingStrategy = CompositingStrategy.ModulateAlpha
                },
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            ServiceTileTop(service = service)
            Text(
                text = service.displayName,
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = service.signInLabel.asString(),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
private fun ServiceTileTop(service: SourceService) {
    Row(verticalAlignment = Alignment.Top) {
        SourceGlyph(mark = service.mark, size = 40.dp)
        Spacer(modifier = Modifier.weight(1f))
        if (!service.isAvailable) {
            Text(
                text = stringResource(I18nRes.string.settings_add_source_badge_soon),
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
internal fun ReviewStep(config: ServiceConfigUi, modifier: Modifier = Modifier) {
    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(StepSpacing)) {
        ConfigIdentityCard(config = config)
        SourcesSectionLabel(
            text = stringResource(I18nRes.string.settings_add_source_review_reaches_section),
            modifier = Modifier.padding(top = SectionGap),
        )
        if (config.reaches.isEmpty()) {
            SourcesBodyNote(
                text = stringResource(I18nRes.string.settings_add_source_review_reaches_empty),
            )
        }
        config.reaches.forEachIndexed { index, reach ->
            SourcesSettingRow(title = reach, shape = groupedShape(index, config.reaches.size))
        }
        if (config.trust == SourceTrust.UNOFFICIAL) {
            SourcesNotice(
                text = stringResource(I18nRes.string.settings_add_source_review_unofficial_warning),
                color = SourcesWarningToneOnDark,
                modifier = Modifier.padding(top = StepSpacing),
            )
        } else {
            SourcesBodyNote(
                text = stringResource(I18nRes.string.settings_add_source_review_official_note),
                modifier = Modifier.padding(top = StepSpacing),
            )
        }
    }
}

@Composable
private fun ConfigIdentityCard(config: ServiceConfigUi) {
    Surface(
        shape = RoundedCornerShape(28.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLowest,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(
            modifier = Modifier.padding(16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            SourceGlyph(mark = SourceMark.SERVICE_CONFIG, size = 52.dp)
            SourceTitleBlock(
                name = config.name,
                trust = config.trust,
                kindLabel = config.summary,
                isLarge = true,
                modifier = Modifier.weight(1f),
            )
        }
    }
}

@Composable
internal fun AddressStep(
    form: AddSourceForm,
    policy: PlainHttpPolicy,
    modifier: Modifier = Modifier,
    serverType: ServerType = ServerType.OPENSUBSONIC,
    onUseDemo: (() -> Unit)? = null,
) {
    val availability = form.plainHttp(policy)
    val fieldCount = if (availability == PlainHttpAvailability.CAN_ALLOW) 2 else 1
    val portNoteRes =
        when (serverType) {
            ServerType.OPENSUBSONIC -> I18nRes.string.settings_add_source_address_port_note
            ServerType.JELLYFIN -> I18nRes.string.settings_add_source_address_port_note_jellyfin
            ServerType.PLEX -> I18nRes.string.settings_add_source_address_port_note_plex
        }
    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(StepSpacing)) {
        SourcesTextField(
            label = stringResource(I18nRes.string.settings_add_source_server_address_label),
            icon = TimbreIcons.Link,
            placeholder = "https://music.example.com",
            state = form.baseUrl,
            shape = groupedShape(0, fieldCount),
            keyboardType = KeyboardType.Uri,
            isMonospace = true,
        )
        when (availability) {
            PlainHttpAvailability.NOT_NEEDED -> Unit
            PlainHttpAvailability.CAN_ALLOW -> AllowPlainHttpRow(form = form)
            PlainHttpAvailability.BLOCKED_BY_POLICY ->
                SourcesNotice(
                    text = stringResource(I18nRes.string.settings_add_source_plain_http_blocked),
                    color = SourcesWarningToneOnDark,
                )
        }
        SourcesBodyNote(text = stringResource(portNoteRes))
        if (onUseDemo != null) {
            DemoPresetRow(serverType = serverType, onUseDemo = onUseDemo)
        }
    }
}

@Composable
private fun DemoPresetRow(serverType: ServerType, onUseDemo: () -> Unit) {
    val isJellyfin = serverType == ServerType.JELLYFIN
    val titleRes =
        if (isJellyfin) {
            I18nRes.string.settings_add_source_jellyfin_demo_title
        } else {
            I18nRes.string.settings_add_source_demo_title
        }
    val subtitleRes =
        if (isJellyfin) {
            I18nRes.string.settings_add_source_jellyfin_demo_subtitle
        } else {
            I18nRes.string.settings_add_source_demo_subtitle
        }
    val mark = if (isJellyfin) SourceMark.JELLYFIN else SourceMark.OPENSUBSONIC
    SourcesSettingRow(
        title = stringResource(titleRes),
        icon = mark.icon,
        subtitle = stringResource(subtitleRes),
        shape = groupedShape(0, 1),
        onClick = onUseDemo,
        modifier = Modifier.padding(top = StepSpacing),
    ) {
        SourcesPillButton(
            text = stringResource(I18nRes.string.settings_add_source_demo_action),
            onClick = onUseDemo,
            isProminent = true,
        )
    }
}

@Composable
private fun AllowPlainHttpRow(form: AddSourceForm) {
    Column(verticalArrangement = Arrangement.spacedBy(StepSpacing)) {
        SourcesSettingRow(
            title = stringResource(I18nRes.string.settings_plain_http_allow_title),
            icon = TimbreIcons.Lock,
            subtitle = stringResource(I18nRes.string.settings_plain_http_allow_subtitle),
            shape = groupedShape(1, 2),
            onClick = { form.isPlainHttpAllowed = !form.isPlainHttpAllowed },
        ) {
            SettingsMonochromeSwitch(isChecked = form.isPlainHttpAllowed, onCheckedChange = null)
        }
        if (!form.isPlainHttpAllowed) {
            SourcesNotice(
                text =
                    stringResource(I18nRes.string.settings_add_source_plain_http_required_notice),
                color = SourcesWarningToneOnDark,
            )
        }
    }
}
