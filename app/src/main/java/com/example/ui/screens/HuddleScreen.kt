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
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ChatBubble
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.PersonAdd
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.CircleGroup
import com.example.data.HuddleMessage
import com.example.data.HuddleThread
import com.example.data.MediaUtils
import com.example.data.UiState
import com.example.ui.components.BeveledTopBar
import com.example.ui.components.GlossyBlueButton
import com.example.ui.components.GooglePlusWhiteWordmark
import com.example.ui.components.SquareAvatar
import com.example.ui.theme.BevelBorder
import com.example.ui.theme.ComposerFooterBg
import com.example.ui.theme.GPlusBlueLabel
import com.example.ui.theme.GPlusGreen
import com.example.ui.theme.GPlusRed
import com.example.ui.theme.HairlineDivider
import com.example.ui.theme.InkMuted
import com.example.ui.theme.InkOnDark
import com.example.ui.theme.InkPrimary
import com.example.ui.theme.InkSecondary
import com.example.ui.theme.PureWhite
import com.example.ui.theme.SoftCanvas

@Composable
fun HuddleListScreen(
    huddlesState: UiState<List<HuddleThread>>,
    circles: List<CircleGroup>,
    onBack: () -> Unit,
    onOpenHuddle: (String) -> Unit,
    onCreateHuddle: (title: String, members: List<String>) -> Unit,
    onDeleteHuddle: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    BackHandler { onBack() }
    var showCreateDialog by remember { mutableStateOf(false) }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(PureWhite)
            .navigationBarsPadding()
    ) {
        BeveledTopBar(
            showBack = true,
            onBack = onBack,
            titleContent = {
                Text(
                    text = "Huddle",
                    style = MaterialTheme.typography.titleLarge,
                    color = InkOnDark
                )
            },
            actions = {
                IconButton(
                    onClick = { showCreateDialog = true },
                    modifier = Modifier.testTag("new_huddle_button")
                ) {
                    Icon(
                        Icons.Default.Add,
                        contentDescription = "New Huddle",
                        tint = InkOnDark
                    )
                }
            }
        )

        when (huddlesState) {
            UiState.Loading -> {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator(color = GPlusGreen)
                }
            }
            is UiState.Error -> {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(24.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(huddlesState.message, color = MaterialTheme.colorScheme.error, textAlign = TextAlign.Center)
                }
            }
            is UiState.Success -> {
                if (huddlesState.data.isEmpty()) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center,
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(32.dp)
                    ) {
                        Icon(
                            Icons.Default.ChatBubble,
                            contentDescription = null,
                            tint = GPlusGreen,
                            modifier = Modifier.size(52.dp)
                        )
                        Spacer(Modifier.height(12.dp))
                        Text(
                            text = "Start a Huddle",
                            style = MaterialTheme.typography.titleMedium,
                            color = InkPrimary
                        )
                        Spacer(Modifier.height(6.dp))
                        Text(
                            text = "Group messaging for your favorite Circles and crews.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = InkSecondary,
                            textAlign = TextAlign.Center
                        )
                        Spacer(Modifier.height(18.dp))
                        GlossyBlueButton(
                            text = "New Huddle",
                            onClick = { showCreateDialog = true },
                            modifier = Modifier.testTag("empty_new_huddle_button")
                        )
                    }
                } else {
                    LazyColumn(modifier = Modifier.fillMaxSize()) {
                        items(huddlesState.data, key = { it.id }) { thread ->
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { onOpenHuddle(thread.id) }
                                    .testTag("huddle_row_${thread.id}")
                                    .padding(horizontal = 14.dp, vertical = 12.dp)
                            ) {
                                SquareAvatar(name = thread.title, size = 48.dp)
                                Spacer(Modifier.width(12.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Text(
                                            text = thread.title,
                                            style = MaterialTheme.typography.titleSmall,
                                            color = InkPrimary,
                                            modifier = Modifier.weight(1f),
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            text = MediaUtils.formatRelativeTime(thread.lastMessageAt ?: thread.updatedAt),
                                            style = MaterialTheme.typography.labelSmall,
                                            color = InkMuted
                                        )
                                    }
                                    Spacer(Modifier.height(2.dp))
                                    Text(
                                        text = if (thread.lastMessageText.isNotBlank()) {
                                            "${thread.lastMessageSender}: ${thread.lastMessageText}"
                                        } else {
                                            "${thread.memberNames.size} participant(s) • Tap to chat"
                                        },
                                        style = MaterialTheme.typography.bodySmall,
                                        color = InkSecondary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                IconButton(onClick = { onDeleteHuddle(thread.id) }) {
                                    Icon(
                                        Icons.Default.DeleteOutline,
                                        contentDescription = "Delete Huddle",
                                        tint = InkMuted,
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                            }
                            HorizontalDivider(color = HairlineDivider)
                        }
                    }
                }
            }
        }
    }

    if (showCreateDialog) {
        val suggestedContacts = remember(circles) {
            circles.flatMap { it.memberNames }.distinct().sorted()
        }
        var titleDraft by remember { mutableStateOf("") }
        var memberInput by remember { mutableStateOf("") }
        val members = remember { mutableStateListOf<String>() }

        AlertDialog(
            onDismissRequest = { showCreateDialog = false },
            containerColor = PureWhite,
            title = { Text("New Huddle") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = titleDraft,
                        onValueChange = { if (it.length <= 60) titleDraft = it },
                        label = { Text("Group name (e.g. The Crew)") },
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("huddle_title_input")
                    )
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        OutlinedTextField(
                            value = memberInput,
                            onValueChange = { memberInput = it },
                            label = { Text("Add participant") },
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                        Spacer(Modifier.width(6.dp))
                        GlossyBlueButton(
                            text = "Add",
                            enabled = memberInput.isNotBlank(),
                            onClick = {
                                val clean = memberInput.trim()
                                if (clean.isNotEmpty() && clean !in members && members.size < 30) {
                                    members.add(clean)
                                }
                                memberInput = ""
                            }
                        )
                    }
                    if (suggestedContacts.isNotEmpty()) {
                        Text(
                            text = "From your Circles:",
                            style = MaterialTheme.typography.labelSmall,
                            color = InkMuted
                        )
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            modifier = Modifier.horizontalScroll(rememberScrollState())
                        ) {
                            suggestedContacts.forEach { contact ->
                                Surface(
                                    shape = RoundedCornerShape(4.dp),
                                    color = if (contact in members) Color(0xFFE7EFFA) else SoftCanvas,
                                    border = BorderStroke(1.dp, BevelBorder),
                                    modifier = Modifier
                                        .minimumInteractiveComponentSize()
                                        .clickable {
                                            if (contact in members) members.remove(contact)
                                            else if (members.size < 30) members.add(contact)
                                        }
                                ) {
                                    Text(
                                        text = contact,
                                        style = MaterialTheme.typography.labelSmall,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp)
                                    )
                                }
                            }
                        }
                    }
                    if (members.isNotEmpty()) {
                        Text(
                            text = "Members: ${members.joinToString(", ")}",
                            style = MaterialTheme.typography.bodySmall,
                            color = GPlusBlueLabel
                        )
                    }
                }
            },
            confirmButton = {
                TextButton(
                    enabled = titleDraft.isNotBlank(),
                    onClick = {
                        onCreateHuddle(titleDraft.trim(), members.toList())
                        showCreateDialog = false
                    },
                    modifier = Modifier.testTag("confirm_create_huddle")
                ) {
                    Text("Start", color = GPlusBlueLabel)
                }
            },
            dismissButton = {
                TextButton(onClick = { showCreateDialog = false }) {
                    Text("Cancel", color = InkSecondary)
                }
            }
        )
    }
}

/**
 * Faithful Panel 3 from the 2011 Google+ reference:
 * Dark charcoal top bar with white serif Google+ logo + Add Person icon,
 * group name + horizontal square avatar strip + chevron,
 * hairline-separated white message rows with bold sender + right-aligned relative time,
 * and bottom grey composer bar with Send button.
 */
@Composable
fun HuddleChatScreen(
    thread: HuddleThread?,
    messagesState: UiState<List<HuddleMessage>>,
    userDisplayName: String,
    userPhotoUrl: String?,
    onBack: () -> Unit,
    onSendMessage: (text: String, onSent: () -> Unit) -> Unit,
    onUpdateMembers: (title: String, members: List<String>) -> Unit,
    modifier: Modifier = Modifier
) {
    BackHandler { onBack() }

    var draftMessage by remember { mutableStateOf("") }
    var showMembersDialog by remember { mutableStateOf(false) }
    val listState = rememberLazyListState()

    val messages = (messagesState as? UiState.Success)?.data ?: emptyList()
    LaunchedEffect(messages.size) {
        if (messages.isNotEmpty()) {
            listState.animateScrollToItem(messages.size - 1)
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(PureWhite)
            .navigationBarsPadding()
            .imePadding()
    ) {
        BeveledTopBar(
            showBack = true,
            onBack = onBack,
            titleContent = { GooglePlusWhiteWordmark() },
            actions = {
                IconButton(
                    onClick = { showMembersDialog = true },
                    modifier = Modifier.testTag("huddle_add_person_button")
                ) {
                    Icon(
                        imageVector = Icons.Default.PersonAdd,
                        contentDescription = "Manage participants",
                        tint = InkOnDark
                    )
                }
            }
        )

        // Group title + horizontal member avatars strip
        Surface(
            color = PureWhite,
            shadowElevation = 2.dp,
            modifier = Modifier
                .fillMaxWidth()
                .clickable { showMembersDialog = true }
        ) {
            Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)) {
                Text(
                    text = thread?.title ?: "Huddle",
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                    color = InkPrimary
                )
                Spacer(Modifier.height(6.dp))
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = Modifier
                            .weight(1f)
                            .horizontalScroll(rememberScrollState())
                    ) {
                        SquareAvatar(name = userDisplayName, photoUrl = userPhotoUrl, size = 40.dp)
                        thread?.memberNames?.forEach { name ->
                            SquareAvatar(name = name, size = 40.dp)
                        }
                    }
                    Spacer(Modifier.width(8.dp))
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .size(26.dp)
                            .clip(CircleShape)
                            .border(1.5.dp, InkSecondary, CircleShape)
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                            contentDescription = "View participants",
                            tint = InkPrimary,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }
            }
        }
        HorizontalDivider(color = HairlineDivider, thickness = 1.dp)

        // Message List
        Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
            when (messagesState) {
                UiState.Loading -> {
                    CircularProgressIndicator(
                        color = GPlusGreen,
                        modifier = Modifier.align(Alignment.Center)
                    )
                }
                is UiState.Error -> {
                    Text(
                        text = messagesState.message,
                        color = MaterialTheme.colorScheme.error,
                        modifier = Modifier
                            .align(Alignment.Center)
                            .padding(24.dp)
                    )
                }
                is UiState.Success -> {
                    if (messages.isEmpty()) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            modifier = Modifier
                                .align(Alignment.Center)
                                .padding(32.dp)
                        ) {
                            Text(
                                text = "No messages yet",
                                style = MaterialTheme.typography.titleMedium,
                                color = InkPrimary
                            )
                            Spacer(Modifier.height(4.dp))
                            Text(
                                text = "Say hello to kick off the Huddle.",
                                style = MaterialTheme.typography.bodySmall,
                                color = InkMuted
                            )
                        }
                    } else {
                        LazyColumn(
                            state = listState,
                            modifier = Modifier.fillMaxSize()
                        ) {
                            items(messages, key = { it.id }) { msg ->
                                val isMe = msg.senderName == userDisplayName
                                Row(
                                    verticalAlignment = Alignment.Top,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 12.dp, vertical = 12.dp)
                                ) {
                                    SquareAvatar(
                                        name = msg.senderName,
                                        photoUrl = if (isMe) userPhotoUrl else null,
                                        size = 44.dp
                                    )
                                    Spacer(Modifier.width(12.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            Text(
                                                text = msg.senderName,
                                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                                color = InkPrimary,
                                                modifier = Modifier.weight(1f)
                                            )
                                            Text(
                                                text = MediaUtils.formatRelativeTime(msg.createdAt),
                                                style = MaterialTheme.typography.labelSmall,
                                                color = InkMuted
                                            )
                                        }
                                        Spacer(Modifier.height(3.dp))
                                        Text(
                                            text = msg.text,
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = InkPrimary
                                        )
                                    }
                                }
                                HorizontalDivider(color = HairlineDivider, thickness = 1.dp)
                            }
                        }
                    }
                }
            }
        }

        // Bottom Light Grey Composer Bar
        HorizontalDivider(color = BevelBorder, thickness = 1.dp)
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .fillMaxWidth()
                .background(ComposerFooterBg)
                .padding(horizontal = 8.dp, vertical = 8.dp)
        ) {
            Surface(
                shape = RoundedCornerShape(3.dp),
                color = PureWhite,
                border = BorderStroke(1.dp, BevelBorder),
                modifier = Modifier.weight(1f)
            ) {
                OutlinedTextField(
                    value = draftMessage,
                    onValueChange = { if (it.length <= 1000) draftMessage = it },
                    placeholder = { Text("Type a message", color = InkMuted) },
                    singleLine = true,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = Color.Transparent,
                        unfocusedBorderColor = Color.Transparent,
                        focusedContainerColor = PureWhite,
                        unfocusedContainerColor = PureWhite
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("huddle_message_input")
                )
            }
            Spacer(Modifier.width(8.dp))
            GlossyBlueButton(
                text = "Send",
                enabled = draftMessage.isNotBlank() && thread != null,
                onClick = {
                    val text = draftMessage
                    onSendMessage(text) { draftMessage = "" }
                },
                modifier = Modifier.testTag("huddle_send_button")
            )
        }
    }

    if (showMembersDialog && thread != null) {
        var titleEdit by remember { mutableStateOf(thread.title) }
        var newMember by remember { mutableStateOf("") }
        val membersEdit = remember { mutableStateListOf<String>().apply { addAll(thread.memberNames) } }

        AlertDialog(
            onDismissRequest = { showMembersDialog = false },
            containerColor = PureWhite,
            title = { Text("Huddle participants") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = titleEdit,
                        onValueChange = { if (it.length <= 60) titleEdit = it },
                        label = { Text("Group name") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        OutlinedTextField(
                            value = newMember,
                            onValueChange = { newMember = it },
                            label = { Text("Add person") },
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                        Spacer(Modifier.width(6.dp))
                        GlossyBlueButton(
                            text = "Add",
                            enabled = newMember.isNotBlank(),
                            onClick = {
                                val clean = newMember.trim()
                                if (clean.isNotEmpty() && clean !in membersEdit && membersEdit.size < 30) {
                                    membersEdit.add(clean)
                                }
                                newMember = ""
                            }
                        )
                    }
                    membersEdit.forEach { member ->
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            SquareAvatar(name = member, size = 28.dp)
                            Spacer(Modifier.width(8.dp))
                            Text(member, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
                            IconButton(onClick = { membersEdit.remove(member) }) {
                                Icon(Icons.Default.Close, contentDescription = "Remove $member", tint = GPlusRed, modifier = Modifier.size(18.dp))
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(
                    enabled = titleEdit.isNotBlank(),
                    onClick = {
                        onUpdateMembers(titleEdit.trim(), membersEdit.toList())
                        showMembersDialog = false
                    }
                ) {
                    Text("Save", color = GPlusBlueLabel)
                }
            },
            dismissButton = {
                TextButton(onClick = { showMembersDialog = false }) {
                    Text("Close", color = InkSecondary)
                }
            }
        )
    }
}
