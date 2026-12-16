package com.msmobile.gsearch.config

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class WidgetToConfigureTest {

    @Test
    fun `a widget's own settings entry edits that widget`() {
        assertEquals(8, widgetToConfigure(requested = 8, placed = listOf(7, 8)))
    }

    @Test
    fun `the launcher icon edits the only widget there is`() {
        assertEquals(7, widgetToConfigure(requested = null, placed = listOf(7)))
    }

    @Test
    fun `the launcher icon edits no placed widget when it could mean several`() {
        assertNull(widgetToConfigure(requested = null, placed = listOf(7, 8)))
    }

    @Test
    fun `the launcher icon edits no widget when none is placed`() {
        assertNull(widgetToConfigure(requested = null, placed = emptyList()))
    }

    /** Saving for a removed widget would leave a configuration nothing ever erases. */
    @Test
    fun `a widget that has since been removed is not edited`() {
        assertNull(widgetToConfigure(requested = 8, placed = emptyList()))
    }
}
