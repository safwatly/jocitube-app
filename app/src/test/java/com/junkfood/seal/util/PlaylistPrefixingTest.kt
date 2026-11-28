package com.junkfood.seal.util

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class PlaylistPrefixingTest {

    private val tracks = listOf(
        "Late Night Jazz Mix.mp3",
        "Rain sounds for sleep.mp3",
        "Quran recitation.mp3",
    )

    @Test
    fun noneLeavesBasenamesUnchanged() {
        assertEquals(tracks, PlaylistPrefixing.renumber(tracks, PrefixMode.None))
    }

    @Test
    fun twoDigitPrefixesUseDashAndPadToTwo() {
        assertEquals(
            listOf(
                "01-Late Night Jazz Mix.mp3",
                "02-Rain sounds for sleep.mp3",
                "03-Quran recitation.mp3",
            ),
            PlaylistPrefixing.renumber(tracks, PrefixMode.TwoDigit)
        )
    }

    @Test
    fun threeDigitPrefixesPadToThree() {
        assertEquals(
            listOf(
                "001-Late Night Jazz Mix.mp3",
                "002-Rain sounds for sleep.mp3",
                "003-Quran recitation.mp3",
            ),
            PlaylistPrefixing.renumber(tracks, PrefixMode.ThreeDigit)
        )
    }

    @Test
    fun renumberAfterReorderUsesNewOrder() {
        val reordered = listOf(tracks[2], tracks[0], tracks[1])
        assertEquals(
            listOf(
                "01-Quran recitation.mp3",
                "02-Late Night Jazz Mix.mp3",
                "03-Rain sounds for sleep.mp3",
            ),
            PlaylistPrefixing.renumber(reordered, PrefixMode.TwoDigit)
        )
    }

    @Test
    fun renumberStripsPreviousPrefixesSoTheyDoNotStack() {
        val alreadyPrefixed = listOf(
            "03-Quran recitation.mp3",
            "01-Late Night Jazz Mix.mp3",
            "02-Rain sounds for sleep.mp3",
        )
        assertEquals(
            listOf(
                "01-Quran recitation.mp3",
                "02-Late Night Jazz Mix.mp3",
                "03-Rain sounds for sleep.mp3",
            ),
            PlaylistPrefixing.renumber(alreadyPrefixed, PrefixMode.TwoDigit)
        )
    }

    @Test
    fun stripExistingPrefixAcceptsDashUnderscoreAndSpaceSchemes() {
        assertEquals("Song.mp3", PlaylistPrefixing.stripExistingPrefix("01-Song.mp3"))
        assertEquals("Song.mp3", PlaylistPrefixing.stripExistingPrefix("01_Song.mp3"))
        assertEquals("Song.mp3", PlaylistPrefixing.stripExistingPrefix("01 Song.mp3"))
        assertEquals("Song.mp3", PlaylistPrefixing.stripExistingPrefix("001-Song.mp3"))
        assertEquals("Song.mp3", PlaylistPrefixing.stripExistingPrefix("Song.mp3"))
    }

    @Test
    fun exportFileNameUsesBasenameOnly() {
        assertEquals(
            "01-Jazz.mp3",
            PlaylistPrefixing.exportFileName("/sdcard/Music/Jazz.mp3", 0, PrefixMode.TwoDigit)
        )
    }

    @Test
    fun twoDigitModeDoesNotForceThreeDigitsAtOneHundred() {
        val names = (1..100).map { "t$it.mp3" }
        val result = PlaylistPrefixing.renumber(names, PrefixMode.TwoDigit)
        assertEquals("01-t1.mp3", result.first())
        assertEquals("99-t99.mp3", result[98])
        assertEquals("100-t100.mp3", result.last())
    }

    @Test
    fun threeDigitModePadsTheHundredthTrack() {
        val names = (1..100).map { "t$it.mp3" }
        val result = PlaylistPrefixing.renumber(names, PrefixMode.ThreeDigit)
        assertEquals("001-t1.mp3", result.first())
        assertEquals("100-t100.mp3", result.last())
    }

    @Test
    fun emptyListStaysEmpty() {
        assertTrue(PlaylistPrefixing.renumber(emptyList(), PrefixMode.TwoDigit).isEmpty())
    }

    @Test
    fun fromIdMapsAndFallsBackToNone() {
        assertEquals(PrefixMode.None, PrefixMode.fromId("none"))
        assertEquals(PrefixMode.TwoDigit, PrefixMode.fromId("01-"))
        assertEquals(PrefixMode.ThreeDigit, PrefixMode.fromId("001-"))
        assertEquals(PrefixMode.None, PrefixMode.fromId(null))
        assertEquals(PrefixMode.None, PrefixMode.fromId("dash"))
    }
}
