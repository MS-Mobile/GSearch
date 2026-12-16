package com.msmobile.gsearch.config

/**
 * The id of the widget the settings screen should edit, or null to edit what new widgets
 * start from.
 *
 * A widget's own settings entry says which widget it is for. The launcher icon does not, so
 * it only edits a placed widget when there is exactly one it could mean; guessing between
 * several would change one the user was not thinking of.
 *
 * @param requested the widget the screen was opened for, or null from the launcher icon.
 * @param placed every widget on a home screen. [requested] is ignored when it is not among
 *  them: it has been removed, and saving for it would leave something nothing ever erases.
 */
fun widgetToConfigure(requested: Int?, placed: List<Int>): Int? =
    requested?.takeIf { it in placed } ?: placed.singleOrNull()
