package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AddPhotoAlternate
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.data.MediaUtils
import com.example.data.PhotoItem
import com.example.data.UiState
import com.example.ui.components.Base64Image
import com.example.ui.components.BeveledTopBar
import com.example.ui.components.GlossyBlueButton
import com.example.ui.components.PhotosTileIcon
import com.example.ui.components.PolaroidCard
import com.example.ui.theme.BevelBorder
import com.example.ui.theme.GPlusBlueLabel
import com.example.ui.theme.GPlusBluePillBg
import com.example.ui.theme.GPlusBluePillBorder
import com.example.ui.theme.GPlusRed
import com.example.ui.theme.InkMuted
import com.example.ui.theme.InkOnDark
import com.example.ui.theme.InkPrimary
import com.example.ui.theme.InkSecondary
import com.example.ui.theme.PureWhite
import com.example.ui.theme.SoftCanvas
import kotlinx.coroutines.launch

@Composable
fun PhotosScreen(
    photosState: UiState<List<PhotoItem>>,
    isBusy: Boolean,
    onBack: () -> Unit,
    onUploadPhoto: (caption: String, albumName: String, imageBase64: String, onDone: () -> Unit) -> Unit,
    onDeletePhoto: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    BackHandler { onBack() }

    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var selectedAlbum by remember { mutableStateOf<String?>(null) }
    var pendingBase64 by remember { mutableStateOf<String?>(null) }
    var activePhoto by remember { mutableStateOf<PhotoItem?>(null) }
    var errorHint by remember { mutableStateOf<String?>(null) }

    val picker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            scope.launch {
                val base64 = MediaUtils.compressUriToBase64(context, uri, maxDim = 400, quality = 60)
                if (base64 != null) {
                    pendingBase64 = base64
                    errorHint = null
                } else {
                    errorHint = "Photo could not be compressed under size limit."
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
                Text("Photos", style = MaterialTheme.typography.titleLarge, color = InkOnDark)
            },
            actions = {
                IconButton(
                    onClick = {
                        picker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                    },
                    modifier = Modifier.testTag("upload_photo_button")
                ) {
                    Icon(
                        Icons.Default.AddPhotoAlternate,
                        contentDescription = "Upload photo",
                        tint = InkOnDark
                    )
                }
            }
        )

        if (!errorHint.isNullOrBlank()) {
            Text(
                text = errorHint.orEmpty(),
                color = MaterialTheme.colorScheme.error,
                style = MaterialTheme.typography.bodySmall,
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp)
            )
        }

        when (photosState) {
            UiState.Loading -> {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator(color = GPlusRed)
                }
            }
            is UiState.Error -> {
                Box(modifier = Modifier.fillMaxSize().padding(24.dp), contentAlignment = Alignment.Center) {
                    Text(photosState.message, color = MaterialTheme.colorScheme.error, textAlign = TextAlign.Center)
                }
            }
            is UiState.Success -> {
                val albums = remember(photosState.data) {
                    photosState.data.map { it.albumName }.distinct().sorted()
                }
                if (albums.isNotEmpty()) {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(Color(0xFFECEEEF))
                            .horizontalScroll(rememberScrollState())
                            .padding(horizontal = 12.dp, vertical = 6.dp)
                    ) {
                        AlbumChip("All", selectedAlbum == null) { selectedAlbum = null }
                        albums.forEach { album ->
                            AlbumChip(album, selectedAlbum == album) { selectedAlbum = album }
                        }
                    }
                }

                val filtered = remember(photosState.data, selectedAlbum) {
                    if (selectedAlbum == null) photosState.data
                    else photosState.data.filter { it.albumName == selectedAlbum }
                }

                if (filtered.isEmpty()) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center,
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(32.dp)
                    ) {
                        PhotosTileIcon()
                        Spacer(Modifier.height(14.dp))
                        Text(
                            text = "No photos yet",
                            style = MaterialTheme.typography.titleMedium,
                            color = InkPrimary
                        )
                        Spacer(Modifier.height(6.dp))
                        Text(
                            text = "Add photos from your gallery or attach them to Stream posts.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = InkSecondary,
                            textAlign = TextAlign.Center
                        )
                        Spacer(Modifier.height(18.dp))
                        GlossyBlueButton(
                            text = "Upload photo",
                            onClick = {
                                picker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                            },
                            modifier = Modifier.testTag("empty_upload_photo_button")
                        )
                    }
                } else {
                    LazyVerticalGrid(
                        columns = GridCells.Adaptive(minSize = 140.dp),
                        contentPadding = PaddingValues(12.dp),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.fillMaxSize()
                    ) {
                        items(filtered, key = { it.id }) { photo ->
                            PolaroidCard(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { activePhoto = photo }
                                    .testTag("photo_item_${photo.id}")
                            ) {
                                Column {
                                    Base64Image(
                                        base64 = photo.imageBase64,
                                        contentDescription = photo.caption.ifBlank { "Photo" },
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .aspectRatio(1f)
                                    )
                                    Spacer(Modifier.height(4.dp))
                                    Text(
                                        text = photo.caption.ifBlank { photo.albumName },
                                        style = MaterialTheme.typography.labelSmall,
                                        color = InkSecondary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.padding(horizontal = 2.dp, vertical = 2.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    pendingBase64?.let { base64 ->
        var caption by remember { mutableStateOf("") }
        var album by remember { mutableStateOf("Uploads") }

        AlertDialog(
            onDismissRequest = { pendingBase64 = null },
            containerColor = PureWhite,
            title = { Text("Save photo") },
            text = {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    PolaroidCard {
                        Base64Image(
                            base64 = base64,
                            contentDescription = "Selected photo preview",
                            modifier = Modifier.size(150.dp)
                        )
                    }
                    OutlinedTextField(
                        value = caption,
                        onValueChange = { if (it.length <= 240) caption = it },
                        label = { Text("Caption (optional)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = album,
                        onValueChange = { if (it.length <= 60) album = it },
                        label = { Text("Album") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                TextButton(
                    enabled = !isBusy && album.isNotBlank(),
                    onClick = {
                        onUploadPhoto(caption, album, base64) { pendingBase64 = null }
                    }
                ) {
                    Text(if (isBusy) "Saving..." else "Upload", color = GPlusBlueLabel)
                }
            },
            dismissButton = {
                TextButton(onClick = { pendingBase64 = null }) {
                    Text("Cancel", color = InkSecondary)
                }
            }
        )
    }

    activePhoto?.let { photo ->
        Dialog(
            onDismissRequest = { activePhoto = null },
            properties = DialogProperties(usePlatformDefaultWidth = false)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color(0xF0151515))
                    .navigationBarsPadding()
            ) {
                Base64Image(
                    base64 = photo.imageBase64,
                    contentDescription = photo.caption,
                    contentScale = ContentScale.Fit,
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(16.dp)
                )
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .fillMaxWidth()
                        .align(Alignment.TopCenter)
                        .padding(horizontal = 8.dp, vertical = 16.dp)
                ) {
                    IconButton(onClick = { activePhoto = null }) {
                        Icon(Icons.Default.Close, contentDescription = "Close", tint = InkOnDark)
                    }
                    Spacer(Modifier.weight(1f))
                    IconButton(
                        onClick = {
                            onDeletePhoto(photo.id)
                            activePhoto = null
                        }
                    ) {
                        Icon(Icons.Default.DeleteOutline, contentDescription = "Delete photo", tint = InkOnDark)
                    }
                }
                Column(
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .fillMaxWidth()
                        .background(Color(0x99000000))
                        .padding(16.dp)
                ) {
                    if (photo.caption.isNotBlank()) {
                        Text(photo.caption, style = MaterialTheme.typography.bodyLarge, color = InkOnDark)
                    }
                    Text(
                        text = "${photo.albumName} • ${MediaUtils.formatRelativeTime(photo.createdAt)}",
                        style = MaterialTheme.typography.bodySmall,
                        color = InkMuted
                    )
                }
            }
        }
    }
}

@Composable
private fun AlbumChip(label: String, selected: Boolean, onClick: () -> Unit) {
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
