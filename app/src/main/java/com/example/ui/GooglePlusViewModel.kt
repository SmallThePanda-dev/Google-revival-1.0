package com.example.ui

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.AppNotification
import com.example.data.CircleGroup
import com.example.data.GooglePlusRepository
import com.example.data.HuddleMessage
import com.example.data.HuddleThread
import com.example.data.PhotoItem
import com.example.data.PostComment
import com.example.data.StreamPost
import com.example.data.UiState
import com.example.data.UserProfile
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

sealed interface PlusScreen {
    data object Home : PlusScreen
    data object Stream : PlusScreen
    data object ShareThoughts : PlusScreen
    data object HuddleList : PlusScreen
    data class HuddleChat(val huddleId: String) : PlusScreen
    data object Photos : PlusScreen
    data object Circles : PlusScreen
    data object Profile : PlusScreen
}

@OptIn(ExperimentalCoroutinesApi::class)
class GooglePlusViewModel(
    private val repository: GooglePlusRepository,
    val currentUserId: String,
    val fallbackDisplayName: String,
    val fallbackPhotoUrl: String?
) : ViewModel() {

    private val _currentScreen = MutableStateFlow<PlusScreen>(PlusScreen.Home)
    val currentScreen: StateFlow<PlusScreen> = _currentScreen.asStateFlow()

    private val _selectedCircleFilterId = MutableStateFlow<String?>(null)
    val selectedCircleFilterId: StateFlow<String?> = _selectedCircleFilterId.asStateFlow()

    private val _activeCommentsPostId = MutableStateFlow<String?>(null)
    val activeCommentsPostId: StateFlow<String?> = _activeCommentsPostId.asStateFlow()

    private val _activeHuddleId = MutableStateFlow<String?>(null)
    val activeHuddleId: StateFlow<String?> = _activeHuddleId.asStateFlow()

    private val _snackbarEvents = MutableSharedFlow<String>(extraBufferCapacity = 8)
    val snackbarEvents: SharedFlow<String> = _snackbarEvents.asSharedFlow()

    private val _isBusy = MutableStateFlow(false)
    val isBusy: StateFlow<Boolean> = _isBusy.asStateFlow()

    val profileState: StateFlow<UiState<UserProfile?>> = repository.observeProfile(currentUserId)
        .toUiStateFlow("profile")

    val circlesState: StateFlow<UiState<List<CircleGroup>>> = repository.observeCircles(currentUserId)
        .toUiStateFlow("circles")

    val postsState: StateFlow<UiState<List<StreamPost>>> = repository.observePosts(currentUserId)
        .toUiStateFlow("posts")

    val huddlesState: StateFlow<UiState<List<HuddleThread>>> = repository.observeHuddles(currentUserId)
        .toUiStateFlow("huddles")

    val photosState: StateFlow<UiState<List<PhotoItem>>> = repository.observePhotos(currentUserId)
        .toUiStateFlow("photos")

    val notificationsState: StateFlow<UiState<List<AppNotification>>> = repository.observeNotifications(currentUserId)
        .toUiStateFlow("notifications")

    val activeCommentsState: StateFlow<UiState<List<PostComment>>> = _activeCommentsPostId
        .flatMapLatest { postId ->
            if (postId.isNullOrBlank()) flowOf(emptyList())
            else repository.observeComments(currentUserId, postId)
        }
        .toUiStateFlow("comments")

    val activeHuddleMessagesState: StateFlow<UiState<List<HuddleMessage>>> = _activeHuddleId
        .flatMapLatest { huddleId ->
            if (huddleId.isNullOrBlank()) flowOf(emptyList())
            else repository.observeHuddleMessages(currentUserId, huddleId)
        }
        .toUiStateFlow("huddle_messages")

    init {
        viewModelScope.launch {
            repository.ensureProfileAndDefaultCircles(
                userId = currentUserId,
                displayName = fallbackDisplayName,
                photoUrl = fallbackPhotoUrl
            ).onFailure {
                emitMessage(it.localizedMessage ?: "Couldn't initialize your Google+ profile.")
            }
        }
    }

    private fun <T> Flow<T>.toUiStateFlow(label: String): StateFlow<UiState<T>> =
        this.map<T, UiState<T>> { UiState.Success(it) }
            .catch { error ->
                val firestoreError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (firestoreError == null && error is CancellationException) throw error
                val rootError = firestoreError ?: error
                Log.w(TAG, "Error observing $label", rootError)
                emit(UiState.Error(rootError.message ?: "Unable to load $label"))
            }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(5000L),
                initialValue = UiState.Loading
            )

    private fun emitMessage(message: String) {
        _snackbarEvents.tryEmit(message)
    }

    fun resolvedDisplayName(): String =
        (profileState.value as? UiState.Success)?.data?.displayName?.takeIf { it.isNotBlank() }
            ?: fallbackDisplayName.ifBlank { "Google+ User" }

    fun resolvedPhotoUrl(): String? =
        (profileState.value as? UiState.Success)?.data?.photoUrl?.takeIf { it.isNotBlank() }
            ?: fallbackPhotoUrl

    // --- Navigation ---

    fun navigateTo(screen: PlusScreen) {
        if (screen is PlusScreen.HuddleChat) {
            _activeHuddleId.value = screen.huddleId
        }
        _currentScreen.value = screen
    }

    fun navigateBack() {
        when (_currentScreen.value) {
            is PlusScreen.HuddleChat -> {
                _activeHuddleId.value = null
                _currentScreen.value = PlusScreen.HuddleList
            }
            is PlusScreen.ShareThoughts -> _currentScreen.value = PlusScreen.Stream
            else -> _currentScreen.value = PlusScreen.Home
        }
    }

    fun setCircleFilter(circleId: String?) {
        _selectedCircleFilterId.value = circleId
    }

    fun openCircleInStream(circleId: String) {
        _selectedCircleFilterId.value = circleId
        _currentScreen.value = PlusScreen.Stream
    }

    fun openComments(postId: String?) {
        _activeCommentsPostId.value = postId
    }

    // --- Actions ---

    fun sharePost(
        content: String,
        locationName: String?,
        selectedCircles: List<CircleGroup>,
        photoDataList: List<String>,
        onSuccess: () -> Unit
    ) {
        viewModelScope.launch {
            _isBusy.value = true
            val result = repository.createPost(
                userId = currentUserId,
                authorName = resolvedDisplayName(),
                authorPhotoUrl = resolvedPhotoUrl(),
                content = content,
                locationName = locationName,
                selectedCircles = selectedCircles,
                photoDataList = photoDataList
            )
            _isBusy.value = false
            result.onSuccess {
                emitMessage("Shared to your Stream")
                onSuccess()
            }.onFailure {
                emitMessage(it.localizedMessage ?: "Couldn't share post.")
            }
        }
    }

    fun togglePlusOne(post: StreamPost) {
        viewModelScope.launch {
            repository.togglePlusOne(currentUserId, post).onFailure {
                emitMessage(it.localizedMessage ?: "Couldn't update +1.")
            }
        }
    }

    fun addComment(postId: String, text: String, onSuccess: () -> Unit) {
        viewModelScope.launch {
            repository.addComment(currentUserId, postId, resolvedDisplayName(), text)
                .onSuccess { onSuccess() }
                .onFailure { emitMessage(it.localizedMessage ?: "Couldn't post comment.") }
        }
    }

    fun deletePost(postId: String) {
        viewModelScope.launch {
            repository.deletePost(currentUserId, postId)
                .onSuccess { emitMessage("Post deleted") }
                .onFailure { emitMessage(it.localizedMessage ?: "Couldn't delete post.") }
        }
    }

    fun createCircle(name: String, colorHex: String, description: String) {
        viewModelScope.launch {
            repository.createCircle(currentUserId, name, colorHex, description)
                .onSuccess { emitMessage("Created circle \"$name\"") }
                .onFailure { emitMessage(it.localizedMessage ?: "Couldn't create circle.") }
        }
    }

    fun updateCircleMembers(circleId: String, members: List<String>) {
        viewModelScope.launch {
            repository.updateCircleMembers(currentUserId, circleId, members)
                .onFailure { emitMessage(it.localizedMessage ?: "Couldn't update circle.") }
        }
    }

    fun deleteCircle(circleId: String) {
        viewModelScope.launch {
            if (_selectedCircleFilterId.value == circleId) _selectedCircleFilterId.value = null
            repository.deleteCircle(currentUserId, circleId)
                .onSuccess { emitMessage("Circle deleted") }
                .onFailure { emitMessage(it.localizedMessage ?: "Couldn't delete circle.") }
        }
    }

    fun createHuddle(title: String, members: List<String>, onCreated: (String) -> Unit) {
        viewModelScope.launch {
            repository.createHuddle(currentUserId, title, members)
                .onSuccess { id ->
                    _activeHuddleId.value = id
                    _currentScreen.value = PlusScreen.HuddleChat(id)
                    onCreated(id)
                }
                .onFailure { emitMessage(it.localizedMessage ?: "Couldn't start Huddle.") }
        }
    }

    fun sendHuddleMessage(huddleId: String, text: String, senderName: String = resolvedDisplayName(), onSent: () -> Unit) {
        viewModelScope.launch {
            repository.sendHuddleMessage(currentUserId, huddleId, senderName, text)
                .onSuccess { onSent() }
                .onFailure { emitMessage(it.localizedMessage ?: "Couldn't send message.") }
        }
    }

    fun updateHuddleMembers(huddleId: String, title: String, members: List<String>) {
        viewModelScope.launch {
            repository.updateHuddleMembers(currentUserId, huddleId, title, members)
                .onSuccess { emitMessage("Updated Huddle") }
                .onFailure { emitMessage(it.localizedMessage ?: "Couldn't update Huddle.") }
        }
    }

    fun deleteHuddle(huddleId: String) {
        viewModelScope.launch {
            repository.deleteHuddle(currentUserId, huddleId)
                .onSuccess {
                    if (_activeHuddleId.value == huddleId) {
                        _activeHuddleId.value = null
                        _currentScreen.value = PlusScreen.HuddleList
                    }
                    emitMessage("Huddle deleted")
                }
                .onFailure { emitMessage(it.localizedMessage ?: "Couldn't delete Huddle.") }
        }
    }

    fun uploadPhoto(caption: String, albumName: String, imageBase64: String, onSuccess: () -> Unit) {
        viewModelScope.launch {
            _isBusy.value = true
            val result = repository.uploadPhoto(currentUserId, caption, albumName, imageBase64)
            _isBusy.value = false
            result.onSuccess {
                emitMessage("Photo added to $albumName")
                onSuccess()
            }.onFailure {
                emitMessage(it.localizedMessage ?: "Couldn't upload photo.")
            }
        }
    }

    fun deletePhoto(photoId: String) {
        viewModelScope.launch {
            repository.deletePhoto(currentUserId, photoId)
                .onSuccess { emitMessage("Photo removed") }
                .onFailure { emitMessage(it.localizedMessage ?: "Couldn't delete photo.") }
        }
    }

    fun updateProfile(
        displayName: String,
        tagline: String,
        location: String,
        occupation: String,
        avatarBase64: String? = null
    ) {
        viewModelScope.launch {
            _isBusy.value = true
            val result = repository.updateProfile(currentUserId, displayName, tagline, location, occupation, avatarBase64)
            _isBusy.value = false
            result.onSuccess {
                emitMessage("Profile saved")
            }.onFailure {
                emitMessage(it.localizedMessage ?: "Couldn't save profile.")
            }
        }
    }

    fun markNotificationRead(notificationId: String) {
        viewModelScope.launch {
            repository.markNotificationRead(currentUserId, notificationId)
        }
    }

    fun markAllNotificationsRead(unreadIds: List<String>) {
        viewModelScope.launch {
            repository.markAllNotificationsRead(currentUserId, unreadIds)
        }
    }

    private companion object {
        const val TAG = "GooglePlusVM"
    }
}
