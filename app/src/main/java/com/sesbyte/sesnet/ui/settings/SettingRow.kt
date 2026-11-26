package com.sesbyte.sesnet.ui.settings

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.tv.material3.ExperimentalTvMaterial3Api
import androidx.tv.material3.Text
import com.sesbyte.sesnet.ui.common.ThemeTokens
import com.sesbyte.sesnet.ui.common.tvFocus

/**
 * Large single-column setting row for Android TV D-pad navigation (Section 4.5, 4.10, Rule 6, FR-20).
 */
@OptIn(ExperimentalTvMaterial3Api::class)
@Composable
fun SettingRow(
    title: String,
    value: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    description: String? = null,
    role: Role = Role.Button,
    reduceMotion: Boolean = false
) {
    val shape = RoundedCornerShape(12.dp)
    val accessibleDescription = if (description != null) "$title, $value. $description" else "$title, $value"

    Box(
        modifier = modifier
            .fillMaxWidth()
            .clip(shape)
            .background(ThemeTokens.Surface)
            .tvFocus(shape = shape, reduceMotion = reduceMotion)
            .clickable(onClick = onClick)
            .semantics {
                this.role = role
                this.contentDescription = accessibleDescription
            }
            .padding(horizontal = 24.dp, vertical = 18.dp)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    fontSize = ThemeTokens.HeadlineSize,
                    fontWeight = FontWeight.SemiBold,
                    color = ThemeTokens.TextPrimary
                )
                if (description != null) {
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = description,
                        fontSize = ThemeTokens.CaptionSize,
                        color = ThemeTokens.TextSecondary
                    )
                }
            }

            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(8.dp))
                    .background(ThemeTokens.SurfaceVariant)
                    .padding(horizontal = 14.dp, vertical = 6.dp)
            ) {
                Text(
                    text = value,
                    fontSize = ThemeTokens.BodySize,
                    fontWeight = FontWeight.Medium,
                    color = ThemeTokens.FocusRing
                )
            }
        }
    }
}
