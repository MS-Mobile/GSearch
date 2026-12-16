package com.msmobile.gsearch.config

import android.appwidget.AppWidgetManager
import android.content.ComponentName
import android.content.Intent
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.annotation.ChecksSdkIntAtLeast
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.msmobile.gsearch.widget.GSearchWidgetProvider
import com.msmobile.gsearch.widget.WidgetConfig
import com.msmobile.gsearch.widget.WidgetConfigStore
import com.msmobile.gsearch.widget.WidgetRefresh

/**
 * The app's only screen: which buttons the widget shows, in what order, and how
 * see-through it is.
 *
 * Serves two entry points with the same UI — the launcher icon, and the launcher's
 * long-press "settings" entry on the widget itself (declared as `android:configure`).
 * The second says which widget it is for and edits only that one. The first cannot, so what
 * it edits depends on how many widgets there are: see [widgetToConfigure].
 */
class ConfigActivity : ComponentActivity() {

    private val store by lazy { WidgetConfigStore(this) }

    /** The widget being edited; null edits what new widgets start from. */
    private var appWidgetId by mutableStateOf<Int?>(null)

    /** Whether to explain why the screen is not showing any of the placed widgets. */
    private var hasSeveralWidgets by mutableStateOf(false)

    /**
     * Redraws the bar on every visit, not only on edits: an action's availability can change
     * behind our back (the Gemini app updated, disabled or removed), nothing else tells the
     * widget, and opening the app is the natural thing to try when a button is missing.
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
        resolveWidget()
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
        // on the way out, because there is nothing here that can fail and every edit is
        // saved as it is made, so backing out is always a valid way to finish.
        val requested = requestedWidget()
        if (requested != null) {
            setResult(
                RESULT_OK,
                Intent().putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, requested),
            )
        }

        resolveWidget()
        setContent {
            GSearchTheme {
                // The screen holds its own state, so a different widget needs a fresh one.
                key(appWidgetId) { WidgetSettings(appWidgetId) }
            }
        }
    }

    @Composable
    private fun WidgetSettings(appWidgetId: Int?) {
        ConfigScreen(
            // Unavailable actions are left out of the list entirely rather than
            // shown disabled: there is nothing the user could do to switch them on.
            initialOrder = store.displayOrder(appWidgetId).filter { it.isAvailable(this) },
            initialActions = WidgetConfig.availableOnly(store.actions(appWidgetId)) {
                it.isAvailable(this)
            },
            initialOpacity = store.opacityPercent(appWidgetId),
            showAddToHomeScreen = appWidgetId == null && canPinWidget(),
            onArrangementChange = { order, actions ->
                save(appWidgetId) { store.setArrangement(appWidgetId, order, actions) }
            },
            onOpacityChange = { percent ->
                save(appWidgetId) { store.setOpacityPercent(appWidgetId, percent) }
            },
            onAddToHomeScreen = ::requestPinWidget,
            onDone = ::finish,
            showNewWidgetsHint = appWidgetId == null && hasSeveralWidgets,
        )
    }

    private fun save(appWidgetId: Int?, write: () -> Unit) {
        // Widgets nobody has configured still read the template, so they need their own copy
        // before it changes or they would change with it.
        if (appWidgetId == null) store.detachFromTemplate(placedWidgets())
        write()
        WidgetRefresh.request(this)
    }

    private fun resolveWidget() {
        val placed = placedWidgets().toList()
        appWidgetId = widgetToConfigure(requestedWidget(), placed)
        hasSeveralWidgets = placed.size > 1
    }

    /** The widget whose settings entry opened this screen; null from the launcher icon. */
    private fun requestedWidget(): Int? = intent
        ?.getIntExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, AppWidgetManager.INVALID_APPWIDGET_ID)
        ?.takeIf { it != AppWidgetManager.INVALID_APPWIDGET_ID }

    private fun placedWidgets(): IntArray =
        AppWidgetManager.getInstance(this).getAppWidgetIds(widgetProvider())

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
        AppWidgetManager.getInstance(this).requestPinAppWidget(
            widgetProvider(),
            null,
            null,
        )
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
