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

import androidx.compose.runtime.snapshots.Snapshot
import arrow.core.Either
import arrow.core.left
import arrow.core.right
import dev.lscythe.app.timbre.core.common.AppDispatchers
import dev.lscythe.app.timbre.core.common.AppError
import dev.lscythe.app.timbre.core.i18n.UiText
import dev.lscythe.app.timbre.core.model.LyricsSettings
import dev.lscythe.app.timbre.core.model.LyricsSource
import dev.lscythe.app.timbre.domain.lyrics.LyricsSettingsRepository
import io.kotest.core.spec.style.BehaviorSpec
import io.kotest.matchers.collections.shouldContainExactly
import io.kotest.matchers.shouldBe
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest

private val PlayStoreSources = setOf(LyricsSource.OWN, LyricsSource.UNISON, LyricsSource.LRCLIB)

class LyricsSettingsViewModelTest :
    BehaviorSpec({
        Given("the lyrics settings") {
            When("they open with lookup never asked") {
                Then("online sources wait for lookup and the first usable one is the default") {
                    runTest {
                        val harness =
                            harness(
                                LyricsSettings(
                                    sourceOrder = listOf(LyricsSource.LRCLIB, LyricsSource.OWN),
                                ),
                            )
                        harness.repository.savedSongs.value = 3
                        harness.settle()

                        val state = harness.viewModel.uiState.value
                        state.isOnlineLookupEnabled shouldBe false
                        state.savedSongCount shouldBe 3
                        state.rows shouldContainExactly
                            listOf(
                                sourceRow(LyricsSource.LRCLIB, isLookupOff = true),
                                sourceRow(LyricsSource.OWN, isDefault = true),
                                sourceRow(LyricsSource.UNISON, isLookupOff = true),
                            )
                    }
                }
            }

            When("lookup is on and the top source is switched off") {
                Then("the next switched on source is the default") {
                    runTest {
                        val harness =
                            harness(
                                LyricsSettings(
                                    isOnlineLookupEnabled = true,
                                    disabledSources = setOf(LyricsSource.OWN),
                                ),
                            )

                        harness.viewModel.uiState.value.rows shouldContainExactly
                            listOf(
                                sourceRow(LyricsSource.OWN, isEnabled = false),
                                sourceRow(LyricsSource.UNISON, isDefault = true),
                                sourceRow(LyricsSource.LRCLIB),
                            )
                    }
                }
            }

            When("a source is moved to the top") {
                Then("the order is saved, keeping the sources this build lacks") {
                    runTest {
                        val harness = harness()

                        harness.viewModel.onMoveSource(LyricsSource.LRCLIB, 0)
                        harness.settle()

                        harness.repository.settings.value.sourceOrder shouldContainExactly
                            listOf(
                                LyricsSource.LRCLIB,
                                LyricsSource.OWN,
                                LyricsSource.UNISON,
                                LyricsSource.BETTER_LYRICS,
                            )
                        harness.viewModel.uiState.value.rows.first().source shouldBe
                            LyricsSource.LRCLIB
                    }
                }
            }

            When("switches are changed and saved lyrics cleared") {
                Then("each reaches the repository") {
                    runTest {
                        val harness = harness()
                        harness.repository.savedSongs.value = 2

                        harness.viewModel.onSetOnlineLookup(true)
                        harness.viewModel.onSetSourceEnabled(LyricsSource.UNISON, false)
                        harness.viewModel.onClearSaved()
                        harness.settle()

                        val state = harness.viewModel.uiState.value
                        state.isOnlineLookupEnabled shouldBe true
                        state.rows[1].isEnabled shouldBe false
                        state.savedSongCount shouldBe 0
                        harness.messages shouldContainExactly emptyList()
                    }
                }
            }

            When("saving fails") {
                Then("it shows why") {
                    runTest {
                        val harness = harness()
                        harness.repository.failure = AppError.Storage.DatabaseFailure("disk full")

                        harness.viewModel.onClearSaved()
                        harness.settle()

                        harness.messages shouldContainExactly listOf(UiText.Dynamic("disk full"))
                    }
                }
            }
        }
    })

private fun sourceRow(
    source: LyricsSource,
    isEnabled: Boolean = true,
    isDefault: Boolean = false,
    isLookupOff: Boolean = false,
) = LyricsSourcePrefUi(source, isEnabled, isDefault, isLookupOff)

private class FakeLyricsSettingsRepository(settings: LyricsSettings) : LyricsSettingsRepository {
    override val availableSources: Set<LyricsSource> = PlayStoreSources
    val settings = MutableStateFlow(settings)
    val savedSongs = MutableStateFlow(0)
    var failure: AppError? = null

    override fun observeSettings(): Flow<LyricsSettings> = settings

    override fun observeSavedSongCount(): Flow<Int> = savedSongs

    override suspend fun setOnlineLookupEnabled(isEnabled: Boolean) = write {
        settings.value = settings.value.copy(isOnlineLookupEnabled = isEnabled)
    }

    override suspend fun setSourceEnabled(source: LyricsSource, isEnabled: Boolean) = write {
        val disabled = settings.value.disabledSources
        settings.value =
            settings.value.copy(
                disabledSources = if (isEnabled) disabled - source else disabled + source,
            )
    }

    override suspend fun setSourceOrder(order: List<LyricsSource>) = write {
        settings.value = settings.value.copy(sourceOrder = order)
    }

    override suspend fun clearSavedLyrics() = write { savedSongs.value = 0 }

    private fun write(change: () -> Unit): Either<AppError, Unit> =
        failure?.left() ?: change().right()
}

@OptIn(ExperimentalCoroutinesApi::class)
private class Harness(
    private val testScope: TestScope,
    val repository: FakeLyricsSettingsRepository,
    val viewModel: LyricsSettingsViewModel,
    val messages: List<UiText>,
) {
    fun settle() {
        repeat(20) {
            Snapshot.sendApplyNotifications()
            testScope.runCurrent()
        }
    }
}

private fun TestScope.harness(settings: LyricsSettings = LyricsSettings()): Harness {
    val dispatcher = StandardTestDispatcher(testScheduler)
    val dispatchers =
        object : AppDispatchers {
            override val main: CoroutineDispatcher = dispatcher
            override val io: CoroutineDispatcher = dispatcher
            override val default: CoroutineDispatcher = dispatcher
        }
    val repository = FakeLyricsSettingsRepository(settings)
    val viewModel = LyricsSettingsViewModel(repository, dispatchers, backgroundScope)
    val messages = mutableListOf<UiText>()
    backgroundScope.launch(dispatcher) { viewModel.messages.collect { messages += it } }
    return Harness(this, repository, viewModel, messages).also(Harness::settle)
}
