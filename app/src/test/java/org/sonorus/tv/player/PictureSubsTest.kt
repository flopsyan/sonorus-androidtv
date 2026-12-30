package org.sonorus.tv.player

import org.junit.Assert.assertEquals
import org.junit.Test
import org.sonorus.tv.data.model.Cue
import org.sonorus.tv.data.model.CueCanvas

class PictureSubsTest {

    private val bluray = CueCanvas(1920, 1080)
    private val dvd = CueCanvas(720, 576)

    private fun check(left: Float, top: Float, width: Float, height: Float, on: Place) {
        assertEquals(left, on.left, 0.5f)
        assertEquals(top, on.top, 0.5f)
        assertEquals(width, on.width, 0.5f)
        assertEquals(height, on.height, 0.5f)
    }

    private fun tv(aspect: Float, canvas: CueCanvas) = PictureSubs.canvas(1920f, 1080f, aspect, canvas)

    @Test
    fun `a film shaped like the screen and its canvas are the same`() {
        check(0f, 0f, 1920f, 1080f, tv(16f / 9, bluray))
    }

    @Test
    fun `a film cut to its picture sits in the middle of the full frame`() {
        check(0f, 0f, 1920f, 1080f, tv(2.39f, bluray))
        check(0f, 0f, 1920f, 1080f, tv(4f / 3, bluray))
    }

    @Test
    fun `a DVD is as wide as its film`() {
        check(0f, 0f, 1920f, 1080f, tv(16f / 9, dvd))
        check(0f, 0f, 1920f, 1080f, tv(2.35f, dvd))
        check(240f, 0f, 1440f, 1080f, tv(4f / 3, dvd))
        check(240f, 0f, 1440f, 1080f, tv(4f / 3, CueCanvas(720, 480)))
    }

    @Test
    fun `a canvas higher than the screen loses its top, not its lines`() {
        check(0f, 803f - 1080f, 1920f, 1080f, PictureSubs.canvas(1920f, 803f, 1920f / 803, bluray))
    }

    private val screen = Place(0f, 0f, 1920f, 1080f)

    @Test
    fun `a line keeps its share of the canvas`() {
        val line = Cue(x = 122, y = 444, w = 474, h = 81)
        check(325.3f, 832.5f, 1264f, 151.9f, PictureSubs.places(listOf(line), screen, dvd, floor = 1080f).single())
        check(240 + 244f, 832.5f, 948f, 151.9f, PictureSubs.places(listOf(line), Place(240f, 0f, 1440f, 1080f), dvd, floor = 1080f).single())
    }

    @Test
    fun `lines behind the controls move up together, a line at the top stays`() {
        val top = Cue(x = 100, y = 100, w = 200, h = 60)
        val first = Cue(x = 100, y = 840, w = 200, h = 60)
        val second = Cue(x = 100, y = 910, w = 200, h = 60)
        val places = PictureSubs.places(listOf(top, first, second), screen, bluray, floor = 700f)
        assertEquals(listOf(100f, 570f, 640f), places.map { it.top })
    }

    @Test
    fun `nothing on screen has no place`() {
        assertEquals(emptyList<Place>(), PictureSubs.places(emptyList(), screen, bluray, floor = 700f))
    }
}
