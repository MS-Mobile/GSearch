package com.msmobile.gsearch.widget

import android.content.Context
import android.content.SharedPreferences
import androidx.core.content.edit

/**
 * Everything the settings screen can change about a widget.
 *
 * @param order every row of the settings list, switched-off ones included.
 * @param actions the enabled ones among them, in the same order.
 */
data class WidgetLook(
    val order: List<WidgetAction>,
    val actions: List<WidgetAction>,
    val opacityPercent: Int,
)

/**
 * Where each widget's configuration is saved, under that widget's own id.
 *
 * Every function taking a nullable id accepts null for the template: what a widget shows
 * until it is configured itself. The template lives under the plain key names, which are
 * the ones builds up to 0.9.0 used for the single configuration all widgets shared. That is
 * what carries an existing widget's look through the upgrade without a migration step.
 *
 * An unconfigured widget reads the template live, so changing the template changes that
 * widget too. The settings screen only edits it while no widget is placed.
 */
class WidgetConfigStore(private val prefs: SharedPreferences) {

    constructor(context: Context) : this(context.getSharedPreferences(PREFS, Context.MODE_PRIVATE))

    /**
     * The enabled actions in display order.
     *
     * Falls back to the defaults when nothing is stored or the stored value has decayed to
     * nothing — an empty bar is never a useful state, and the settings screen refuses to
     * save one, so this can only be reached by a corrupt or hand-edited preference.
     */
    fun actions(appWidgetId: Int?): List<WidgetAction> =
        WidgetConfig.parseActions(prefs.getString(arrangementKey(KEY_ACTIONS, appWidgetId), null))

    /**
     * Every action in the order the settings list shows them, switched-off ones included.
     *
     * Stored separately from [actions] because that key holds only what the bar shows, so
     * it has nowhere to record where a switched-off row sits. Without this the list was
     * rebuilt on every open as "enabled first, then the rest in declaration order", which
     * silently discarded two things the user had done: dragging a row while it was
     * switched off, and switching a row off at all — the row jumped to the bottom next
     * time the screen was opened.
     */
    fun displayOrder(appWidgetId: Int?): List<WidgetAction> = WidgetConfig.parseOrder(
        stored = prefs.getString(arrangementKey(KEY_ORDER, appWidgetId), null),
        enabled = actions(appWidgetId),
    )

    /**
     * Saves what the user changed between [shown] and [edited], and only that.
     *
     * What is shown leaves out the actions this device cannot perform. Writing it back
     * unchanged would erase them from a widget the user only looked at, and they could no
     * longer return by themselves — see [WidgetAction.isAvailable].
     */
    fun save(appWidgetId: Int?, shown: WidgetLook, edited: WidgetLook) {
        if (edited.order != shown.order || edited.actions != shown.actions) {
            setArrangement(appWidgetId, edited.order, edited.actions)
        }
        if (edited.opacityPercent != shown.opacityPercent) {
            setOpacityPercent(appWidgetId, edited.opacityPercent)
        }
    }

    /**
     * Saves both halves of an arrangement — where every row sits, and which of them the
     * bar shows — in one edit.
     *
     * One function rather than two setters because the two keys have to agree: the
     * enabled actions appear in both, and a caller that wrote only one would leave the
     * settings list and the bar disagreeing about their order.
     */
    fun setArrangement(appWidgetId: Int?, order: List<WidgetAction>, enabled: List<WidgetAction>) {
        prefs.edit {
            putString(key(KEY_ORDER, appWidgetId), WidgetConfig.serialiseOrder(order))
            putString(key(KEY_ACTIONS, appWidgetId), WidgetConfig.serialiseActions(enabled))
        }
    }

    /** 100 means as designed — the pill drawable is opaque and alpha comes only from here. */
    fun opacityPercent(appWidgetId: Int?): Int {
        val template = prefs.getInt(KEY_OPACITY, WidgetConfig.DEFAULT_OPACITY_PERCENT)
        return prefs.getInt(key(KEY_OPACITY, appWidgetId), template)
            .coerceIn(0, WidgetConfig.MAX_OPACITY_PERCENT)
    }

    fun setOpacityPercent(appWidgetId: Int?, percent: Int) {
        prefs.edit {
            putInt(
                key(KEY_OPACITY, appWidgetId),
                percent.coerceIn(0, WidgetConfig.MAX_OPACITY_PERCENT),
            )
        }
    }

    /** Erases what was saved for widgets that have been removed from the home screen. */
    fun delete(appWidgetIds: IntArray) {
        prefs.edit {
            appWidgetIds.forEach { id -> ALL_KEYS.forEach { remove(key(it, id)) } }
        }
    }

    /**
     * Follows widgets to the ids a backup restore gave them; the arrays are parallel.
     *
     * Everything is read before anything is written, because the new ids are handed out
     * afresh and one can be another widget's old one.
     */
    fun move(oldIds: IntArray, newIds: IntArray) {
        val saved = prefs.all
        prefs.edit {
            oldIds.forEach { id -> ALL_KEYS.forEach { remove(key(it, id)) } }
            oldIds.zip(newIds).forEach { (oldId, newId) ->
                ALL_KEYS.forEach { name ->
                    when (val value = saved[key(name, oldId)]) {
                        is String -> putString(key(name, newId), value)
                        is Int -> putInt(key(name, newId), value)
                        else -> remove(key(name, newId))
                    }
                }
            }
        }
    }

    /**
     * The key to read one half of an arrangement from: the widget's own once it has one,
     * the template's until then. Decided by [KEY_ACTIONS] for both halves, so that a widget
     * never pairs its own buttons with the template's order.
     */
    private fun arrangementKey(name: String, appWidgetId: Int?): String =
        key(name, appWidgetId?.takeIf { prefs.contains(key(KEY_ACTIONS, it)) })

    private fun key(name: String, appWidgetId: Int?): String =
        if (appWidgetId == null) name else "$name.$appWidgetId"

    private companion object {
        const val PREFS = "gsearch_widget"
        const val KEY_ACTIONS = "actions"
        const val KEY_ORDER = "order"
        const val KEY_OPACITY = "opacity_percent"
        val ALL_KEYS = listOf(KEY_ACTIONS, KEY_ORDER, KEY_OPACITY)
    }
}
