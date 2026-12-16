package com.msmobile.gsearch.config

import androidx.compose.runtime.Composable
import androidx.compose.ui.tooling.preview.Preview
import com.android.tools.screenshot.PreviewTest

/** Pins the bottom buttons where their labels have the least room; see [ConfigScreenshotTest]. */
class ButtonBarScreenshotTest {

    @PreviewTest
    @Preview(name = "Portuguese", locale = "pt-rBR", widthDp = 375, fontScale = 1.25f)
    @Composable
    internal fun AddAnotherOrDoneButtonsPreviewTest() {
        AddAnotherOrDoneButtonsPreview()
    }
}
