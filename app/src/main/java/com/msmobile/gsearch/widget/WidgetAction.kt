package com.msmobile.gsearch.widget

import android.content.Context
import android.content.Intent
import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import com.msmobile.gsearch.R
import com.msmobile.gsearch.intents.SearchIntents

/**
 * One thing the widget can do. Everything a slot needs to render and fire is here, so
 * adding an action later means adding an entry — not touching the layout or the provider.
 *
 * The enum name is what gets persisted in [WidgetConfig], so renaming a constant breaks
 * existing widget configurations. Declaration order is the order the settings screen
 * offers them in, and the fallback order for actions the user has not arranged.
 */
enum class WidgetAction(
    @DrawableRes val iconRes: Int,
    @StringRes val labelRes: Int,
    /** A short "why it behaves like this", shown behind an info icon in the settings list. */
    @StringRes val infoRes: Int? = null,
) {
    SEARCH(R.drawable.ic_widget_search, R.string.widget_action_search),
    MIC(R.drawable.ic_widget_mic, R.string.widget_action_mic),
    LENS(R.drawable.ic_widget_lens, R.string.widget_action_lens),
    GEMINI(R.drawable.ic_widget_gemini, R.string.widget_action_gemini),
    GUIDED_VISION(R.drawable.ic_widget_guided_vision, R.string.widget_action_guided_vision),

    /** Voice-only Live — see [SearchIntents.liveVoice]. */
    GEMINI_LIVE(
        R.drawable.ic_widget_live,
        R.string.widget_action_live,
        infoRes = R.string.widget_action_live_info,
    ),
    ;

    /**
     * Resolved per-bind rather than stored, because [LENS] depends on what is installed
     * and that can change between updates without the widget being reconfigured.
     */
    fun intent(context: Context): Intent = when (this) {
        SEARCH -> SearchIntents.search().intent
        MIC -> SearchIntents.voice().intent
        LENS -> SearchIntents.lens(context).intent
        GEMINI -> SearchIntents.geminiChat().intent
        GUIDED_VISION -> SearchIntents.guidedVision().intent
        GEMINI_LIVE -> SearchIntents.liveVoice().intent
    }

    /**
     * Whether to offer the action: this device can perform it, and it is not being held
     * back. False hides it from both the settings list and the bar without touching the
     * stored configuration, so it returns by itself once this is true again — when the app
     * it needs is installed or updated, say.
     */
    fun isAvailable(context: Context): Boolean = when (this) {
        GUIDED_VISION -> SearchIntents.hasGuidedVision(context)

        // Temporary: opening Live with the camera on and then sending it to the background
        // is not a good enough experience to offer. It needs the same shortcut as
        // GUIDED_VISION, so to bring it back, move it to that branch.
        GEMINI_LIVE -> false

        else -> true
    }
}
