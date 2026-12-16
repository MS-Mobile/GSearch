package com.msmobile.gsearch.config

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class ConfigTargetTest {

    @Test
    fun `with no widget placed it sets up a new one`() {
        assertEquals(ConfigTarget.NewWidget, configTarget(chosen = null, placed = emptyList()))
    }

    @Test
    fun `with one widget placed it edits that widget`() {
        assertEquals(ConfigTarget.Widget(7), configTarget(chosen = null, placed = listOf(7)))
    }

    @Test
    fun `with several widgets placed it asks which one`() {
        assertEquals(
            ConfigTarget.Choose(listOf(7, 8)),
            configTarget(chosen = null, placed = listOf(7, 8)),
        )
    }

    @Test
    fun `widgets are offered in the order they were added`() {
        assertEquals(
            ConfigTarget.Choose(listOf(7, 8, 9)),
            configTarget(chosen = null, placed = listOf(9, 7, 8)),
        )
    }

    @Test
    fun `a chosen widget is edited however many are placed`() {
        assertEquals(ConfigTarget.Widget(8), configTarget(chosen = 8, placed = listOf(7, 8)))
    }

    /** Saving for a removed widget would leave a configuration nothing ever erases. */
    @Test
    fun `a chosen widget that has since been removed is not edited`() {
        assertEquals(ConfigTarget.NewWidget, configTarget(chosen = 8, placed = emptyList()))
        assertEquals(ConfigTarget.Widget(7), configTarget(chosen = 8, placed = listOf(7)))
    }

    @Test
    fun `a widget added next to others is the one to edit`() {
        assertEquals(9, addedWidget(before = setOf(7, 8), placed = listOf(9, 7, 8)))
    }

    @Test
    fun `nothing is added until a new widget shows up`() {
        assertNull(addedWidget(before = setOf(7, 8), placed = listOf(7, 8)))
        assertNull(addedWidget(before = setOf(7, 8), placed = listOf(7)))
    }

    @Test
    fun `the first widget is not picked, as there is no list to go back to`() {
        assertNull(addedWidget(before = emptySet(), placed = listOf(7)))
    }
}
