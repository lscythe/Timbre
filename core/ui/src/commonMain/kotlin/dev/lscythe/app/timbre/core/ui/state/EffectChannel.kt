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

package dev.lscythe.app.timbre.core.ui.state

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.receiveAsFlow

/**
 * Buffered one-shot event channel for ViewModel-to-UI side effects such as snackbars or navigation
 * prompts.
 */
class EffectChannel<E> {
    private val channel = Channel<E>(Channel.BUFFERED)

    val effects: Flow<E> = channel.receiveAsFlow()

    fun send(effect: E) {
        channel.trySend(effect)
    }
}

/** Collects one-shot [effects] in composition, invoking the latest [onEffect] callback. */
@Composable
fun <E> CollectEffects(effects: Flow<E>, onEffect: (E) -> Unit) {
    val latestOnEffect by rememberUpdatedState(onEffect)
    LaunchedEffect(effects) { effects.collect { effect -> latestOnEffect(effect) } }
}
