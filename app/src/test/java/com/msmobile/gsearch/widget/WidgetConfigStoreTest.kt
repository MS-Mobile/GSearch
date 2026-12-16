package com.msmobile.gsearch.widget

import androidx.core.content.edit
import com.msmobile.gsearch.widget.WidgetAction.GEMINI
import com.msmobile.gsearch.widget.WidgetAction.GEMINI_LIVE
import com.msmobile.gsearch.widget.WidgetAction.LENS
import com.msmobile.gsearch.widget.WidgetAction.MIC
import com.msmobile.gsearch.widget.WidgetAction.SEARCH
import org.junit.Assert.assertEquals
import org.junit.Test

/** Covers which widget each saved value belongs to, and what happens to it afterwards. */
class WidgetConfigStoreTest {

    private val prefs = FakeSharedPreferences()
    private val store = WidgetConfigStore(prefs)

    @Test
    fun `changing one widget's buttons leaves the other widget alone`() {
        store.setArrangement(FIRST, order = listOf(LENS, SEARCH), enabled = listOf(LENS))

        assertEquals(listOf(LENS), store.actions(FIRST))
        assertEquals(WidgetConfig.DEFAULT_ACTIONS, store.actions(SECOND))
    }

    @Test
    fun `changing one widget's opacity leaves the other widget alone`() {
        store.setOpacityPercent(FIRST, 20)

        assertEquals(20, store.opacityPercent(FIRST))
        assertEquals(WidgetConfig.DEFAULT_OPACITY_PERCENT, store.opacityPercent(SECOND))
    }

    @Test
    fun `changing one widget's order leaves the other widget's list alone`() {
        val untouched = store.displayOrder(SECOND)

        store.setArrangement(FIRST, order = listOf(GEMINI, LENS, SEARCH), enabled = listOf(LENS))

        assertEquals(listOf(GEMINI, LENS, SEARCH), store.displayOrder(FIRST).take(3))
        assertEquals(untouched, store.displayOrder(SECOND))
    }

    /** The key names are what every build up to 0.9.0 wrote, so they are spelled out here. */
    @Test
    fun `a widget placed before the upgrade keeps the shared configuration it had`() {
        prefs.edit {
            putString("actions", "GEMINI,MIC")
            putString("order", "LENS,GEMINI,MIC")
            putInt("opacity_percent", 35)
        }

        assertEquals(listOf(GEMINI, MIC), store.actions(FIRST))
        assertEquals(listOf(LENS, GEMINI, MIC), store.displayOrder(FIRST).take(3))
        assertEquals(35, store.opacityPercent(FIRST))
    }

    @Test
    fun `changing a widget does not change what new widgets start from`() {
        store.setArrangement(TEMPLATE, order = listOf(MIC, LENS), enabled = listOf(MIC, LENS))

        store.setArrangement(FIRST, order = listOf(SEARCH), enabled = listOf(SEARCH))

        assertEquals(listOf(MIC, LENS), store.actions(TEMPLATE))
        assertEquals(listOf(MIC, LENS), store.actions(SECOND))
    }

    @Test
    fun `confirming edits saves the order, the buttons and the opacity`() {
        store.save(FIRST, shown = SHOWN, edited = WidgetLook(listOf(LENS, MIC), listOf(MIC), 20))

        assertEquals(listOf(LENS, MIC), store.displayOrder(FIRST).take(2))
        assertEquals(listOf(MIC), store.actions(FIRST))
        assertEquals(20, store.opacityPercent(FIRST))
    }

    /** The buttons are the same before and after, so only the order can tell there was an edit. */
    @Test
    fun `confirming saves a switched-off row that was moved`() {
        store.save(FIRST, shown = SHOWN, edited = SHOWN.copy(order = listOf(MIC, SEARCH, LENS)))

        assertEquals(listOf(MIC, SEARCH, LENS), store.displayOrder(FIRST).take(3))
    }

    /** Live stands for any action that is stored but not shown, being unavailable for now. */
    @Test
    fun `confirming without touching the buttons keeps the ones that are hidden`() {
        store.setArrangement(
            FIRST,
            order = listOf(GEMINI_LIVE, SEARCH, LENS, MIC),
            enabled = listOf(GEMINI_LIVE, SEARCH, LENS),
        )

        store.save(FIRST, shown = SHOWN, edited = SHOWN)
        store.save(FIRST, shown = SHOWN, edited = SHOWN.copy(opacityPercent = 20))

        assertEquals(listOf(GEMINI_LIVE, SEARCH, LENS), store.actions(FIRST))
        assertEquals(listOf(GEMINI_LIVE, SEARCH, LENS, MIC), store.displayOrder(FIRST).take(4))
        assertEquals(20, store.opacityPercent(FIRST))
    }

    @Test
    fun `removing a widget erases everything saved for it and nothing else`() {
        store.setOpacityPercent(TEMPLATE, 80)
        store.setArrangement(SECOND, order = listOf(MIC), enabled = listOf(MIC))
        val before = prefs.all
        store.setArrangement(FIRST, order = listOf(LENS), enabled = listOf(LENS))
        store.setOpacityPercent(FIRST, 20)

        store.delete(intArrayOf(FIRST))

        assertEquals(before, prefs.all)
    }

    @Test
    fun `a restored widget keeps its configuration under its new id`() {
        store.setArrangement(FIRST, order = listOf(LENS, MIC), enabled = listOf(LENS))
        store.setOpacityPercent(FIRST, 20)

        store.move(intArrayOf(FIRST), intArrayOf(RESTORED))

        assertEquals(listOf(LENS), store.actions(RESTORED))
        assertEquals(listOf(LENS, MIC), store.displayOrder(RESTORED).take(2))
        assertEquals(20, store.opacityPercent(RESTORED))
        assertEquals(WidgetConfig.DEFAULT_ACTIONS, store.actions(FIRST))
    }

    /** Ids are handed out afresh on the new device, so the two sets can overlap. */
    @Test
    fun `restoring survives a new id that was another widget's old one`() {
        store.setOpacityPercent(FIRST, 10)
        store.setOpacityPercent(SECOND, 20)

        store.move(intArrayOf(FIRST, SECOND), intArrayOf(SECOND, RESTORED))

        assertEquals(10, store.opacityPercent(SECOND))
        assertEquals(20, store.opacityPercent(RESTORED))
    }

    /** An unconfigured widget must not inherit what an overlapping old id left behind. */
    @Test
    fun `restoring an unconfigured widget onto another's old id leaves it unconfigured`() {
        store.setOpacityPercent(SECOND, 20)

        store.move(intArrayOf(FIRST, SECOND), intArrayOf(SECOND, RESTORED))

        assertEquals(WidgetConfig.DEFAULT_OPACITY_PERCENT, store.opacityPercent(SECOND))
        assertEquals(20, store.opacityPercent(RESTORED))
    }

    private companion object {
        val SHOWN = WidgetLook(listOf(SEARCH, LENS, MIC), listOf(SEARCH, LENS), 90)
        val TEMPLATE: Int? = null
        const val FIRST = 7
        const val SECOND = 8
        const val RESTORED = 70
    }
}
