package com.msmobile.gsearch.config

/** What the settings screen is for this time round. */
sealed interface ConfigTarget {

    /** No widget is placed yet, so what is edited is what the first one will start from. */
    data object NewWidget : ConfigTarget

    data class Widget(val appWidgetId: Int) : ConfigTarget

    /** Several could be meant, and only the user knows which. */
    data class Choose(val appWidgetIds: List<Int>) : ConfigTarget
}

/**
 * Decides what the settings screen edits.
 *
 * @param chosen the widget whose own settings entry opened the screen, or the one picked from
 *  [ConfigTarget.Choose]; null when neither has happened. Ignored when it is not among
 *  [placed]: it has been removed, and saving for it would leave something nothing ever erases.
 * @param placed every widget on a home screen. Ids only ever go up, so sorting them puts the
 *  widgets in the order they were added.
 */
fun configTarget(chosen: Int?, placed: List<Int>): ConfigTarget = when {
    chosen != null && chosen in placed -> ConfigTarget.Widget(chosen)
    placed.isEmpty() -> ConfigTarget.NewWidget
    placed.size == 1 -> ConfigTarget.Widget(placed.single())
    else -> ConfigTarget.Choose(placed.sorted())
}

/**
 * The widget that has appeared since the user asked to add another, or null while none has.
 *
 * @param before the widgets that were placed when they asked; empty for a first widget, which
 *  needs no choosing because it is the only one.
 */
fun addedWidget(before: Set<Int>, placed: List<Int>): Int? =
    if (before.isEmpty()) null else placed.filterNot { it in before }.maxOrNull()
