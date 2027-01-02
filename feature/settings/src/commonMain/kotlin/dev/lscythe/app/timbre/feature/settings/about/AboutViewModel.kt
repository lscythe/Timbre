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

package dev.lscythe.app.timbre.feature.settings.about

import androidx.compose.runtime.State
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dev.lscythe.app.timbre.core.common.AppDispatchers
import dev.lscythe.app.timbre.core.common.BuildCapabilities
import dev.lscythe.app.timbre.core.common.DistributionChannel
import dev.lscythe.app.timbre.core.i18n.I18nRes
import dev.lscythe.app.timbre.core.i18n.UiText
import dev.lscythe.app.timbre.core.i18n.settings_about_snackbar_support_coming_soon
import dev.lscythe.app.timbre.core.i18n.settings_about_snackbar_translate_coming_soon
import dev.lscythe.app.timbre.core.i18n.settings_about_snackbar_up_to_date
import dev.lscythe.app.timbre.core.i18n.settings_about_snackbar_update_available
import dev.lscythe.app.timbre.core.i18n.settings_about_snackbar_update_failed
import dev.lscythe.app.timbre.core.resources.Res
import dev.lscythe.app.timbre.core.ui.state.EffectChannel
import dev.lscythe.app.timbre.core.ui.state.launchUiStateTransform
import dev.lscythe.app.timbre.domain.server.AppReleaseRepository
import dev.lscythe.app.timbre.domain.server.UpdateCheckResult
import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.ContributesIntoMap
import dev.zacsweers.metro.Inject
import dev.zacsweers.metrox.viewmodel.ViewModelKey
import kotlinx.collections.immutable.ImmutableList
import kotlinx.collections.immutable.persistentListOf
import kotlinx.collections.immutable.toImmutableList
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.launch

@ContributesIntoMap(AppScope::class)
@ViewModelKey
class AboutViewModel
internal constructor(
    private val buildCapabilities: BuildCapabilities,
    private val appReleaseRepository: AppReleaseRepository,
    private val dispatchers: AppDispatchers,
    private val librariesJsonLoader: suspend () -> String = ::loadBundledLibrariesJson,
    private val licenseTextLoader: suspend () -> String = ::loadBundledLicenseText,
    scope: CoroutineScope? = null,
) : ViewModel() {

    private val activeScope: CoroutineScope = scope ?: viewModelScope
    private val isUpdateCheckVisible =
        buildCapabilities.distribution == DistributionChannel.FOSS ||
            buildCapabilities.distribution == DistributionChannel.DESKTOP
    private val dataSources = activeDataSources(buildCapabilities.isFoss)
    private val updateStateFlow = MutableStateFlow<UpdateCheckUiState>(UpdateCheckUiState.Idle)
    private val categoryStateFlow = MutableStateFlow(LibraryCategory.ALL)
    private val librariesStateFlow =
        MutableStateFlow<List<AboutLibraryItem>>(staticAssetLibraries())
    private val releasesStateFlow =
        MutableStateFlow<ImmutableList<AboutReleaseUi>>(persistentListOf())
    private val changelogLoadingFlow = MutableStateFlow(false)
    private val hasChangelogErrorFlow = MutableStateFlow(false)
    private val licenseTextFlow = MutableStateFlow("")
    private val effectChannel = EffectChannel<AboutEffect>()

    val effects: Flow<AboutEffect> = effectChannel.effects

    val uiState: State<AboutUiState> =
        launchUiStateTransform(
            scope = activeScope,
            dispatchers = dispatchers,
            initialValue =
                AboutUiState(
                    appVersion = buildCapabilities.appVersion,
                    appBuild = buildCapabilities.appBuild,
                    isUpdateCheckVisible = isUpdateCheckVisible,
                    isCrashReportingEnabled = buildCapabilities.isCrashReportingSupported,
                    allLibraries = librariesStateFlow.value.toImmutableList(),
                    visibleLibraries = librariesStateFlow.value.toImmutableList(),
                    dataSources = dataSources,
                ),
        ) {
            val updateState by updateStateFlow.collectAsState()
            val selectedCategory by categoryStateFlow.collectAsState()
            val allLibraries by librariesStateFlow.collectAsState()
            val releases by releasesStateFlow.collectAsState()
            val isChangelogLoading by changelogLoadingFlow.collectAsState()
            val hasChangelogError by hasChangelogErrorFlow.collectAsState()
            val licenseText by licenseTextFlow.collectAsState()

            AboutUiState(
                appVersion = buildCapabilities.appVersion,
                appBuild = buildCapabilities.appBuild,
                isUpdateCheckVisible = isUpdateCheckVisible,
                isCrashReportingEnabled = buildCapabilities.isCrashReportingSupported,
                updateState = updateState,
                selectedCategory = selectedCategory,
                allLibraries = allLibraries.toImmutableList(),
                visibleLibraries = filterLibraries(allLibraries, selectedCategory),
                isChangelogLoading = isChangelogLoading,
                hasChangelogError = hasChangelogError,
                releases = releases,
                licenseText = licenseText,
                dataSources = dataSources,
            )
        }

    init {
        loadBundledMetadata()
    }

    @Inject
    constructor(
        buildCapabilities: BuildCapabilities,
        appReleaseRepository: AppReleaseRepository,
        dispatchers: AppDispatchers,
    ) : this(
        buildCapabilities = buildCapabilities,
        appReleaseRepository = appReleaseRepository,
        dispatchers = dispatchers,
        librariesJsonLoader = ::loadBundledLibrariesJson,
        licenseTextLoader = ::loadBundledLicenseText,
        scope = null,
    )

    fun onSelectLibraryCategory(category: LibraryCategory) {
        categoryStateFlow.value = category
    }

    fun onCheckForUpdates() {
        if (updateStateFlow.value is UpdateCheckUiState.Checking) return
        updateStateFlow.value = UpdateCheckUiState.Checking
        activeScope.launch(dispatchers.io) {
            appReleaseRepository
                .checkForUpdate(buildCapabilities.appVersion)
                .fold(
                    ifLeft = {
                        updateStateFlow.value = UpdateCheckUiState.Failed
                        sendMessage(
                            UiText.Resource(I18nRes.string.settings_about_snackbar_update_failed),
                        )
                    },
                    ifRight = { result ->
                        when (result) {
                            UpdateCheckResult.UpToDate -> {
                                updateStateFlow.value = UpdateCheckUiState.UpToDate
                                sendMessage(
                                    UiText.Resource(
                                        I18nRes.string.settings_about_snackbar_up_to_date,
                                    ),
                                )
                            }
                            is UpdateCheckResult.UpdateAvailable -> {
                                val releaseUi = result.release.toUi()
                                updateStateFlow.value =
                                    UpdateCheckUiState.UpdateAvailable(releaseUi)
                                sendMessage(
                                    UiText.Resource(
                                        I18nRes.string.settings_about_snackbar_update_available,
                                        releaseUi.tagName,
                                    ),
                                )
                            }
                        }
                    },
                )
        }
    }

    fun onLoadChangelog(forceRefresh: Boolean = false) {
        if (changelogLoadingFlow.value) return
        if (!forceRefresh && releasesStateFlow.value.isNotEmpty()) return
        changelogLoadingFlow.value = true
        hasChangelogErrorFlow.value = false
        activeScope.launch(dispatchers.io) {
            appReleaseRepository
                .fetchReleases()
                .fold(
                    ifLeft = {
                        hasChangelogErrorFlow.value = true
                        changelogLoadingFlow.value = false
                    },
                    ifRight = { releases ->
                        releasesStateFlow.value = releases.map { it.toUi() }.toImmutableList()
                        hasChangelogErrorFlow.value = false
                        changelogLoadingFlow.value = false
                    },
                )
        }
    }

    fun onOpenUrl(url: String) {
        if (url.isNotBlank()) {
            activeScope.launch(dispatchers.default) {
                effectChannel.send(AboutEffect.OpenUrl(url))
            }
        }
    }

    fun onHelpTranslate() {
        sendMessage(UiText.Resource(I18nRes.string.settings_about_snackbar_translate_coming_soon))
    }

    fun onSupportProject() {
        sendMessage(UiText.Resource(I18nRes.string.settings_about_snackbar_support_coming_soon))
    }

    private fun loadBundledMetadata() {
        activeScope.launch(dispatchers.io) {
            val codeLibraries =
                try {
                    parseAboutLibrariesJson(librariesJsonLoader())
                } catch (cancellation: CancellationException) {
                    throw cancellation
                } catch (_: Exception) {
                    emptyList()
                }
            librariesStateFlow.value = codeLibraries + staticAssetLibraries()
            licenseTextFlow.value =
                try {
                    licenseTextLoader()
                } catch (cancellation: CancellationException) {
                    throw cancellation
                } catch (_: Exception) {
                    ""
                }
        }
    }

    private fun sendMessage(message: UiText) {
        activeScope.launch(dispatchers.default) {
            effectChannel.send(AboutEffect.ShowMessage(message))
        }
    }
}

private suspend fun loadBundledLibrariesJson(): String =
    Res.readBytes("files/aboutlibraries.json").decodeToString()

private suspend fun loadBundledLicenseText(): String =
    Res.readBytes("files/gpl_3_0.txt").decodeToString()
