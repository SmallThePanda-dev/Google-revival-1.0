package com.example.data

import android.content.Context
import com.example.R
import com.google.firebase.Firebase
import com.google.firebase.Timestamp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.Query
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await

class GooglePlusRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth
) {
    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    private fun requireUserId(expectedUid: String? = null): String {
        val uid = auth.currentUser?.uid
            ?: throw IllegalStateException("User must be signed in with Google before accessing Firestore.")
        if (expectedUid != null) {
            check(uid == expectedUid) { "Signed-in user changed; refusing cross-user write." }
        }
        return uid
    }

    private fun userDoc(uid: String) = db.collection("users").document(uid)

    private fun <T> Flow<T>.logFirestoreErrors(uid: String, operation: OperationType, path: String): Flow<T> =
        this.catch { error ->
            val firestoreError = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (firestoreError == null && error is CancellationException) throw error
            val toLog = firestoreError ?: (error as? Exception)
            if (toLog != null && auth.currentUser?.uid == uid) {
                handleFirestoreError(toLog, operation, path)
            }
            throw error
        }

    // --- Real-time Observers ---

    fun observeProfile(userId: String): Flow<UserProfile?> = flow {
        val uid = requireUserId(userId)
        val docRef = userDoc(uid)
        emitAll(
            docRef.snapshots()
                .map { snap ->
                    if (snap.exists()) {
                        snap.toObject(UserProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    } else null
                }
                .logFirestoreErrors(uid, OperationType.GET, docRef.path)
        )
    }

    fun observeCircles(userId: String): Flow<List<CircleGroup>> = flow {
        val uid = requireUserId(userId)
        val path = "users/$uid/circles"
        emitAll(
            userDoc(uid).collection("circles")
                .snapshots()
                .map { snap ->
                    snap.toObjects(CircleGroup::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedBy { it.createdAt ?: Timestamp(0, 0) }
                }
                .logFirestoreErrors(uid, OperationType.LIST, path)
        )
    }

    fun observePosts(userId: String): Flow<List<StreamPost>> = flow {
        val uid = requireUserId(userId)
        val path = "users/$uid/posts"
        emitAll(
            userDoc(uid).collection("posts")
                .orderBy("createdAt", Query.Direction.DESCENDING)
                .snapshots()
                .map { snap ->
                    snap.toObjects(StreamPost::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
                }
                .logFirestoreErrors(uid, OperationType.LIST, path)
        )
    }

    fun observeComments(userId: String, postId: String): Flow<List<PostComment>> = flow {
        val uid = requireUserId(userId)
        val path = "users/$uid/posts/$postId/comments"
        emitAll(
            userDoc(uid).collection("posts").document(postId).collection("comments")
                .orderBy("createdAt", Query.Direction.ASCENDING)
                .snapshots()
                .map { snap ->
                    snap.toObjects(PostComment::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }
                .logFirestoreErrors(uid, OperationType.LIST, path)
        )
    }

    fun observeHuddles(userId: String): Flow<List<HuddleThread>> = flow {
        val uid = requireUserId(userId)
        val path = "users/$uid/huddles"
        emitAll(
            userDoc(uid).collection("huddles")
                .snapshots()
                .map { snap ->
                    snap.toObjects(HuddleThread::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.updatedAt ?: it.createdAt ?: Timestamp(0, 0) }
                }
                .logFirestoreErrors(uid, OperationType.LIST, path)
        )
    }

    fun observeHuddleMessages(userId: String, huddleId: String): Flow<List<HuddleMessage>> = flow {
        val uid = requireUserId(userId)
        val path = "users/$uid/huddles/$huddleId/messages"
        emitAll(
            userDoc(uid).collection("huddles").document(huddleId).collection("messages")
                .orderBy("createdAt", Query.Direction.ASCENDING)
                .snapshots()
                .map { snap ->
                    snap.toObjects(HuddleMessage::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }
                .logFirestoreErrors(uid, OperationType.LIST, path)
        )
    }

    fun observePhotos(userId: String): Flow<List<PhotoItem>> = flow {
        val uid = requireUserId(userId)
        val path = "users/$uid/photos"
        emitAll(
            userDoc(uid).collection("photos")
                .orderBy("createdAt", Query.Direction.DESCENDING)
                .snapshots()
                .map { snap ->
                    snap.toObjects(PhotoItem::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }
                .logFirestoreErrors(uid, OperationType.LIST, path)
        )
    }

    fun observeNotifications(userId: String): Flow<List<AppNotification>> = flow {
        val uid = requireUserId(userId)
        val path = "users/$uid/notifications"
        emitAll(
            userDoc(uid).collection("notifications")
                .orderBy("createdAt", Query.Direction.DESCENDING)
                .snapshots()
                .map { snap ->
                    snap.toObjects(AppNotification::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }
                .logFirestoreErrors(uid, OperationType.LIST, path)
        )
    }

    // --- Profile & First-Run Default Empty Circles ---

    @Suppress("UNCHECKED_CAST")
    suspend fun ensureProfileAndDefaultCircles(
        userId: String,
        displayName: String,
        photoUrl: String?
    ): Result<Unit> {
        var path = "users/$userId"
        return try {
            val uid = requireUserId(userId)
            val docRef = userDoc(uid)
            path = docRef.path
            val snap = docRef.get().await()
            val safeName = displayName.trim().ifBlank { "Google+ User" }.take(80)
            val safePhoto = photoUrl?.trim()?.takeIf { it.isNotBlank() && it.length <= 500 }
            val needsCirclesSeed = if (!snap.exists()) {
                val payload = mapOf(
                    "userId" to uid,
                    "displayName" to safeName,
                    "tagline" to "",
                    "photoUrl" to safePhoto,
                    "circlesSeeded" to true,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                ).filterValues { it != null } as Map<String, Any>
                docRef.set(payload).await()
                true
            } else {
                val seeded = snap.getBoolean("circlesSeeded") ?: false
                if (!seeded) {
                    docRef.update(
                        mapOf(
                            "circlesSeeded" to true,
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    ).await()
                }
                !seeded
            }

            if (needsCirclesSeed) {
                val batch = db.batch()
                val defaults = listOf(
                    Triple("friends", "Friends", "#3B88F6"),
                    Triple("family", "Family", "#DD4B39"),
                    Triple("acquaintances", "Acquaintances", "#5EA83A"),
                    Triple("following", "Following", "#F4B400")
                )
                for ((docId, name, colorHex) in defaults) {
                    val circleRef = docRef.collection("circles").document(docId)
                    batch.set(
                        circleRef,
                        mapOf(
                            "userId" to uid,
                            "name" to name,
                            "colorHex" to colorHex,
                            "memberNames" to emptyList<String>(),
                            "description" to "",
                            "createdAt" to FieldValue.serverTimestamp(),
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    )
                }
                batch.commit().await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun updateProfile(
        userId: String,
        displayName: String,
        tagline: String,
        location: String,
        occupation: String,
        avatarBase64: String? = null
    ): Result<Unit> {
        var path = "users/$userId"
        return try {
            val uid = requireUserId(userId)
            val safeName = displayName.trim().take(80)
            require(safeName.isNotEmpty()) { "Display name cannot be empty." }
            val docRef = userDoc(uid)
            path = docRef.path
            val updates = mutableMapOf<String, Any>(
                "displayName" to safeName,
                "tagline" to tagline.trim().take(160),
                "location" to location.trim().take(120),
                "occupation" to occupation.trim().take(120),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            if (avatarBase64 != null && avatarBase64.isNotBlank() && avatarBase64.length <= 260_000) {
                updates["avatarBase64"] = avatarBase64
            }
            docRef.update(updates).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    // --- Circles CRUD ---

    suspend fun createCircle(userId: String, name: String, colorHex: String, description: String = ""): Result<Unit> {
        var path = "users/$userId/circles"
        return try {
            val uid = requireUserId(userId)
            val cleanName = name.trim().take(40)
            require(cleanName.isNotEmpty()) { "Circle name cannot be empty." }
            val docRef = userDoc(uid).collection("circles").document()
            path = docRef.path
            docRef.set(
                mapOf(
                    "userId" to uid,
                    "name" to cleanName,
                    "colorHex" to colorHex.ifBlank { "#3B88F6" }.take(10),
                    "memberNames" to emptyList<String>(),
                    "description" to description.trim().take(160),
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            addNotificationInternal(uid, "Created circle \"$cleanName\"", "Ready for contacts and Stream posts.", NotificationCategory.CIRCLE)
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun updateCircleMembers(userId: String, circleId: String, members: List<String>): Result<Unit> {
        var path = "users/$userId/circles/$circleId"
        return try {
            val uid = requireUserId(userId)
            require(circleId.isNotBlank()) { "Circle ID required." }
            val clean = members.map { it.trim() }.filter { it.isNotEmpty() }.distinct().take(50)
            val docRef = userDoc(uid).collection("circles").document(circleId)
            path = docRef.path
            docRef.update(
                mapOf(
                    "memberNames" to clean,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteCircle(userId: String, circleId: String): Result<Unit> {
        var path = "users/$userId/circles/$circleId"
        return try {
            val uid = requireUserId(userId)
            require(circleId.isNotBlank())
            val docRef = userDoc(uid).collection("circles").document(circleId)
            path = docRef.path
            docRef.delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    // --- Stream Posts & Comments ---

    @Suppress("UNCHECKED_CAST")
    suspend fun createPost(
        userId: String,
        authorName: String,
        authorPhotoUrl: String?,
        content: String,
        locationName: String?,
        selectedCircles: List<CircleGroup>,
        photoDataList: List<String>
    ): Result<Unit> {
        var path = "users/$userId/posts"
        return try {
            val uid = requireUserId(userId)
            val cleanContent = content.trim().take(2000)
            val cleanLocation = locationName?.trim()?.takeIf { it.isNotEmpty() }?.take(140)
            val cleanPhotos = photoDataList.filter { it.isNotBlank() && it.length <= 240_000 }.take(3)
            require(cleanContent.isNotEmpty() || cleanLocation != null || cleanPhotos.isNotEmpty()) {
                "Add a thought, location check-in, or photo before sharing."
            }
            val safeAuthor = authorName.trim().ifBlank { "Google+ User" }.take(80)
            val safePhotoUrl = authorPhotoUrl?.trim()?.takeIf { it.isNotBlank() && it.length <= 500 }
            val circleIds = selectedCircles.map { it.id }.filter { it.isNotBlank() }.take(20)
            val circleNames = selectedCircles.map { it.name }.filter { it.isNotBlank() }.take(20)
            val docRef = userDoc(uid).collection("posts").document()
            path = docRef.path

            val payload = mapOf(
                "userId" to uid,
                "authorName" to safeAuthor,
                "authorPhotoUrl" to safePhotoUrl,
                "content" to cleanContent,
                "locationName" to cleanLocation,
                "circleIds" to circleIds,
                "circleNames" to circleNames,
                "photoDataList" to cleanPhotos,
                "plusOneCount" to 0L,
                "plusOnedByMe" to false,
                "commentCount" to 0L,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            ).filterValues { it != null } as Map<String, Any>
            docRef.set(payload).await()

            // Mirror attached photos to the Photos gallery collection
            for (img in cleanPhotos) {
                val photoRef = userDoc(uid).collection("photos").document()
                photoRef.set(
                    mapOf(
                        "userId" to uid,
                        "caption" to (cleanContent.take(120).ifBlank { cleanLocation ?: "Stream photo" }),
                        "imageBase64" to img,
                        "albumName" to "Stream",
                        "createdAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }

            val notifSummary = when {
                cleanContent.isNotEmpty() -> cleanContent.take(80)
                cleanLocation != null -> "Checked in at $cleanLocation"
                else -> "Shared ${cleanPhotos.size} photo(s)"
            }
            addNotificationInternal(uid, "Shared to Stream", notifSummary, NotificationCategory.STREAM)
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun togglePlusOne(userId: String, post: StreamPost): Result<Unit> {
        var path = "users/$userId/posts/${post.id}"
        return try {
            val uid = requireUserId(userId)
            require(post.id.isNotBlank())
            val nextActive = !post.plusOnedByMe
            val nextCount = (post.plusOneCount + if (nextActive) 1L else -1L).coerceAtLeast(0L)
            val docRef = userDoc(uid).collection("posts").document(post.id)
            path = docRef.path
            docRef.update(
                mapOf(
                    "plusOnedByMe" to nextActive,
                    "plusOneCount" to nextCount,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun addComment(userId: String, postId: String, authorName: String, text: String): Result<Unit> {
        var path = "users/$userId/posts/$postId/comments"
        return try {
            val uid = requireUserId(userId)
            val cleanText = text.trim().take(500)
            require(postId.isNotBlank() && cleanText.isNotEmpty()) { "Comment cannot be empty." }
            val safeAuthor = authorName.trim().ifBlank { "Google+ User" }.take(80)
            val postRef = userDoc(uid).collection("posts").document(postId)
            val commentRef = postRef.collection("comments").document()
            path = commentRef.path
            val batch = db.batch()
            batch.set(
                commentRef,
                mapOf(
                    "userId" to uid,
                    "postId" to postId,
                    "authorName" to safeAuthor,
                    "text" to cleanText,
                    "createdAt" to FieldValue.serverTimestamp()
                )
            )
            batch.update(
                postRef,
                mapOf(
                    "commentCount" to FieldValue.increment(1L),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun deletePost(userId: String, postId: String): Result<Unit> {
        var path = "users/$userId/posts/$postId"
        return try {
            val uid = requireUserId(userId)
            require(postId.isNotBlank())
            val docRef = userDoc(uid).collection("posts").document(postId)
            path = docRef.path
            docRef.delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    // --- Huddle Threads & Messages ---

    suspend fun createHuddle(userId: String, title: String, memberNames: List<String>): Result<String> {
        var path = "users/$userId/huddles"
        return try {
            val uid = requireUserId(userId)
            val cleanTitle = title.trim().take(60)
            require(cleanTitle.isNotEmpty()) { "Enter a Huddle name." }
            val cleanMembers = memberNames.map { it.trim() }.filter { it.isNotEmpty() }.distinct().take(30)
            val docRef = userDoc(uid).collection("huddles").document()
            path = docRef.path
            docRef.set(
                mapOf(
                    "userId" to uid,
                    "title" to cleanTitle,
                    "memberNames" to cleanMembers,
                    "lastMessageText" to "",
                    "lastMessageSender" to "",
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            addNotificationInternal(uid, "Started Huddle \"$cleanTitle\"", "${cleanMembers.size} participant(s)", NotificationCategory.HUDDLE)
            Result.success(docRef.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun sendHuddleMessage(userId: String, huddleId: String, senderName: String, text: String): Result<Unit> {
        var path = "users/$userId/huddles/$huddleId/messages"
        return try {
            val uid = requireUserId(userId)
            val cleanText = text.trim().take(1000)
            require(huddleId.isNotBlank() && cleanText.isNotEmpty()) { "Message cannot be empty." }
            val safeSender = senderName.trim().ifBlank { "Me" }.take(80)
            val huddleRef = userDoc(uid).collection("huddles").document(huddleId)
            val msgRef = huddleRef.collection("messages").document()
            path = msgRef.path
            val batch = db.batch()
            batch.set(
                msgRef,
                mapOf(
                    "userId" to uid,
                    "huddleId" to huddleId,
                    "senderName" to safeSender,
                    "text" to cleanText,
                    "createdAt" to FieldValue.serverTimestamp()
                )
            )
            batch.update(
                huddleRef,
                mapOf(
                    "lastMessageText" to cleanText.take(300),
                    "lastMessageSender" to safeSender,
                    "lastMessageAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun updateHuddleMembers(userId: String, huddleId: String, title: String, members: List<String>): Result<Unit> {
        var path = "users/$userId/huddles/$huddleId"
        return try {
            val uid = requireUserId(userId)
            val cleanTitle = title.trim().take(60)
            require(huddleId.isNotBlank() && cleanTitle.isNotEmpty())
            val cleanMembers = members.map { it.trim() }.filter { it.isNotEmpty() }.distinct().take(30)
            val docRef = userDoc(uid).collection("huddles").document(huddleId)
            path = docRef.path
            docRef.update(
                mapOf(
                    "title" to cleanTitle,
                    "memberNames" to cleanMembers,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteHuddle(userId: String, huddleId: String): Result<Unit> {
        var path = "users/$userId/huddles/$huddleId"
        return try {
            val uid = requireUserId(userId)
            require(huddleId.isNotBlank())
            val docRef = userDoc(uid).collection("huddles").document(huddleId)
            path = docRef.path
            docRef.delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    // --- Photos CRUD ---

    suspend fun uploadPhoto(userId: String, caption: String, albumName: String, imageBase64: String): Result<Unit> {
        var path = "users/$userId/photos"
        return try {
            val uid = requireUserId(userId)
            require(imageBase64.isNotBlank() && imageBase64.length <= 280_000) {
                "Photo is too large to save."
            }
            val cleanAlbum = albumName.trim().ifBlank { "Uploads" }.take(60)
            val docRef = userDoc(uid).collection("photos").document()
            path = docRef.path
            docRef.set(
                mapOf(
                    "userId" to uid,
                    "caption" to caption.trim().take(240),
                    "imageBase64" to imageBase64,
                    "albumName" to cleanAlbum,
                    "createdAt" to FieldValue.serverTimestamp()
                )
            ).await()
            addNotificationInternal(uid, "Uploaded a photo", "Added to \"$cleanAlbum\"", NotificationCategory.PHOTO)
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun deletePhoto(userId: String, photoId: String): Result<Unit> {
        var path = "users/$userId/photos/$photoId"
        return try {
            val uid = requireUserId(userId)
            require(photoId.isNotBlank())
            val docRef = userDoc(uid).collection("photos").document(photoId)
            path = docRef.path
            docRef.delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    // --- Notifications ---

    private suspend fun addNotificationInternal(
        uid: String,
        title: String,
        body: String,
        category: NotificationCategory
    ) {
        try {
            userDoc(uid).collection("notifications").document().set(
                mapOf(
                    "userId" to uid,
                    "title" to title.take(120),
                    "body" to body.take(240),
                    "category" to category.name,
                    "read" to false,
                    "createdAt" to FieldValue.serverTimestamp()
                )
            ).await()
        } catch (_: Exception) {
            // Non-blocking secondary activity alert
        }
    }

    suspend fun markNotificationRead(userId: String, notificationId: String): Result<Unit> {
        var path = "users/$userId/notifications/$notificationId"
        return try {
            val uid = requireUserId(userId)
            require(notificationId.isNotBlank())
            val docRef = userDoc(uid).collection("notifications").document(notificationId)
            path = docRef.path
            docRef.update(mapOf("read" to true)).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun markAllNotificationsRead(userId: String, unreadIds: List<String>): Result<Unit> {
        val path = "users/$userId/notifications"
        return try {
            val uid = requireUserId(userId)
            if (unreadIds.isEmpty()) return Result.success(Unit)
            val batch = db.batch()
            for (id in unreadIds.take(40)) {
                batch.update(userDoc(uid).collection("notifications").document(id), mapOf("read" to true))
            }
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }
}
