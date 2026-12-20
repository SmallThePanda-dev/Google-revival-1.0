package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ChatBubbleOutline
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.RssFeed
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.data.CircleGroup
import com.example.data.MediaUtils
import com.example.data.PostComment
import com.example.data.StreamPost
import com.example.data.UiState
import com.example.ui.components.Base64Image
import com.example.ui.components.BeveledTopBar
import com.example.ui.components.GlossyBlueButton
import com.example.ui.components.GooglePlusWhiteWordmark
import com.example.ui.components.PlusOneButton
import com.example.ui.components.PolaroidCard
import com.example.ui.components.SquareAvatar
import com.example.ui.theme.BevelBorder
import com.example.ui.theme.GPlusBlue
import com.example.ui.theme.GPlusBlueLabel
import com.example.ui.theme.GPlusBluePillBg
import com.example.ui.theme.GPlusBluePillBorder
import com.example.ui.theme.GPlusRed
import com.example.ui.theme.HairlineDivider
import com.example.ui.theme.InkMuted
import com.example.ui.theme.InkOnDark
import com.example.ui.theme.InkPrimary
import com.example.ui.theme.InkSecondary
import com.example.ui.theme.PureWhite
import com.example.ui.theme.SoftCanvas

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun StreamScreen(
    postsState: UiState<List<StreamPost>>,
    circles: List<CircleGroup>,
    selectedCircleFilterId: String?,
    activeCommentsPostId: String?,
    activeCommentsState: UiState<List<PostComment>>,
    userDisplayName: String,
    userPhotoUrl: String?,
    onBack: () -> Unit,
    onOpenShare: () -> Unit,
    onSelectCircleFilter: (String?) -> Unit,
    onTogglePlusOne: (StreamPost) -> Unit,
    onOpenComments: (String?) -> Unit,
    onAddComment: (String, String, () -> Unit) -> Unit,
    onDeletePost: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    BackHandler { onBack() }

    var pendingDeletePostId by remember { mutableStateOf<String?>(null) }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(SoftCanvas)
            .navigationBarsPadding()
    ) {
        BeveledTopBar(
            showBack = true,
            onBack = onBack,
            titleContent = { GooglePlusWhiteWordmark() },
            actions = {
                IconButton(
                    onClick = onOpenShare,
                    modifier = Modifier.testTag("stream_compose_button")
                ) {
                    Icon(
                        imageVector = Icons.Default.Edit,
                        contentDescription = "Share post",
                        tint = InkOnDark
                    )
                }
            }
        )

        // Circle Filter Strip
        Row(
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .fillMaxWidth()
                .background(Color(0xFFECEEEF))
                .border(0.5.dp, HairlineDivider)
                .horizontalScroll(rememberScrollState())
                .padding(horizontal = 12.dp, vertical = 6.dp)
        ) {
            StreamFilterChip(
                label = "All",
                selected = selectedCircleFilterId == null,
                onClick = { onSelectCircleFilter(null) }
            )
            circles.forEach { circle ->
                StreamFilterChip(
                    label = circle.name,
                    selected = selectedCircleFilterId == circle.id,
                    onClick = { onSelectCircleFilter(circle.id) }
                )
            }
        }

        // Inline 2011 Share Box Prompt
        Surface(
            color = PureWhite,
            shadowElevation = 1.dp,
            modifier = Modifier
                .fillMaxWidth()
                .clickable(onClick = onOpenShare)
                .testTag("stream_share_prompt_card")
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)
            ) {
                SquareAvatar(name = userDisplayName, photoUrl = userPhotoUrl, size = 38.dp)
                Spacer(Modifier.width(10.dp))
                Surface(
                    shape = RoundedCornerShape(3.dp),
                    color = SoftCanvas,
                    border = BorderStroke(1.dp, BevelBorder),
                    modifier = Modifier.weight(1f)
                ) {
                    Text(
                        text = "Share what's new...",
                        style = MaterialTheme.typography.bodyMedium,
                        color = InkMuted,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)
                    )
                }
            }
        }
        HorizontalDivider(color = HairlineDivider)

        when (postsState) {
            UiState.Loading -> {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator(color = GPlusRed)
                }
            }
            is UiState.Error -> {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(24.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = postsState.message,
                        color = MaterialTheme.colorScheme.error,
                        textAlign = TextAlign.Center
                    )
                }
            }
            is UiState.Success -> {
                val filtered = remember(postsState.data, selectedCircleFilterId) {
                    if (selectedCircleFilterId == null) postsState.data
                    else postsState.data.filter { selectedCircleFilterId in it.circleIds }
                }

                if (filtered.isEmpty()) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center,
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(32.dp)
                    ) {
                        Icon(
                            Icons.Default.RssFeed,
                            contentDescription = null,
                            tint = InkMuted,
                            modifier = Modifier.size(48.dp)
                        )
                        Spacer(Modifier.height(12.dp))
                        Text(
                            text = if (selectedCircleFilterId == null) "Your Stream is quiet" else "No posts in this circle",
                            style = MaterialTheme.typography.titleMedium,
                            color = InkPrimary
                        )
                        Spacer(Modifier.height(6.dp))
                        Text(
                            text = "Share a thought, check in to a place, or attach photos to start your Stream.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = InkSecondary,
                            textAlign = TextAlign.Center
                        )
                        Spacer(Modifier.height(18.dp))
                        GlossyBlueButton(
                            text = "Share your thoughts",
                            onClick = onOpenShare,
                            modifier = Modifier.testTag("empty_stream_share_button")
                        )
                    }
                } else {
                    LazyColumn(
                        contentPadding = PaddingValues(vertical = 8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.fillMaxSize()
                    ) {
                        items(filtered, key = { it.id }) { post ->
                            StreamPostCard(
                                post = post,
                                onTogglePlusOne = { onTogglePlusOne(post) },
                                onOpenComments = { onOpenComments(post.id) },
                                onRequestDelete = { pendingDeletePostId = post.id }
                            )
                        }
                    }
                }
            }
        }
    }

    if (activeCommentsPostId != null) {
        ModalBottomSheet(
            onDismissRequest = { onOpenComments(null) },
            containerColor = PureWhite
        ) {
            CommentsSheetContent(
                commentsState = activeCommentsState,
                onSubmit = { text, clear ->
                    onAddComment(activeCommentsPostId, text, clear)
                }
            )
        }
    }

    pendingDeletePostId?.let { id ->
        AlertDialog(
            onDismissRequest = { pendingDeletePostId = null },
            containerColor = PureWhite,
            title = { Text("Delete post?") },
            text = { Text("This will remove the post from your Stream.") },
            confirmButton = {
                TextButton(
                    onClick = {
                        onDeletePost(id)
                        pendingDeletePostId = null
                    }
                ) {
                    Text("Delete", color = GPlusRed)
                }
            },
            dismissButton = {
                TextButton(onClick = { pendingDeletePostId = null }) {
                    Text("Cancel", color = InkSecondary)
                }
            }
        )
    }
}

@Composable
private fun StreamFilterChip(
    label: String,
    selected: Boolean,
    onClick: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(4.dp),
        color = if (selected) GPlusBluePillBg else PureWhite,
        border = BorderStroke(1.dp, if (selected) GPlusBluePillBorder else BevelBorder),
        modifier = Modifier
            .minimumInteractiveComponentSize()
            .clickable(onClick = onClick)
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            color = if (selected) GPlusBlueLabel else InkPrimary,
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
        )
    }
}

@Composable
private fun StreamPostCard(
    post: StreamPost,
    onTogglePlusOne: () -> Unit,
    onOpenComments: () -> Unit,
    onRequestDelete: () -> Unit
) {
    Surface(
        color = PureWhite,
        shadowElevation = 1.dp,
        border = BorderStroke(0.5.dp, HairlineDivider),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("stream_post_${post.id}")
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                SquareAvatar(
                    name = post.authorName,
                    photoUrl = post.authorPhotoUrl.ifBlank { null },
                    size = 42.dp
                )
                Spacer(Modifier.width(10.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = post.authorName,
                        style = MaterialTheme.typography.titleSmall,
                        color = InkPrimary
                    )
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = MediaUtils.formatRelativeTime(post.createdAt),
                            style = MaterialTheme.typography.bodySmall,
                            color = InkMuted
                        )
                        if (post.circleNames.isNotEmpty()) {
                            Text(
                                text = " • ${post.circleNames.joinToString(", ")}",
                                style = MaterialTheme.typography.bodySmall,
                                color = GPlusBlueLabel,
                                maxLines = 1
                            )
                        }
                    }
                }
                IconButton(onClick = onRequestDelete) {
                    Icon(
                        imageVector = Icons.Default.DeleteOutline,
                        contentDescription = "Delete post",
                        tint = InkMuted,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }

            if (post.content.isNotBlank()) {
                Spacer(Modifier.height(10.dp))
                Text(
                    text = post.content,
                    style = MaterialTheme.typography.bodyLarge,
                    color = InkPrimary
                )
            }

            if (post.locationName.isNotBlank()) {
                Spacer(Modifier.height(8.dp))
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .background(SoftCanvas, RoundedCornerShape(3.dp))
                        .padding(horizontal = 8.dp, vertical = 4.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.LocationOn,
                        contentDescription = "Check-in location",
                        tint = GPlusBlue,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(Modifier.width(4.dp))
                    Text(
                        text = post.locationName,
                        style = MaterialTheme.typography.labelMedium,
                        color = GPlusBlueLabel
                    )
                }
            }

            if (post.photoDataList.isNotEmpty()) {
                Spacer(Modifier.height(10.dp))
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.horizontalScroll(rememberScrollState())
                ) {
                    post.photoDataList.forEachIndexed { idx, base64 ->
                        PolaroidCard {
                            Base64Image(
                                base64 = base64,
                                contentDescription = "Post photo ${idx + 1}",
                                modifier = Modifier.size(
                                    if (post.photoDataList.size == 1) 220.dp else 120.dp,
                                    if (post.photoDataList.size == 1) 170.dp else 120.dp
                                )
                            )
                        }
                    }
                }
            }

            Spacer(Modifier.height(12.dp))
            HorizontalDivider(color = SoftCanvas)
            Spacer(Modifier.height(8.dp))

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                PlusOneButton(
                    count = post.plusOneCount,
                    active = post.plusOnedByMe,
                    onClick = onTogglePlusOne,
                    modifier = Modifier.testTag("plus_one_${post.id}")
                )

                Surface(
                    shape = RoundedCornerShape(3.dp),
                    color = SoftCanvas,
                    border = BorderStroke(1.dp, BevelBorder),
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .clickable(onClick = onOpenComments)
                        .testTag("comments_button_${post.id}")
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                    ) {
                        Icon(
                            Icons.Default.ChatBubbleOutline,
                            contentDescription = "Comments",
                            tint = InkSecondary,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(Modifier.width(5.dp))
                        Text(
                            text = if (post.commentCount > 0) "${post.commentCount}" else "Comment",
                            style = MaterialTheme.typography.labelMedium,
                            color = InkSecondary
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun CommentsSheetContent(
    commentsState: UiState<List<PostComment>>,
    onSubmit: (String, () -> Unit) -> Unit
) {
    var commentDraft by remember { mutableStateOf("") }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .padding(horizontal = 16.dp, vertical = 8.dp)
    ) {
        Text(
            text = "Comments",
            style = MaterialTheme.typography.titleLarge,
            color = InkPrimary
        )
        Spacer(Modifier.height(8.dp))
        HorizontalDivider(color = HairlineDivider)

        when (commentsState) {
            UiState.Loading -> {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(120.dp)
                ) {
                    CircularProgressIndicator(color = GPlusRed, modifier = Modifier.size(28.dp))
                }
            }
            is UiState.Error -> {
                Text(
                    text = commentsState.message,
                    color = MaterialTheme.colorScheme.error,
                    modifier = Modifier.padding(vertical = 16.dp)
                )
            }
            is UiState.Success -> {
                if (commentsState.data.isEmpty()) {
                    Text(
                        text = "No comments yet. Add the first one below!",
                        style = MaterialTheme.typography.bodyMedium,
                        color = InkMuted,
                        modifier = Modifier.padding(vertical = 20.dp)
                    )
                } else {
                    LazyColumn(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(220.dp)
                    ) {
                        items(commentsState.data, key = { it.id }) { comment ->
                            Row(
                                verticalAlignment = Alignment.Top,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 10.dp)
                            ) {
                                SquareAvatar(name = comment.authorName, size = 32.dp)
                                Spacer(Modifier.width(10.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Text(
                                            text = comment.authorName,
                                            style = MaterialTheme.typography.titleSmall,
                                            color = InkPrimary,
                                            modifier = Modifier.weight(1f)
                                        )
                                        Text(
                                            text = MediaUtils.formatRelativeTime(comment.createdAt),
                                            style = MaterialTheme.typography.labelSmall,
                                            color = InkMuted
                                        )
                                    }
                                    Text(
                                        text = comment.text,
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = InkSecondary
                                    )
                                }
                            }
                            HorizontalDivider(color = SoftCanvas)
                        }
                    }
                }
            }
        }

        Spacer(Modifier.height(10.dp))
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.fillMaxWidth()
        ) {
            OutlinedTextField(
                value = commentDraft,
                onValueChange = { if (it.length <= 500) commentDraft = it },
                placeholder = { Text("Add a comment...") },
                singleLine = true,
                modifier = Modifier
                    .weight(1f)
                    .testTag("comment_input")
            )
            Spacer(Modifier.width(8.dp))
            GlossyBlueButton(
                text = "Post",
                enabled = commentDraft.isNotBlank(),
                onClick = {
                    val text = commentDraft
                    onSubmit(text) { commentDraft = "" }
                },
                modifier = Modifier.testTag("comment_submit_button")
            )
        }
        Spacer(Modifier.height(16.dp))
    }
}
