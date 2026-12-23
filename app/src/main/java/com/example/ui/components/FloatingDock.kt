package com.example.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Explore
import androidx.compose.material.icons.outlined.Extension
import androidx.compose.material.icons.outlined.Terminal
import androidx.compose.material.icons.rounded.Explore
import androidx.compose.material.icons.rounded.Extension
import androidx.compose.material.icons.rounded.Terminal
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.model.StudioTab
import com.example.ui.theme.CyberEmerald
import com.example.ui.theme.GlassDockBg
import com.example.ui.theme.LocalHighMotion
import com.example.ui.theme.ObsidianBorderBright
import com.example.ui.theme.StudioGold
import com.example.ui.theme.tactilePressScale
import kotlinx.coroutines.delay

@Composable
fun FloatingDock(
    selectedTab: StudioTab,
    activeSkillCount: Int,
    onTabSelected: (StudioTab) -> Unit,
    modifier: Modifier = Modifier
) {
    val highMotion = LocalHighMotion.current
    val haptics = LocalHapticFeedback.current
    val tabs = StudioTab.entries

    // Brief elastic horizontal stretch while pill travels between tabs
    var isTraveling by remember { mutableStateOf(false) }
    LaunchedEffect(selectedTab) {
        if (highMotion) {
            isTraveling = true
            delay(160)
            isTraveling = false
        }
    }

    val pillStretch by animateFloatAsState(
        targetValue = if (isTraveling && highMotion) 1.09f else 1f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioLowBouncy,
            stiffness = Spring.StiffnessMedium
        ),
        label = "dock_pill_stretch"
    )

    Box(
        modifier = modifier
            .fillMaxWidth()
            .windowInsetsPadding(WindowInsets.navigationBars)
            .padding(horizontal = 20.dp, vertical = 12.dp),
        contentAlignment = Alignment.Center
    ) {
        BoxWithConstraints(
            modifier = Modifier
                .widthIn(max = 420.dp)
                .fillMaxWidth()
                .height(66.dp)
                .shadow(
                    elevation = 22.dp,
                    shape = RoundedCornerShape(33.dp),
                    ambientColor = CyberEmerald.copy(alpha = 0.28f),
                    spotColor = CyberEmerald.copy(alpha = 0.26f)
                )
                .clip(RoundedCornerShape(33.dp))
                .background(GlassDockBg)
                .border(
                    width = 1.dp,
                    brush = Brush.horizontalGradient(
                        listOf(
                            ObsidianBorderBright.copy(alpha = 0.65f),
                            CyberEmerald.copy(alpha = 0.45f),
                            StudioGold.copy(alpha = 0.30f),
                            ObsidianBorderBright.copy(alpha = 0.65f)
                        )
                    ),
                    shape = RoundedCornerShape(33.dp)
                )
                .padding(6.dp)
        ) {
            val slotWidth = maxWidth / tabs.size
            val selectedIndex = tabs.indexOf(selectedTab).coerceAtLeast(0)

            val pillOffset by animateDpAsState(
                targetValue = slotWidth * selectedIndex,
                animationSpec = if (highMotion) {
                    spring(
                        dampingRatio = Spring.DampingRatioLowBouncy,
                        stiffness = Spring.StiffnessMediumLow
                    )
                } else {
                    spring(stiffness = Spring.StiffnessHigh)
                },
                label = "dock_pill_offset"
            )

            // Elastic sliding glowing pill indicator + luminous top accent bar
            Box(
                modifier = Modifier
                    .offset(x = pillOffset)
                    .width(slotWidth)
                    .fillMaxHeight()
                    .graphicsLayer {
                        scaleX = pillStretch
                    }
                    .clip(RoundedCornerShape(27.dp))
                    .background(
                        Brush.verticalGradient(
                            listOf(
                                CyberEmerald.copy(alpha = 0.28f),
                                CyberEmerald.copy(alpha = 0.10f)
                            )
                        )
                    )
                    .border(
                        width = 1.dp,
                        brush = Brush.verticalGradient(
                            listOf(
                                CyberEmerald.copy(alpha = 0.78f),
                                StudioGold.copy(alpha = 0.30f)
                            )
                        ),
                        shape = RoundedCornerShape(27.dp)
                    ),
                contentAlignment = Alignment.TopCenter
            ) {
                Box(
                    modifier = Modifier
                        .padding(top = 4.dp)
                        .width(26.dp)
                        .height(3.dp)
                        .clip(CircleShape)
                        .background(
                            Brush.horizontalGradient(listOf(CyberEmerald, StudioGold))
                        )
                )
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .fillMaxHeight(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                tabs.forEach { tab ->
                    val isSelected = tab == selectedTab
                    val interactionSource = remember { MutableInteractionSource() }
                    val contentColor by animateColorAsState(
                        targetValue = if (isSelected) CyberEmerald else MaterialTheme.colorScheme.onSurfaceVariant,
                        label = "dock_tint_${tab.name}"
                    )
                    val iconScale by animateFloatAsState(
                        targetValue = if (isSelected && highMotion) 1.12f else 1f,
                        animationSpec = spring(
                            dampingRatio = Spring.DampingRatioLowBouncy,
                            stiffness = Spring.StiffnessMedium
                        ),
                        label = "dock_icon_scale_${tab.name}"
                    )
                    val icon = when (tab) {
                        StudioTab.WORKSPACE -> if (isSelected) Icons.Rounded.Terminal else Icons.Outlined.Terminal
                        StudioTab.SKILLS -> if (isSelected) Icons.Rounded.Extension else Icons.Outlined.Extension
                        StudioTab.STORE -> if (isSelected) Icons.Rounded.Explore else Icons.Outlined.Explore
                    }

                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                            .tactilePressScale(interactionSource)
                            .clip(RoundedCornerShape(27.dp))
                            .testTag(tab.tag)
                            .clickable(
                                interactionSource = interactionSource,
                                indication = null,
                                role = Role.Tab,
                                onClick = {
                                    if (!isSelected) {
                                        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        onTabSelected(tab)
                                    }
                                }
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            Box(contentAlignment = Alignment.TopEnd) {
                                Icon(
                                    imageVector = icon,
                                    contentDescription = tab.label,
                                    tint = contentColor,
                                    modifier = Modifier
                                        .size(21.dp)
                                        .graphicsLayer {
                                            scaleX = iconScale
                                            scaleY = iconScale
                                        }
                                )
                                if (tab == StudioTab.SKILLS && activeSkillCount > 0) {
                                    Box(
                                        modifier = Modifier
                                            .offset(x = 8.dp, y = (-3).dp)
                                            .size(16.dp)
                                            .clip(CircleShape)
                                            .background(StudioGold),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(
                                            text = activeSkillCount.coerceAtMost(9).toString(),
                                            style = MaterialTheme.typography.labelSmall.copy(
                                                fontWeight = FontWeight.Bold
                                            ),
                                            color = Color(0xFF1E1602)
                                        )
                                    }
                                }
                            }
                            Text(
                                text = tab.label,
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Medium
                                ),
                                color = contentColor,
                                maxLines = 1
                            )
                        }
                    }
                }
            }
        }
    }
}
