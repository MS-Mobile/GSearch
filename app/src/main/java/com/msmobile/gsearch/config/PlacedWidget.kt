package com.msmobile.gsearch.config

import com.msmobile.gsearch.widget.WidgetAction

/**
 * One placed widget as the picker draws it.
 *
 * @param actions the buttons it actually shows, so those that do not fit are left out.
 * @param cells how many launcher cells wide it is, which sets the width of its preview. Two
 *  widgets with the same buttons are often told apart by their size alone.
 */
data class PlacedWidget(
    val appWidgetId: Int,
    val actions: List<WidgetAction>,
    val opacityPercent: Int,
    val cells: Int,
)
