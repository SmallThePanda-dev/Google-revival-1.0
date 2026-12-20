package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material.icons.outlined.RadioButtonUnchecked
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Checkbox
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.VerticalDivider
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.CircleGroup
import com.example.data.MediaUtils
import com.example.ui.components.Base64Image
import com.example.ui.components.BeveledTopBar
import com.example.ui.components.GlossyBlueButton
import com.example.ui.components.PolaroidCard
import com.example.ui.theme.AudienceBarBottom
import com.example.ui.theme.AudienceBarTop
import com.example.ui.theme.BevelBorder
import com.example.ui.theme.ButtonSurface
import com.example.ui.theme.GPlusBlue
import com.example.ui.theme.GPlusBlueLabel
import com.example.ui.theme.GPlusBluePillBg
import com.example.ui.theme.GPlusBluePillBorder
import com.example.ui.theme.InkMuted
import com.example.ui.theme.InkOnDark
import com.example.ui.theme.InkPrimary
import com.example.ui.theme.InkSecondary
import com.example.ui.theme.PureWhite
import com.example.ui.theme.SoftCanvas
import kotlinx.coroutines.launch

/**
 * Faithful Panel 2 from the 2011 Google+ reference: "Share your thoughts" composer
 * with audience Circle pills, recessed text box, location check-in selector, and dual photo picker bar.
 */
@Composable
fun ShareThoughtsScreen(
    circles: List<CircleGroup>,
    isBusy: Boolean,
    onBack: () -> Unit,
    onShare: (
        content: String,
        locationName: String?,
        selectedCircles: List<CircleGroup>,
        photoDataList: List<String>
    ) -> Unit,
    modifier: Modifier = Modifier
) {
    BackHandler { onBack() }

    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var thoughtText by remember { mutableStateOf("") }
    var locationName by remember { mutableStateOf("") }
    val selectedCircleIds = remember { mutableStateListOf<String>() }
    val attachedPhotos = remember { mutableStateListOf<String>() }
    var showCirclePicker by remember { mutableStateOf(false) }
    var showLocationDialog by remember { mutableStateOf(false) }
    var photoHint by remember { mutableStateOf<String?>(null) }

    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null && attachedPhotos.size < 3) {
            scope.launch {
                val base64 = MediaUtils.compressUriToBase64(context, uri, maxDim = 340, quality = 56)
                if (base64 != null) {
                    attachedPhotos.add(base64)
                    photoHint = null
                } else {
                    photoHint = "Couldn't attach that photo. Try a smaller image."
                }
            }
        }
    }

    val selectedCircles = circles.filter { it.id in selectedCircleIds }
    val canShare = !isBusy && (thoughtText.isNotBlank() || locationName.isNotBlank() || attachedPhotos.isNotEmpty())
    val buttonLabel = if (locationName.isNotBlank() && thoughtText.isBlank()) "Check in" else "Share"

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(SoftCanvas)
            .navigationBarsPadding()
            .imePadding()
    ) {
        BeveledTopBar(
            showBack = true,
            onBack = onBack,
            titleContent = {
                Text(
                    text = "Share your thoughts",
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                    color = InkOnDark,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            },
            actions = {
                GlossyBlueButton(
                    text = if (isBusy) "Posting..." else buttonLabel,
                    enabled = canShare,
                    onClick = {
                        onShare(
                            thoughtText,
                            locationName.takeIf { it.isNotBlank() },
                            selectedCircles,
                            attachedPhotos.toList()
                        )
                    },
                    modifier = Modifier.testTag("share_post_button")
                )
                Spacer(Modifier.width(4.dp))
            }
        )

        // Audience Circle Chip Bar
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .fillMaxWidth()
                .background(Brush.verticalGradient(listOf(AudienceBarTop, AudienceBarBottom)))
                .border(0.5.dp, BevelBorder)
                .padding(horizontal = 10.dp, vertical = 6.dp)
        ) {
            Row(
                modifier = Modifier
                    .weight(1f)
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (selectedCircles.isEmpty()) {
                    AudiencePill(
                        label = "Your circles",
                        onClick = { showCirclePicker = true },
                        selected = false
                    )
                } else {
                    selectedCircles.forEach { circle ->
                        AudiencePill(
                            label = "${circle.name} (${circle.memberNames.size})",
                            onClick = { selectedCircleIds.remove(circle.id) },
                            selected = true
                        )
                    }
                }
            }
            IconButton(
                onClick = { showCirclePicker = true },
                modifier = Modifier.testTag("pick_circles_button")
            ) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(28.dp)
                        .clip(CircleShape)
                        .border(1.5.dp, InkSecondary, CircleShape)
                        .background(PureWhite)
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                        contentDescription = "Choose circles",
                        tint = InkPrimary,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
        }

        // Scrollable Composer Body
        Column(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(14.dp)
        ) {
            // Recessed white thought box
            Surface(
                shape = RoundedCornerShape(4.dp),
                color = PureWhite,
                border = BorderStroke(1.dp, BevelBorder),
                modifier = Modifier.fillMaxWidth()
            ) {
                OutlinedTextField(
                    value = thoughtText,
                    onValueChange = { if (it.length <= 2000) thoughtText = it },
                    placeholder = {
                        Text(
                            "Share what's new...",
                            color = InkMuted,
                            style = MaterialTheme.typography.bodyLarge
                        )
                    },
                    textStyle = MaterialTheme.typography.bodyLarge.copy(color = InkPrimary),
                    minLines = 4,
                    maxLines = 8,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = Color.Transparent,
                        unfocusedBorderColor = Color.Transparent,
                        focusedContainerColor = PureWhite,
                        unfocusedContainerColor = PureWhite
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("share_thought_input")
                )
            }

            Spacer(Modifier.height(18.dp))

            // Select location section (authentic blue header + beveled picker row)
            Text(
                text = "Select location",
                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                color = GPlusBlueLabel
            )
            Spacer(Modifier.height(6.dp))
            Surface(
                shape = RoundedCornerShape(4.dp),
                color = PureWhite,
                border = BorderStroke(1.dp, BevelBorder),
                shadowElevation = 1.dp,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp)
                ) {
                    if (locationName.isNotBlank()) {
                        IconButton(
                            onClick = { locationName = "" },
                            modifier = Modifier.testTag("clear_location_button")
                        ) {
                            Icon(
                                Icons.Default.Close,
                                contentDescription = "Clear location",
                                tint = InkPrimary,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                        VerticalDivider(color = BevelBorder, thickness = 1.dp)
                    }
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .weight(1f)
                            .clickable { showLocationDialog = true }
                            .testTag("select_location_row")
                            .padding(horizontal = 12.dp, vertical = 10.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.LocationOn,
                            contentDescription = "Location",
                            tint = GPlusBlue,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = locationName.ifBlank { "Add a place or check in..." },
                            style = MaterialTheme.typography.bodyMedium,
                            color = if (locationName.isBlank()) InkMuted else InkPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f)
                        )
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                            contentDescription = null,
                            tint = InkSecondary
                        )
                    }
                }
            }

            Spacer(Modifier.height(20.dp))

            // Attach photos section
            Text(
                text = "Attach photos (${attachedPhotos.size})",
                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                color = GPlusBlueLabel
            )
            Spacer(Modifier.height(6.dp))
            Surface(
                shape = RoundedCornerShape(4.dp),
                color = ButtonSurface,
                border = BorderStroke(1.dp, BevelBorder),
                shadowElevation = 1.dp,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                ) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxSize()
                            .clickable(enabled = attachedPhotos.size < 3) {
                                photoPickerLauncher.launch(
                                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                )
                            }
                            .testTag("attach_camera_button")
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                Icons.Default.CameraAlt,
                                contentDescription = "Add photo",
                                tint = if (attachedPhotos.size < 3) InkPrimary else InkMuted,
                                modifier = Modifier.size(20.dp)
                            )
                            Spacer(Modifier.width(6.dp))
                            Text(
                                "Pick",
                                style = MaterialTheme.typography.labelMedium,
                                color = if (attachedPhotos.size < 3) InkPrimary else InkMuted
                            )
                        }
                    }
                    VerticalDivider(color = BevelBorder, thickness = 1.dp)
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxSize()
                            .clickable(enabled = attachedPhotos.size < 3) {
                                photoPickerLauncher.launch(
                                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                )
                            }
                            .testTag("attach_gallery_button")
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                Icons.Default.PhotoLibrary,
                                contentDescription = "Gallery",
                                tint = if (attachedPhotos.size < 3) InkPrimary else InkMuted,
                                modifier = Modifier.size(20.dp)
                            )
                            Spacer(Modifier.width(6.dp))
                            Text(
                                "Gallery",
                                style = MaterialTheme.typography.labelMedium,
                                color = if (attachedPhotos.size < 3) InkPrimary else InkMuted
                            )
                        }
                    }
                }
            }

            if (!photoHint.isNullOrBlank()) {
                Spacer(Modifier.height(6.dp))
                Text(
                    text = photoHint.orEmpty(),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.error
                )
            }

            if (attachedPhotos.isNotEmpty()) {
                Spacer(Modifier.height(12.dp))
                Row(
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.horizontalScroll(rememberScrollState())
                ) {
                    attachedPhotos.forEachIndexed { index, base64 ->
                        Box {
                            PolaroidCard {
                                Base64Image(
                                    base64 = base64,
                                    contentDescription = "Attached photo ${index + 1}",
                                    modifier = Modifier.size(92.dp)
                                )
                            }
                            IconButton(
                                onClick = { attachedPhotos.removeAt(index) },
                                modifier = Modifier
                                    .align(Alignment.TopEnd)
                                    .testTag("remove_photo_$index")
                            ) {
                                Box(
                                    contentAlignment = Alignment.Center,
                                    modifier = Modifier
                                        .size(22.dp)
                                        .clip(CircleShape)
                                        .background(Color(0xCC222222))
                                ) {
                                    Icon(
                                        Icons.Default.Close,
                                        contentDescription = "Remove photo",
                                        tint = PureWhite,
                                        modifier = Modifier.size(14.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showCirclePicker) {
        AlertDialog(
            onDismissRequest = { showCirclePicker = false },
            containerColor = PureWhite,
            title = { Text("Share with circles", style = MaterialTheme.typography.titleLarge) },
            text = {
                if (circles.isEmpty()) {
                    Text(
                        "You haven't created any circles yet.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = InkSecondary
                    )
                } else {
                    Column {
                        circles.forEach { circle ->
                            val checked = circle.id in selectedCircleIds
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable {
                                        if (checked) selectedCircleIds.remove(circle.id)
                                        else selectedCircleIds.add(circle.id)
                                    }
                                    .padding(vertical = 4.dp)
                            ) {
                                Checkbox(
                                    checked = checked,
                                    onCheckedChange = {
                                        if (it) selectedCircleIds.add(circle.id)
                                        else selectedCircleIds.remove(circle.id)
                                    }
                                )
                                Text(
                                    text = circle.name,
                                    style = MaterialTheme.typography.bodyMedium,
                                    modifier = Modifier.weight(1f)
                                )
                                Text(
                                    text = "(${circle.memberNames.size})",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = InkMuted
                                )
                            }
                            HorizontalDivider(color = SoftCanvas)
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showCirclePicker = false }) {
                    Text("Done", color = GPlusBlueLabel)
                }
            }
        )
    }

    if (showLocationDialog) {
        var draftLocation by remember { mutableStateOf(locationName) }
        AlertDialog(
            onDismissRequest = { showLocationDialog = false },
            containerColor = PureWhite,
            title = { Text("Check in location", style = MaterialTheme.typography.titleLarge) },
            text = {
                OutlinedTextField(
                    value = draftLocation,
                    onValueChange = { if (it.length <= 140) draftLocation = it },
                    label = { Text("Venue or neighborhood") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("location_dialog_input")
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        locationName = draftLocation.trim()
                        showLocationDialog = false
                    }
                ) {
                    Text("Save", color = GPlusBlueLabel)
                }
            },
            dismissButton = {
                TextButton(onClick = { showLocationDialog = false }) {
                    Text("Cancel", color = InkSecondary)
                }
            }
        )
    }
}

@Composable
private fun AudiencePill(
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
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
        ) {
            Icon(
                imageVector = if (selected) Icons.Default.Check else Icons.Outlined.RadioButtonUnchecked,
                contentDescription = null,
                tint = if (selected) GPlusBlueLabel else InkMuted,
                modifier = Modifier.size(14.dp)
            )
            Spacer(Modifier.width(5.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                color = if (selected) GPlusBlueLabel else InkPrimary,
                maxLines = 1
            )
        }
    }
}
