package com.msmobile.gsearch.widget

import android.content.ContextWrapper
import com.msmobile.gsearch.widget.WidgetAction.GEMINI_LIVE
import com.msmobile.gsearch.widget.WidgetAction.SEARCH
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Test

/** Covers Live being held back for now, whatever the device has installed. */
class WidgetActionTest {

    /** Wraps nothing and throws when asked anything, so no answer here can depend on the device. */
    private val context = ContextWrapper(null)

    @Test
    fun `Live is not offered`() {
        assertFalse(GEMINI_LIVE.isAvailable(context))
    }

    @Test
    fun `a widget that already has Live on shows its other buttons`() {
        assertEquals(listOf(SEARCH), shown("GEMINI_LIVE,SEARCH"))
    }

    @Test
    fun `a widget with only Live on shows the defaults`() {
        assertEquals(WidgetConfig.DEFAULT_ACTIONS, shown("GEMINI_LIVE"))
    }

    private fun shown(stored: String): List<WidgetAction> =
        WidgetConfig.availableOnly(WidgetConfig.parseActions(stored)) { it.isAvailable(context) }
}
