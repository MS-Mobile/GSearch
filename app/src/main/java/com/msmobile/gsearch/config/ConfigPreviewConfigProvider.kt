package com.msmobile.gsearch.config

import androidx.annotation.VisibleForTesting
import androidx.compose.ui.tooling.preview.PreviewParameterProvider
import com.msmobile.gsearch.widget.WidgetAction
import com.msmobile.gsearch.widget.WidgetConfig

/**
 * One rendering of [ConfigScreen], named so the reference image it produces can be told
 * apart from the others.
 *
 * The fields mirror [ConfigScreen]'s own initial-state parameters rather than a ui-state
 * object, because the screen holds its state itself — there is no view model to hand it a
 * snapshot of.
 */
@VisibleForTesting
internal data class ConfigPreviewConfig(
    val configName: String,
    val actions: List<WidgetAction>,
    val opacityPercent: Int,
    val showAddToHomeScreen: Boolean = true,
    val infoOpenFor: WidgetAction? = null,
    val showAddAnother: Boolean = false,
    val widgetNumber: Int? = null,
    /** Actions left out of the list, as on a device that cannot perform them. */
    val unavailable: Set<WidgetAction> = emptySet(),
)

/**
 * The states of the config screen worth pinning to a reference image.
 *
 * Chosen for the states that are reachable but awkward to get to by hand, and where the
 * rendering is the thing that could regress: the two ends of the opacity slider, the
 * boundary cases of the action switches, and which button closes the screen. States
 * that differ only in which action sits in which row are deliberately not enumerated —
 * reordering is exercised by the drag tests, and each extra entry here is two more images
 * to regenerate on any UI change.
 */
@VisibleForTesting
internal class ConfigPreviewConfigProvider : PreviewParameterProvider<ConfigPreviewConfig> {

    override val values: Sequence<ConfigPreviewConfig> = sequenceOf(
        ConfigPreviewConfig(
            configName = "Default",
            actions = WidgetConfig.DEFAULT_ACTIONS,
            opacityPercent = WidgetConfig.DEFAULT_OPACITY_PERCENT,
        ),
        // A full bar: MAX_ACTIONS switches on, which is the state where the remaining off
        // switch goes disabled — nothing more can be enabled. The newest action is among
        // the enabled ones so its icon is pinned too.
        ConfigPreviewConfig(
            configName = "All Actions",
            actions = FULL_BAR,
            opacityPercent = WidgetConfig.MAX_OPACITY_PERCENT,
        ),
        // The opposite boundary: one action left, so its switch is the disabled one. The
        // pill is also at its widest per icon here.
        ConfigPreviewConfig(
            configName = "Single Action",
            actions = listOf(WidgetAction.SEARCH),
            opacityPercent = WidgetConfig.MAX_OPACITY_PERCENT,
        ),
        // A fully transparent pill still has to show its icons. This is the case the
        // gradient wash behind the preview exists for, so it is worth a reference image.
        ConfigPreviewConfig(
            configName = "Transparent",
            actions = WidgetConfig.DEFAULT_ACTIONS,
            opacityPercent = 0,
        ),
        // Editing a widget already placed, or a launcher that cannot pin one: the button is
        // "done" rather than "add to home screen".
        ConfigPreviewConfig(
            configName = "Editing A Widget",
            actions = WidgetConfig.DEFAULT_ACTIONS,
            opacityPercent = WidgetConfig.DEFAULT_OPACITY_PERCENT,
            showAddToHomeScreen = false,
        ),
        // The info dialog behind Live's ⓘ, open — the only place its text is rendered.
        ConfigPreviewConfig(
            configName = "Live Info",
            actions = WidgetConfig.DEFAULT_ACTIONS,
            opacityPercent = WidgetConfig.DEFAULT_OPACITY_PERCENT,
            infoOpenFor = WidgetAction.GEMINI_LIVE,
        ),
        // Opened from the launcher icon with one widget placed: "add another" beside "done".
        ConfigPreviewConfig(
            configName = "Only Widget",
            actions = WidgetConfig.DEFAULT_ACTIONS,
            opacityPercent = WidgetConfig.DEFAULT_OPACITY_PERCENT,
            showAddToHomeScreen = false,
            showAddAnother = true,
        ),
        // Picked from the list of several: named, and with a way back to the list.
        ConfigPreviewConfig(
            configName = "Picked Widget",
            actions = listOf(WidgetAction.GUIDED_VISION),
            opacityPercent = WidgetConfig.DEFAULT_OPACITY_PERCENT,
            showAddToHomeScreen = false,
            widgetNumber = 2,
        ),
        // Fewer rows, as without the Gemini app: the only render short enough to reach the
        // button that reverts to the defaults, which is enabled because these are not them.
        ConfigPreviewConfig(
            configName = "Revert To Default",
            actions = listOf(WidgetAction.LENS, WidgetAction.SEARCH),
            opacityPercent = 50,
            unavailable = setOf(WidgetAction.GUIDED_VISION, WidgetAction.GEMINI_LIVE),
        ),
    )

    override fun getDisplayName(index: Int): String = values.elementAt(index).configName
}

/**
 * As many actions as the bar holds. There are more actions than slots, so this is a chosen
 * subset rather than every entry; shared with [GSearchBarPreviewConfigProvider].
 */
internal val FULL_BAR = listOf(
    WidgetAction.SEARCH,
    WidgetAction.LENS,
    WidgetAction.GEMINI,
    WidgetAction.GUIDED_VISION,
)
