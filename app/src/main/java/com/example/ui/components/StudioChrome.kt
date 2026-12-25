package com.example.ui.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.Contacts
import androidx.compose.material.icons.outlined.Dashboard
import androidx.compose.material.icons.outlined.Forum
import androidx.compose.material.icons.outlined.PlayCircle
import androidx.compose.material.icons.outlined.TrackChanges
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Contacts
import androidx.compose.material.icons.rounded.Dashboard
import androidx.compose.material.icons.rounded.Forum
import androidx.compose.material.icons.rounded.PlayCircle
import androidx.compose.material.icons.rounded.TrackChanges
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.LocalPulsePalette
import com.example.ui.theme.PulseDevLogo
import com.example.utils.LocalAppStrings
import com.example.utils.LocalizedStrings

enum class StudioDestination(
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val testTag: String
) {
    CHATS("Chats", Icons.Rounded.Forum, Icons.Outlined.Forum, "nav_tab_chats"),
    FEED("Reels", Icons.Rounded.PlayCircle, Icons.Outlined.PlayCircle, "nav_tab_feed"),
    AI_STUDIO("Studio", Icons.Rounded.AutoAwesome, Icons.Outlined.AutoAwesome, "nav_tab_studio"),
    UPDATES("Updates", Icons.Rounded.TrackChanges, Icons.Outlined.TrackChanges, "nav_tab_updates"),
    CRM("CRM", Icons.Rounded.Contacts, Icons.Outlined.Contacts, "nav_tab_crm"),
    WORKSPACE("Hub", Icons.Rounded.Dashboard, Icons.Outlined.Dashboard, "nav_tab_hub");

    fun localizedLabel(strings: LocalizedStrings): String = when (this) {
        CHATS -> strings.tabChats
        FEED -> strings.tabReels
        AI_STUDIO -> strings.tabStudio
        UPDATES -> strings.tabUpdates
        CRM -> strings.tabCrm
        WORKSPACE -> strings.tabHub
    }
}

@Composable
fun StudioBottomBar(
    current: StudioDestination,
    unreadCount: Int,
    creationsCount: Int,
    unviewedStoriesCount: Int = 0,
    offlineQueueCount: Int = 0,
    isGeneratingMedia: Boolean,
    onSelect: (StudioDestination) -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = LocalPulsePalette.current
    val strings = LocalAppStrings.current
    Box(
        modifier = modifier
            .fillMaxWidth()
            .background(Color.Transparent)
            .navigationBarsPadding()
            .padding(horizontal = 10.dp, vertical = 8.dp),
        contentAlignment = Alignment.Center
    ) {
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(28.dp),
            color = if (palette.isDark) palette.surfaceElevated.copy(alpha = 0.94f) else palette.surfaceElevated.copy(alpha = 0.98f),
            shadowElevation = if (palette.isDark) 8.dp else 14.dp,
            border = BorderStroke(
                width = 1.dp,
                brush = Brush.linearGradient(
                    listOf(
                        palette.primary.copy(alpha = if (palette.isDark) 0.46f else 0.28f),
                        palette.hairlineBorder.copy(alpha = 0.85f),
                        palette.secondary.copy(alpha = if (palette.isDark) 0.40f else 0.24f)
                    )
                )
            )
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 6.dp, vertical = 6.dp),
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.CenterVertically
            ) {
                StudioDestination.entries.forEach { dest ->
                    val selected = current == dest
                    val displayLabel = dest.localizedLabel(strings)
                    val activeAccent = when (dest) {
                        StudioDestination.CHATS -> palette.primary
                        StudioDestination.FEED -> Color(0xFFE1306C)
                        StudioDestination.AI_STUDIO -> palette.secondary
                        StudioDestination.UPDATES -> Color(0xFF16A34A)
                        StudioDestination.CRM -> Color(0xFF0284C7)
                        StudioDestination.WORKSPACE -> palette.warning
                    }
                    val bgColor by animateColorAsState(
                        targetValue = if (selected) activeAccent.copy(alpha = if (palette.isDark) 0.20f else 0.13f) else Color.Transparent,
                        animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
                        label = "nav_bg_${dest.name}"
                    )
                    val tint by animateColorAsState(
                        targetValue = if (selected) activeAccent else palette.textMuted,
                        animationSpec = spring(),
                        label = "nav_tint_${dest.name}"
                    )
                    val iconScale by animateFloatAsState(
                        targetValue = if (selected) 1.14f else 1f,
                        animationSpec = spring(
                            dampingRatio = Spring.DampingRatioMediumBouncy,
                            stiffness = Spring.StiffnessMedium
                        ),
                        label = "nav_scale_${dest.name}"
                    )
                    val badgeCount = when (dest) {
                        StudioDestination.CHATS -> unreadCount
                        StudioDestination.AI_STUDIO -> creationsCount
                        StudioDestination.UPDATES -> unviewedStoriesCount
                        StudioDestination.CRM -> offlineQueueCount
                        else -> 0
                    }

                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .minimumInteractiveComponentSize()
                            .clip(RoundedCornerShape(22.dp))
                            .background(bgColor)
                            .clickable { onSelect(dest) }
                            .padding(vertical = 7.dp, horizontal = 2.dp)
                            .testTag(dest.testTag),
                        contentAlignment = Alignment.Center
                    ) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .width(if (selected) 18.dp else 0.dp)
                                    .height(2.5.dp)
                                    .clip(CircleShape)
                                    .background(if (selected) activeAccent else Color.Transparent)
                            )
                            Box(contentAlignment = Alignment.TopEnd) {
                                AnimatedContent(
                                    targetState = selected,
                                    transitionSpec = {
                                        (scaleIn(spring(dampingRatio = 0.65f)) + fadeIn()) togetherWith (scaleOut() + fadeOut())
                                    },
                                    label = "nav_icon_${dest.name}"
                                ) { isSel ->
                                    Icon(
                                        imageVector = if (isSel) dest.selectedIcon else dest.unselectedIcon,
                                        contentDescription = displayLabel,
                                        tint = tint,
                                        modifier = Modifier
                                            .size(21.dp)
                                            .scale(iconScale)
                                    )
                                }
                                if (dest == StudioDestination.AI_STUDIO && isGeneratingMedia) {
                                    Box(
                                        modifier = Modifier
                                            .offset(x = 5.dp, y = (-2).dp)
                                            .size(8.dp)
                                            .clip(CircleShape)
                                            .background(palette.primary)
                                    )
                                } else if (badgeCount > 0 && (dest == StudioDestination.CHATS || dest == StudioDestination.CRM)) {
                                    Box(
                                        modifier = Modifier
                                            .offset(x = 8.dp, y = (-4).dp)
                                            .clip(CircleShape)
                                            .background(if (dest == StudioDestination.CRM) palette.warning else palette.primary)
                                            .padding(horizontal = 4.dp, vertical = 1.dp)
                                    ) {
                                        Text(
                                            text = if (badgeCount > 9) "9+" else badgeCount.toString(),
                                            fontSize = 9.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = if (dest == StudioDestination.CRM) Color.Black else palette.onPrimary,
                                            lineHeight = 10.sp
                                        )
                                    }
                                } else if (badgeCount > 0 && dest == StudioDestination.UPDATES) {
                                    Box(
                                        modifier = Modifier
                                            .offset(x = 5.dp, y = (-2).dp)
                                            .size(8.dp)
                                            .clip(CircleShape)
                                            .background(Color(0xFF16A34A))
                                    )
                                }
                            }
                            Text(
                                text = displayLabel,
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                    fontSize = 10.sp
                                ),
                                color = tint,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun StudioNavigationRail(
    current: StudioDestination,
    unreadCount: Int,
    unviewedStoriesCount: Int = 0,
    offlineQueueCount: Int = 0,
    isGeneratingMedia: Boolean,
    onSelect: (StudioDestination) -> Unit,
    onOpenSettings: () -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = LocalPulsePalette.current
    val strings = LocalAppStrings.current
    Surface(
        modifier = modifier
            .fillMaxHeight()
            .width(82.dp),
        color = palette.surface,
        tonalElevation = 4.dp
    ) {
        Row(modifier = Modifier.fillMaxSize()) {
            Column(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight()
                    .background(
                        Brush.verticalGradient(
                            listOf(
                                palette.primary.copy(alpha = if (palette.isDark) 0.08f else 0.04f),
                                Color.Transparent,
                                palette.secondary.copy(alpha = if (palette.isDark) 0.06f else 0.03f)
                            )
                        )
                    )
                    .padding(vertical = 14.dp, horizontal = 8.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(42.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(palette.surfaceElevated)
                        .padding(4.dp),
                    contentAlignment = Alignment.Center
                ) {
                    PulseDevLogo(modifier = Modifier.size(34.dp))
                }
                Spacer(modifier = Modifier.height(6.dp))

                StudioDestination.entries.forEach { dest ->
                    val selected = current == dest
                    val displayLabel = dest.localizedLabel(strings)
                    val activeAccent = when (dest) {
                        StudioDestination.CHATS -> palette.primary
                        StudioDestination.FEED -> Color(0xFFE1306C)
                        StudioDestination.AI_STUDIO -> palette.secondary
                        StudioDestination.UPDATES -> Color(0xFF16A34A)
                        StudioDestination.CRM -> Color(0xFF0284C7)
                        StudioDestination.WORKSPACE -> palette.warning
                    }
                    val iconScale by animateFloatAsState(
                        targetValue = if (selected) 1.14f else 1f,
                        animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy),
                        label = "rail_scale_${dest.name}"
                    )
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = if (selected) activeAccent.copy(alpha = if (palette.isDark) 0.22f else 0.14f) else Color.Transparent,
                        border = if (selected) BorderStroke(1.dp, activeAccent.copy(alpha = 0.50f)) else null,
                        modifier = Modifier
                            .fillMaxWidth()
                            .minimumInteractiveComponentSize()
                            .clip(RoundedCornerShape(16.dp))
                            .clickable { onSelect(dest) }
                            .testTag("${dest.testTag}_rail")
                    ) {
                        Column(
                            modifier = Modifier.padding(vertical = 9.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(3.dp)
                        ) {
                            Box(contentAlignment = Alignment.TopEnd) {
                                Icon(
                                    imageVector = if (selected) dest.selectedIcon else dest.unselectedIcon,
                                    contentDescription = displayLabel,
                                    tint = if (selected) activeAccent else palette.textMuted,
                                    modifier = Modifier
                                        .size(21.dp)
                                        .scale(iconScale)
                                )
                                if (dest == StudioDestination.CHATS && unreadCount > 0) {
                                    Box(
                                        modifier = Modifier
                                            .offset(x = 6.dp, y = (-3).dp)
                                            .size(8.dp)
                                            .clip(CircleShape)
                                            .background(palette.primary)
                                    )
                                } else if (dest == StudioDestination.UPDATES && unviewedStoriesCount > 0) {
                                    Box(
                                        modifier = Modifier
                                            .offset(x = 6.dp, y = (-3).dp)
                                            .size(8.dp)
                                            .clip(CircleShape)
                                            .background(Color(0xFF16A34A))
                                    )
                                } else if (dest == StudioDestination.CRM && offlineQueueCount > 0) {
                                    Box(
                                        modifier = Modifier
                                            .offset(x = 6.dp, y = (-3).dp)
                                            .size(8.dp)
                                            .clip(CircleShape)
                                            .background(palette.warning)
                                    )
                                } else if (dest == StudioDestination.AI_STUDIO && isGeneratingMedia) {
                                    Box(
                                        modifier = Modifier
                                            .offset(x = 6.dp, y = (-3).dp)
                                            .size(8.dp)
                                            .clip(CircleShape)
                                            .background(
                                                Brush.linearGradient(listOf(palette.primary, palette.secondary))
                                            )
                                    )
                                }
                            }
                            Text(
                                text = displayLabel,
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                    fontSize = 10.sp
                                ),
                                color = if (selected) activeAccent else palette.textMuted,
                                maxLines = 1
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.weight(1f))

                Surface(
                    shape = CircleShape,
                    color = palette.surfaceElevated,
                    border = BorderStroke(1.dp, palette.hairlineBorder)
                ) {
                    IconButton(
                        onClick = onOpenSettings,
                        modifier = Modifier.testTag("rail_settings_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.AutoAwesome,
                            contentDescription = "Studio Settings",
                            tint = palette.primary,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
            }
            VerticalDivider(color = palette.hairlineBorder.copy(alpha = 0.7f))
        }
    }
}
