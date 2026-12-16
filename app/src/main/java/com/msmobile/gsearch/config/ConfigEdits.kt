package com.msmobile.gsearch.config

import androidx.compose.material3.SliderState
import androidx.compose.runtime.Stable
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.saveable.Saver
import androidx.compose.runtime.saveable.listSaver
import androidx.compose.runtime.snapshots.SnapshotStateList
import com.msmobile.gsearch.widget.WidgetAction
import com.msmobile.gsearch.widget.WidgetConfig
import com.msmobile.gsearch.widget.WidgetLook
import kotlin.math.roundToInt

/**
 * What the user has changed in the settings screen and not confirmed yet.
 *
 * This is the only place those changes exist, so it has to be kept with [Saver]: a plain
 * `remember` would lose them to a rotation.
 */
@Stable
internal class ConfigEdits(initial: WidgetLook) {

    /**
     * Every row in display order; whether each is on is tracked separately so a row keeps its
     * place when switched off instead of jumping to the end of the list.
     */
    val order: SnapshotStateList<WidgetAction> = mutableStateListOf()

    private val enabled = mutableStateMapOf<WidgetAction, Boolean>()

    val opacity = SliderState(trackRange = 0f..WidgetConfig.MAX_OPACITY_PERCENT.toFloat())

    val look: WidgetLook
        get() = WidgetLook(
            order = order.toList(),
            actions = order.filter(::isEnabled),
            opacityPercent = opacity.value.roundToInt(),
        )

    init {
        replaceWith(initial)
    }

    fun isEnabled(action: WidgetAction): Boolean = enabled[action] == true

    fun setEnabled(action: WidgetAction, on: Boolean) {
        enabled[action] = on
    }

    fun move(from: Int, to: Int) {
        order.add(to, order.removeAt(from))
    }

    fun replaceWith(look: WidgetLook) {
        order.clear()
        order.addAll(look.order)
        WidgetAction.entries.forEach { enabled[it] = it in look.actions }
        opacity.value = look.opacityPercent.toFloat()
    }

    companion object {
        /**
         * Restores exactly the rows that were on screen. [WidgetConfig.parseOrder] would not do:
         * it adds every action there is, including those this device cannot perform.
         */
        val Saver: Saver<ConfigEdits, Any> = listSaver(
            save = { edits ->
                val look = edits.look
                listOf(names(look.order), names(look.actions), look.opacityPercent)
            },
            restore = { (order, actions, opacityPercent) ->
                ConfigEdits(
                    WidgetLook(
                        order = actionsNamed(order as String),
                        actions = actionsNamed(actions as String),
                        opacityPercent = opacityPercent as Int,
                    ),
                )
            },
        )

        private fun names(actions: List<WidgetAction>): String =
            actions.joinToString(",") { it.name }

        private fun actionsNamed(names: String): List<WidgetAction> = names.split(",")
            .mapNotNull { name -> WidgetAction.entries.firstOrNull { it.name == name } }
    }
}
