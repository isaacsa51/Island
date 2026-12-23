package com.sameerasw.island.data.config

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class ConfigGalleryTest {
    private fun id(vararg path: String, scheme: String? = "island", host: String? = "open") =
        ConfigGallery.idFromLink(scheme, host, path.toList())

    @Test
    fun readsConfigLinks() {
        assertEquals("kney-duo-24", id("config", "kney-duo-24"))
    }

    @Test
    fun ignoresAnythingElse() {
        assertNull(id("config"))
        assertNull(id("config", "../index"))
        assertNull(id("config", "Kney"))
        assertNull(id("config", "a".repeat(65)))
        assertNull(id("config", "a", "b"))
        assertNull(id("settings", "a"))
        assertNull(id("config", "a", scheme = "https"))
        assertNull(id("config", "a", host = null))
    }
}
