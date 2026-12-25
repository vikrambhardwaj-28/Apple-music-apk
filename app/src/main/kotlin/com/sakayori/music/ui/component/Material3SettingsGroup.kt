/**
 * Sakayori Music Project (C) 2026
 * Licensed under GPL-3.0 | See git history for contributors
 */

package com.sakayori.music.ui.component

import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ProvideTextStyle
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.sakayori.music.R

private val AppleSettingsGroupBg = Color(0xFF1C1C1E)
private val AppleSettingsDivider = Color.White.copy(alpha = 0.08f)
private val AppleSettingsSectionColor = Color(0xFF8E8E93)
private val AppleSettingsBorder = Color.White.copy(alpha = 0.06f)
private val AppleSettingsChevronTint = Color(0xFF636366)
private val AppleAccentCrimson = Color(0xFFFA2D48)

/**
 * Apple Music / iOS-style grouped inset settings component.
 */
@Composable
fun Material3SettingsGroup(
    title: String? = null,
    items: List<Material3SettingsItem>,
    useLowContrast: Boolean = false
) {
    Column(
        modifier = Modifier.fillMaxWidth()
    ) {
        title?.let {
            Text(
                text = it.uppercase(),
                fontSize = 12.sp,
                fontWeight = FontWeight.Medium,
                letterSpacing = 0.5.sp,
                color = AppleSettingsSectionColor,
                modifier = Modifier.padding(start = 16.dp, end = 16.dp, top = 18.dp, bottom = 8.dp),
            )
        }

        if (items.isNotEmpty()) {
            val groupShape = RoundedCornerShape(14.dp)
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(groupShape)
                    .background(AppleSettingsGroupBg)
                    .border(width = 0.5.dp, color = AppleSettingsBorder, shape = groupShape)
                    .animateContentSize(
                        animationSpec = tween(
                            durationMillis = 220,
                            easing = FastOutSlowInEasing,
                        )
                    ),
            ) {
                items.forEachIndexed { index, item ->
                    Material3SettingsItemRow(item = item)
                    if (index < items.lastIndex) {
                        HorizontalDivider(
                            thickness = 0.5.dp,
                            color = AppleSettingsDivider,
                            modifier = Modifier.padding(
                                start = if (item.icon != null || item.leadingContent != null) 58.dp else 16.dp,
                                end = 0.dp,
                            ),
                        )
                    }
                }
            }
        }
    }
}

fun LazyListScope.material3SettingsGroupItems(
    keyPrefix: String,
    title: String? = null,
    items: List<Material3SettingsItem>,
    useLowContrast: Boolean = false,
) {
    if (title != null) {
        item(key = "${keyPrefix}_title", contentType = "settings_title") {
            Text(
                text = title.uppercase(),
                fontSize = 12.sp,
                fontWeight = FontWeight.Medium,
                letterSpacing = 0.5.sp,
                color = AppleSettingsSectionColor,
                modifier = Modifier.padding(start = 16.dp, end = 16.dp, top = 18.dp, bottom = 8.dp),
            )
        }
    }
    itemsIndexed(
        items = items,
        key = { index, _ -> "${keyPrefix}_item_$index" },
        contentType = { _, _ -> "settings_item" },
    ) { index, item ->
        val shape = when {
            items.size == 1 -> RoundedCornerShape(14.dp)
            index == 0 -> RoundedCornerShape(topStart = 14.dp, topEnd = 14.dp, bottomStart = 0.dp, bottomEnd = 0.dp)
            index == items.lastIndex -> RoundedCornerShape(topStart = 0.dp, topEnd = 0.dp, bottomStart = 14.dp, bottomEnd = 14.dp)
            else -> RoundedCornerShape(0.dp)
        }

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(shape)
                .background(AppleSettingsGroupBg)
                .animateContentSize(
                    animationSpec = tween(
                        durationMillis = 220,
                        easing = FastOutSlowInEasing,
                    )
                ),
        ) {
            Material3SettingsItemRow(item = item)
            if (index < items.lastIndex) {
                HorizontalDivider(
                    thickness = 0.5.dp,
                    color = AppleSettingsDivider,
                    modifier = Modifier.padding(
                        start = if (item.icon != null || item.leadingContent != null) 58.dp else 16.dp,
                    ),
                )
            }
        }
    }
}

@Composable
private fun Material3SettingsItemRow(
    item: Material3SettingsItem
) {
    val accent = if (item.isHighlighted) AppleAccentCrimson else AppleAccentCrimson.copy(alpha = 0.92f)

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(
                enabled = item.enabled && item.onClick != null,
                onClick = { item.onClick?.invoke() }
            )
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (item.leadingContent != null) {
            item.leadingContent.invoke()
            Spacer(modifier = Modifier.width(12.dp))
        } else if (item.icon != null) {
            Box(
                modifier = Modifier
                    .size(30.dp)
                    .clip(RoundedCornerShape(7.dp))
                    .background(accent.copy(alpha = if (item.enabled) 0.16f else 0.08f)),
                contentAlignment = Alignment.Center
            ) {
                if (item.showBadge) {
                    BadgedBox(
                        badge = {
                            Badge(containerColor = MaterialTheme.colorScheme.error)
                        }
                    ) {
                        Icon(
                            painter = item.icon,
                            contentDescription = null,
                            tint = if (!item.enabled) Color.White.copy(alpha = 0.32f) else accent,
                            modifier = Modifier.size(18.dp),
                        )
                    }
                } else {
                    Icon(
                        painter = item.icon,
                        contentDescription = null,
                        tint = if (!item.enabled) Color.White.copy(alpha = 0.32f) else accent,
                        modifier = Modifier.size(18.dp),
                    )
                }
            }
            Spacer(modifier = Modifier.width(12.dp))
        }

        Column(
            modifier = Modifier.weight(1f)
        ) {
            ProvideTextStyle(
                MaterialTheme.typography.bodyLarge.copy(
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Normal,
                    color = if (!item.enabled) Color.White.copy(alpha = 0.38f) else Color.White,
                )
            ) {
                item.title()
            }

            item.description?.let { desc ->
                Spacer(modifier = Modifier.height(2.dp))
                ProvideTextStyle(
                    MaterialTheme.typography.bodySmall.copy(
                        fontSize = 13.sp,
                        color = if (!item.enabled) Color(0xFF8E8E93).copy(alpha = 0.45f) else Color(0xFF8E8E93),
                    )
                ) {
                    desc()
                }
            }
        }

        if (item.trailingContent != null) {
            Spacer(modifier = Modifier.width(8.dp))
            item.trailingContent.invoke()
        } else if (item.onClick != null && item.enabled) {
            Spacer(modifier = Modifier.width(8.dp))
            Icon(
                painter = painterResource(id = R.drawable.arrow_forward),
                contentDescription = null,
                tint = AppleSettingsChevronTint,
                modifier = Modifier.size(18.dp),
            )
        }
    }
}

/**
 * Data class for settings item
 */
data class Material3SettingsItem(
    val icon: Painter? = null,
    val leadingContent: (@Composable () -> Unit)? = null,
    val title: @Composable () -> Unit,
    val description: (@Composable () -> Unit)? = null,
    val trailingContent: (@Composable () -> Unit)? = null,
    val showBadge: Boolean = false,
    val isHighlighted: Boolean = false,
    val enabled: Boolean = true,
    val onClick: (() -> Unit)? = null
)
