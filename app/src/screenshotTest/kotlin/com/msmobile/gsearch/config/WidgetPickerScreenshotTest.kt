package com.msmobile.gsearch.config

import androidx.compose.runtime.Composable
import com.android.tools.screenshot.PreviewTest
import com.msmobile.gsearch.utils.PreviewPhone

/** Pins the widget picker to a reference image; see [ConfigScreenshotTest] for how it works. */
class WidgetPickerScreenshotTest {

    @PreviewTest
    @PreviewPhone
    @Composable
    internal fun WidgetPickerScreenPreviewTest() {
        WidgetPickerScreenPreview()
    }
}
