package com.example.ui

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.credentials.CredentialManager
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.R
import com.example.auth.performSignOut
import com.example.data.GooglePlusRepository
import com.example.data.UiState
import com.example.ui.screens.AuthScreen
import com.example.ui.screens.CirclesScreen
import com.example.ui.screens.HomeDashboardScreen
import com.example.ui.screens.HuddleChatScreen
import com.example.ui.screens.HuddleListScreen
import com.example.ui.screens.PhotosScreen
import com.example.ui.screens.ProfileScreen
import com.example.ui.screens.ShareThoughtsScreen
import com.example.ui.screens.StreamScreen
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore

@Composable
fun GooglePlusApp() {
    var currentUser by remember { mutableStateOf(Firebase.auth.currentUser) }

    DisposableEffect(Unit) {
        val listener = FirebaseAuth.AuthStateListener { auth ->
            currentUser = auth.currentUser
        }
        Firebase.auth.addAuthStateListener(listener)
        onDispose { Firebase.auth.removeAuthStateListener(listener) }
    }

    val user = currentUser
    if (user == null) {
        AuthScreen(onAuthSuccess = { currentUser = Firebase.auth.currentUser })
    } else {
        key(user.uid) {
            AuthenticatedGooglePlusShell(
                currentUserId = user.uid,
                displayName = user.displayName ?: user.email?.substringBefore("@") ?: "Google+ User",
                photoUrl = user.photoUrl?.toString()
            )
        }
    }
}

@Composable
private fun AuthenticatedGooglePlusShell(
    currentUserId: String,
    displayName: String,
    photoUrl: String?
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }

    val viewModel: GooglePlusViewModel = viewModel(
        key = currentUserId,
        factory = viewModelFactory {
            initializer {
                val app = checkNotNull(this[APPLICATION_KEY]) {
                    "APPLICATION_KEY missing from CreationExtras"
                }
                val databaseId = app.getString(R.string.firestore_database_id)
                val db = FirebaseFirestore.getInstance(databaseId)
                GooglePlusViewModel(
                    repository = GooglePlusRepository(db),
                    currentUserId = currentUserId,
                    fallbackDisplayName = displayName,
                    fallbackPhotoUrl = photoUrl
                )
            }
        }
    )

    val screen by viewModel.currentScreen.collectAsStateWithLifecycle()
    val profileState by viewModel.profileState.collectAsStateWithLifecycle()
    val circlesState by viewModel.circlesState.collectAsStateWithLifecycle()
    val postsState by viewModel.postsState.collectAsStateWithLifecycle()
    val huddlesState by viewModel.huddlesState.collectAsStateWithLifecycle()
    val photosState by viewModel.photosState.collectAsStateWithLifecycle()
    val notificationsState by viewModel.notificationsState.collectAsStateWithLifecycle()
    val activeCommentsState by viewModel.activeCommentsState.collectAsStateWithLifecycle()
    val activeCommentsPostId by viewModel.activeCommentsPostId.collectAsStateWithLifecycle()
    val activeHuddleMessagesState by viewModel.activeHuddleMessagesState.collectAsStateWithLifecycle()
    val selectedCircleFilterId by viewModel.selectedCircleFilterId.collectAsStateWithLifecycle()
    val isBusy by viewModel.isBusy.collectAsStateWithLifecycle()

    val snackbarHostState = remember { SnackbarHostState() }
    LaunchedEffect(viewModel) {
        viewModel.snackbarEvents.collect { msg ->
            snackbarHostState.showSnackbar(msg)
        }
    }

    val profile = (profileState as? UiState.Success)?.data
    val circles = (circlesState as? UiState.Success)?.data ?: emptyList()
    val posts = (postsState as? UiState.Success)?.data ?: emptyList()
    val huddles = (huddlesState as? UiState.Success)?.data ?: emptyList()
    val photos = (photosState as? UiState.Success)?.data ?: emptyList()
    val notifications = (notificationsState as? UiState.Success)?.data ?: emptyList()

    val handleSignOut: () -> Unit = {
        performSignOut(credentialManager = credentialManager, scope = scope)
    }

    Scaffold(
        snackbarHost = { SnackbarHost(snackbarHostState) },
        contentWindowInsets = androidx.compose.foundation.layout.WindowInsets(0, 0, 0, 0)
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            when (val current = screen) {
                PlusScreen.Home -> {
                    HomeDashboardScreen(
                        profile = profile,
                        fallbackDisplayName = displayName,
                        fallbackPhotoUrl = photoUrl,
                        notifications = notifications,
                        onNavigate = viewModel::navigateTo,
                        onMarkNotificationRead = viewModel::markNotificationRead,
                        onMarkAllRead = viewModel::markAllNotificationsRead
                    )
                }
                PlusScreen.Stream -> {
                    StreamScreen(
                        postsState = postsState,
                        circles = circles,
                        selectedCircleFilterId = selectedCircleFilterId,
                        activeCommentsPostId = activeCommentsPostId,
                        activeCommentsState = activeCommentsState,
                        userDisplayName = viewModel.resolvedDisplayName(),
                        userPhotoUrl = viewModel.resolvedPhotoUrl(),
                        onBack = viewModel::navigateBack,
                        onOpenShare = { viewModel.navigateTo(PlusScreen.ShareThoughts) },
                        onSelectCircleFilter = viewModel::setCircleFilter,
                        onTogglePlusOne = viewModel::togglePlusOne,
                        onOpenComments = viewModel::openComments,
                        onAddComment = viewModel::addComment,
                        onDeletePost = viewModel::deletePost
                    )
                }
                PlusScreen.ShareThoughts -> {
                    ShareThoughtsScreen(
                        circles = circles,
                        isBusy = isBusy,
                        onBack = viewModel::navigateBack,
                        onShare = { content, location, selectedCircles, photoList ->
                            viewModel.sharePost(
                                content = content,
                                locationName = location,
                                selectedCircles = selectedCircles,
                                photoDataList = photoList,
                                onSuccess = { viewModel.navigateTo(PlusScreen.Stream) }
                            )
                        }
                    )
                }
                PlusScreen.HuddleList -> {
                    HuddleListScreen(
                        huddlesState = huddlesState,
                        circles = circles,
                        onBack = viewModel::navigateBack,
                        onOpenHuddle = { id -> viewModel.navigateTo(PlusScreen.HuddleChat(id)) },
                        onCreateHuddle = { title, members ->
                            viewModel.createHuddle(title, members) { }
                        },
                        onDeleteHuddle = viewModel::deleteHuddle
                    )
                }
                is PlusScreen.HuddleChat -> {
                    val activeThread = huddles.firstOrNull { it.id == current.huddleId }
                    HuddleChatScreen(
                        thread = activeThread,
                        messagesState = activeHuddleMessagesState,
                        userDisplayName = viewModel.resolvedDisplayName(),
                        userPhotoUrl = viewModel.resolvedPhotoUrl(),
                        onBack = viewModel::navigateBack,
                        onSendMessage = { text, onSent ->
                            viewModel.sendHuddleMessage(
                                huddleId = current.huddleId,
                                text = text,
                                onSent = onSent
                            )
                        },
                        onUpdateMembers = { title, members ->
                            viewModel.updateHuddleMembers(current.huddleId, title, members)
                        }
                    )
                }
                PlusScreen.Photos -> {
                    PhotosScreen(
                        photosState = photosState,
                        isBusy = isBusy,
                        onBack = viewModel::navigateBack,
                        onUploadPhoto = viewModel::uploadPhoto,
                        onDeletePhoto = viewModel::deletePhoto
                    )
                }
                PlusScreen.Circles -> {
                    CirclesScreen(
                        circlesState = circlesState,
                        onBack = viewModel::navigateBack,
                        onOpenCircleInStream = viewModel::openCircleInStream,
                        onCreateCircle = viewModel::createCircle,
                        onUpdateMembers = viewModel::updateCircleMembers,
                        onDeleteCircle = viewModel::deleteCircle
                    )
                }
                PlusScreen.Profile -> {
                    ProfileScreen(
                        profile = profile,
                        fallbackDisplayName = displayName,
                        fallbackPhotoUrl = photoUrl,
                        posts = posts,
                        circles = circles,
                        photos = photos,
                        isBusy = isBusy,
                        onBack = viewModel::navigateBack,
                        onSaveProfile = viewModel::updateProfile,
                        onSignOut = handleSignOut
                    )
                }
            }
        }
    }
}
