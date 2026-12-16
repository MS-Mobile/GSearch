package com.msmobile.gsearch.config

import android.appwidget.AppWidgetManager
import android.content.ComponentName
import android.content.Intent
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.annotation.ChecksSdkIntAtLeast
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import com.msmobile.gsearch.widget.GSearchWidgetProvider
import com.msmobile.gsearch.widget.WidgetConfig
import com.msmobile.gsearch.widget.WidgetConfigStore
import com.msmobile.gsearch.widget.WidgetLook
import com.msmobile.gsearch.widget.WidgetRefresh
import kotlinx.coroutines.launch

/**
 * The app's only screen: which buttons the widget shows, in what order, and how
 * see-through it is.
 *
 * Serves two entry points with the same UI — the launcher icon, and the launcher's
 * long-press "settings" entry on the widget itself (declared as `android:configure`).
 * The second says which widget it is for and edits only that one. The first cannot, so with
 * several widgets placed it asks: see [configTarget].
 */
class ConfigActivity : ComponentActivity() {

    private val store by lazy { WidgetConfigStore(this) }

    private var target by mutableStateOf<ConfigTarget>(ConfigTarget.NewWidget)

    /** The widget tapped in the picker; null until one is, and again after going back. */
    private var picked by mutableStateOf<Int?>(null)

    /** Counts the times the app has been left, so that each visit can start from what is saved. */
    private var visit by mutableIntStateOf(0)

    /** The widgets there were when the user asked to add another; null when they have not. */
    private var placedBeforeAdding: Set<Int>? = null

    /**
     * Redraws the bar on every visit, not only when edits are confirmed: an action's
     * availability can change behind our back (the Gemini app updated, disabled or removed),
     * nothing else tells the widget, and opening the app is the natural thing to try when a
     * button is missing.
     *
     * onStart rather than onCreate, because reopening the app usually brings back the
     * existing instance without creating it again — measured: a refresh placed in onCreate
     * never ran on the second visit, and the bar kept a button for a disabled Gemini.
     */
    override fun onStart() {
        super.onStart()
        WidgetRefresh.request(this)
    }

    /**
     * Widgets come and go while this screen is in the background, most directly through its own
     * "add to home screen" button, and that can change which one it should be editing.
     *
     * onResume rather than onStart, because the launcher's pin dialog only pauses the activity.
     */
    override fun onResume() {
        super.onResume()
        resolveTarget()
    }

    /**
     * Forgets the picked widget once the app is left, so that coming back asks again. Without
     * this the screen would open on whichever widget was edited last, with nothing to say so.
     *
     * Unconfirmed edits go the same way. Leaving does not do that by itself: since Android 12,
     * Back only sends an app opened from its icon to the background, so the same instance, edits
     * and all, is what comes back.
     */
    override fun onStop() {
        super.onStop()
        if (!isChangingConfigurations) {
            picked = null
            visit++
        }
    }

    override fun onSaveInstanceState(outState: Bundle) {
        super.onSaveInstanceState(outState)
        picked?.let { outState.putInt(KEY_PICKED, it) }
        outState.putInt(KEY_VISIT, visit)
        placedBeforeAdding?.let { outState.putIntArray(KEY_PLACED_BEFORE, it.toIntArray()) }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // The widget's glyph colour depends on the wallpaper, and no broadcast reaches the
        // app when that changes. Opening the settings is the natural thing to do when the
        // icons look wrong, so it re-renders every widget against the current wallpaper.
        WidgetRefresh.request(this)

        // When the launcher starts this to configure a widget it is waiting on a result,
        // and treats anything other than RESULT_OK as "the user backed out" — which for a
        // freshly dropped widget means silently deleting it. Settled up front rather than
        // on the way out, because backing out is always a valid way to finish: it discards the
        // edits, never the widget.
        val requested = requestedWidget()
        if (requested != null) {
            setResult(
                RESULT_OK,
                Intent().putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, requested),
            )
        }

        picked = savedInstanceState?.takeIf { KEY_PICKED in it.keySet() }?.getInt(KEY_PICKED)
        visit = savedInstanceState?.getInt(KEY_VISIT) ?: 0
        placedBeforeAdding = savedInstanceState?.getIntArray(KEY_PLACED_BEFORE)?.toSet()
        lifecycleScope.launch {
            repeatOnLifecycle(Lifecycle.State.RESUMED) {
                GSearchWidgetProvider.placementChanges.collect { resolveTarget() }
            }
        }
        resolveTarget()
        setContent {
            GSearchTheme {
                when (val current = target) {
                    is ConfigTarget.Choose -> WidgetPicker(current.appWidgetIds)

                    is ConfigTarget.Widget -> {
                        BackHandler(enabled = picked != null) { pick(null) }
                        // The screen holds its own state, so a different widget needs a fresh one,
                        // and so does a new visit. The keys also tell apart what the screen has
                        // saved for a recreated activity.
                        key(visit) {
                            key(current.appWidgetId) { WidgetSettings(current.appWidgetId) }
                        }
                    }

                    ConfigTarget.NewWidget -> key(visit) { WidgetSettings(appWidgetId = null) }
                }
            }
        }
    }

    @Composable
    private fun WidgetPicker(appWidgetIds: List<Int>) {
        WidgetPickerScreen(
            widgets = appWidgetIds.map(::placedWidget),
            showAddAnother = canPinWidget(),
            onPick = ::pick,
            onAddAnother = ::requestPinWidget,
        )
    }

    /** @param appWidgetId null sets up what the first widget will start from. */
    @Composable
    private fun WidgetSettings(appWidgetId: Int?) {
        val isPicked = picked != null
        val saved = savedLook(appWidgetId)
        ConfigScreen(
            initialOrder = saved.order,
            initialActions = saved.actions,
            initialOpacity = saved.opacityPercent,
            showAddToHomeScreen = appWidgetId == null && canPinWidget(),
            onAddToHomeScreen = { edited ->
                // Before the launcher is asked, because a new widget draws itself from this.
                save(appWidgetId, edited)
                requestPinWidget()
            },
            onDone = { edited ->
                // Before going back to the list, which draws each widget as it is saved.
                save(appWidgetId, edited)
                // From the picker, the list is where the user came from and may have more to
                // change.
                if (isPicked) pick(null) else finish()
            },
            onAddAnother = ::requestPinWidget,
            // Only when the app was opened for its one widget. A widget's own settings entry
            // is about that widget, and the picker has this button itself.
            showAddAnother = appWidgetId != null && requestedWidget() == null &&
                !isPicked && canPinWidget(),
            widgetNumber = if (isPicked) {
                placedWidgets().sorted().indexOf(
                    appWidgetId,
                ) + 1
            } else {
                null
            },
            onBack = if (isPicked) ({ pick(null) }) else null,
        )
    }

    /** What is saved for a widget, as far as this device can show it. */
    private fun savedLook(appWidgetId: Int?) = WidgetLook(
        // Unavailable actions are left out of the list entirely rather than
        // shown disabled: there is nothing the user could do to switch them on.
        order = store.displayOrder(appWidgetId).filter { it.isAvailable(this) },
        actions = WidgetConfig.availableOnly(store.actions(appWidgetId)) { it.isAvailable(this) },
        opacityPercent = store.opacityPercent(appWidgetId),
    )

    private fun save(appWidgetId: Int?, edited: WidgetLook) {
        store.save(appWidgetId, shown = savedLook(appWidgetId), edited = edited)
        WidgetRefresh.request(this)
    }

    private fun placedWidget(appWidgetId: Int): PlacedWidget {
        val cells = WidgetConfig.cellsWide(
            widgetWidthDp = AppWidgetManager.getInstance(this).getAppWidgetOptions(appWidgetId)
                .getInt(AppWidgetManager.OPTION_APPWIDGET_MIN_WIDTH),
            screenWidthDp = resources.configuration.smallestScreenWidthDp,
        )
        return PlacedWidget(
            appWidgetId = appWidgetId,
            actions = WidgetConfig.availableOnly(store.actions(appWidgetId)) {
                it.isAvailable(this)
            }.take(cells),
            opacityPercent = store.opacityPercent(appWidgetId),
            cells = cells,
        )
    }

    private fun pick(appWidgetId: Int?) {
        picked = appWidgetId
        resolveTarget()
    }

    private fun resolveTarget() {
        val placed = placedWidgets()
        // A widget just added from here is the one to set up next, so go straight to it.
        placedBeforeAdding?.let { before ->
            addedWidget(before, placed)?.let {
                picked = it
                placedBeforeAdding = null
            }
        }
        target = configTarget(chosen = requestedWidget() ?: picked, placed = placed)
    }

    /** The widget whose settings entry opened this screen; null from the launcher icon. */
    private fun requestedWidget(): Int? = intent
        ?.getIntExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, AppWidgetManager.INVALID_APPWIDGET_ID)
        ?.takeIf { it != AppWidgetManager.INVALID_APPWIDGET_ID }

    private fun placedWidgets(): List<Int> =
        AppWidgetManager.getInstance(this).getAppWidgetIds(widgetProvider()).toList()

    private fun widgetProvider() = ComponentName(this, GSearchWidgetProvider::class.java)

    /**
     * Whether the current launcher can be asked to place a widget. Pixel Launcher and One
     * UI both can; some third-party launchers cannot, and get the Done button instead of one
     * that does nothing.
     */
    // The annotation is what lets lint see that requestPinWidget's API-26 call is guarded.
    // Without it the guard is a plain Boolean helper, lint cannot follow it across the call
    // boundary, and the requestPinAppWidget call below reads as an unguarded NewApi error.
    @ChecksSdkIntAtLeast(api = Build.VERSION_CODES.O)
    private fun canPinWidget(): Boolean = Build.VERSION.SDK_INT >= Build.VERSION_CODES.O &&
        AppWidgetManager.getInstance(this).isRequestPinAppWidgetSupported

    private fun requestPinWidget() {
        if (!canPinWidget()) return
        placedBeforeAdding = placedWidgets().toSet()
        AppWidgetManager.getInstance(this).requestPinAppWidget(
            widgetProvider(),
            null,
            null,
        )
    }

    private companion object {
        const val KEY_PICKED = "picked_widget"
        const val KEY_VISIT = "visit"
        const val KEY_PLACED_BEFORE = "placed_before_adding"
    }
}

/**
 * Deliberately not a dynamic-colour theme. The widget's own palette is fixed to match the
 * stock Google bar, and a settings screen that recoloured itself from the wallpaper would
 * make the preview a misleading guide to what lands on the home screen.
 */
@Composable
fun GSearchTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = if (isSystemInDarkTheme()) darkColorScheme() else lightColorScheme(),
        content = content,
    )
}
