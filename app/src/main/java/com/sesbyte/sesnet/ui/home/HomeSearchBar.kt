package com.sesbyte.sesnet.ui.home

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusDirection
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.tv.material3.ExperimentalTvMaterial3Api
import androidx.tv.material3.Text
import com.sesbyte.sesnet.domain.QuickAccessItem
import com.sesbyte.sesnet.ui.common.ThemeTokens
import com.sesbyte.sesnet.ui.common.tvFocus

/**
 * TV Search bar with matching tile suggestions and initial focus (FR-01, FR-23, HFR-14, Section 4.10).
 */
@OptIn(ExperimentalTvMaterial3Api::class)
@Composable
fun HomeSearchBar(
    query: String,
    onQueryChange: (String) -> Unit,
    onSearchSubmitted: (String) -> Unit,
    suggestions: List<QuickAccessItem>,
    onSuggestionClicked: (QuickAccessItem) -> Unit,
    focusRequester: FocusRequester,
    modifier: Modifier = Modifier
) {
    val searchShape = RoundedCornerShape(24.dp)
    val interactionSource = remember { MutableInteractionSource() }
    val focusManager = LocalFocusManager.current

    Column(modifier = modifier.fillMaxWidth()) {
        Box(
            contentAlignment = Alignment.CenterStart,
            modifier = Modifier
                .fillMaxWidth()
                .height(52.dp)
                .semantics {
                    this.contentDescription = if (query.isEmpty()) {
                        "Search or type URL"
                    } else {
                        "Search query: $query"
                    }
                }
                .focusRequester(focusRequester)
                .tvFocus(
                    shape = searchShape,
                    interactionSource = interactionSource
                )
                .clip(searchShape)
                .background(ThemeTokens.SurfaceVariant)
                .padding(horizontal = 24.dp)
        ) {
            BasicTextField(
                value = query,
                onValueChange = onQueryChange,
                singleLine = true,
                textStyle = TextStyle(
                    fontSize = ThemeTokens.BodySize,
                    color = ThemeTokens.TextPrimary
                ),
                cursorBrush = SolidColor(ThemeTokens.FocusRing),
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                keyboardActions = KeyboardActions(
                    onSearch = {
                        if (query.isNotBlank()) {
                            onSearchSubmitted(query)
                        }
                    }
                ),
                decorationBox = { innerTextField ->
                    if (query.isEmpty()) {
                        Text(
                            text = "Search or type URL",
                            fontSize = ThemeTokens.BodySize,
                            color = ThemeTokens.TextSecondary
                        )
                    }
                    innerTextField()
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .onPreviewKeyEvent { keyEvent ->
                        if (keyEvent.key == Key.DirectionDown && keyEvent.type == KeyEventType.KeyDown) {
                            focusManager.moveFocus(FocusDirection.Down)
                        } else false
                    }
            )
        }

        // Search suggestions matching quick access tiles (FR-23)
        if (suggestions.isNotEmpty()) {
            Spacer(modifier = Modifier.height(8.dp))
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .background(ThemeTokens.Surface)
                    .border(1.dp, ThemeTokens.SurfaceVariant, RoundedCornerShape(12.dp))
                    .padding(8.dp)
            ) {
                Text(
                    text = "Suggestions",
                    fontSize = ThemeTokens.CaptionSize,
                    fontWeight = FontWeight.SemiBold,
                    color = ThemeTokens.TextSecondary,
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                )

                suggestions.take(5).forEach { tile ->
                    SuggestionItem(
                        tile = tile,
                        onClick = { onSuggestionClicked(tile) }
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalTvMaterial3Api::class)
@Composable
private fun SuggestionItem(
    tile: QuickAccessItem,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val itemShape = RoundedCornerShape(8.dp)
    val interactionSource = remember { MutableInteractionSource() }
    val displayLetter = tile.title.trim().firstOrNull()?.uppercase() ?: "?"

    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = modifier
            .fillMaxWidth()
            .height(48.dp)
            .semantics {
                this.role = Role.Button
                this.contentDescription = "${tile.title}, suggestion for ${tile.url}"
            }
            .clip(itemShape)
            .tvFocus(shape = itemShape, interactionSource = interactionSource)
            .clickable(interactionSource = interactionSource, indication = null) { onClick() }
            .padding(horizontal = 12.dp)
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .size(28.dp)
                .clip(RoundedCornerShape(6.dp))
                .background(ThemeTokens.FocusRing)
        ) {
            Text(
                text = displayLetter,
                fontSize = ThemeTokens.CaptionSize,
                fontWeight = FontWeight.Bold,
                color = ThemeTokens.Surface
            )
        }

        Spacer(modifier = Modifier.width(12.dp))

        Text(
            text = tile.title,
            fontSize = ThemeTokens.BodySize,
            fontWeight = FontWeight.Medium,
            color = ThemeTokens.TextPrimary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )

        Spacer(modifier = Modifier.width(8.dp))

        Text(
            text = tile.url,
            fontSize = ThemeTokens.CaptionSize,
            color = ThemeTokens.TextSecondary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}
