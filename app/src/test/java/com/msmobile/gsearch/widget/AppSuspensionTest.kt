package com.msmobile.gsearch.widget

import com.msmobile.gsearch.intents.GEMINI_APP
import com.msmobile.gsearch.intents.GOOGLE_APP
import com.msmobile.gsearch.intents.LENS_APP
import com.msmobile.gsearch.intents.PLAY_STORE
import com.msmobile.gsearch.widget.WidgetAction.GUIDED_VISION
import com.msmobile.gsearch.widget.WidgetAction.LENS
import com.msmobile.gsearch.widget.WidgetAction.SEARCH
import org.junit.Assert.assertEquals
import org.junit.Test

class AppSuspensionTest {

    private val installed = mapOf(
        SEARCH to GOOGLE_APP,
        LENS to LENS_APP,
        GUIDED_VISION to GEMINI_APP,
    )

    private fun suspendedAmong(targets: Map<WidgetAction, String?>, vararg packages: String) =
        AppSuspension.suspendedAmong(targets) { it in packages }

    @Test
    fun `nothing is greyed out while no app is suspended`() {
        assertEquals(emptySet<WidgetAction>(), suspendedAmong(installed))
    }

    @Test
    fun `suspending the Google app also blocks the apps that hand over to it`() {
        assertEquals(
            setOf(SEARCH, LENS, GUIDED_VISION),
            suspendedAmong(installed, GOOGLE_APP),
        )
    }

    @Test
    fun `suspending Lens leaves the other buttons alone`() {
        assertEquals(setOf(LENS), suspendedAmong(installed, LENS_APP))
    }

    @Test
    fun `Lens leading to the store does not depend on the Google app`() {
        assertEquals(
            emptySet<WidgetAction>(),
            suspendedAmong(mapOf(LENS to PLAY_STORE), GOOGLE_APP),
        )
    }

    @Test
    fun `an action tied to no app is never greyed out`() {
        assertEquals(emptySet<WidgetAction>(), suspendedAmong(mapOf(LENS to null), GOOGLE_APP))
    }
}
