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

package dev.lscythe.app.timbre.feature.search

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import dev.lscythe.app.timbre.core.i18n.I18nRes
import dev.lscythe.app.timbre.core.i18n.search_title
import dev.lscythe.app.timbre.core.navigation.SharedTransitionHost
import dev.lscythe.app.timbre.core.ui.performance.TrackScrollJank
import dev.lscythe.app.timbre.feature.search.sections.SearchBrowseSection
import dev.lscythe.app.timbre.feature.search.sections.SearchCategoryChips
import dev.lscythe.app.timbre.feature.search.sections.SearchEmptyContent
import dev.lscythe.app.timbre.feature.search.sections.SearchHorizontalPadding
import dev.lscythe.app.timbre.feature.search.sections.SearchIdleContent
import dev.lscythe.app.timbre.feature.search.sections.SearchLabelInset
import dev.lscythe.app.timbre.feature.search.sections.SearchLoadingContent
import dev.lscythe.app.timbre.feature.search.sections.SearchSectionSpacing
import dev.lscythe.app.timbre.feature.search.sections.SearchSuggestionsContent
import dev.lscythe.app.timbre.feature.search.sections.SearchTopBar
import dev.lscythe.app.timbre.feature.search.sections.rememberRiseIn
import dev.lscythe.app.timbre.feature.search.sections.searchResultsItems
import org.jetbrains.compose.resources.stringResource

private const val PHASE_ENTER_MS = 150
private const val PHASE_ENTER_DELAY_MS = 60
private const val PHASE_EXIT_MS = 80
private val BottomScrollClearance = 120.dp

/** Dumb stateless Search screen rendering all five search phases. */
@Composable
fun SearchScreen(
    uiState: SearchUiState,
    snackbarHostState: SnackbarHostState,
    actions: SearchScreenActions,
    modifier: Modifier = Modifier,
    sharedTransitionHost: SharedTransitionHost? = null,
) {
    Surface(
        color = MaterialTheme.colorScheme.background,
        modifier = modifier.fillMaxSize(),
    ) {
        Box(modifier = Modifier.fillMaxSize().statusBarsPadding().imePadding()) {
            SearchBodyColumn(
                uiState = uiState,
                actions = actions,
                sharedTransitionHost = sharedTransitionHost,
            )
            SnackbarHost(
                hostState = snackbarHostState,
                modifier =
                    Modifier.align(Alignment.BottomCenter)
                        .navigationBarsPadding()
                        .padding(bottom = 16.dp),
            )
        }
    }
}

@Composable
private fun SearchBodyColumn(
    uiState: SearchUiState,
    actions: SearchScreenActions,
    sharedTransitionHost: SharedTransitionHost?,
) {
    Column(modifier = Modifier.fillMaxSize()) {
        SearchTopBar(
            query = uiState.query,
            onBackClick = actions.onBackClick,
            onQueryChange = actions.onQueryChange,
            onClearClick = actions.onClearQuery,
            onSubmit = actions.onSubmitSearch,
            onVoiceClick = actions.onVoiceClick,
            sharedTransitionHost = sharedTransitionHost,
        )
        SearchFixedHeader(uiState = uiState, actions = actions)
        AnimatedContent(
            targetState = uiState.phase,
            transitionSpec = {
                fadeIn(
                    tween(
                        durationMillis = PHASE_ENTER_MS,
                        delayMillis = PHASE_ENTER_DELAY_MS,
                        easing = FastOutSlowInEasing,
                    ),
                ) togetherWith
                    fadeOut(tween(durationMillis = PHASE_EXIT_MS, easing = FastOutSlowInEasing))
            },
            label = "search_phase",
            modifier = Modifier.weight(1f),
        ) { phase ->
            SearchPhaseContent(phase = phase, uiState = uiState, actions = actions)
        }
    }
}

@Composable
private fun SearchFixedHeader(
    uiState: SearchUiState,
    actions: SearchScreenActions,
) {
    when (uiState.phase) {
        SearchPhase.IDLE ->
            Text(
                text = stringResource(I18nRes.string.search_title),
                style =
                    MaterialTheme.typography.displayMedium.copy(
                        fontSize = 30.sp,
                        lineHeight = 32.sp,
                    ),
                color = MaterialTheme.colorScheme.onBackground,
                modifier =
                    Modifier.padding(
                        horizontal = SearchHorizontalPadding + SearchLabelInset,
                        vertical = 8.dp,
                    ),
            )
        SearchPhase.RESULTS ->
            SearchCategoryChips(
                selected = uiState.selectedCategory,
                counts = uiState.counts,
                onSelectCategory = actions.onSelectCategory,
            )
        SearchPhase.SUGGESTING,
        SearchPhase.LOADING,
        SearchPhase.EMPTY_RESULTS -> Unit
    }
}

@Composable
private fun SearchPhaseContent(
    phase: SearchPhase,
    uiState: SearchUiState,
    actions: SearchScreenActions,
) {
    val listState = rememberLazyListState()
    TrackScrollJank(scrollableState = listState, stateName = "search_${phase.name.lowercase()}")
    LazyColumn(
        state = listState,
        contentPadding = PaddingValues(top = 8.dp, bottom = BottomScrollClearance),
        verticalArrangement = Arrangement.Top,
        modifier = Modifier.fillMaxSize(),
    ) {
        when (phase) {
            SearchPhase.IDLE -> {
                item(key = "search_idle", contentType = "search_idle") {
                    Column(verticalArrangement = Arrangement.spacedBy(SearchSectionSpacing)) {
                        SearchIdleContent(
                            recentQueries = uiState.recentQueries,
                            smartChips = uiState.smartChips,
                            onRecentQueryClick = actions.onRecentQueryClick,
                            onRemoveRecentQuery = actions.onRemoveRecentQuery,
                            onClearRecentQueries = actions.onClearRecentQueries,
                            onSmartChipClick = actions.onSmartChipClick,
                        )
                        SearchBrowseSection(
                            onBrowseMoodClick = actions.onBrowseMoodClick,
                            onGenreMapClick = actions.onGenreMapClick,
                            onRadioByCityClick = actions.onRadioByCityClick,
                            modifier = rememberRiseIn(2),
                        )
                    }
                }
            }
            SearchPhase.SUGGESTING -> {
                item(key = "search_suggesting", contentType = "search_suggesting") {
                    SearchSuggestionsContent(
                        query = uiState.query,
                        suggestions = uiState.suggestions,
                        instantMatches = uiState.instantMatches,
                        onSuggestionChipClick = actions.onSuggestionChipClick,
                        onInstantMatchClick = actions.onInstantMatchClick,
                        onSeeAllResultsClick = { actions.onSubmitSearch(uiState.query) },
                    )
                }
            }
            SearchPhase.LOADING -> {
                item(key = "search_loading", contentType = "search_loading") {
                    SearchLoadingContent(sourceStatuses = uiState.sourceStatuses)
                }
            }
            SearchPhase.RESULTS -> {
                searchResultsItems(uiState = uiState, actions = actions)
            }
            SearchPhase.EMPTY_RESULTS -> {
                item(key = "search_empty", contentType = "search_empty") {
                    SearchEmptyContent(
                        query = uiState.submittedQuery,
                        activeSourceCount = uiState.activeSourceCount,
                        offlineSources = uiState.offlineSources,
                        didYouMean = uiState.didYouMean,
                        onDidYouMeanClick = actions.onDidYouMeanClick,
                        onSearchInvidiousClick = actions.onSearchInvidiousClick,
                        onSearchRadioClick = actions.onSearchRadioClick,
                        onRescanMusicClick = actions.onRescanMusicClick,
                    )
                }
            }
        }
        item(key = "search_bottom_spacer", contentType = "spacer") {
            Spacer(modifier = Modifier.height(12.dp))
        }
    }
}
