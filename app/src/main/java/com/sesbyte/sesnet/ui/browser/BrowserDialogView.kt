package com.sesbyte.sesnet.ui.browser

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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.tv.material3.Text
import com.sesbyte.sesnet.browser.BrowserDialog
import com.sesbyte.sesnet.ui.common.ThemeTokens
import com.sesbyte.sesnet.ui.common.tvFocus

/**
 * TV-friendly modal dialogs for JavaScript alert, confirm, prompt and HTTP auth (HFR-25, Section 4.5).
 */
@Composable
fun BrowserDialogView(
    dialog: BrowserDialog,
    modifier: Modifier = Modifier,
    reduceMotion: Boolean = false
) {
    val initialFocusRequester = remember { FocusRequester() }

    LaunchedEffect(dialog) {
        initialFocusRequester.requestFocus()
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = 0.75f)),
        contentAlignment = Alignment.Center
    ) {
        Column(
            modifier = Modifier
                .width(520.dp)
                .clip(RoundedCornerShape(16.dp))
                .background(ThemeTokens.Surface)
                .padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            when (dialog) {
                is BrowserDialog.Alert -> {
                    Text(
                        text = "Alert",
                        style = TextStyle(
                            color = ThemeTokens.TextPrimary,
                            fontSize = 20.sp,
                            fontWeight = FontWeight.Bold
                        )
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                    Text(
                        text = dialog.message,
                        style = TextStyle(color = ThemeTokens.TextSecondary, fontSize = 16.sp)
                    )
                    Spacer(modifier = Modifier.height(24.dp))
                    TvDialogButton(
                        label = "OK",
                        onClick = dialog.onConfirm,
                        reduceMotion = reduceMotion,
                        modifier = Modifier.focusRequester(initialFocusRequester)
                    )
                }
                is BrowserDialog.Confirm -> {
                    Text(
                        text = "Confirm",
                        style = TextStyle(
                            color = ThemeTokens.TextPrimary,
                            fontSize = 20.sp,
                            fontWeight = FontWeight.Bold
                        )
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                    Text(
                        text = dialog.message,
                        style = TextStyle(color = ThemeTokens.TextSecondary, fontSize = 16.sp)
                    )
                    Spacer(modifier = Modifier.height(24.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(16.dp, Alignment.End)
                    ) {
                        // Cancel is default safe focus per NFR-A7
                        TvDialogButton(
                            label = "Cancel",
                            onClick = dialog.onCancel,
                            reduceMotion = reduceMotion,
                            modifier = Modifier.focusRequester(initialFocusRequester)
                        )
                        TvDialogButton(
                            label = "OK",
                            onClick = dialog.onConfirm,
                            reduceMotion = reduceMotion
                        )
                    }
                }
                is BrowserDialog.Prompt -> {
                    var textValue by remember { mutableStateOf(dialog.defaultValue) }
                    Text(
                        text = "Prompt",
                        style = TextStyle(
                            color = ThemeTokens.TextPrimary,
                            fontSize = 20.sp,
                            fontWeight = FontWeight.Bold
                        )
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                    Text(
                        text = dialog.message,
                        style = TextStyle(color = ThemeTokens.TextSecondary, fontSize = 16.sp)
                    )
                    Spacer(modifier = Modifier.height(16.dp))
                    DialogTextField(
                        value = textValue,
                        onValueChange = { textValue = it },
                        modifier = Modifier.focusRequester(initialFocusRequester)
                    )
                    Spacer(modifier = Modifier.height(24.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(16.dp, Alignment.End)
                    ) {
                        TvDialogButton(
                            label = "Cancel",
                            onClick = dialog.onCancel,
                            reduceMotion = reduceMotion
                        )
                        TvDialogButton(
                            label = "OK",
                            onClick = { dialog.onConfirm(textValue) },
                            reduceMotion = reduceMotion
                        )
                    }
                }
                is BrowserDialog.HttpAuth -> {
                    var username by remember { mutableStateOf("") }
                    var password by remember { mutableStateOf("") }
                    Text(
                        text = "Sign In Required",
                        style = TextStyle(
                            color = ThemeTokens.TextPrimary,
                            fontSize = 20.sp,
                            fontWeight = FontWeight.Bold
                        )
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = "${dialog.host} (${dialog.realm})",
                        style = TextStyle(color = ThemeTokens.TextSecondary, fontSize = 14.sp)
                    )
                    Spacer(modifier = Modifier.height(16.dp))
                    DialogTextField(
                        value = username,
                        onValueChange = { username = it },
                        placeholder = "Username",
                        modifier = Modifier.focusRequester(initialFocusRequester)
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                    DialogTextField(
                        value = password,
                        onValueChange = { password = it },
                        placeholder = "Password",
                        isPassword = true
                    )
                    Spacer(modifier = Modifier.height(24.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(16.dp, Alignment.End)
                    ) {
                        TvDialogButton(
                            label = "Cancel",
                            onClick = dialog.onCancel,
                            reduceMotion = reduceMotion
                        )
                        TvDialogButton(
                            label = "Log In",
                            onClick = { dialog.onAuth(username, password) },
                            reduceMotion = reduceMotion
                        )
                    }
                }
                is BrowserDialog.DownloadConfirm -> {
                    DownloadConfirmDialogContent(
                        dialog = dialog,
                        reduceMotion = reduceMotion,
                        initialFocusRequester = initialFocusRequester
                    )
                }
            }
        }
    }
}

@Composable
private fun DialogTextField(
    value: String,
    onValueChange: (String) -> Unit,
    modifier: Modifier = Modifier,
    placeholder: String = "",
    isPassword: Boolean = false
) {
    BasicTextField(
        value = value,
        onValueChange = onValueChange,
        textStyle = TextStyle(color = ThemeTokens.TextPrimary, fontSize = 16.sp),
        cursorBrush = SolidColor(ThemeTokens.FocusRing),
        visualTransformation = if (isPassword) PasswordVisualTransformation() else androidx.compose.ui.text.input.VisualTransformation.None,
        keyboardOptions = if (isPassword) KeyboardOptions(keyboardType = KeyboardType.Password) else KeyboardOptions.Default,
        decorationBox = { innerTextField ->
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(8.dp))
                    .background(ThemeTokens.SurfaceVariant)
                    .padding(horizontal = 14.dp, vertical = 12.dp)
            ) {
                if (value.isEmpty() && placeholder.isNotEmpty()) {
                    Text(
                        text = placeholder,
                        style = TextStyle(color = ThemeTokens.TextSecondary.copy(alpha = 0.6f), fontSize = 16.sp)
                    )
                }
                innerTextField()
            }
        },
        modifier = modifier.fillMaxWidth()
    )
}

@Composable
internal fun TvDialogButton(
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    reduceMotion: Boolean = false
) {
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(8.dp))
            .background(ThemeTokens.SurfaceVariant)
            .semantics {
                this.contentDescription = label
                this.role = Role.Button
            }
            .tvFocus(shape = RoundedCornerShape(8.dp), reduceMotion = reduceMotion)
            .clickable(onClick = onClick)
            .padding(horizontal = 20.dp, vertical = 10.dp)
    ) {
        Text(
            text = label,
            style = TextStyle(
                color = ThemeTokens.TextPrimary,
                fontSize = 15.sp,
                fontWeight = FontWeight.SemiBold
            )
        )
    }
}
