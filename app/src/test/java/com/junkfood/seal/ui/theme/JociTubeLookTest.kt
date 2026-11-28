package com.junkfood.seal.ui.theme

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class JociTubeLookTest {

    @Test
    fun defaultLookIsEmber() {
        assertEquals(JociTubeLookId.Ember, JociTubeLookId.DEFAULT)
        assertEquals("ember", JociTubeLookId.DEFAULT.id)
        assertTrue(JociTubeLookId.Ember.isDark)
        assertFalse(JociTubeLookId.Cream.isDark)
    }

    @Test
    fun fromPersistedIdMapsCanonicalIds() {
        assertEquals(JociTubeLookId.Ember, JociTubeLookId.fromPersistedId("ember"))
        assertEquals(JociTubeLookId.Cream, JociTubeLookId.fromPersistedId("cream"))
        assertEquals(JociTubeLookId.Neon, JociTubeLookId.fromPersistedId("neon"))
        assertEquals(JociTubeLookId.Chrome, JociTubeLookId.fromPersistedId("chrome"))
    }

    @Test
    fun fromPersistedIdIsCaseInsensitiveAndTrims() {
        assertEquals(JociTubeLookId.Neon, JociTubeLookId.fromPersistedId(" Neon "))
        assertEquals(JociTubeLookId.Chrome, JociTubeLookId.fromPersistedId("CHROME"))
    }

    @Test
    fun fromPersistedIdMapsDocumentedAliases() {
        assertEquals(JociTubeLookId.Ember, JociTubeLookId.fromPersistedId("joc"))
        assertEquals(JociTubeLookId.Ember, JociTubeLookId.fromPersistedId("theme-joc"))
        assertEquals(JociTubeLookId.Cream, JociTubeLookId.fromPersistedId("default"))
    }

    @Test
    fun fromPersistedIdFallsBackToEmber() {
        assertEquals(JociTubeLookId.Ember, JociTubeLookId.fromPersistedId(null))
        assertEquals(JociTubeLookId.Ember, JociTubeLookId.fromPersistedId(""))
        assertEquals(JociTubeLookId.Ember, JociTubeLookId.fromPersistedId("   "))
        assertEquals(JociTubeLookId.Ember, JociTubeLookId.fromPersistedId("unknown-look"))
    }
}
