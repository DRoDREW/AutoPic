package com.autopic.app

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class PhotoSearchTest {
    @Test
    fun emptyQueryMatchesEveryPhoto() {
        assertTrue(matchesPhotoQuery("Sunset Coast.jpg", ""))
        assertTrue(matchesPhotoQuery("Sunset Coast.jpg", "   "))
    }

    @Test
    fun queryMatchesAllWordsCaseInsensitively() {
        assertTrue(matchesPhotoQuery("Sunset Coast.jpg", "coast sunset"))
        assertFalse(matchesPhotoQuery("Sunset Coast.jpg", "coast portrait"))
    }

    @Test
    fun queryIgnoresDiacritics() {
        assertTrue(matchesPhotoQuery("Café beach.jpg", "cafe"))
    }

    @Test
    fun previewStrengthIsClampedAndMonotonic() {
        assertEquals(1f, previewBrightnessMultiplier(0f), 0f)
        assertTrue(previewBrightnessMultiplier(0.5f) > previewBrightnessMultiplier(0f))
        assertTrue(previewBrightnessMultiplier(1f) > previewBrightnessMultiplier(0.5f))
        assertEquals(previewBrightnessMultiplier(0f), previewBrightnessMultiplier(-1f), 0f)
        assertEquals(previewBrightnessMultiplier(1f), previewBrightnessMultiplier(2f), 0f)
    }
}
