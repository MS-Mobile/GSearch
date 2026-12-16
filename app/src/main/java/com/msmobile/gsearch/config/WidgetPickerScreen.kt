package com.msmobile.gsearch.config

import androidx.annotation.VisibleForTesting
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.unit.dp
import com.msmobile.gsearch.R
import com.msmobile.gsearch.utils.PreviewPhone
import com.msmobile.gsearch.widget.WidgetAction
import com.msmobile.gsearch.widget.WidgetConfig

private val CARD_CORNER = 28.dp
private val CARD_PADDING = 8.dp

/** Asks which widget to edit, by showing each one as it looks on the home screen. */
@Composable
fun WidgetPickerScreen(
    widgets: List<PlacedWidget>,
    showAddAnother: Boolean,
    onPick: (appWidgetId: Int) -> Unit,
    onAddAnother: () -> Unit,
    modifier: Modifier = Modifier,
) {
    ButtonBarScreen(
        modifier = modifier,
        spacing = 16.dp,
        buttonBar = {
            if (showAddAnother) ButtonBar { AddAnotherButton(onClick = onAddAnother) }
        },
    ) {
        Text(
            text = stringResource(R.string.config_picker_title),
            style = MaterialTheme.typography.headlineSmall,
        )
        Text(
            text = stringResource(R.string.config_picker_hint),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )

        widgets.forEachIndexed { index, widget ->
            WidgetCard(
                widget = widget,
                number = index + 1,
                onClick = { onPick(widget.appWidgetId) },
            )
        }
    }
}

@Composable
private fun WidgetCard(widget: PlacedWidget, number: Int, onClick: () -> Unit) {
    Card(
        onClick = onClick,
        shape = RoundedCornerShape(CARD_CORNER),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("widget_${widget.appWidgetId}"),
    ) {
        WidgetPreview(
            actions = widget.actions,
            opacityPercent = widget.opacityPercent,
            cells = widget.cells,
            // Keeps the preview's corners concentric with the card's.
            cornerRadius = CARD_CORNER - CARD_PADDING,
            modifier = Modifier
                .padding(start = CARD_PADDING, top = CARD_PADDING, end = CARD_PADDING)
                // The line under it already names the buttons, so they would be read twice.
                .clearAndSetSemantics {},
        )
        Row(
            modifier = Modifier.padding(start = 20.dp, top = 12.dp, end = 16.dp, bottom = 16.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = stringResource(R.string.config_picker_widget, number),
                    style = MaterialTheme.typography.titleMedium,
                )
                Text(
                    text = widget.actions.map { stringResource(it.labelRes) }.joinToString(),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Icon(
                painter = painterResource(R.drawable.ic_chevron_right),
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

/** One of each width, with the opacity and buttons varied so every preview differs. */
@VisibleForTesting
@PreviewPhone
@Composable
internal fun WidgetPickerScreenPreview() {
    GSearchTheme {
        WidgetPickerScreen(
            widgets = listOf(
                PlacedWidget(1, FULL_BAR, WidgetConfig.MAX_OPACITY_PERCENT, cells = 4),
                PlacedWidget(
                    appWidgetId = 2,
                    actions = WidgetConfig.DEFAULT_ACTIONS,
                    opacityPercent = WidgetConfig.DEFAULT_OPACITY_PERCENT,
                    cells = 3,
                ),
                PlacedWidget(3, FULL_BAR.take(2), opacityPercent = 40, cells = 2),
                PlacedWidget(
                    appWidgetId = 4,
                    actions = listOf(WidgetAction.GUIDED_VISION),
                    opacityPercent = WidgetConfig.DEFAULT_OPACITY_PERCENT,
                    cells = 1,
                ),
            ),
            showAddAnother = true,
            onPick = {},
            onAddAnother = {},
        )
    }
}
