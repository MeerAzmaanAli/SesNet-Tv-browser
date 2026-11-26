package com.sesbyte.sesnet.ui.browser

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.tv.material3.Text
import com.sesbyte.sesnet.browser.BrowserDialog
import com.sesbyte.sesnet.domain.DownloadSanitizer
import com.sesbyte.sesnet.ui.common.ThemeTokens

/**
 * TV-friendly modal content for confirming a file download (FR-DL-2, NFR-A7).
 */
@Composable
fun DownloadConfirmDialogContent(
    dialog: BrowserDialog.DownloadConfirm,
    reduceMotion: Boolean,
    initialFocusRequester: FocusRequester,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            text = "Download File",
            style = TextStyle(
                color = ThemeTokens.TextPrimary,
                fontSize = 20.sp,
                fontWeight = FontWeight.Bold
            )
        )
        Spacer(modifier = Modifier.height(12.dp))
        Text(
            text = dialog.fileName,
            style = TextStyle(
                color = ThemeTokens.TextPrimary,
                fontSize = 16.sp,
                fontWeight = FontWeight.SemiBold
            )
        )
        Spacer(modifier = Modifier.height(6.dp))
        Text(
            text = "Size: ${DownloadSanitizer.formatBytes(dialog.totalBytes)}",
            style = TextStyle(color = ThemeTokens.TextSecondary, fontSize = 14.sp)
        )
        Spacer(modifier = Modifier.height(24.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(16.dp, Alignment.End)
        ) {
            // Cancel has default safe focus per NFR-A7
            TvDialogButton(
                label = "Cancel",
                onClick = dialog.onCancel,
                reduceMotion = reduceMotion,
                modifier = Modifier.focusRequester(initialFocusRequester)
            )
            TvDialogButton(
                label = "Download",
                onClick = dialog.onConfirm,
                reduceMotion = reduceMotion
            )
        }
    }
}
