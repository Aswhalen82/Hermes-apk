package com.hermes.nativeagent.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Menu
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.hermes.nativeagent.ui.theme.HermesTokens

/**
 * Shared flat Hermes Portal page header used across every workspace destination so the sidebar
 * and Command Palette remain one tap away everywhere (mirrors Desktop DESIGN.md §Information IA).
 */
@Composable
fun PortalPageHeader(
    title: String,
    subtitle: String,
    onOpenSidebar: (() -> Unit)? = null,
    onOpenPalette: (() -> Unit)? = null,
    actions: @Composable RowScope.() -> Unit = {}
) {
    val ext = HermesTokens.colors
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(MaterialTheme.colorScheme.background)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 6.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (onOpenSidebar != null) {
                IconButton(onClick = onOpenSidebar, modifier = Modifier.size(40.dp)) {
                    Icon(
                        imageVector = Icons.Rounded.Menu,
                        contentDescription = "Buka sidebar",
                        tint = MaterialTheme.colorScheme.onSurface
                    )
                }
            } else {
                Spacer(Modifier.width(10.dp))
            }
            Column(modifier = Modifier.weight(1f).padding(horizontal = 4.dp)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium.copy(
                        fontSize = 17.sp,
                        fontWeight = FontWeight.SemiBold,
                        letterSpacing = (-0.25).sp
                    ),
                    color = MaterialTheme.colorScheme.onBackground,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall.copy(fontSize = 11.5.sp),
                    color = ext.textMuted,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            actions()
            if (onOpenPalette != null) {
                IconButton(onClick = onOpenPalette, modifier = Modifier.size(38.dp)) {
                    Icon(
                        imageVector = Icons.Rounded.Search,
                        contentDescription = "Command Palette",
                        tint = ext.textMuted,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
        }
        HorizontalDivider(color = ext.border, thickness = 0.8.dp)
    }
}

/**
 * Compact geometric agent tile badge inspired by Hermes Desktop sidebar 20px colored agent tiles.
 */
@Composable
fun AgentTileAvatar(
    name: String,
    accentHex: Long,
    size: Dp = 22.dp,
    modifier: Modifier = Modifier
) {
    val accent = Color(accentHex)
    val initial = name.trim().firstOrNull()?.uppercaseChar()?.toString() ?: "H"
    Box(
        modifier = modifier
            .size(size)
            .clip(RoundedCornerShape(if (size >= 34.dp) 9.dp else 5.dp))
            .background(accent.copy(alpha = 0.22f)),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = initial,
            color = accent,
            fontSize = (size.value * 0.48f).sp,
            fontWeight = FontWeight.Bold,
            lineHeight = (size.value * 0.55f).sp
        )
    }
}

@Composable
fun PortalSectionLabel(
    text: String,
    modifier: Modifier = Modifier
) {
    val ext = HermesTokens.colors
    Text(
        text = text.uppercase(),
        style = MaterialTheme.typography.labelSmall.copy(
            fontSize = 10.sp,
            letterSpacing = 0.8.sp,
            fontWeight = FontWeight.SemiBold
        ),
        color = ext.textDim,
        modifier = modifier.padding(horizontal = 4.dp, vertical = 2.dp)
    )
}

@Composable
fun PortalChipControl(
    label: String,
    icon: ImageVector? = null,
    accent: Color = MaterialTheme.colorScheme.primary,
    active: Boolean = false,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val ext = HermesTokens.colors
    Surface(
        shape = RoundedCornerShape(4.dp),
        color = if (active) accent.copy(alpha = 0.16f) else ext.cardSubtle,
        border = BorderStroke(1.dp, if (active) accent.copy(alpha = 0.45f) else ext.border),
        modifier = modifier.clickable(onClick = onClick)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.5.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            if (icon != null) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = if (active) accent else ext.textMuted,
                    modifier = Modifier.size(12.dp)
                )
            }
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall.copy(
                    fontSize = 10.sp,
                    fontWeight = if (active) FontWeight.SemiBold else FontWeight.Medium
                ),
                color = if (active) accent else ext.textMuted,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}
