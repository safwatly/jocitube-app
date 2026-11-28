package com.junkfood.seal.ui.theme

/**
 * Android-free look ids, aliases, and persisted-id mapping.
 * Compose color schemes live in [JociTubeLook], which delegates here.
 * Ember is the default. Aliases follow Bety's themes-4-looks.json:
 * `joc` / `theme-joc` → Ember, `default` → Cream.
 */
enum class JociTubeLookId(
    val id: String,
    val displayName: String,
    val isDark: Boolean,
) {
    Ember(id = "ember", displayName = "JOC Ember", isDark = true),
    Cream(id = "cream", displayName = "Retro Dial", isDark = false),
    Neon(id = "neon", displayName = "Neon Ember", isDark = true),
    Chrome(id = "chrome", displayName = "Chrome Minimal", isDark = true);

    companion object {
        val DEFAULT: JociTubeLookId = Ember

        /**
         * Maps a stored look id (and Bety's documented aliases) to a look id.
         * Unknown or blank values fall back to [DEFAULT] (Ember).
         */
        fun fromPersistedId(raw: String?): JociTubeLookId {
            val id = raw?.trim()?.lowercase().orEmpty()
            if (id.isEmpty()) return DEFAULT
            entries.firstOrNull { it.id == id }?.let { return it }
            return when (id) {
                "joc", "theme-joc" -> Ember
                "default" -> Cream
                else -> DEFAULT
            }
        }
    }
}
