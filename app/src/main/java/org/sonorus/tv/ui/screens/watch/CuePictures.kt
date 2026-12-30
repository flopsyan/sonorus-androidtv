package org.sonorus.tv.ui.screens.watch

import android.graphics.Bitmap
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch
import org.sonorus.tv.data.model.Cue
import org.sonorus.tv.data.model.CueCanvas

/** The pictures of one subtitle track. Only what is on screen and what comes next is kept. */
internal class CuePictures(
    val canvas: CueCanvas,
    private val scope: CoroutineScope,
    private val load: suspend (Int) -> Bitmap?,
) {
    private val ready = mutableStateMapOf<Int, ImageBitmap>()
    private val loading = mutableSetOf<Int>()

    operator fun get(cue: Cue): ImageBitmap? = ready[cue.i]

    fun keep(cues: List<Cue>) {
        val wanted = cues.map { it.i }.toSet()
        ready.keys.retainAll(wanted)
        for (number in wanted) {
            if (number in ready || !loading.add(number)) continue
            scope.launch {
                // A line that cannot be fetched is missing; the film goes on.
                runCatching { load(number) }.getOrNull()?.let {
                    // To the GPU ahead of time too, so the frame that shows it does not wait for that.
                    it.prepareToDraw()
                    ready[number] = it.asImageBitmap()
                }
                loading -= number
            }
        }
    }
}
