package com.sesbyte.sesnet.ui.download

import android.graphics.BitmapFactory
import android.webkit.WebView
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.tv.material3.Text
import com.sesbyte.sesnet.domain.DownloadItem
import com.sesbyte.sesnet.domain.DownloadSanitizer
import com.sesbyte.sesnet.domain.ViewableFileType
import com.sesbyte.sesnet.platform.FileOpener
import com.sesbyte.sesnet.ui.common.ThemeTokens
import com.sesbyte.sesnet.ui.common.tvFocus
import java.io.File

/**
 * In-app viewer dialog rendering images, text, and documents directly inside the TV browser app (FR-DL-4, FR-DL-5).
 */
@Composable
fun FilePreviewDialog(
    item: DownloadItem,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
    reduceMotion: Boolean = false
) {
    val initialFocusRequester = remember { FocusRequester() }
    val context = LocalContext.current
    val publicDir = remember { android.os.Environment.getExternalStoragePublicDirectory(android.os.Environment.DIRECTORY_DOWNLOADS) }
    val extFilesDir = remember { context.getExternalFilesDir(android.os.Environment.DIRECTORY_DOWNLOADS) }
    val downloadsDir = remember { File(context.filesDir, "downloads") }
    val file = remember(item.filePath, item.fileName) {
        val direct = File(item.filePath)
        if (direct.exists() && direct.length() > 0L) direct
        else {
            listOfNotNull(publicDir, extFilesDir, downloadsDir).firstNotNullOfOrNull { dir ->
                val f = File(dir, item.fileName)
                if (f.exists() && f.length() > 0L) f else null
            } ?: direct
        }
    }
    val fileType = remember(item.fileName, item.mimeType) {
        DownloadSanitizer.classifyFileType(item.fileName, item.mimeType)
    }

    LaunchedEffect(Unit) {
        initialFocusRequester.requestFocus()
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = 0.90f)),
        contentAlignment = Alignment.Center
    ) {
        Column(
            modifier = Modifier
                .width(800.dp)
                .height(520.dp)
                .clip(RoundedCornerShape(16.dp))
                .background(ThemeTokens.Surface)
                .padding(20.dp)
        ) {
            // Header
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = item.fileName,
                        style = TextStyle(
                            color = ThemeTokens.TextPrimary,
                            fontSize = 18.sp,
                            fontWeight = FontWeight.Bold
                        ),
                        maxLines = 1
                    )
                    Text(
                        text = "Size: ${DownloadSanitizer.formatBytes(file.length())}",
                        style = TextStyle(color = ThemeTokens.TextSecondary, fontSize = 13.sp)
                    )
                }

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(6.dp))
                            .background(ThemeTokens.FocusRing)
                            .semantics {
                                this.contentDescription = "Open ${item.fileName}"
                                this.role = Role.Button
                            }
                            .tvFocus(shape = RoundedCornerShape(6.dp), reduceMotion = reduceMotion)
                            .clickable { FileOpener.openFile(context, file, item.mimeType, item.fileName) }
                            .padding(horizontal = 16.dp, vertical = 8.dp)
                    ) {
                        Text(text = "Open in app", style = TextStyle(color = Color.Black, fontSize = 14.sp, fontWeight = FontWeight.SemiBold))
                    }
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(6.dp))
                            .background(ThemeTokens.SurfaceVariant)
                            .semantics {
                                this.contentDescription = "Close preview"
                                this.role = Role.Button
                            }
                            .tvFocus(shape = RoundedCornerShape(6.dp), reduceMotion = reduceMotion)
                            .focusRequester(initialFocusRequester)
                            .clickable(onClick = onDismiss)
                            .padding(horizontal = 16.dp, vertical = 8.dp)
                    ) {
                        Text(text = "Close", style = TextStyle(color = ThemeTokens.TextPrimary, fontSize = 14.sp))
                    }
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            // Body content preview
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .clip(RoundedCornerShape(8.dp))
                    .background(Color.Black.copy(alpha = 0.4f))
                    .padding(12.dp),
                contentAlignment = Alignment.Center
            ) {
                if (!file.exists()) {
                    Text(
                        text = "File no longer exists on disk.",
                        style = TextStyle(color = ThemeTokens.TextSecondary, fontSize = 15.sp)
                    )
                } else {
                    when (fileType) {
                        ViewableFileType.IMAGE -> {
                            val bitmap = remember(file.absolutePath) {
                                try { BitmapFactory.decodeFile(file.absolutePath) } catch (_: Exception) { null }
                            }
                            if (bitmap != null) {
                                Image(
                                    bitmap = bitmap.asImageBitmap(),
                                    contentDescription = item.fileName,
                                    modifier = Modifier.fillMaxSize()
                                )
                            } else {
                                Text(
                                    text = "Unable to decode image.",
                                    style = TextStyle(color = ThemeTokens.TextSecondary, fontSize = 14.sp)
                                )
                            }
                        }
                        ViewableFileType.TEXT -> {
                            val textContent = remember(file.absolutePath) {
                                try {
                                    file.bufferedReader().use { r ->
                                        val chars = CharArray(20000)
                                        val read = r.read(chars)
                                        if (read > 0) String(chars, 0, read) else "Empty file."
                                    }
                                } catch (e: Exception) {
                                    "Error reading file: ${e.message}"
                                }
                            }
                            Text(
                                text = textContent,
                                style = TextStyle(
                                    color = ThemeTokens.TextPrimary,
                                    fontSize = 13.sp,
                                    fontFamily = FontFamily.Monospace
                                ),
                                modifier = Modifier
                                    .fillMaxSize()
                                    .verticalScroll(rememberScrollState())
                            )
                        }
                        ViewableFileType.HTML -> {
                            val htmlContent = remember(file.absolutePath) {
                                try { file.readText(Charsets.UTF_8) } catch (e: Exception) { "Error loading HTML: ${e.message}" }
                            }
                            AndroidView(
                                factory = { ctx ->
                                    WebView(ctx).apply {
                                        loadDataWithBaseURL(null, htmlContent, "text/html", "UTF-8", null)
                                    }
                                },
                                modifier = Modifier.fillMaxSize()
                            )
                        }
                        ViewableFileType.MEDIA, ViewableFileType.OTHER -> {
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.Center
                            ) {
                                Text(
                                    text = "📄 ${item.fileName}",
                                    style = TextStyle(color = ThemeTokens.TextPrimary, fontSize = 18.sp, fontWeight = FontWeight.SemiBold)
                                )
                                Spacer(modifier = Modifier.height(8.dp))
                                Text(text = "Path: ${file.absolutePath}", style = TextStyle(color = ThemeTokens.TextSecondary, fontSize = 13.sp), maxLines = 1)
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(text = "Type: ${item.mimeType}", style = TextStyle(color = ThemeTokens.TextSecondary, fontSize = 13.sp))
                                Spacer(modifier = Modifier.height(16.dp))
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(8.dp))
                                        .background(ThemeTokens.FocusRing)
                                        .semantics {
                                            this.contentDescription = "Open ${item.fileName} with default app"
                                            this.role = Role.Button
                                        }
                                        .tvFocus(shape = RoundedCornerShape(8.dp), reduceMotion = reduceMotion)
                                        .clickable { FileOpener.openFile(context, file, item.mimeType, item.fileName) }
                                        .padding(horizontal = 24.dp, vertical = 10.dp)
                                ) {
                                    Text(
                                        text = "Open with default app",
                                        style = TextStyle(color = Color.Black, fontSize = 15.sp, fontWeight = FontWeight.Bold)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
