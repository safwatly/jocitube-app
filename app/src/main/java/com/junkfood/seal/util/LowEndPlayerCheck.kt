package com.junkfood.seal.util

import java.text.Normalizer

/**
 * Compatibility flags for low-end players such as the JOC radio.
 * Pure Kotlin: feed it filenames and, when known, a little MP3 header metadata.
 * FAT32 and card-size limits are not enforced here; they are unverified.
 */
data class AudioTrackInfo(
    val fileName: String,
    val isMp3: Boolean? = null,
    val bitrateKbps: Int? = null,
    val isCbr: Boolean? = null,
    val sampleRateHz: Int? = null,
    val id3Version: String? = null,
)

enum class PlayerFlagKind {
    NotMp3,
    VbrOrBitrate,
    SampleRate,
    Id3Version,
    LongName,
    NonLatinName,
    FolderFileCount,
}

data class PlayerFlag(
    val kind: PlayerFlagKind,
    val fileName: String? = null,
    val message: String,
    val suggestion: String? = null,
)

data class PlayerCheckResult(
    val flags: List<PlayerFlag>,
) {
    val hasBlockingIssues: Boolean get() = flags.isNotEmpty()
}

data class Mp3Metadata(
    val id3Version: String? = null,
    val bitrateKbps: Int? = null,
    val isCbr: Boolean? = null,
    val sampleRateHz: Int? = null,
)

object LowEndPlayerCheck {
    const val MIN_CBR_KBPS = 128
    const val MAX_CBR_KBPS = 192
    const val REQUIRED_SAMPLE_RATE_HZ = 44_100
    const val MAX_NAME_LENGTH = 64
    const val DEFAULT_MAX_FILES_PER_FOLDER = 99

    fun inspect(fileName: String, headerBytes: ByteArray? = null, tailBytes: ByteArray? = null): AudioTrackInfo {
        val base = fileName.substringAfterLast('/').substringAfterLast('\\')
        val ext = base.substringAfterLast('.', missingDelimiterValue = "").lowercase()
        val isMp3 = when {
            ext == "mp3" -> true
            ext.isNotEmpty() -> false
            else -> null
        }
        val meta = if (headerBytes != null) Mp3FileHeader.parse(headerBytes, tailBytes) else null
        return AudioTrackInfo(
            fileName = base,
            isMp3 = isMp3,
            bitrateKbps = meta?.bitrateKbps,
            isCbr = meta?.isCbr,
            sampleRateHz = meta?.sampleRateHz,
            id3Version = meta?.id3Version,
        )
    }

    fun check(
        tracks: List<AudioTrackInfo>,
        maxFilesPerFolder: Int = DEFAULT_MAX_FILES_PER_FOLDER,
    ): PlayerCheckResult {
        val flags = mutableListOf<PlayerFlag>()
        tracks.forEach { track ->
            val name = track.fileName
            if (track.isMp3 == false) {
                flags += PlayerFlag(
                    PlayerFlagKind.NotMp3,
                    name,
                    "\"$name\" is not an MP3 file.",
                )
            }
            if (track.isCbr == false) {
                flags += PlayerFlag(
                    PlayerFlagKind.VbrOrBitrate,
                    name,
                    "\"$name\" looks like VBR. Use MP3 CBR between $MIN_CBR_KBPS and $MAX_CBR_KBPS kbps.",
                )
            } else if (track.bitrateKbps != null && track.bitrateKbps !in MIN_CBR_KBPS..MAX_CBR_KBPS) {
                flags += PlayerFlag(
                    PlayerFlagKind.VbrOrBitrate,
                    name,
                    "\"$name\" is ${track.bitrateKbps} kbps. Use MP3 CBR between $MIN_CBR_KBPS and $MAX_CBR_KBPS kbps.",
                )
            }
            if (track.sampleRateHz != null && track.sampleRateHz != REQUIRED_SAMPLE_RATE_HZ) {
                flags += PlayerFlag(
                    PlayerFlagKind.SampleRate,
                    name,
                    "\"$name\" is ${track.sampleRateHz} Hz. Use 44.1 kHz.",
                )
            }
            if (track.id3Version != null && !isId3v23(track.id3Version)) {
                flags += PlayerFlag(
                    PlayerFlagKind.Id3Version,
                    name,
                    "\"$name\" has ID3 ${track.id3Version}. Use ID3v2.3.",
                )
            }
            if (name.length > MAX_NAME_LENGTH) {
                flags += PlayerFlag(
                    PlayerFlagKind.LongName,
                    name,
                    "\"$name\" is ${name.length} characters. Keep names at $MAX_NAME_LENGTH or fewer.",
                )
            }
            if (hasNonAscii(name)) {
                flags += PlayerFlag(
                    PlayerFlagKind.NonLatinName,
                    name,
                    "\"$name\" has non-Latin or Arabic characters that may show as boxes.",
                    suggestion = suggestLatinName(name),
                )
            }
        }
        if (tracks.size > maxFilesPerFolder) {
            flags += PlayerFlag(
                PlayerFlagKind.FolderFileCount,
                message = "This folder would have ${tracks.size} files. Keep the count at $maxFilesPerFolder or fewer.",
            )
        }
        return PlayerCheckResult(flags)
    }

    fun isId3v23(version: String): Boolean {
        val n = version.trim().removePrefix("ID3").removePrefix("id3").removePrefix("v")
            .removePrefix("V").trim()
        return n == "2.3" || n == "2.3.0"
    }

    fun hasNonAscii(name: String): Boolean = name.any { it.code > 127 }

    fun hasArabic(name: String): Boolean = name.any { it.isArabicChar() }

    fun suggestLatinName(fileName: String): String {
        val sb = StringBuilder()
        var i = 0
        while (i < fileName.length) {
            val ch = fileName[i]
            when {
                ch.isArabicChar() -> {
                    sb.append(ARABIC[ch] ?: "")
                    i++
                }
                ch.code <= 127 -> {
                    sb.append(ch)
                    i++
                }
                else -> {
                    val decomposed = Normalizer.normalize(ch.toString(), Normalizer.Form.NFD)
                        .replace("\\p{M}+".toRegex(), "")
                    if (decomposed.isNotEmpty() && decomposed.all { it.code <= 127 }) {
                        sb.append(decomposed)
                    } else {
                        sb.append('_')
                    }
                    i++
                }
            }
        }
        return sb.toString().replace(Regex("_+"), "_").ifBlank { "track" }
    }

    private fun Char.isArabicChar(): Boolean {
        val c = code
        return c in 0x0600..0x06FF || c in 0x0750..0x077F || c in 0x08A0..0x08FF ||
            c in 0xFB50..0xFDFF || c in 0xFE70..0xFEFF
    }

    private val ARABIC = mapOf(
        'ا' to "a", 'أ' to "a", 'إ' to "i", 'آ' to "aa", 'ء' to "",
        'ب' to "b", 'ت' to "t", 'ث' to "th", 'ج' to "j", 'ح' to "h",
        'خ' to "kh", 'د' to "d", 'ذ' to "dh", 'ر' to "r", 'ز' to "z",
        'س' to "s", 'ش' to "sh", 'ص' to "s", 'ض' to "d", 'ط' to "t",
        'ظ' to "z", 'ع' to "a", 'غ' to "gh", 'ف' to "f", 'ق' to "q",
        'ك' to "k", 'ل' to "l", 'م' to "m", 'ن' to "n", 'ه' to "h",
        'و' to "w", 'ي' to "y", 'ى' to "a", 'ة' to "a", 'ئ' to "y",
        'ؤ' to "w",
        'َ' to "a", 'ُ' to "u", 'ِ' to "i",
        'ً' to "an", 'ٌ' to "un", 'ٍ' to "in",
        'ْ' to "", 'ّ' to "", 'ـ' to "",
        '٠' to "0", '١' to "1", '٢' to "2", '٣' to "3", '٤' to "4",
        '٥' to "5", '٦' to "6", '٧' to "7", '٨' to "8", '٩' to "9",
    )
}

object Mp3FileHeader {
    private val mpeg1L3Bitrate = intArrayOf(
        0, 32, 40, 48, 56, 64, 80, 96, 112, 128, 160, 192, 224, 256, 320, 0
    )
    private val mpeg1SampleRate = intArrayOf(44_100, 48_000, 32_000, 0)

    fun parse(header: ByteArray, tail: ByteArray? = null): Mp3Metadata? {
        if (header.isEmpty()) return null
        var id3: String? = null
        var offset = 0
        if (header.size >= 10 && header[0] == 'I'.code.toByte() &&
            header[1] == 'D'.code.toByte() && header[2] == '3'.code.toByte()
        ) {
            val major = header[3].toInt() and 0xFF
            id3 = "2.$major"
            val size = synchsafe(header, 6)
            offset = 10 + size
        } else if (tail != null && tail.size >= 128) {
            val tag = tail.copyOfRange(tail.size - 128, tail.size)
            if (tag[0] == 'T'.code.toByte() && tag[1] == 'A'.code.toByte() && tag[2] == 'G'.code.toByte()) {
                id3 = "1.1"
            }
        } else if (header.size >= 128) {
            // If the caller passed the whole file's tail as part of a short buffer, ignore.
        }

        val frameAt = findFrame(header, offset)
        if (frameAt < 0) {
            return if (id3 != null) Mp3Metadata(id3Version = id3) else null
        }
        if (frameAt + 3 >= header.size) {
            return Mp3Metadata(id3Version = id3)
        }
        val b1 = header[frameAt + 1].toInt() and 0xFF
        val b2 = header[frameAt + 2].toInt() and 0xFF
        val versionBits = (b1 shr 3) and 0x03
        val layerBits = (b1 shr 1) and 0x03
        val bitrateIndex = (b2 shr 4) and 0x0F
        val sampleIndex = (b2 shr 2) and 0x03
        val bitrate = if (versionBits == 3 && layerBits == 1) {
            mpeg1L3Bitrate.getOrNull(bitrateIndex)?.takeIf { it > 0 }
        } else null
        val sampleRate = if (versionBits == 3) {
            mpeg1SampleRate.getOrNull(sampleIndex)?.takeIf { it > 0 }
        } else null

        val channel = (header[frameAt + 3].toInt() and 0xFF shr 6) and 0x03
        val sideBytes = if (channel == 3) 17 else 32
        val vbrTagAt = frameAt + 4 + sideBytes
        var isCbr: Boolean? = if (bitrate != null) true else null
        if (vbrTagAt + 3 < header.size) {
            val tag = header.decodeToString(vbrTagAt, vbrTagAt + 4)
            when (tag) {
                "Xing" -> isCbr = false
                "Info" -> isCbr = true
                "VBRI" -> isCbr = false
            }
        }
        return Mp3Metadata(
            id3Version = id3,
            bitrateKbps = bitrate,
            isCbr = isCbr,
            sampleRateHz = sampleRate,
        )
    }

    private fun synchsafe(bytes: ByteArray, start: Int): Int {
        if (start + 3 >= bytes.size) return 0
        return ((bytes[start].toInt() and 0x7F) shl 21) or
            ((bytes[start + 1].toInt() and 0x7F) shl 14) or
            ((bytes[start + 2].toInt() and 0x7F) shl 7) or
            (bytes[start + 3].toInt() and 0x7F)
    }

    private fun findFrame(bytes: ByteArray, from: Int): Int {
        val start = from.coerceAtLeast(0)
        val end = bytes.size - 1
        var i = start
        while (i < end) {
            if (bytes[i] == 0xFF.toByte() && (bytes[i + 1].toInt() and 0xE0) == 0xE0) {
                return i
            }
            i++
        }
        return -1
    }
}
