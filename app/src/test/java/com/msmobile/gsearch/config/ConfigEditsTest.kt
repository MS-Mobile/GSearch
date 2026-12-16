package com.msmobile.gsearch.config

import androidx.compose.runtime.saveable.SaverScope
import com.msmobile.gsearch.widget.WidgetAction.GEMINI
import com.msmobile.gsearch.widget.WidgetAction.LENS
import com.msmobile.gsearch.widget.WidgetAction.MIC
import com.msmobile.gsearch.widget.WidgetAction.SEARCH
import com.msmobile.gsearch.widget.WidgetLook
import org.junit.Assert.assertEquals
import org.junit.Test

/** Covers what the settings screen holds between an edit and the tap that confirms it. */
class ConfigEditsTest {

    private val initial = WidgetLook(
        order = listOf(SEARCH, MIC, LENS, GEMINI),
        actions = listOf(SEARCH, MIC, LENS),
        opacityPercent = 90,
    )

    /** What [WidgetLook] comparisons rely on to tell that there is nothing to save. */
    @Test
    fun `untouched edits are the look they started from`() {
        assertEquals(initial, ConfigEdits(initial).look)
    }

    @Test
    fun `a row keeps its place when switched off and on again`() {
        val edits = ConfigEdits(initial)

        edits.setEnabled(MIC, false)
        assertEquals(initial.copy(actions = listOf(SEARCH, LENS)), edits.look)

        edits.setEnabled(MIC, true)
        assertEquals(initial, edits.look)
    }

    @Test
    fun `moving a row moves its button with it`() {
        val edits = ConfigEdits(initial)

        edits.move(from = 2, to = 0)

        assertEquals(listOf(LENS, SEARCH, MIC, GEMINI), edits.look.order)
        assertEquals(listOf(LENS, SEARCH, MIC), edits.look.actions)
    }

    @Test
    fun `replacing the edits leaves nothing of the old ones`() {
        val edits = ConfigEdits(initial)
        edits.move(from = 0, to = 3)
        edits.setEnabled(GEMINI, true)
        edits.opacity.value = 20f

        edits.replaceWith(initial)

        assertEquals(initial, edits.look)
    }

    /** The rows left out here are the ones this device cannot perform; they must stay out. */
    @Test
    fun `edits survive the activity being recreated`() {
        val edits = ConfigEdits(initial)
        edits.move(from = 3, to = 0)
        edits.setEnabled(GEMINI, true)
        edits.setEnabled(SEARCH, false)
        edits.opacity.value = 35f

        val restored = recreated(edits)

        assertEquals(
            WidgetLook(
                order = listOf(GEMINI, SEARCH, MIC, LENS),
                actions = listOf(GEMINI, MIC, LENS),
                opacityPercent = 35,
            ),
            restored.look,
        )
    }

    private fun recreated(edits: ConfigEdits): ConfigEdits {
        val saved = with(ConfigEdits.Saver) { SaverScope { true }.save(edits) }
        return checkNotNull(ConfigEdits.Saver.restore(checkNotNull(saved)))
    }
}
