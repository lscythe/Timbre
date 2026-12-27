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
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.foundation.text.input.setTextAndPlaceCursorAtEnd
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import dev.lscythe.app.timbre.core.designsystem.component.sheet.SheetCloseButton
import dev.lscythe.app.timbre.core.designsystem.component.sheet.TimbreBottomSheet
import dev.lscythe.app.timbre.core.designsystem.theme.LocalTimbreDarkTheme
import dev.lscythe.app.timbre.core.designsystem.theme.TimbreDarkColorScheme
import dev.lscythe.app.timbre.core.i18n.I18nRes
import dev.lscythe.app.timbre.core.i18n.asString
import dev.lscythe.app.timbre.core.i18n.common_action_back
import dev.lscythe.app.timbre.core.i18n.settings_add_source_action_add_sync
import dev.lscythe.app.timbre.core.i18n.settings_add_source_action_looks_right
import dev.lscythe.app.timbre.core.i18n.settings_add_source_action_next
import dev.lscythe.app.timbre.core.i18n.settings_add_source_action_save_sync
import dev.lscythe.app.timbre.core.i18n.settings_add_source_action_saving
import dev.lscythe.app.timbre.core.i18n.settings_add_source_title_address
import dev.lscythe.app.timbre.core.i18n.settings_add_source_title_review
import dev.lscythe.app.timbre.core.i18n.settings_add_source_title_service
import dev.lscythe.app.timbre.core.i18n.settings_add_source_title_sign_in
import dev.lscythe.app.timbre.core.model.PlainHttpAvailability
import dev.lscythe.app.timbre.core.model.PlainHttpPolicy
import dev.lscythe.app.timbre.core.model.plainHttpAvailability
import dev.lscythe.app.timbre.domain.server.ServerType
import dev.lscythe.app.timbre.feature.settings.hub.ServerEditorFormInput
import dev.lscythe.app.timbre.feature.settings.hub.ServerEditorUiState
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.stringResource

private val BackButtonCorner = 28.dp
private val FooterButtonHeight = 56.dp
private val BackButtonWidth = 104.dp

private val AddSourceSheetColors =
    TimbreDarkColorScheme.copy(
        background = Color(0xFF141414),
        surface = Color(0xFF141414),
        surfaceContainerLowest = Color(0xFF1F1F1F),
        surfaceContainerHigh = Color(0xFF2B2B2B),
    )

@Immutable
data class AddSourceSheetActions(
    val onDismiss: () -> Unit,
    val onTestConnection: (ServerEditorFormInput) -> Unit,
    val onSave: (ServerEditorFormInput) -> Unit,
    val onCheckConfigLink: (String) -> Unit,
    val onAddUpcomingSource: (AddSourceTarget, ServerEditorFormInput) -> Unit,
    val onStartBrowserSignIn: (AddSourceTarget) -> Unit,
)

internal object OpenSubsonicDemoPreset {
    const val DISPLAY_NAME = "Navidrome Demo"
    const val BASE_URL = "https://demo.navidrome.org"
    const val USERNAME = "demo"
    const val PASSWORD = "demo"
}

internal object JellyfinDemoPreset {
    const val DISPLAY_NAME = "Jellyfin Demo"
    const val BASE_URL = "https://demo.jellyfin.org/stable"
    const val USERNAME = "demo"
    const val PASSWORD = ""
}

@Stable
internal class AddSourceForm(editorState: ServerEditorUiState) {
    val displayName = TextFieldState(editorState.initialDisplayName)
    val baseUrl = TextFieldState(editorState.initialBaseUrl)
    val username = TextFieldState(editorState.initialUsername)
    val password = TextFieldState()
    val secret = TextFieldState()
    val configLink = TextFieldState()
    var isLegacyAuth by mutableStateOf(editorState.isInitialLegacyAuthEnabled)
    var isPlainHttpAllowed by mutableStateOf(false)

    fun plainHttp(policy: PlainHttpPolicy): PlainHttpAvailability =
        plainHttpAvailability(baseUrl.text.toString(), policy)

    fun canLeaveAddress(policy: PlainHttpPolicy): Boolean {
        val address = baseUrl.text.toString().trim()
        if (!address.contains("://") || address.substringAfter("://").isBlank()) return false
        return when (plainHttp(policy)) {
            PlainHttpAvailability.NOT_NEEDED -> true
            PlainHttpAvailability.CAN_ALLOW -> isPlainHttpAllowed
            PlainHttpAvailability.BLOCKED_BY_POLICY -> false
        }
    }

    fun prefillName() {
        if (displayName.text.isBlank()) {
            displayName.setTextAndPlaceCursorAtEnd(suggestedSourceName(baseUrl.text.toString()))
        }
    }

    fun applyOpenSubsonicDemo() {
        displayName.setTextAndPlaceCursorAtEnd(OpenSubsonicDemoPreset.DISPLAY_NAME)
        baseUrl.setTextAndPlaceCursorAtEnd(OpenSubsonicDemoPreset.BASE_URL)
        username.setTextAndPlaceCursorAtEnd(OpenSubsonicDemoPreset.USERNAME)
        password.setTextAndPlaceCursorAtEnd(OpenSubsonicDemoPreset.PASSWORD)
        isLegacyAuth = false
    }

    fun applyJellyfinDemo() {
        displayName.setTextAndPlaceCursorAtEnd(JellyfinDemoPreset.DISPLAY_NAME)
        baseUrl.setTextAndPlaceCursorAtEnd(JellyfinDemoPreset.BASE_URL)
        username.setTextAndPlaceCursorAtEnd(JellyfinDemoPreset.USERNAME)
        password.setTextAndPlaceCursorAtEnd(JellyfinDemoPreset.PASSWORD)
        isLegacyAuth = false
    }

    fun canFinish(
        kind: SignInKind,
        isEditing: Boolean,
        serverType: ServerType = ServerType.OPENSUBSONIC,
    ): Boolean =
        when (kind) {
            SignInKind.PASSWORD ->
                username.text.isNotBlank() &&
                    (isEditing || serverType == ServerType.JELLYFIN || password.text.isNotBlank())
            SignInKind.API_KEY,
            SignInKind.CLIENT_ID -> secret.text.isNotBlank()
            SignInKind.NONE,
            SignInKind.BROWSER,
            SignInKind.DEVICE_CODE -> true
        }

    fun toInput(serverType: ServerType = ServerType.OPENSUBSONIC): ServerEditorFormInput =
        ServerEditorFormInput(
            displayName = displayName.text.toString(),
            baseUrl = baseUrl.text.toString(),
            username = username.text.toString(),
            password = password.text.toString(),
            isLegacyAuthEnabled = isLegacyAuth,
            isPlainHttpConfirmed =
                isPlainHttpAllowed &&
                    plainHttp(PlainHttpPolicy.ANY_SERVER) != PlainHttpAvailability.NOT_NEEDED,
            serverType = serverType,
        )
}

internal val AddSourceTarget.signInKind: SignInKind
    get() =
        when (this) {
            is AddSourceTarget.Service -> service.signInKind
            is AddSourceTarget.Config -> config.signInKind
        }

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun AddSourceSheet(
    editorState: ServerEditorUiState,
    upcoming: UpcomingSourcesUiState,
    plainHttpPolicy: PlainHttpPolicy,
    actions: AddSourceSheetActions,
    modifier: Modifier = Modifier,
) {
    MaterialTheme(colorScheme = AddSourceSheetColors) {
        CompositionLocalProvider(LocalTimbreDarkTheme provides true) {
            TimbreBottomSheet(
                onDismissRequest = actions.onDismiss,
                containerColor = MaterialTheme.colorScheme.surface,
                contentColor = MaterialTheme.colorScheme.onSurface,
                shape = RectangleShape,
                modifier = modifier,
            ) {
                key(editorState.sessionId) {
                    AddSourceSheetContent(
                        editorState = editorState,
                        upcoming = upcoming,
                        plainHttpPolicy = plainHttpPolicy,
                        actions = actions,
                    )
                }
            }
        }
    }
}

@Composable
private fun AddSourceSheetContent(
    editorState: ServerEditorUiState,
    upcoming: UpcomingSourcesUiState,
    plainHttpPolicy: PlainHttpPolicy,
    actions: AddSourceSheetActions,
) {
    val form = remember { AddSourceForm(editorState) }
    var target by remember {
        mutableStateOf<AddSourceTarget>(
            AddSourceTarget.Service(initialServiceFor(editorState.serverType)),
        )
    }
    val selectedServerType = serverTypeFor(target)
    var step by rememberSaveable { mutableStateOf(initialStep(editorState)) }
    val steps = addSourceSteps(target is AddSourceTarget.Config, editorState.isEditMode)
    val previousStep = steps.getOrNull(steps.indexOf(step) - 1)
    val kind = target.signInKind

    Column(modifier = Modifier.fillMaxSize()) {
        AddSourceHeader(
            caption = stepCaption(step, steps).asString(),
            title = stringResource(stepTitleRes(step)),
            onCancel = actions.onDismiss,
        )
        AddSourceStepBody(
            step = step,
            form = form,
            target = target,
            serverType = selectedServerType,
            kind = kind,
            editorState = editorState,
            upcoming = upcoming,
            plainHttpPolicy = plainHttpPolicy,
            actions = actions,
            onSelectTarget = { nextTarget, nextStep ->
                target = nextTarget
                step = nextStep
            },
            onAdvanceStep = { nextStep -> step = nextStep },
            modifier =
                Modifier.weight(1f)
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 20.dp)
                    .padding(bottom = 16.dp),
        )
        val forward =
            form.forwardAction(
                step = step,
                kind = kind,
                editorState = editorState,
                policy = plainHttpPolicy,
                callbacks =
                    StepCallbacks(
                        serverType = selectedServerType,
                        onAdvance = { next -> step = next },
                        onFinish = {
                            val input = form.toInput(selectedServerType)
                            if (isDirectServerTarget(target)) {
                                actions.onSave(input)
                            } else {
                                actions.onAddUpcomingSource(target, input)
                            }
                        },
                    ),
            )
        if (forward != null) {
            AddSourceFooter(
                forward = forward,
                onBack = previousStep?.let { previous -> { step = previous } },
            )
        }
    }
}

@Composable
private fun AddSourceStepBody(
    step: AddSourceStep,
    form: AddSourceForm,
    target: AddSourceTarget,
    serverType: ServerType,
    kind: SignInKind,
    editorState: ServerEditorUiState,
    upcoming: UpcomingSourcesUiState,
    plainHttpPolicy: PlainHttpPolicy,
    actions: AddSourceSheetActions,
    onSelectTarget: (AddSourceTarget, AddSourceStep) -> Unit,
    onAdvanceStep: (AddSourceStep) -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(8.dp)) {
        when (step) {
            AddSourceStep.SERVICE ->
                ServiceStep(
                    upcoming = upcoming,
                    configLink = form.configLink,
                    onPickService = { service ->
                        onSelectTarget(AddSourceTarget.Service(service), AddSourceStep.ADDRESS)
                    },
                    onPickConfig = { config ->
                        onSelectTarget(AddSourceTarget.Config(config), AddSourceStep.REVIEW)
                    },
                    onCheckLink = { actions.onCheckConfigLink(form.configLink.text.toString()) },
                )
            AddSourceStep.REVIEW ->
                (target as? AddSourceTarget.Config)?.let { config -> ReviewStep(config.config) }
            AddSourceStep.ADDRESS ->
                AddressStep(
                    form = form,
                    policy = plainHttpPolicy,
                    serverType = serverType,
                    onUseDemo =
                        if (
                            !editorState.isEditMode &&
                                (serverType == ServerType.OPENSUBSONIC ||
                                    serverType == ServerType.JELLYFIN)
                        ) {
                            {
                                if (serverType == ServerType.JELLYFIN) {
                                    form.applyJellyfinDemo()
                                } else {
                                    form.applyOpenSubsonicDemo()
                                }
                                onAdvanceStep(AddSourceStep.SIGN_IN)
                            }
                        } else {
                            null
                        },
                )
            AddSourceStep.SIGN_IN ->
                SignInStep(
                    form = form,
                    kind = kind,
                    serverType = serverType,
                    editorState = editorState,
                    onTest = { actions.onTestConnection(form.toInput(serverType)) },
                    onStartBrowserSignIn = { actions.onStartBrowserSignIn(target) },
                )
        }
    }
}

private fun initialServiceFor(serverType: ServerType): SourceService =
    when (serverType) {
        ServerType.OPENSUBSONIC -> SourceService.OPENSUBSONIC
        ServerType.JELLYFIN -> SourceService.JELLYFIN
        ServerType.PLEX -> SourceService.PLEX
    }

private fun serverTypeFor(target: AddSourceTarget): ServerType =
    when (target) {
        is AddSourceTarget.Service ->
            when (target.service) {
                SourceService.OPENSUBSONIC -> ServerType.OPENSUBSONIC
                SourceService.JELLYFIN -> ServerType.JELLYFIN
                SourceService.PLEX -> ServerType.PLEX
            }
        is AddSourceTarget.Config -> ServerType.OPENSUBSONIC
    }

private fun isDirectServerTarget(target: AddSourceTarget): Boolean =
    target == AddSourceTarget.Service(SourceService.OPENSUBSONIC) ||
        target == AddSourceTarget.Service(SourceService.JELLYFIN) ||
        target == AddSourceTarget.Service(SourceService.PLEX)

@Immutable
private data class ForwardAction(
    val labelRes: StringResource,
    val isEnabled: Boolean,
    val onClick: () -> Unit,
)

private class StepCallbacks(
    val serverType: ServerType,
    val onAdvance: (AddSourceStep) -> Unit,
    val onFinish: () -> Unit,
)

private fun AddSourceForm.forwardAction(
    step: AddSourceStep,
    kind: SignInKind,
    editorState: ServerEditorUiState,
    policy: PlainHttpPolicy,
    callbacks: StepCallbacks,
): ForwardAction? =
    when (step) {
        AddSourceStep.SERVICE -> null
        AddSourceStep.REVIEW ->
            ForwardAction(
                labelRes = I18nRes.string.settings_add_source_action_looks_right,
                isEnabled = true,
            ) {
                callbacks.onAdvance(AddSourceStep.ADDRESS)
            }
        AddSourceStep.ADDRESS ->
            ForwardAction(
                labelRes = I18nRes.string.settings_add_source_action_next,
                isEnabled = canLeaveAddress(policy),
            ) {
                prefillName()
                callbacks.onAdvance(AddSourceStep.SIGN_IN)
            }
        AddSourceStep.SIGN_IN ->
            ForwardAction(
                labelRes =
                    when {
                        editorState.isSaving -> I18nRes.string.settings_add_source_action_saving
                        editorState.isEditMode ->
                            I18nRes.string.settings_add_source_action_save_sync
                        else -> I18nRes.string.settings_add_source_action_add_sync
                    },
                isEnabled =
                    canFinish(kind, editorState.isEditMode, callbacks.serverType) &&
                        !editorState.isSaving,
                onClick = callbacks.onFinish,
            )
    }

private fun initialStep(editorState: ServerEditorUiState): AddSourceStep =
    when {
        !editorState.isEditMode -> AddSourceStep.SERVICE
        editorState.startStep == AddSourceStep.SIGN_IN -> AddSourceStep.SIGN_IN
        else -> AddSourceStep.ADDRESS
    }

private fun stepTitleRes(step: AddSourceStep): StringResource =
    when (step) {
        AddSourceStep.SERVICE -> I18nRes.string.settings_add_source_title_service
        AddSourceStep.REVIEW -> I18nRes.string.settings_add_source_title_review
        AddSourceStep.ADDRESS -> I18nRes.string.settings_add_source_title_address
        AddSourceStep.SIGN_IN -> I18nRes.string.settings_add_source_title_sign_in
    }

@Composable
private fun AddSourceHeader(caption: String, title: String, onCancel: () -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(start = 24.dp, end = 20.dp, bottom = 16.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(
                text = caption,
                style =
                    MaterialTheme.typography.labelSmall.copy(
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 1.5.sp,
                    ),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Text(
                text = title,
                style = MaterialTheme.typography.displaySmall,
                color = MaterialTheme.colorScheme.onSurface,
            )
        }
        SheetCloseButton(onClick = onCancel)
    }
}

@Composable
private fun AddSourceFooter(forward: ForwardAction, onBack: (() -> Unit)?) {
    val colorScheme = MaterialTheme.colorScheme
    Row(
        modifier =
            Modifier.fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 20.dp, vertical = 12.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        if (onBack != null) {
            Surface(
                onClick = onBack,
                shape = RoundedCornerShape(BackButtonCorner),
                color = colorScheme.surfaceContainerLowest,
                contentColor = colorScheme.onSurface,
                modifier = Modifier.size(width = BackButtonWidth, height = FooterButtonHeight),
            ) {
                FooterLabel(text = stringResource(I18nRes.string.common_action_back).uppercase())
            }
        }
        Surface(
            onClick = forward.onClick,
            enabled = forward.isEnabled,
            shape = RoundedCornerShape(16.dp),
            color =
                if (forward.isEnabled) {
                    colorScheme.inverseSurface
                } else {
                    colorScheme.surfaceContainerHigh
                },
            contentColor =
                if (forward.isEnabled) {
                    colorScheme.inverseOnSurface
                } else {
                    colorScheme.onSurface.copy(alpha = DISABLED_ALPHA)
                },
            modifier = Modifier.weight(1f).height(FooterButtonHeight),
        ) {
            FooterLabel(text = stringResource(forward.labelRes))
        }
    }
}

@Composable
private fun FooterLabel(text: String) {
    Box(contentAlignment = Alignment.Center) {
        Text(
            text = text,
            style =
                MaterialTheme.typography.labelMedium.copy(
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 1.sp,
                ),
            maxLines = 1,
        )
    }
}
