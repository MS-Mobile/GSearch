package com.msmobile.gsearch.config

import androidx.annotation.VisibleForTesting
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.calculateEndPadding
import androidx.compose.foundation.layout.calculateStartPadding
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonGroup
import androidx.compose.material3.ButtonGroupDefaults
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.msmobile.gsearch.R

private val BAR_CORNER = 28.dp
private val BUTTON_HEIGHT = 56.dp

/** Half of [BUTTON_HEIGHT], so the outer ends of the buttons are fully round. */
private val OUTER_CORNER = 28.dp
private val INNER_CORNER = 8.dp
private val BUTTON_GAP = 4.dp

/**
 * A scrolling column with [buttonBar] fixed over its bottom edge, so that the buttons are in
 * reach however long the content is. The content scrolls behind the bar, and its last item
 * stops clear of it.
 */
@Composable
internal fun ButtonBarScreen(
    buttonBar: @Composable () -> Unit,
    spacing: Dp,
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit,
) {
    Scaffold(
        modifier = modifier,
        bottomBar = buttonBar,
        contentWindowInsets = WindowInsets.safeDrawing,
    ) { insets ->
        val direction = LocalLayoutDirection.current
        Column(
            modifier = Modifier
                // Activities are edge-to-edge from API 35 on, so without this the heading
                // sits underneath the status bar clock.
                .padding(
                    start = insets.calculateStartPadding(direction),
                    top = insets.calculateTopPadding(),
                    end = insets.calculateEndPadding(direction),
                )
                .verticalScroll(rememberScrollState())
                // Inside the scroll, unlike the rest: this is what lets content pass behind
                // the bar instead of being cut off above it.
                .padding(bottom = insets.calculateBottomPadding())
                .padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(spacing),
            content = content,
        )
    }
}

/** The surface the buttons sit on; [content] is a single button or a group of them. */
@Composable
internal fun ButtonBar(modifier: Modifier = Modifier, content: @Composable () -> Unit) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(topStart = BAR_CORNER, topEnd = BAR_CORNER),
        color = MaterialTheme.colorScheme.surfaceContainer,
        shadowElevation = 8.dp,
    ) {
        Box(
            modifier = Modifier
                .windowInsetsPadding(
                    WindowInsets.safeDrawing.only(
                        WindowInsetsSides.Horizontal + WindowInsetsSides.Bottom,
                    ),
                )
                .padding(16.dp),
        ) {
            content()
        }
    }
}

/** The one thing to do on a screen that has nothing else to offer. */
@Composable
internal fun BarButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    showAddIcon: Boolean = false,
) {
    Button(
        onClick = onClick,
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = BUTTON_HEIGHT),
    ) {
        BarButtonLabel(text, showAddIcon)
    }
}

/** As [BarButton], for adding a widget where that is not the main thing to do. */
@Composable
internal fun AddAnotherButton(onClick: () -> Unit, modifier: Modifier = Modifier) {
    FilledTonalButton(
        onClick = onClick,
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = BUTTON_HEIGHT),
    ) {
        BarButtonLabel(stringResource(R.string.config_add_another), showAddIcon = true)
    }
}

/**
 * "Add another" and "Done" joined into one control.
 *
 * Plain buttons with the connected look, rather than the library's own connected shapes: those
 * are for toggle buttons, where one of the group stays selected.
 */
@Composable
internal fun AddAnotherOrDoneButtons(
    onAddAnother: () -> Unit,
    onDone: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val addText = stringResource(R.string.config_add_another_short)
    val doneText = stringResource(R.string.config_done)
    val addInteractions = remember { MutableInteractionSource() }
    val doneInteractions = remember { MutableInteractionSource() }

    ButtonGroup(
        // Only for text too large for both to fit: the one that does not moves to a menu.
        overflowIndicator = { ButtonGroupDefaults.OverflowIndicator(it) },
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(BUTTON_GAP),
    ) {
        // Done comes first in importance, but last in the row, where the thumb is.
        customItem(
            buttonGroupContent = {
                FilledTonalButton(
                    onClick = onAddAnother,
                    shape = RoundedCornerShape(
                        topStart = OUTER_CORNER,
                        bottomStart = OUTER_CORNER,
                        topEnd = INNER_CORNER,
                        bottomEnd = INNER_CORNER,
                    ),
                    contentPadding = PaddingValues(horizontal = 12.dp),
                    interactionSource = addInteractions,
                    modifier = Modifier
                        .weight(ADD_WEIGHT)
                        .animateWidth(addInteractions)
                        .heightIn(min = BUTTON_HEIGHT),
                ) {
                    BarButtonLabel(addText, showAddIcon = true, singleLine = true)
                }
            },
            menuContent = { menu ->
                DropdownMenuItem(
                    text = { Text(addText) },
                    onClick = {
                        menu.dismiss()
                        onAddAnother()
                    },
                )
            },
        )
        customItem(
            buttonGroupContent = {
                Button(
                    onClick = onDone,
                    shape = RoundedCornerShape(
                        topStart = INNER_CORNER,
                        bottomStart = INNER_CORNER,
                        topEnd = OUTER_CORNER,
                        bottomEnd = OUTER_CORNER,
                    ),
                    contentPadding = PaddingValues(horizontal = 12.dp),
                    interactionSource = doneInteractions,
                    modifier = Modifier
                        .weight(1f)
                        .animateWidth(doneInteractions)
                        .heightIn(min = BUTTON_HEIGHT),
                ) {
                    BarButtonLabel(doneText, showAddIcon = false, singleLine = true)
                }
            },
            menuContent = { menu ->
                DropdownMenuItem(
                    text = { Text(doneText) },
                    onClick = {
                        menu.dismiss()
                        onDone()
                    },
                )
            },
        )
    }
}

/**
 * Its label is longer and has an icon. This is about the ratio the two need in Portuguese, the
 * tightest of the translations.
 */
private const val ADD_WEIGHT = 1.65f

/** @param singleLine shrinks text that does not fit, rather than letting it wrap. */
@Composable
private fun RowScope.BarButtonLabel(
    text: String,
    showAddIcon: Boolean,
    singleLine: Boolean = false,
) {
    if (showAddIcon) {
        Icon(
            painter = painterResource(R.drawable.ic_add),
            contentDescription = null,
            modifier = Modifier.size(24.dp),
        )
        Spacer(Modifier.width(8.dp))
    }
    val style = MaterialTheme.typography.titleMedium
    Text(
        text = text,
        style = style,
        maxLines = if (singleLine) 1 else Int.MAX_VALUE,
        autoSize = if (singleLine) {
            TextAutoSize.StepBased(minFontSize = 11.sp, maxFontSize = style.fontSize)
        } else {
            null
        },
        modifier = Modifier.weight(1f, fill = false),
    )
}

/**
 * The tightest case for the pair: the longest labels, larger text and a narrow phone, taken
 * from a device where "Adicionar outro" used to wrap.
 */
@VisibleForTesting
@Preview(name = "Portuguese", locale = "pt-rBR", widthDp = 375, fontScale = 1.25f)
@Composable
internal fun AddAnotherOrDoneButtonsPreview() {
    GSearchTheme {
        ButtonBar { AddAnotherOrDoneButtons(onAddAnother = {}, onDone = {}) }
    }
}
