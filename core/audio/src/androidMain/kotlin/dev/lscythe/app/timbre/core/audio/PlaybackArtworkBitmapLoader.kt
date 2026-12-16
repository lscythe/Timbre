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

import android.graphics.Bitmap
import android.net.Uri
import androidx.annotation.OptIn as AndroidxOptIn
import androidx.core.net.toUri
import androidx.media3.common.MediaMetadata
import androidx.media3.common.util.BitmapLoader
import androidx.media3.common.util.UnstableApi
import arrow.core.Either
import com.google.common.util.concurrent.ListenableFuture
import com.google.common.util.concurrent.SettableFuture
import java.io.IOException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch

fun interface PlaybackArtworkResolver {
    suspend fun resolve(artworkUri: String): String?

    interface Provider {
        val playbackArtworkResolver: PlaybackArtworkResolver
    }
}

@AndroidxOptIn(UnstableApi::class)
internal class PlaybackArtworkBitmapLoader(
    private val delegate: BitmapLoader,
    private val resolver: PlaybackArtworkResolver,
    private val scope: CoroutineScope,
) : BitmapLoader by delegate {
    override fun loadBitmapFromMetadata(metadata: MediaMetadata): ListenableFuture<Bitmap>? {
        metadata.artworkData?.let { data ->
            return decodeBitmap(data)
        }
        return metadata.artworkUri?.let(::loadBitmap)
    }

    override fun loadBitmap(uri: Uri): ListenableFuture<Bitmap> {
        if (uri.scheme?.lowercase() in DirectSchemes) {
            return delegate.loadBitmap(uri)
        }
        val result = SettableFuture.create<Bitmap>()
        val loadJob =
            scope.launch {
                val resolvedUrl = Either.catch { resolver.resolve(uri.toString()) }.getOrNull()
                if (resolvedUrl == null) {
                    result.setException(IOException("Artwork is unavailable for this track"))
                } else {
                    result.setFuture(delegate.loadBitmap(resolvedUrl.toUri()))
                }
            }
        loadJob.invokeOnCompletion { cause ->
            if (cause is CancellationException) {
                result.cancel(false)
            }
        }
        return result
    }

    private companion object {
        val DirectSchemes = setOf("http", "https", "file", "content", "android.resource", "data")
    }
}
