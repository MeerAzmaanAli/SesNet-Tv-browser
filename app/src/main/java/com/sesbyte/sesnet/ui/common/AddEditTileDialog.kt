package com.sesbyte.sesnet.ui.common

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.tv.material3.ExperimentalTvMaterial3Api
import androidx.tv.material3.Text
import com.sesbyte.sesnet.domain.QuickAccessItem
import com.sesbyte.sesnet.domain.TileRules

/**
 * TV Dialog for adding or editing Quick Access website tiles (FR-04, HFR-30, Section 4.10).
 */
@OptIn(ExperimentalTvMaterial3Api::class)
@Composable
fun AddEditTileDialog(
    existingTiles: List<QuickAccessItem>,
    onSave: (title: String, url: String) -> TileRules.ValidationResult,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
    editingTile: QuickAccessItem? = null
) {
    var title by remember { mutableStateOf(editingTile?.title ?: "") }
    var url by remember { mutableStateOf(editingTile?.url ?: "") }
    var errorMessage by remember { mutableStateOf<String?>(null) }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        val dialogShape = RoundedCornerShape(16.dp)
        val buttonShape = RoundedCornerShape(8.dp)
        val inputShape = RoundedCornerShape(8.dp)

        Box(
            modifier = modifier
                .width(560.dp)
                .clip(dialogShape)
                .background(ThemeTokens.Surface)
                .border(1.dp, ThemeTokens.SurfaceVariant, dialogShape)
                .padding(32.dp)
        ) {
            Column(modifier = Modifier.fillMaxWidth()) {
                Text(
                    text = if (editingTile == null) "Add website" else "Edit website",
                    fontSize = ThemeTokens.HeadlineSize,
                    fontWeight = FontWeight.Bold,
                    color = ThemeTokens.TextPrimary
                )

                Spacer(modifier = Modifier.height(24.dp))

                // Title Input Label
                Text(
                    text = "Title",
                    fontSize = ThemeTokens.CaptionSize,
                    color = ThemeTokens.TextSecondary
                )
                Spacer(modifier = Modifier.height(6.dp))
                BasicTextField(
                    value = title,
                    onValueChange = {
                        title = it
                        errorMessage = null
                    },
                    singleLine = true,
                    textStyle = TextStyle(
                        color = ThemeTokens.TextPrimary,
                        fontSize = ThemeTokens.BodySize
                    ),
                    cursorBrush = SolidColor(ThemeTokens.FocusRing),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .tvFocus(shape = inputShape)
                        .clip(inputShape)
                        .background(ThemeTokens.SurfaceVariant)
                        .padding(horizontal = 16.dp, vertical = 12.dp)
                )

                Spacer(modifier = Modifier.height(16.dp))

                // URL Input Label
                Text(
                    text = "Web address (URL)",
                    fontSize = ThemeTokens.CaptionSize,
                    color = ThemeTokens.TextSecondary
                )
                Spacer(modifier = Modifier.height(6.dp))
                BasicTextField(
                    value = url,
                    onValueChange = {
                        url = it
                        errorMessage = null
                    },
                    singleLine = true,
                    textStyle = TextStyle(
                        color = ThemeTokens.TextPrimary,
                        fontSize = ThemeTokens.BodySize
                    ),
                    cursorBrush = SolidColor(ThemeTokens.FocusRing),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .tvFocus(shape = inputShape)
                        .clip(inputShape)
                        .background(ThemeTokens.SurfaceVariant)
                        .padding(horizontal = 16.dp, vertical = 12.dp)
                )

                if (errorMessage != null) {
                    Spacer(modifier = Modifier.height(12.dp))
                    Text(
                        text = errorMessage ?: "",
                        fontSize = ThemeTokens.CaptionSize,
                        color = ThemeTokens.Error
                    )
                }

                Spacer(modifier = Modifier.height(28.dp))

                // Actions Row
                Row(
                    horizontalArrangement = Arrangement.End,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    // Cancel Button
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .semantics {
                                this.role = Role.Button
                                this.contentDescription = "Cancel"
                            }
                            .tvFocus(shape = buttonShape)
                            .clip(buttonShape)
                            .background(ThemeTokens.SurfaceVariant)
                            .clickable(onClick = onDismiss)
                            .padding(horizontal = 20.dp, vertical = 10.dp)
                    ) {
                        Text(
                            text = "Cancel",
                            fontSize = ThemeTokens.BodySize,
                            color = ThemeTokens.TextPrimary
                        )
                    }

                    Spacer(modifier = Modifier.width(16.dp))

                    // Save Button
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .semantics {
                                this.role = Role.Button
                                this.contentDescription = "Save tile"
                            }
                            .tvFocus(shape = buttonShape)
                            .clip(buttonShape)
                            .background(ThemeTokens.FocusRing)
                            .clickable {
                                when (val result = onSave(title, url)) {
                                    is TileRules.ValidationResult.Valid -> {
                                        onDismiss()
                                    }
                                    is TileRules.ValidationResult.InvalidTitle -> {
                                        errorMessage = result.reason
                                    }
                                    is TileRules.ValidationResult.InvalidUrl -> {
                                        errorMessage = result.reason
                                    }
                                    is TileRules.ValidationResult.DuplicateOrigin -> {
                                        errorMessage = "A tile for ${result.existingTile.title} already exists."
                                    }
                                    is TileRules.ValidationResult.SoftCapReached -> {
                                        errorMessage = "Maximum 24 tiles limit reached."
                                    }
                                }
                            }
                            .padding(horizontal = 24.dp, vertical = 10.dp)
                    ) {
                        Text(
                            text = "Save",
                            fontSize = ThemeTokens.BodySize,
                            fontWeight = FontWeight.Bold,
                            color = ThemeTokens.Background
                        )
                    }
                }
            }
        }
    }
}
