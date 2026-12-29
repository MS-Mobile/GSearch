package com.msmobile.gsearch.widget

// Two imports below are easy to "correct" to the wrong package, so the reasons live here
// rather than inline — ktlint cannot sort an import list with comments inside it:
//  - actionStartActivity is taken from androidx.glance.appwidget.action, not the core
//    action package: starting an arbitrary Intent needs a real RemoteViews host.
//  - ColorProvider is taken from androidx.glance.color, not androidx.glance.unit. Only the
//    day/night pair can carry a runtime alpha and a night variant; the unit one takes a
//    single colour or a resource id and can do neither.
import android.appwidget.AppWidgetManager
import android.content.Context
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import androidx.glance.GlanceId
import androidx.glance.GlanceModifier
import androidx.glance.LocalSize
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.GlanceAppWidgetManager
import androidx.glance.appwidget.LocalAppWidgetOptions
import androidx.glance.appwidget.SizeMode
import androidx.glance.appwidget.provideContent
import androidx.glance.appwidget.state.getAppWidgetState
import androidx.glance.appwidget.state.updateAppWidgetState
import androidx.glance.currentState
import androidx.glance.layout.Alignment
import androidx.glance.layout.Box
import androidx.glance.layout.fillMaxSize
import androidx.glance.state.PreferencesGlanceStateDefinition

/**
 * The search bar, composed rather than inflated.
 *
 * The gain over the RemoteViews version is that the row of buttons is a real list: actions
 * are emitted by iterating the configuration, so there is no fixed set of slot views to
 * declare, no hiding of unused ones, and no [WidgetConfig.MAX_ACTIONS] ceiling imposed by
 * the layout. The ceiling is kept anyway, because a widget still cannot grow its own cell
 * and past four icons they simply crowd.
 */
class GSearchGlanceWidget(
    /** Null builds the platform source from the context the widget is composed with. */
    private val wallpaperColorSource: WallpaperColorSource? = null,
) : GlanceAppWidget() {

    // Recompose when the user resizes, so the bar tracks the width it is actually given.
    override val sizeMode = SizeMode.Exact

    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val wallpaper = wallpaperColorSource ?: SystemWallpaperColorSource(context)
        val config = WidgetConfigStore(context)
        val appWidgetId = GlanceAppWidgetManager(context).getAppWidgetId(id)
        provideContent {
            // The configuration is mirrored into the widget's Glance state and read back
            // from there, rather than read straight out of SharedPreferences.
            //
            // Two things forced that, both measured rather than assumed. provideGlance is
            // a session function — it runs once when the session opens, so anything read
            // in it and captured stays frozen for the session's life. Moving the reads in
            // here was not enough either: a plain SharedPreferences read is not Compose
            // state, so update() finds nothing invalidated and skips recomposition. Either
            // way the widget sat exactly one edit behind. currentState is observable, so
            // writing it is what actually makes the widget redraw.
            //
            // The fallback matters for a widget that was only just placed: it has no state of
            // its own yet, so it reads the saved configuration directly.
            val state = currentState<Preferences>()
            val stored = state[KEY_ACTIONS]?.let(WidgetConfig::parseActions)
                ?: config.actions(appWidgetId)
            // The minimum width is the portrait one, and is used for both orientations
            // because the widget spans the same cells in each.
            val cells = WidgetConfig.cellsWide(
                widgetWidthDp = LocalAppWidgetOptions.current
                    .getInt(AppWidgetManager.OPTION_APPWIDGET_MIN_WIDTH),
                screenWidthDp = context.resources.configuration.smallestScreenWidthDp,
            )
            // Trimmed here and not in what is stored, so widening the widget brings the
            // hidden icons back.
            val actions = WidgetConfig.availableOnly(stored) { it.isAvailable(context) }
                .take(cells)
            val opacityPercent = state[KEY_OPACITY] ?: config.opacityPercent(appWidgetId)
            // Mirrored like the rest, for the same reason: a direct read is not observable,
            // so a session already open would keep judging against the old wallpaper.
            val wallpaperColor = state[KEY_WALLPAPER_COLOR]?.let { Color(it) }
                ?: wallpaper.primaryColor()
            val suspended = state[KEY_SUSPENDED]
                ?: AppSuspension.suspendedActions(context).names()

            // Centres the circle a single cell gets, which is narrower than the cell.
            Box(modifier = GlanceModifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                GSearchBar(
                    actions = actions,
                    opacity = opacityPercent / 100f,
                    barAction = WidgetConfig.backgroundActionIn(actions),
                    wallpaperColor = wallpaperColor,
                    suspendedActions = actions.filter { it.name in suspended }.toSet(),
                    circleSize = if (cells == 1) circleSizeIn(LocalSize.current) else null,
                )
            }
        }
    }

    companion object {
        val KEY_ACTIONS = stringPreferencesKey("actions")
        val KEY_OPACITY = intPreferencesKey("opacity_percent")
        val KEY_WALLPAPER_COLOR = intPreferencesKey("wallpaper_color")
        val KEY_SUSPENDED = stringSetPreferencesKey("suspended_actions")

        /**
         * Copies each placed widget's saved configuration into its own Glance state.
         *
         * Writing the state is what triggers recomposition; [GlanceAppWidget.updateAll]
         * alone does not, since nothing it observes would have changed.
         */
        suspend fun pushConfig(
            context: Context,
            wallpaperColorSource: WallpaperColorSource = SystemWallpaperColorSource(context),
        ) {
            val config = WidgetConfigStore(context)
            val manager = GlanceAppWidgetManager(context)
            val wallpaperColor = wallpaperColorSource.primaryColor()?.toArgb()
            val suspended = AppSuspension.suspendedActions(context).names()
            manager.getGlanceIds(GSearchGlanceWidget::class.java)
                .forEach { id ->
                    val appWidgetId = manager.getAppWidgetId(id)
                    // Filtered here, not only at composition: availability is not Compose state,
                    // so a change to it alone would not redraw the widget. Writing the filtered
                    // list makes "Gemini was updated" a state change like any edit. Only the
                    // mirror is filtered — the saved preference keeps the action for when it
                    // returns.
                    val actions = WidgetConfig.availableOnly(config.actions(appWidgetId)) {
                        it.isAvailable(context)
                    }
                    updateAppWidgetState(context, id) { state ->
                        state[KEY_ACTIONS] = WidgetConfig.serialiseActions(actions)
                        state[KEY_OPACITY] = config.opacityPercent(appWidgetId)
                        state[KEY_SUSPENDED] = suspended
                        if (wallpaperColor != null) {
                            state[KEY_WALLPAPER_COLOR] = wallpaperColor
                        } else {
                            state.remove(KEY_WALLPAPER_COLOR)
                        }
                    }
                }
        }

        /** Whether any placed widget was last drawn with different buttons greyed out. */
        suspend fun isSuspensionOutdated(context: Context): Boolean {
            val suspended = AppSuspension.suspendedActions(context).names()
            return GlanceAppWidgetManager(context).getGlanceIds(GSearchGlanceWidget::class.java)
                .any { id ->
                    val state = getAppWidgetState(context, PreferencesGlanceStateDefinition, id)
                    state[KEY_SUSPENDED] != suspended
                }
        }

        private fun Set<WidgetAction>.names(): Set<String> = map { it.name }.toSet()
    }
}
