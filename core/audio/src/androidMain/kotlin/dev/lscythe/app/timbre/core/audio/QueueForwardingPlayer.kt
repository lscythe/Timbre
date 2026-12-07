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

package dev.lscythe.app.timbre.core.audio

import androidx.annotation.OptIn
import androidx.media3.common.ForwardingSimpleBasePlayer
import androidx.media3.common.Player
import androidx.media3.common.util.UnstableApi
import com.google.common.util.concurrent.Futures
import com.google.common.util.concurrent.ListenableFuture
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.asSharedFlow

internal object SessionSkipRequests {
    private val requestFlow = MutableSharedFlow<SkipDirection>(extraBufferCapacity = 8)
    val requests: Flow<SkipDirection> = requestFlow.asSharedFlow()

    fun request(direction: SkipDirection) {
        requestFlow.tryEmit(direction)
    }
}

@OptIn(UnstableApi::class)
internal class QueueForwardingPlayer(player: Player) : ForwardingSimpleBasePlayer(player) {
    override fun getState(): State {
        val state = super.getState()
        return state
            .buildUpon()
            .setAvailableCommands(
                state.availableCommands.buildUpon().addAll(QUEUE_SKIP_COMMANDS).build(),
            )
            .build()
    }

    override fun handleSeek(
        mediaItemIndex: Int,
        positionMs: Long,
        seekCommand: Int,
    ): ListenableFuture<*> {
        val direction =
            when (seekCommand) {
                COMMAND_SEEK_TO_NEXT,
                COMMAND_SEEK_TO_NEXT_MEDIA_ITEM -> SkipDirection.NEXT
                COMMAND_SEEK_TO_PREVIOUS,
                COMMAND_SEEK_TO_PREVIOUS_MEDIA_ITEM -> SkipDirection.PREVIOUS
                else -> return super.handleSeek(mediaItemIndex, positionMs, seekCommand)
            }
        SessionSkipRequests.request(direction)
        return Futures.immediateVoidFuture()
    }

    private companion object {
        val QUEUE_SKIP_COMMANDS: Player.Commands =
            Player.Commands.Builder()
                .addAll(
                    COMMAND_SEEK_TO_NEXT,
                    COMMAND_SEEK_TO_NEXT_MEDIA_ITEM,
                    COMMAND_SEEK_TO_PREVIOUS,
                    COMMAND_SEEK_TO_PREVIOUS_MEDIA_ITEM,
                )
                .build()
    }
}
