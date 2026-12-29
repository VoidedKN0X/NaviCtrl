package com.vknxworks.navictrl.ui.components

import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.ui.layout.LocalPinnableContainer

/**
 * For a row of a scrolling list that opens a window: the list keeps the row while [open]. Otherwise the window, and
 * what was typed in it, is gone when turning the phone moves the row off the screen.
 */
@Composable
fun KeepRow(open: Boolean) {
    val row = LocalPinnableContainer.current
    DisposableEffect(open, row) {
        val held = if (open) row?.pin() else null
        onDispose { held?.release() }
    }
}
