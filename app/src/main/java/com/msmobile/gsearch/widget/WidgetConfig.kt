package com.msmobile.gsearch.widget

/**
 * The rules for what a widget shows, in what order, and how see-through it is — plus the
 * settings list's own arrangement, which covers the rows the bar does not show.
 *
 * Nothing here knows about a particular widget; [WidgetConfigStore] keeps one configuration
 * per widget and applies these rules to it.
 */
object WidgetConfig {

    /** Slot positions the layout provides. More actions than this cannot be shown. */
    const val MAX_ACTIONS = 4

    /**
     * How much of the screen's width a widget has to cover to be two, three and four cells
     * wide — see [cellsWide].
     *
     * Launchers report a size in dp, never in cells, and a cell is anywhere from 60dp to
     * 100dp, so no fixed dp width works. Phones do share having four or five columns, and
     * these fall between the two: two cells of four cover less than three of five do.
     */
    private val CELL_BREAKPOINTS = listOf(0.29f, 0.505f, 0.70f)

    /**
     * No phone's cell is wider than this, so a widget holds at least one icon per this much.
     * Only matters on tablets, whose extra columns make [CELL_BREAKPOINTS] count low.
     */
    private const val WIDEST_PHONE_CELL_DP = 100

    /** Matches the stock Google bar. Gemini is available but off until asked for. */
    val DEFAULT_ACTIONS = listOf(WidgetAction.SEARCH, WidgetAction.MIC, WidgetAction.LENS)

    /** Slightly see-through, which is how the stock bar looks over a wallpaper. */
    const val DEFAULT_OPACITY_PERCENT = 90

    /** Fully opaque, and the top of the range the settings slider offers. */
    const val MAX_OPACITY_PERCENT = 100

    /** Shared by the preferences store and the widget's own state, which mirrors it. */
    fun serialiseActions(actions: List<WidgetAction>): String =
        actions.distinct().take(MAX_ACTIONS).joinToString(",") { it.name }

    /**
     * As [serialiseActions], without the [MAX_ACTIONS] cap: the cap is on how many actions
     * the bar can show, and the settings list has to offer the ones that do not fit.
     */
    fun serialiseOrder(order: List<WidgetAction>): String =
        order.distinct().joinToString(",") { it.name }

    /**
     * The stored arrangement, reconciled against the actions this build actually has.
     *
     * [enabled] is what the list falls back to when nothing is stored — a preference
     * written before the order was persisted — and reproduces what that build showed, so
     * an upgrade does not rearrange anybody's list. Appending [WidgetAction.entries] after
     * both covers the other direction: an action added in a later build is not in anyone's
     * stored order yet, and dropping it would leave it out of the settings list entirely.
     */
    fun parseOrder(stored: String?, enabled: List<WidgetAction>): List<WidgetAction> {
        val saved = stored.orEmpty().split(",")
            .mapNotNull { name -> WidgetAction.entries.firstOrNull { it.name == name } }
        return (saved + enabled + WidgetAction.entries).distinct()
    }

    /**
     * What a widget starts with, for the rows in [shown] only: the settings list leaves out
     * actions this device cannot perform, and going back to the defaults must not bring their
     * rows in.
     */
    fun defaultLook(shown: List<WidgetAction>): WidgetLook = WidgetLook(
        order = parseOrder(stored = null, enabled = DEFAULT_ACTIONS).filter { it in shown },
        actions = DEFAULT_ACTIONS,
        opacityPercent = DEFAULT_OPACITY_PERCENT,
    )

    fun parseActions(stored: String?): List<WidgetAction> {
        if (stored == null) return DEFAULT_ACTIONS
        val parsed = stored.split(",")
            .mapNotNull { name -> WidgetAction.entries.firstOrNull { it.name == name } }
            .distinct()
            .take(MAX_ACTIONS)
        return parsed.ifEmpty { DEFAULT_ACTIONS }
    }

    /**
     * [actions] without the ones this device cannot perform, for display only — what is
     * stored is left alone, so a hidden action reappears when it becomes available.
     *
     * Falls back to the available defaults when filtering empties the list: a bar whose
     * only button is unavailable must still show something, and [backgroundActionIn]
     * calls `first()`. The defaults need nothing beyond the Google app, so they survive it.
     */
    fun availableOnly(
        actions: List<WidgetAction>,
        isAvailable: (WidgetAction) -> Boolean,
    ): List<WidgetAction> =
        actions.filter(isAvailable).ifEmpty { DEFAULT_ACTIONS.filter(isAvailable) }

    /**
     * How many launcher cells a widget [widgetWidthDp] wide spans, which is how many icons
     * it shows. Never below one, because [backgroundActionIn] calls `first()` on them.
     *
     * A launcher that reports no width gets [MAX_ACTIONS]: crowded icons are better than
     * missing ones.
     *
     * @param screenWidthDp the screen's width in the orientation [widgetWidthDp] is for.
     */
    fun cellsWide(widgetWidthDp: Int, screenWidthDp: Int): Int {
        if (widgetWidthDp <= 0 || screenWidthDp <= 0) return MAX_ACTIONS
        val covered = widgetWidthDp.toFloat() / screenWidthDp
        val cells = 1 + CELL_BREAKPOINTS.count { covered >= it }
        return maxOf(cells, widgetWidthDp / WIDEST_PHONE_CELL_DP)
    }

    /**
     * What tapping the bar between the icons does.
     *
     * Search when it is enabled, matching the stock bar, so the habit of tapping anywhere
     * on the pill to type a query keeps working no matter where Search sits in the order.
     * Falls back to the first action rather than doing nothing when Search is switched off.
     */
    fun backgroundActionIn(actions: List<WidgetAction>): WidgetAction =
        if (WidgetAction.SEARCH in actions) WidgetAction.SEARCH else actions.first()
}
