package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ChatBubble
import androidx.compose.material.icons.filled.DoneAll
import androidx.compose.material.icons.filled.GroupWork
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Photo
import androidx.compose.material.icons.filled.RssFeed
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.AppNotification
import com.example.data.MediaUtils
import com.example.data.NotificationCategory
import com.example.data.UserProfile
import com.example.ui.PlusScreen
import com.example.ui.components.CirclesTileIcon
import com.example.ui.components.GooglePlusWordmark
import com.example.ui.components.HuddleTileIcon
import com.example.ui.components.PhotosTileIcon
import com.example.ui.components.ProfileTileIcon
import com.example.ui.components.StreamTileIcon
import com.example.ui.theme.GPlusBlue
import com.example.ui.theme.GPlusGreen
import com.example.ui.theme.GPlusRed
import com.example.ui.theme.GPlusYellow
import com.example.ui.theme.InkOnDark
import com.example.ui.theme.InkOnDarkMuted
import com.example.ui.theme.InkPrimary
import com.example.ui.theme.NotifBadgeBg
import com.example.ui.theme.NotifBarBottom
import com.example.ui.theme.NotifBarTop
import com.example.ui.theme.PureWhite

/**
 * Faithful 2011 Google+ Home Dashboard (Launch Grid + bottom charcoal Notifications bar).
 */
@Composable
fun HomeDashboardScreen(
    profile: UserProfile?,
    fallbackDisplayName: String,
    fallbackPhotoUrl: String?,
    notifications: List<AppNotification>,
    onNavigate: (PlusScreen) -> Unit,
    onMarkNotificationRead: (String) -> Unit,
    onMarkAllRead: (List<String>) -> Unit,
    modifier: Modifier = Modifier
) {
    var notificationsExpanded by remember { mutableStateOf(false) }
    val unreadIds = remember(notifications) { notifications.filter { !it.read }.map { it.id } }
    val unreadCount = unreadIds.size

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(PureWhite)
            .statusBarsPadding()
    ) {
        // Main scrollable white launch grid
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 24.dp, vertical = 20.dp)
        ) {
            Spacer(Modifier.height(10.dp))
            GooglePlusWordmark(
                fontSize = 44.sp,
                modifier = Modifier.testTag("home_google_plus_wordmark")
            )
            Spacer(Modifier.height(28.dp))

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 420.dp),
                verticalArrangement = Arrangement.spacedBy(26.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceEvenly
                ) {
                    DashboardTile(
                        label = "Stream",
                        tag = "tile_stream",
                        onClick = { onNavigate(PlusScreen.Stream) },
                        modifier = Modifier.weight(1f)
                    ) {
                        StreamTileIcon()
                    }
                    DashboardTile(
                        label = "Huddle",
                        tag = "tile_huddle",
                        onClick = { onNavigate(PlusScreen.HuddleList) },
                        modifier = Modifier.weight(1f)
                    ) {
                        HuddleTileIcon()
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceEvenly
                ) {
                    DashboardTile(
                        label = "Photos",
                        tag = "tile_photos",
                        onClick = { onNavigate(PlusScreen.Photos) },
                        modifier = Modifier.weight(1f)
                    ) {
                        PhotosTileIcon()
                    }
                    DashboardTile(
                        label = "Profile",
                        tag = "tile_profile",
                        onClick = { onNavigate(PlusScreen.Profile) },
                        modifier = Modifier.weight(1f)
                    ) {
                        ProfileTileIcon(
                            displayName = profile?.displayName?.ifBlank { fallbackDisplayName } ?: fallbackDisplayName,
                            photoUrl = profile?.photoUrl?.ifBlank { fallbackPhotoUrl } ?: fallbackPhotoUrl,
                            avatarBase64 = profile?.avatarBase64
                        )
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.Start
                ) {
                    DashboardTile(
                        label = "Circles",
                        tag = "tile_circles",
                        onClick = { onNavigate(PlusScreen.Circles) },
                        modifier = Modifier.weight(1f)
                    ) {
                        CirclesTileIcon()
                    }
                    Spacer(Modifier.weight(1f))
                }
            }
            Spacer(Modifier.height(24.dp))
        }

        // Expandable 2011 Dark Charcoal Notifications Bar
        Surface(
            color = Color.Transparent,
            shadowElevation = 8.dp,
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(
                        Brush.verticalGradient(listOf(NotifBarTop, NotifBarBottom))
                    )
                    .navigationBarsPadding()
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp)
                        .clickable { notificationsExpanded = !notificationsExpanded }
                        .testTag("notifications_bar_toggle")
                        .padding(horizontal = 16.dp)
                ) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .clip(RoundedCornerShape(3.dp))
                            .background(if (unreadCount > 0) GPlusRed else NotifBadgeBg)
                            .border(1.dp, Color(0x44FFFFFF), RoundedCornerShape(3.dp))
                            .padding(horizontal = 10.dp, vertical = 3.dp)
                    ) {
                        Text(
                            text = "$unreadCount",
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                            color = InkOnDark
                        )
                    }
                    Spacer(Modifier.width(12.dp))
                    Text(
                        text = "Notifications",
                        style = MaterialTheme.typography.titleMedium,
                        color = InkOnDark
                    )
                }

                AnimatedVisibility(
                    visible = notificationsExpanded,
                    enter = expandVertically(),
                    exit = shrinkVertically()
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(Color(0xFF232323))
                    ) {
                        HorizontalDivider(color = Color(0xFF444444), thickness = 1.dp)
                        if (unreadCount > 0) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 12.dp, vertical = 4.dp),
                                horizontalArrangement = Arrangement.End
                            ) {
                                TextButton(
                                    onClick = { onMarkAllRead(unreadIds) },
                                    modifier = Modifier.testTag("mark_all_notifications_read")
                                ) {
                                    Icon(
                                        Icons.Default.DoneAll,
                                        contentDescription = "Mark all read",
                                        tint = InkOnDarkMuted,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Spacer(Modifier.width(6.dp))
                                    Text("Mark all read", color = InkOnDarkMuted, style = MaterialTheme.typography.labelMedium)
                                }
                            }
                        }

                        if (notifications.isEmpty()) {
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 28.dp, horizontal = 24.dp)
                            ) {
                                Icon(
                                    Icons.Default.Notifications,
                                    contentDescription = null,
                                    tint = InkOnDarkMuted,
                                    modifier = Modifier.size(28.dp)
                                )
                                Spacer(Modifier.height(8.dp))
                                Text(
                                    text = "No notifications yet",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = InkOnDark
                                )
                                Text(
                                    text = "Activity from Stream, Circles, Huddle, and Photos will appear here.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = InkOnDarkMuted,
                                    textAlign = TextAlign.Center
                                )
                            }
                        } else {
                            LazyColumn(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(240.dp)
                            ) {
                                items(notifications, key = { it.id }) { item ->
                                    val category = NotificationCategory.safeValueOf(item.category)
                                    val (icon, tint) = when (category) {
                                        NotificationCategory.STREAM -> Icons.Default.RssFeed to GPlusRed
                                        NotificationCategory.CIRCLE -> Icons.Default.GroupWork to GPlusBlue
                                        NotificationCategory.HUDDLE -> Icons.Default.ChatBubble to GPlusGreen
                                        NotificationCategory.PHOTO -> Icons.Default.Photo to GPlusYellow
                                        NotificationCategory.SYSTEM -> Icons.Default.Notifications to InkOnDarkMuted
                                    }
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .background(if (item.read) Color.Transparent else Color(0xFF2E2E2E))
                                            .clickable {
                                                if (!item.read) onMarkNotificationRead(item.id)
                                            }
                                            .padding(horizontal = 16.dp, vertical = 12.dp)
                                    ) {
                                        Icon(
                                            imageVector = icon,
                                            contentDescription = category.name,
                                            tint = tint,
                                            modifier = Modifier.size(22.dp)
                                        )
                                        Spacer(Modifier.width(12.dp))
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = item.title,
                                                style = MaterialTheme.typography.bodyMedium.copy(
                                                    fontWeight = if (item.read) FontWeight.Normal else FontWeight.Bold
                                                ),
                                                color = InkOnDark,
                                                maxLines = 1
                                            )
                                            if (item.body.isNotBlank()) {
                                                Text(
                                                    text = item.body,
                                                    style = MaterialTheme.typography.bodySmall,
                                                    color = InkOnDarkMuted,
                                                    maxLines = 1
                                                )
                                            }
                                        }
                                        Spacer(Modifier.width(8.dp))
                                        Text(
                                            text = MediaUtils.formatRelativeTime(item.createdAt),
                                            style = MaterialTheme.typography.labelSmall,
                                            color = InkOnDarkMuted
                                        )
                                    }
                                    HorizontalDivider(color = Color(0xFF333333), thickness = 1.dp)
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun DashboardTile(
    label: String,
    tag: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    iconContent: @Composable () -> Unit
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = modifier
            .clip(RoundedCornerShape(8.dp))
            .clickable(onClick = onClick)
            .testTag(tag)
            .padding(vertical = 8.dp, horizontal = 8.dp)
    ) {
        iconContent()
        Spacer(Modifier.height(6.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
            color = InkPrimary,
            textAlign = TextAlign.Center
        )
    }
}
