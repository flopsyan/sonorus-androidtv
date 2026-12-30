package org.sonorus.tv.data.model

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.sonorus.tv.data.ApiJson

class VideoWireTest {

    private fun player(json: String) = ApiJson.decodeFromString<PlayerInfoResponse>(json).video

    @Test
    fun `intro, credits and picture tracks arrive as the server names them`() {
        val video = player(
            """{"ok":true,"video":{"id":1,"intro":{"start":75.5,"end":95.4},"credits":2869.6,
               "subtitles":[{"key":"s2","lang":"eng","supported":true,"picture":true}]}}""",
        )
        assertEquals(Intro(75.5, 95.4), video.intro)
        assertEquals(2869.6, video.credits!!, 0.0)
        assertTrue(video.subtitles.single().picture)
    }

    @Test
    fun `nothing found and an old server both mean no intro and no credits`() {
        for (json in listOf("""{"video":{"id":1,"intro":null,"credits":null}}""", """{"video":{"id":1}}""")) {
            assertNull(player(json).intro)
            assertNull(player(json).credits)
        }
    }

    @Test
    fun `picture cues bring their canvas, text cues have none`() {
        val pictures = ApiJson.decodeFromString<CuesResponse>(
            """{"ok":true,"canvas":{"w":720,"h":576},"cues":[{"s":78.52,"e":83.31,"x":119,"y":444,"w":481,"h":80,"i":1}]}""",
        )
        assertEquals(CueCanvas(720, 576), pictures.canvas)
        assertEquals(Cue(78.52, 83.31, x = 119, y = 444, w = 481, h = 80, i = 1), pictures.cues.single())
        assertNull(ApiJson.decodeFromString<CuesResponse>("""{"ok":true,"cues":[{"s":1,"e":2,"t":"Hallo"}]}""").canvas)
    }
}
