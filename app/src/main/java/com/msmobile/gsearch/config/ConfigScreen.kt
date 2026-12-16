package com.msmobile.gsearch.config

import androidx.annotation.VisibleForTesting
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.colorResource
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.tooling.preview.PreviewParameter
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import com.msmobile.gsearch.R
import com.msmobile.gsearch.utils.PreviewPhone
import com.msmobile.gsearch.widget.WidgetAction
import com.msmobile.gsearch.widget.WidgetConfig
import com.msmobile.gsearch.widget.WidgetLook
import kotlin.math.roundToInt

private val ROW_HEIGHT = 64.dp
private val PREVIEW_PILL_HEIGHT = 56.dp
private val PREVIEW_GLYPH_SIZE = 25.dp

/**
 * Nothing is saved until the button at the bottom is tapped: until then every change is held
 * here, in [ConfigEdits], and shows only in the preview. Leaving any other way discards it.
 *
 * @param onAddToHomeScreen confirms the edits for a widget about to be added.
 * @param onDone confirms the edits for the widget they were made to.
 */
@Composable
fun ConfigScreen(
    initialOrder: List<WidgetAction>,
    initialActions: List<WidgetAction>,
    initialOpacity: Int,
    showAddToHomeScreen: Boolean,
    onAddToHomeScreen: (WidgetLook) -> Unit,
    onDone: (WidgetLook) -> Unit,
    /**
     * Asks for a further widget, which confirms nothing about this one. The edits are not
     * passed on but stay on screen, where the user is left if they turn the launcher down.
     */
    onAddAnother: () -> Unit,
    modifier: Modifier = Modifier,
    /** Offers a further widget alongside Done; ignored with [showAddToHomeScreen]. */
    showAddAnother: Boolean = false,
    /** Names the widget being edited, when there are several to tell apart. */
    widgetNumber: Int? = null,
    /** Returns to the list of widgets; null when the screen was not opened from it. */
    onBack: (() -> Unit)? = null,
    /** The action whose info dialog starts open; only previews set it. */
    initialInfo: WidgetAction? = null,
) {
    val edits = rememberSaveable(saver = ConfigEdits.Saver) {
        ConfigEdits(WidgetLook(initialOrder, initialActions, initialOpacity))
    }
    val look = edits.look
    val defaultLook = WidgetConfig.defaultLook(shown = look.order)

    ButtonBarScreen(
        title = if (widgetNumber == null) {
            stringResource(R.string.config_title)
        } else {
            stringResource(R.string.config_picker_widget, widgetNumber)
        },
        onBack = onBack,
        modifier = modifier,
        spacing = 20.dp,
        buttonBar = {
            ButtonBar {
                // Which buttons these are tells the user whether they are setting up a new
                // widget or changing one they already have.
                when {
                    showAddToHomeScreen -> BarButton(
                        text = stringResource(R.string.config_add_to_home),
                        onClick = { onAddToHomeScreen(edits.look) },
                        showAddIcon = true,
                    )

                    showAddAnother -> AddAnotherOrDoneButtons(
                        onAddAnother = onAddAnother,
                        onDone = { onDone(edits.look) },
                    )

                    else -> BarButton(
                        text = stringResource(R.string.config_done),
                        onClick = { onDone(edits.look) },
                    )
                }
            }
        },
    ) {
        WidgetPreview(actions = look.actions, opacityPercent = look.opacityPercent)

        Text(
            text = stringResource(R.string.config_buttons_heading),
            style = MaterialTheme.typography.titleMedium,
        )
        Text(
            text = stringResource(R.string.config_buttons_hint),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )

        ActionList(
            order = edits.order,
            isEnabled = edits::isEnabled,
            onToggle = edits::setEnabled,
            canDisable = { look.actions.size > 1 },
            canEnable = { look.actions.size < WidgetConfig.MAX_ACTIONS },
            onMove = edits::move,
            initialInfo = initialInfo,
        )

        Text(
            text = stringResource(R.string.config_opacity_heading, look.opacityPercent),
            style = MaterialTheme.typography.titleMedium,
        )
        Slider(
            state = edits.opacity,
            onValueChange = { edits.opacity.value = it },
            modifier = Modifier.testTag("opacity_slider"),
        )

        // Does not ask first: like any other edit, it can be undone by leaving the screen.
        TextButton(
            onClick = { edits.replaceWith(defaultLook) },
            enabled = look != defaultLook,
            modifier = Modifier
                .align(Alignment.CenterHorizontally)
                .testTag("revert_to_default"),
        ) {
            Text(stringResource(R.string.config_revert_to_default))
        }
    }
}

/**
 * A rendering of the bar as it would look with these settings, whether or not they are saved.
 *
 * Drawn over a colour wash rather than a flat surface so the opacity setting is actually
 * visible — against a plain background a translucent pill looks identical to an opaque one.
 *
 * @param cells how many launcher cells wide to draw it; the settings screen always uses the
 *  full width, so that there is room for every button being arranged.
 */
@Composable
internal fun WidgetPreview(
    actions: List<WidgetAction>,
    opacityPercent: Int,
    modifier: Modifier = Modifier,
    cells: Int = WidgetConfig.MAX_ACTIONS,
    cornerRadius: Dp = 16.dp,
) {
    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(96.dp)
            .background(
                brush = Brush.linearGradient(
                    listOf(Color(0xFF3B5BA9), Color(0xFF7E4B9A), Color(0xFFB5542F)),
                ),
                shape = RoundedCornerShape(cornerRadius),
            )
            .padding(horizontal = 24.dp),
        contentAlignment = Alignment.Center,
    ) {
        Row(
            modifier = Modifier
                .then(
                    // A single cell gets a circle, as on the home screen.
                    if (cells == 1) {
                        Modifier.width(PREVIEW_PILL_HEIGHT)
                    } else {
                        Modifier.fillMaxWidth(
                            (cells.toFloat() / WidgetConfig.MAX_ACTIONS).coerceAtMost(1f),
                        )
                    },
                )
                .height(PREVIEW_PILL_HEIGHT)
                .background(
                    color = colorResource(R.color.widget_pill_background)
                        .copy(alpha = opacityPercent / 100f),
                    shape = RoundedCornerShape(percent = 50),
                )
                .padding(horizontal = 10.dp)
                .testTag("widget_preview"),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            actions.forEach { action ->
                Box(modifier = Modifier.weight(1f), contentAlignment = Alignment.Center) {
                    Icon(
                        painter = painterResource(action.iconRes),
                        contentDescription = stringResource(action.labelRes),
                        tint = Color.Unspecified,
                        modifier = Modifier.size(PREVIEW_GLYPH_SIZE),
                    )
                }
            }
        }
    }
}

/**
 * The reorderable list of actions.
 *
 * Dragging is bound to the handle and uses a plain drag gesture rather than a long-press
 * one, so the whole row stays free for the switch and the drag starts on first touch.
 *
 * Each row is wrapped in [key] so its composition — and with it the gesture handler that
 * captured `action` — follows the row as the list is reordered mid-drag. Without that the
 * handler at a given position would keep acting on whichever action started there.
 */
@Composable
private fun ActionList(
    order: List<WidgetAction>,
    isEnabled: (WidgetAction) -> Boolean,
    onToggle: (WidgetAction, Boolean) -> Unit,
    canDisable: () -> Boolean,
    canEnable: () -> Boolean,
    onMove: (Int, Int) -> Unit,
    initialInfo: WidgetAction?,
) {
    var dragging by remember { mutableStateOf<WidgetAction?>(null) }
    var dragOffset by remember { mutableFloatStateOf(0f) }
    val rowHeightPx = with(LocalDensity.current) { ROW_HEIGHT.toPx() }
    var info by remember { mutableStateOf(initialInfo) }

    info?.let { action ->
        val infoRes = action.infoRes ?: return@let
        AlertDialog(
            onDismissRequest = { info = null },
            confirmButton = {
                TextButton(onClick = { info = null }) {
                    Text(stringResource(R.string.config_info_dismiss))
                }
            },
            title = { Text(stringResource(action.labelRes)) },
            text = { Text(stringResource(infoRes)) },
        )
    }

    Column {
        order.forEach { action ->
            key(action) {
                val on = isEnabled(action)
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(ROW_HEIGHT)
                        .padding(vertical = 4.dp)
                        // The dragged row floats above its neighbours as they shuffle.
                        .zIndex(if (dragging == action) 1f else 0f)
                        .graphicsLayer {
                            translationY = if (dragging == action) dragOffset else 0f
                        },
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(horizontal = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(
                            painter = painterResource(R.drawable.ic_drag_handle),
                            contentDescription = stringResource(
                                R.string.config_reorder_description,
                                stringResource(action.labelRes),
                            ),
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier
                                .size(40.dp)
                                .testTag("drag_${action.name}")
                                .pointerInput(Unit) {
                                    detectDragGestures(
                                        onDragStart = {
                                            dragging = action
                                            dragOffset = 0f
                                        },
                                        onDrag = { change, amount ->
                                            change.consume()
                                            dragOffset += amount.y
                                            // Positions are looked up fresh rather than
                                            // captured, because the list is reordered
                                            // underneath this gesture as it runs.
                                            val from = order.indexOf(action)
                                            if (from < 0) return@detectDragGestures
                                            val shift =
                                                (dragOffset / rowHeightPx).roundToInt()
                                            val to = (from + shift)
                                                .coerceIn(0, order.size - 1)
                                            if (to != from) {
                                                onMove(from, to)
                                                // The row has physically moved by this
                                                // much, so drop it from the offset or it
                                                // would be counted twice.
                                                dragOffset -= (to - from) * rowHeightPx
                                            }
                                        },
                                        onDragEnd = {
                                            dragging = null
                                            dragOffset = 0f
                                        },
                                        onDragCancel = {
                                            dragging = null
                                            dragOffset = 0f
                                        },
                                    )
                                },
                        )

                        Spacer(Modifier.width(8.dp))

                        Icon(
                            painter = painterResource(action.iconRes),
                            contentDescription = null,
                            tint = Color.Unspecified,
                            modifier = Modifier
                                .size(24.dp)
                                .alpha(if (on) 1f else 0.4f),
                        )

                        Spacer(Modifier.width(16.dp))

                        Text(
                            text = stringResource(action.labelRes),
                            style = MaterialTheme.typography.bodyLarge,
                            modifier = Modifier
                                .weight(1f)
                                .alpha(if (on) 1f else 0.4f),
                        )

                        action.infoRes?.let {
                            IconButton(
                                onClick = { info = action },
                                modifier = Modifier.testTag("info_${action.name}"),
                            ) {
                                Icon(
                                    painter = painterResource(R.drawable.ic_info),
                                    contentDescription = stringResource(
                                        R.string.config_info_description,
                                        stringResource(action.labelRes),
                                    ),
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }

                        Switch(
                            checked = on,
                            // The last enabled action cannot be switched off: an empty
                            // pill has nothing to tap and no way back except this screen.
                            enabled = if (on) canDisable() else canEnable(),
                            onCheckedChange = { onToggle(action, it) },
                            modifier = Modifier
                                .testTag("switch_${action.name}")
                                .semantics {
                                    contentDescription = "toggle ${action.name}"
                                },
                        )
                    }
                }
            }
        }
    }
}

/**
 * Renders [ConfigScreen] for the previews and, through [ConfigScreenshotTest], for the
 * screenshot gate.
 *
 * Wrapped in [GSearchTheme] rather than left bare so the preview resolves the same colour
 * scheme [ConfigActivity] does; without it the Material colours fall back to defaults and
 * the reference images would stop matching what ships.
 *
 * The callbacks are all no-ops. Nothing here is interacted with — the screen is composed
 * once and drawn — and the real ones write to SharedPreferences and poke the widget host,
 * neither of which exists in a preview.
 */
@VisibleForTesting
@PreviewPhone
@Composable
internal fun ConfigScreenPreview(
    @PreviewParameter(ConfigPreviewConfigProvider::class) config: ConfigPreviewConfig,
) {
    GSearchTheme {
        ConfigScreen(
            // Derived rather than another field on the config: these renderings are about
            // the enabled actions, and the arrangement a device would have stored is the
            // one this produces from them anyway.
            initialOrder = WidgetConfig.parseOrder(stored = null, enabled = config.actions) -
                config.unavailable,
            initialActions = config.actions,
            initialOpacity = config.opacityPercent,
            showAddToHomeScreen = config.showAddToHomeScreen,
            onAddToHomeScreen = {},
            onDone = {},
            onAddAnother = {},
            showAddAnother = config.showAddAnother,
            widgetNumber = config.widgetNumber,
            onBack = if (config.widgetNumber == null) null else ({}),
            initialInfo = config.infoOpenFor,
        )
    }
}
