package com.junkfood.seal.util

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class LowEndPlayerCheckTest {

    private fun track(
        name: String,
        mp3: Boolean? = true,
        bitrate: Int? = 160,
        cbr: Boolean? = true,
        rate: Int? = 44_100,
        id3: String? = "2.3",
    ) = AudioTrackInfo(name, mp3, bitrate, cbr, rate, id3)

    @Test
    fun cleanMp3HasNoFlags() {
        val result = LowEndPlayerCheck.check(listOf(track("01-Jazz.mp3")))
        assertTrue(result.flags.isEmpty())
    }

    @Test
    fun flagsNonMp3() {
        val result = LowEndPlayerCheck.check(listOf(track("song.m4a", mp3 = false)))
        assertTrue(result.flags.any { it.kind == PlayerFlagKind.NotMp3 })
    }

    @Test
    fun flagsVbr() {
        val result = LowEndPlayerCheck.check(listOf(track("song.mp3", cbr = false)))
        assertTrue(result.flags.any { it.kind == PlayerFlagKind.VbrOrBitrate && it.message.contains("VBR") })
    }

    @Test
    fun flagsBitrateOutside128to192() {
        val low = LowEndPlayerCheck.check(listOf(track("lo.mp3", bitrate = 96)))
        val high = LowEndPlayerCheck.check(listOf(track("hi.mp3", bitrate = 320)))
        val ok = LowEndPlayerCheck.check(listOf(track("ok.mp3", bitrate = 128)))
        assertTrue(low.flags.any { it.kind == PlayerFlagKind.VbrOrBitrate })
        assertTrue(high.flags.any { it.kind == PlayerFlagKind.VbrOrBitrate })
        assertTrue(ok.flags.none { it.kind == PlayerFlagKind.VbrOrBitrate })
    }

    @Test
    fun unknownBitrateIsNotFlagged() {
        val result = LowEndPlayerCheck.check(listOf(track("song.mp3", bitrate = null, cbr = null)))
        assertTrue(result.flags.none { it.kind == PlayerFlagKind.VbrOrBitrate })
    }

    @Test
    fun flagsSampleRateOtherThan44100() {
        val result = LowEndPlayerCheck.check(listOf(track("song.mp3", rate = 48_000)))
        assertTrue(result.flags.any { it.kind == PlayerFlagKind.SampleRate })
    }

    @Test
    fun flagsId3OtherThanV23WhenKnown() {
        val v24 = LowEndPlayerCheck.check(listOf(track("a.mp3", id3 = "2.4")))
        val v11 = LowEndPlayerCheck.check(listOf(track("b.mp3", id3 = "1.1")))
        val ok = LowEndPlayerCheck.check(listOf(track("c.mp3", id3 = "ID3v2.3")))
        val unknown = LowEndPlayerCheck.check(listOf(track("d.mp3", id3 = null)))
        assertTrue(v24.flags.any { it.kind == PlayerFlagKind.Id3Version })
        assertTrue(v11.flags.any { it.kind == PlayerFlagKind.Id3Version })
        assertTrue(ok.flags.none { it.kind == PlayerFlagKind.Id3Version })
        assertTrue(unknown.flags.none { it.kind == PlayerFlagKind.Id3Version })
    }

    @Test
    fun flagsNamesLongerThan64Characters() {
        val longName = "a".repeat(65) + ".mp3"
        val result = LowEndPlayerCheck.check(listOf(track(longName)))
        assertTrue(result.flags.any { it.kind == PlayerFlagKind.LongName })
    }

    @Test
    fun flagsArabicAndSuggestsLatin() {
        val result = LowEndPlayerCheck.check(listOf(track("قرآن.mp3")))
        val flag = result.flags.single { it.kind == PlayerFlagKind.NonLatinName }
        assertNotNull(flag.suggestion)
        assertTrue(flag.suggestion!!.all { it.code <= 127 })
        assertTrue(flag.suggestion!!.contains("q", ignoreCase = true) || flag.suggestion!!.isNotBlank())
    }

    @Test
    fun flagsNonAsciiAndSuggestsLatin() {
        val result = LowEndPlayerCheck.check(listOf(track("Café.mp3")))
        val flag = result.flags.single { it.kind == PlayerFlagKind.NonLatinName }
        assertEquals("Cafe.mp3", flag.suggestion)
    }

    @Test
    fun flagsFolderFileCountWhenOverTheLimit() {
        val tracks = (1..5).map { track("t$it.mp3") }
        val result = LowEndPlayerCheck.check(tracks, maxFilesPerFolder = 3)
        assertTrue(result.flags.any { it.kind == PlayerFlagKind.FolderFileCount && it.message.contains("5") })
        assertTrue(LowEndPlayerCheck.check(tracks, maxFilesPerFolder = 5).flags.none {
            it.kind == PlayerFlagKind.FolderFileCount
        })
    }

    @Test
    fun inspectUsesExtensionAndHeader() {
        val notMp3 = LowEndPlayerCheck.inspect("clip.wav")
        assertEquals(false, notMp3.isMp3)
        val mp3 = LowEndPlayerCheck.inspect("clip.mp3")
        assertEquals(true, mp3.isMp3)
    }

    @Test
    fun parserReadsId3v23AndCbr128At44100() {
        val bytes = id3(major = 3) + mpegFrame(bitrateIndex = 9, sampleRateIndex = 0)
        val meta = Mp3FileHeader.parse(bytes)
        assertNotNull(meta)
        assertEquals("2.3", meta!!.id3Version)
        assertEquals(128, meta.bitrateKbps)
        assertEquals(44_100, meta.sampleRateHz)
        assertEquals(true, meta.isCbr)
    }

    @Test
    fun parserReadsId3v24AndVbrXing() {
        val bytes = id3(major = 4) + mpegFrame(bitrateIndex = 11, sampleRateIndex = 0, xing = true)
        val meta = Mp3FileHeader.parse(bytes)
        assertNotNull(meta)
        assertEquals("2.4", meta!!.id3Version)
        assertEquals(false, meta.isCbr)
        assertEquals(192, meta.bitrateKbps)
    }

    @Test
    fun parserFlags48000HzFromHeader() {
        val bytes = mpegFrame(bitrateIndex = 9, sampleRateIndex = 1)
        val meta = Mp3FileHeader.parse(bytes)
        assertEquals(48_000, meta?.sampleRateHz)
    }

    @Test
    fun parserReadsId3v1FromTail() {
        val tail = ByteArray(128)
        tail[0] = 'T'.code.toByte()
        tail[1] = 'A'.code.toByte()
        tail[2] = 'G'.code.toByte()
        val meta = Mp3FileHeader.parse(mpegFrame(bitrateIndex = 9, sampleRateIndex = 0), tail)
        assertEquals("1.1", meta?.id3Version)
    }

    @Test
    fun parserReturnsNullForEmptyOrUnknownBytes() {
        assertNull(Mp3FileHeader.parse(ByteArray(0)))
        assertNull(Mp3FileHeader.parse("not an mp3".toByteArray()))
    }

    @Test
    fun inspectPlusCheckFromHeaderBytes() {
        val bytes = id3(major = 4) + mpegFrame(bitrateIndex = 14, sampleRateIndex = 1, xing = true)
        val info = LowEndPlayerCheck.inspect("song.mp3", headerBytes = bytes)
        val result = LowEndPlayerCheck.check(listOf(info))
        assertTrue(result.flags.any { it.kind == PlayerFlagKind.Id3Version })
        assertTrue(result.flags.any { it.kind == PlayerFlagKind.VbrOrBitrate })
        assertTrue(result.flags.any { it.kind == PlayerFlagKind.SampleRate })
    }

    private fun id3(major: Int, payloadSize: Int = 0): ByteArray {
        val header = byteArrayOf(
            'I'.code.toByte(), 'D'.code.toByte(), '3'.code.toByte(),
            major.toByte(), 0, 0,
            ((payloadSize shr 21) and 0x7F).toByte(),
            ((payloadSize shr 14) and 0x7F).toByte(),
            ((payloadSize shr 7) and 0x7F).toByte(),
            (payloadSize and 0x7F).toByte(),
        )
        return header + ByteArray(payloadSize)
    }

    private fun mpegFrame(bitrateIndex: Int, sampleRateIndex: Int, xing: Boolean = false): ByteArray {
        val b3 = ((bitrateIndex shl 4) or (sampleRateIndex shl 2)).toByte()
        val header = byteArrayOf(0xFF.toByte(), 0xFB.toByte(), b3, 0x00)
        val body = ByteArray(36)
        if (xing) {
            body[32] = 'X'.code.toByte()
            body[33] = 'i'.code.toByte()
            body[34] = 'n'.code.toByte()
            body[35] = 'g'.code.toByte()
        }
        return header + body
    }
}
