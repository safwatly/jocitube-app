package com.junkfood.seal.ui.theme

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class JociTubeLookTest {

    @Test
    fun defaultLookIsEmber() {
        assertEquals(JociTubeLook.Ember, JociTubeLook.DEFAULT)
        assertEquals("ember", JociTubeLook.DEFAULT.id)
        assertTrue(JociTubeLook.Ember.isDark)
        assertFalse(JociTubeLook.Cream.isDark)
    }

    @Test
    fun fromPersistedIdMapsCanonicalIds() {
        assertEquals(JociTubeLook.Ember, JociTubeLook.fromPersistedId("ember"))
        assertEquals(JociTubeLook.Cream, JociTubeLook.fromPersistedId("cream"))
        assertEquals(JociTubeLook.Neon, JociTubeLook.fromPersistedId("neon"))
        assertEquals(JociTubeLook.Chrome, JociTubeLook.fromPersistedId("chrome"))
    }

    @Test
    fun fromPersistedIdIsCaseInsensitiveAndTrims() {
        assertEquals(JociTubeLook.Neon, JociTubeLook.fromPersistedId(" Neon "))
        assertEquals(JociTubeLook.Chrome, JociTubeLook.fromPersistedId("CHROME"))
    }

    @Test
    fun fromPersistedIdMapsDocumentedAliases() {
        assertEquals(JociTubeLook.Ember, JociTubeLook.fromPersistedId("joc"))
        assertEquals(JociTubeLook.Ember, JociTubeLook.fromPersistedId("theme-joc"))
        assertEquals(JociTubeLook.Cream, JociTubeLook.fromPersistedId("default"))
    }

    @Test
    fun fromPersistedIdFallsBackToEmber() {
        assertEquals(JociTubeLook.Ember, JociTubeLook.fromPersistedId(null))
        assertEquals(JociTubeLook.Ember, JociTubeLook.fromPersistedId(""))
        assertEquals(JociTubeLook.Ember, JociTubeLook.fromPersistedId("   "))
        assertEquals(JociTubeLook.Ember, JociTubeLook.fromPersistedId("unknown-look"))
    }
}
