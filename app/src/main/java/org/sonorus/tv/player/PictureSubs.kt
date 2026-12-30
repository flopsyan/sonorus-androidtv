package org.sonorus.tv.player

import org.sonorus.tv.data.model.Cue
import org.sonorus.tv.data.model.CueCanvas
import kotlin.math.max

/** A rectangle on the screen, in pixels. */
data class Place(val left: Float, val top: Float, val width: Float, val height: Float) {
    val bottom: Float get() = top + height
}

/** Where picture subtitles go; `placeCanvas` in `public/js/video-player.js` is the same rule. */
object PictureSubs {

    // The most lines a DVD has; what is higher comes from a Blu-ray.
    private const val DVD_HEIGHT = 576

    /** The canvas is the disc's full frame, so a film cut to its picture sits in the middle of it. */
    fun canvas(boxW: Float, boxH: Float, aspect: Float, canvas: CueCanvas): Place {
        val wide = boxW / boxH > aspect
        val filmW = if (wide) boxH * aspect else boxW
        val filmH = if (wide) boxH else boxW / aspect
        // A DVD stores wide and narrow films in the same 720 columns; the film says which it is.
        val disc = when {
            canvas.h > DVD_HEIGHT -> canvas.w.toFloat() / canvas.h
            aspect > 1.5f -> 16f / 9f
            else -> 4f / 3f
        }
        val w = max(filmW, filmH * disc)
        val h = w / disc
        // Higher than the screen: the top may go, not the line.
        val top = if (h > boxH) boxH - h else (boxH - h) / 2
        return Place((boxW - w) / 2, top, w, h)
    }

    /** The lines on that canvas. Those reaching below [floor] move up together, so none covers another. */
    fun places(cues: List<Cue>, on: Place, canvas: CueCanvas, floor: Float): List<Place> {
        val places = cues.map {
            Place(
                on.left + on.width * it.x / canvas.w,
                on.top + on.height * it.y / canvas.h,
                on.width * it.w / canvas.w,
                on.height * it.h / canvas.h,
            )
        }
        val lift = places.maxOfOrNull { it.bottom - floor } ?: 0f
        return places.map { if (it.bottom > floor) it.copy(top = it.top - lift) else it }
    }
}
