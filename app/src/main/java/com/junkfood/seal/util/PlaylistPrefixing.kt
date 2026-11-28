package com.junkfood.seal.util

/**
 * Numbered filename prefixes for JociTube playlists.
 *
 * Modes match the step-3 brief: none, `01-`, or `001-`.
 * The dash scheme is the JSON-schema-v3 default (`"dash"`).
 * After a reorder, [renumber] remakes prefixes on the new order.
 * On-phone files are not renamed here; these names are for export / card copy later.
 */
enum class PrefixMode(val id: String) {
    None("none"),
    TwoDigit("01-"),
    ThreeDigit("001-");

    companion object {
        fun fromId(raw: String?): PrefixMode =
            entries.firstOrNull { it.id == raw } ?: None
    }
}

object PlaylistPrefixing {

    private val existingPrefix = Regex("""^\d+[-_ ]""")

    fun stripExistingPrefix(fileName: String): String {
        val base = fileName.substringAfterLast('/').substringAfterLast('\\')
        return existingPrefix.replaceFirst(base, "")
    }

    /**
     * @param position zero-based index in the playlist
     */
    fun prefixFor(position: Int, mode: PrefixMode): String {
        require(position >= 0) { "position must be >= 0" }
        val n = position + 1
        return when (mode) {
            PrefixMode.None -> ""
            PrefixMode.TwoDigit -> n.toString().padStart(2, '0') + "-"
            PrefixMode.ThreeDigit -> n.toString().padStart(3, '0') + "-"
        }
    }

    fun exportFileName(originalName: String, position: Int, mode: PrefixMode): String {
        return prefixFor(position, mode) + stripExistingPrefix(originalName)
    }

    /**
     * Remake prefixes after a reorder. [fileNamesInOrder] is the new track order
     * (basenames or paths). Existing numeric prefixes are stripped first so a
     * second pass does not stack `02-01-Song.mp3`.
     */
    fun renumber(fileNamesInOrder: List<String>, mode: PrefixMode): List<String> =
        fileNamesInOrder.mapIndexed { index, name -> exportFileName(name, index, mode) }
}
