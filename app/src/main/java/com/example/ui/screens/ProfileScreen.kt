package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Work
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.CircleGroup
import com.example.data.MediaUtils
import com.example.data.PhotoItem
import com.example.data.StreamPost
import com.example.data.UserProfile
import com.example.ui.components.Base64Image
import com.example.ui.components.BeveledTopBar
import com.example.ui.components.PolaroidCard
import com.example.ui.components.SquareAvatar
import com.example.ui.theme.BevelBorder
import com.example.ui.theme.GPlusBlueLabel
import com.example.ui.theme.GPlusRed
import com.example.ui.theme.HairlineDivider
import com.example.ui.theme.InkMuted
import com.example.ui.theme.InkOnDark
import com.example.ui.theme.InkPrimary
import com.example.ui.theme.InkSecondary
import com.example.ui.theme.PureWhite
import com.example.ui.theme.SoftCanvas
import kotlinx.coroutines.launch

@Composable
fun ProfileScreen(
    profile: UserProfile?,
    fallbackDisplayName: String,
    fallbackPhotoUrl: String?,
    posts: List<StreamPost>,
    circles: List<CircleGroup>,
    photos: List<PhotoItem>,
    isBusy: Boolean,
    onBack: () -> Unit,
    onSaveProfile: (displayName: String, tagline: String, location: String, occupation: String, avatarBase64: String?) -> Unit,
    onSignOut: () -> Unit,
    modifier: Modifier = Modifier
) {
    BackHandler { onBack() }

    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var selectedTab by remember { mutableIntStateOf(0) }
    var showEditDialog by remember { mutableStateOf(false) }

    val displayName = profile?.displayName?.ifBlank { fallbackDisplayName } ?: fallbackDisplayName
    val photoUrl = profile?.photoUrl?.ifBlank { fallbackPhotoUrl } ?: fallbackPhotoUrl
    val avatarBase64 = profile?.avatarBase64?.ifBlank { null }

    val avatarPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            scope.launch {
                val base64 = MediaUtils.compressUriToBase64(context, uri, maxDim = 256, quality = 62)
                if (base64 != null) {
                    onSaveProfile(
                        displayName,
                        profile?.tagline.orEmpty(),
                        profile?.location.orEmpty(),
                        profile?.occupation.orEmpty(),
                        base64
                    )
                }
            }
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(SoftCanvas)
            .navigationBarsPadding()
    ) {
        BeveledTopBar(
            showBack = true,
            onBack = onBack,
            titleContent = {
                Text("Profile", style = MaterialTheme.typography.titleLarge, color = InkOnDark)
            },
            actions = {
                IconButton(
                    onClick = { showEditDialog = true },
                    modifier = Modifier.testTag("edit_profile_button")
                ) {
                    Icon(Icons.Default.Edit, contentDescription = "Edit profile", tint = InkOnDark)
                }
                IconButton(
                    onClick = onSignOut,
                    modifier = Modifier.testTag("profile_sign_out_button")
                ) {
                    Icon(Icons.AutoMirrored.Filled.Logout, contentDescription = "Sign out", tint = InkOnDark)
                }
            }
        )

        Column(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
        ) {
            // Classic 2011 Profile Header Card
            Surface(
                color = PureWhite,
                shadowElevation = 2.dp,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            modifier = Modifier.clickable {
                                avatarPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                            }
                        ) {
                            PolaroidCard {
                                SquareAvatar(
                                    name = displayName,
                                    photoUrl = photoUrl,
                                    avatarBase64 = avatarBase64,
                                    size = 76.dp
                                )
                            }
                        }
                        Spacer(Modifier.width(14.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = displayName,
                                style = MaterialTheme.typography.headlineSmall,
                                color = InkPrimary
                            )
                            Spacer(Modifier.height(4.dp))
                            Text(
                                text = profile?.tagline?.ifBlank { "Tap edit to add a tagline" } ?: "Tap edit to add a tagline",
                                style = MaterialTheme.typography.bodyMedium,
                                color = if (profile?.tagline.isNullOrBlank()) InkMuted else InkSecondary
                            )
                            if (!profile?.location.isNullOrBlank()) {
                                Spacer(Modifier.height(4.dp))
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(Icons.Default.LocationOn, contentDescription = null, tint = GPlusRed, modifier = Modifier.size(14.dp))
                                    Spacer(Modifier.width(3.dp))
                                    Text(profile?.location.orEmpty(), style = MaterialTheme.typography.bodySmall, color = InkSecondary)
                                }
                            }
                        }
                    }

                    Spacer(Modifier.height(14.dp))
                    HorizontalDivider(color = SoftCanvas)
                    Spacer(Modifier.height(10.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceEvenly
                    ) {
                        ProfileStat("${posts.size}", "Posts")
                        ProfileStat("${circles.sumOf { it.memberNames.size }}", "In circles")
                        ProfileStat("${photos.size}", "Photos")
                    }
                }
            }

            Spacer(Modifier.height(10.dp))

            // Classic Flat Tab Bar
            Surface(color = PureWhite, modifier = Modifier.fillMaxWidth()) {
                Row(modifier = Modifier.fillMaxWidth()) {
                    listOf("Posts", "About", "Photos").forEachIndexed { idx, label ->
                        val active = selectedTab == idx
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            modifier = Modifier
                                .weight(1f)
                                .minimumInteractiveComponentSize()
                                .clickable { selectedTab = idx }
                                .padding(top = 12.dp)
                        ) {
                            Text(
                                text = label,
                                style = MaterialTheme.typography.labelLarge,
                                color = if (active) GPlusRed else InkSecondary
                            )
                            Spacer(Modifier.height(10.dp))
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(3.dp)
                                    .background(if (active) GPlusRed else Color.Transparent)
                            )
                        }
                    }
                }
            }
            HorizontalDivider(color = HairlineDivider)

            // Tab Content
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                when (selectedTab) {
                    0 -> {
                        if (posts.isEmpty()) {
                            Text("No posts shared yet.", style = MaterialTheme.typography.bodyMedium, color = InkMuted)
                        } else {
                            posts.forEach { post ->
                                Surface(
                                    color = PureWhite,
                                    shape = RoundedCornerShape(4.dp),
                                    border = BorderStroke(1.dp, HairlineDivider),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Column(modifier = Modifier.padding(12.dp)) {
                                        Text(
                                            text = MediaUtils.formatRelativeTime(post.createdAt),
                                            style = MaterialTheme.typography.labelSmall,
                                            color = InkMuted
                                        )
                                        Spacer(Modifier.height(4.dp))
                                        Text(
                                            text = post.content.ifBlank { post.locationName.ifBlank { "Shared a photo" } },
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = InkPrimary
                                        )
                                    }
                                }
                            }
                        }
                    }
                    1 -> {
                        Surface(
                            color = PureWhite,
                            shape = RoundedCornerShape(4.dp),
                            border = BorderStroke(1.dp, HairlineDivider),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                                AboutRow(
                                    icon = Icons.Default.Work,
                                    label = "Occupation",
                                    value = profile?.occupation?.ifBlank { "Not added" } ?: "Not added"
                                )
                                HorizontalDivider(color = SoftCanvas)
                                AboutRow(
                                    icon = Icons.Default.LocationOn,
                                    label = "Places lived",
                                    value = profile?.location?.ifBlank { "Not added" } ?: "Not added"
                                )
                            }
                        }
                    }
                    2 -> {
                        if (photos.isEmpty()) {
                            Text("No photos uploaded yet.", style = MaterialTheme.typography.bodyMedium, color = InkMuted)
                        } else {
                            photos.chunked(3).forEach { rowPhotos ->
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                                    rowPhotos.forEach { photo ->
                                        PolaroidCard(modifier = Modifier.weight(1f)) {
                                            Base64Image(
                                                base64 = photo.imageBase64,
                                                contentDescription = photo.caption,
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .aspectRatio(1f)
                                            )
                                        }
                                    }
                                    repeat(3 - rowPhotos.size) {
                                        Spacer(Modifier.weight(1f))
                                    }
                                }
                            }
                        }
                    }
                }

                Spacer(Modifier.height(16.dp))
                OutlinedButton(
                    onClick = onSignOut,
                    border = BorderStroke(1.dp, BevelBorder),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = GPlusRed),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(Icons.AutoMirrored.Filled.Logout, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("Sign out of Google+")
                }
            }
        }
    }

    if (showEditDialog) {
        var nameDraft by remember { mutableStateOf(displayName) }
        var taglineDraft by remember { mutableStateOf(profile?.tagline.orEmpty()) }
        var locationDraft by remember { mutableStateOf(profile?.location.orEmpty()) }
        var occupationDraft by remember { mutableStateOf(profile?.occupation.orEmpty()) }

        AlertDialog(
            onDismissRequest = { showEditDialog = false },
            containerColor = PureWhite,
            title = { Text("Edit profile") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = nameDraft,
                        onValueChange = { if (it.length <= 80) nameDraft = it },
                        label = { Text("Display name") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = taglineDraft,
                        onValueChange = { if (it.length <= 160) taglineDraft = it },
                        label = { Text("Tagline") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = locationDraft,
                        onValueChange = { if (it.length <= 120) locationDraft = it },
                        label = { Text("Location") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = occupationDraft,
                        onValueChange = { if (it.length <= 120) occupationDraft = it },
                        label = { Text("Occupation") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                TextButton(
                    enabled = !isBusy && nameDraft.isNotBlank(),
                    onClick = {
                        onSaveProfile(nameDraft, taglineDraft, locationDraft, occupationDraft, null)
                        showEditDialog = false
                    }
                ) {
                    Text(if (isBusy) "Saving..." else "Save", color = GPlusBlueLabel)
                }
            },
            dismissButton = {
                TextButton(onClick = { showEditDialog = false }) {
                    Text("Cancel", color = InkSecondary)
                }
            }
        )
    }
}

@Composable
private fun ProfileStat(value: String, label: String) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(
            text = value,
            style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
            color = InkPrimary
        )
        Text(
            text = label,
            style = MaterialTheme.typography.bodySmall,
            color = InkMuted
        )
    }
}

@Composable
private fun AboutRow(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    value: String
) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Icon(icon, contentDescription = null, tint = GPlusBlueLabel, modifier = Modifier.size(20.dp))
        Spacer(Modifier.width(10.dp))
        Column {
            Text(label, style = MaterialTheme.typography.labelSmall, color = InkMuted)
            Text(value, style = MaterialTheme.typography.bodyMedium, color = InkPrimary)
        }
    }
}
