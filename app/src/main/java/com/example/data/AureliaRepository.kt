package com.example.data

import android.content.Context
import com.example.R
import com.example.model.BookmarkItem
import com.example.model.Conversation
import com.example.model.CreatorProfile
import com.example.model.CreatorTier
import com.example.model.DirectMessage
import com.example.model.EngagementMarker
import com.example.model.NotificationItem
import com.example.model.Post
import com.example.model.PostComment
import com.example.model.SafetyReport
import com.example.model.Story
import com.example.model.UserAccount
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await

class AureliaRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth
) {
    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    private fun requireUserId(): String =
        auth.currentUser?.uid
            ?: throw IllegalStateException("User must be signed in with Google before accessing Firestore.")

    private fun <T> Flow<T>.guardStream(operationType: OperationType, path: String, uid: String): Flow<T> =
        this.catch { error ->
            val firestoreError = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (firestoreError == null && error is CancellationException) throw error
            val exceptionToLog = firestoreError ?: (error as? Exception)
            if (exceptionToLog != null && auth.currentUser?.uid == uid) {
                handleFirestoreError(exceptionToLog, operationType, path)
            }
            throw error
        }

    suspend fun bootstrapAccount(user: FirebaseUser): Result<Unit> {
        val uid = user.uid
        val userPath = "users/$uid"
        return try {
            val userRef = db.collection("users").document(uid)
            val snap = userRef.get().await()
            val displayName = user.displayName?.takeIf { it.isNotBlank() }?.take(80) ?: "Aurelia Member"
            val rawHandle = (user.email?.substringBefore("@") ?: "member_${uid.take(6)}")
                .lowercase()
                .replace(Regex("[^a-z0-9_]"), "_")
                .take(36)
                .ifBlank { "member_${uid.take(6)}" }

            if (!snap.exists()) {
                val userPayload = mapOf(
                    "userId" to uid,
                    "email" to (user.email ?: ""),
                    "displayName" to displayName,
                    "handle" to rawHandle,
                    "bio" to "Curating visual architecture, light studies, and quiet craftsmanship on Aurelia.",
                    "avatarKey" to "img_aurelia_mark",
                    "coverKey" to "img_aurelia_hero",
                    "privateAccount" to false,
                    "notificationsEnabled" to true,
                    "aiPersonalizationEnabled" to true,
                    "creatorTier" to CreatorTier.ATELIER.name,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                userRef.set(userPayload).await()
            }

            val creatorRef = db.collection("creator_profiles").document(uid)
            val creatorSnap = creatorRef.get().await()
            if (!creatorSnap.exists()) {
                val creatorPayload = mapOf(
                    "userId" to uid,
                    "displayName" to displayName,
                    "handle" to rawHandle,
                    "bio" to "Curating visual architecture, light studies, and quiet craftsmanship on Aurelia.",
                    "category" to "Editorial",
                    "avatarKey" to "img_aurelia_mark",
                    "coverKey" to "img_aurelia_hero",
                    "verified" to false,
                    "followersCount" to 124L,
                    "followingCount" to 4L,
                    "postsCount" to 0L,
                    "visibility" to "public",
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                creatorRef.set(creatorPayload).await()
            }

            val conciergeId = "concierge_$uid"
            val convRef = db.collection("conversations").document(conciergeId)
            val convSnap = convRef.get().await()
            if (!convSnap.exists()) {
                val convPayload = mapOf(
                    "title" to "Aurelia Atelier Concierge",
                    "groupThread" to false,
                    "participantUids" to listOf(uid),
                    "lastMessage" to "Welcome to Aurelia. Your private studio & messaging suite is live.",
                    "lastSenderName" to "Aurelia Concierge",
                    "unreadCount" to 1L,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                convRef.set(convPayload).await()

                val msgRef = convRef.collection("messages").document("welcome_1")
                msgRef.set(
                    mapOf(
                        "conversationId" to conciergeId,
                        "participantUids" to listOf(uid),
                        "senderId" to uid,
                        "senderName" to "Aurelia Concierge",
                        "text" to "Welcome to Aurelia, $displayName. Compose dispatches, collaborate with verified creators, or launch a private group salon here.",
                        "attachmentType" to "none",
                        "edited" to false,
                        "deleted" to false,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }

            val welcomeNotifRef = db.collection("users").document(uid)
                .collection("notifications").document("welcome_$uid")
            if (!welcomeNotifRef.get().await().exists()) {
                welcomeNotifRef.set(
                    mapOf(
                        "category" to "system",
                        "actorName" to "Aurelia Editorial",
                        "actorHandle" to "aurelia",
                        "message" to "Your Atelier membership is active. Explore today's curated dispatches or open Creator Studio.",
                        "targetId" to "studio",
                        "unread" to true,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }

            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, userPath)
            Result.failure(e)
        }
    }

    fun observeUserAccount(uid: String): Flow<UserAccount?> = flow {
        val path = "users/$uid"
        emitAll(
            db.collection("users").document(uid)
                .snapshots()
                .map { it.toObject(UserAccount::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
                .guardStream(OperationType.GET, path, uid)
        )
    }

    fun observePublicPosts(uid: String): Flow<List<Post>> = flow {
        val path = "posts"
        emitAll(
            db.collection("posts")
                .whereEqualTo("visibility", "public")
                .whereEqualTo("status", "published")
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(Post::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt?.seconds ?: 0L }
                }
                .guardStream(OperationType.LIST, path, uid)
        )
    }

    fun observeMyPosts(uid: String): Flow<List<Post>> = flow {
        val path = "posts"
        emitAll(
            db.collection("posts")
                .whereEqualTo("authorId", uid)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(Post::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt?.seconds ?: 0L }
                }
                .guardStream(OperationType.LIST, path, uid)
        )
    }

    fun observePublicCreators(uid: String): Flow<List<CreatorProfile>> = flow {
        val path = "creator_profiles"
        emitAll(
            db.collection("creator_profiles")
                .whereEqualTo("visibility", "public")
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(CreatorProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }
                .guardStream(OperationType.LIST, path, uid)
        )
    }

    fun observePublicStories(uid: String): Flow<List<Story>> = flow {
        val path = "stories"
        emitAll(
            db.collection("stories")
                .whereEqualTo("visibility", "public")
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(Story::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt?.seconds ?: 0L }
                }
                .guardStream(OperationType.LIST, path, uid)
        )
    }

    fun observeBookmarks(uid: String): Flow<List<BookmarkItem>> = flow {
        val path = "users/$uid/bookmarks"
        emitAll(
            db.collection("users").document(uid).collection("bookmarks")
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(BookmarkItem::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt?.seconds ?: 0L }
                }
                .guardStream(OperationType.LIST, path, uid)
        )
    }

    fun observeMarkerIds(uid: String, subcollection: String): Flow<Set<String>> = flow {
        val path = "users/$uid/$subcollection"
        emitAll(
            db.collection("users").document(uid).collection(subcollection)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(EngagementMarker::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .map { it.targetId.ifBlank { it.id } }
                        .toSet()
                }
                .guardStream(OperationType.LIST, path, uid)
        )
    }

    fun observeNotifications(uid: String): Flow<List<NotificationItem>> = flow {
        val path = "users/$uid/notifications"
        emitAll(
            db.collection("users").document(uid).collection("notifications")
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(NotificationItem::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt?.seconds ?: 0L }
                }
                .guardStream(OperationType.LIST, path, uid)
        )
    }

    fun observeReports(uid: String): Flow<List<SafetyReport>> = flow {
        val path = "users/$uid/reports"
        emitAll(
            db.collection("users").document(uid).collection("reports")
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(SafetyReport::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt?.seconds ?: 0L }
                }
                .guardStream(OperationType.LIST, path, uid)
        )
    }

    fun observeComments(postId: String, uid: String): Flow<List<PostComment>> = flow {
        val path = "posts/$postId/comments"
        emitAll(
            db.collection("posts").document(postId).collection("comments")
                .whereEqualTo("postVisibility", "public")
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(PostComment::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedBy { it.createdAt?.seconds ?: 0L }
                }
                .guardStream(OperationType.LIST, path, uid)
        )
    }

    fun observeConversations(uid: String): Flow<List<Conversation>> = flow {
        val path = "conversations"
        emitAll(
            db.collection("conversations")
                .whereArrayContains("participantUids", uid)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(Conversation::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.updatedAt?.seconds ?: 0L }
                }
                .guardStream(OperationType.LIST, path, uid)
        )
    }

    fun observeMessages(conversationId: String, uid: String): Flow<List<DirectMessage>> = flow {
        val path = "conversations/$conversationId/messages"
        emitAll(
            db.collection("conversations").document(conversationId).collection("messages")
                .whereArrayContains("participantUids", uid)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(DirectMessage::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedBy { it.createdAt?.seconds ?: 0L }
                }
                .guardStream(OperationType.LIST, path, uid)
        )
    }

    suspend fun createPost(
        authorName: String,
        authorHandle: String,
        caption: String,
        category: String,
        location: String,
        mediaKey: String,
        mediaType: String,
        hashtags: List<String>,
        visibility: String,
        status: String
    ): Result<Unit> {
        var path = "posts"
        return try {
            val uid = requireUserId()
            val cleanCaption = caption.trim()
            require(cleanCaption.isNotEmpty() && cleanCaption.length <= 2000) {
                "Caption must be between 1 and 2000 characters."
            }
            val cleanTags = hashtags.map { it.trim() }.filter { it.isNotEmpty() }.take(10)
            val docRef = db.collection("posts").document()
            path = docRef.path

            val payload = mapOf(
                "authorId" to uid,
                "authorName" to authorName.ifBlank { "Aurelia Creator" }.take(80),
                "authorHandle" to authorHandle.ifBlank { "aurelia_member" }.take(40),
                "authorVerified" to false,
                "caption" to cleanCaption,
                "category" to category.ifBlank { "Editorial" }.take(40),
                "location" to location.trim().take(120).takeIf { it.isNotEmpty() },
                "mediaKey" to mediaKey.trim().take(500).takeIf { it.isNotEmpty() },
                "mediaType" to mediaType.takeIf { it in setOf("image", "reel", "text") }.let { it ?: "image" },
                "hashtags" to cleanTags,
                "visibility" to visibility.takeIf { it in setOf("public", "followers", "private") }.let { it ?: "public" },
                "status" to status.takeIf { it in setOf("published", "draft", "scheduled") }.let { it ?: "published" },
                "likesCount" to 0L,
                "commentsCount" to 0L,
                "repostsCount" to 0L,
                "bookmarksCount" to 0L,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            ).filterValues { it != null } as Map<String, Any>

            docRef.set(payload).await()

            if (status == "published") {
                db.collection("creator_profiles").document(uid)
                    .update(
                        mapOf(
                            "postsCount" to FieldValue.increment(1),
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    ).await()
            }

            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun publishDraft(postId: String): Result<Unit> {
        val path = "posts/$postId"
        return try {
            requireUserId()
            db.collection("posts").document(postId)
                .update(
                    mapOf(
                        "status" to "published",
                        "visibility" to "public",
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

    suspend fun deletePost(postId: String): Result<Unit> {
        val path = "posts/$postId"
        return try {
            requireUserId()
            db.collection("posts").document(postId).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    suspend fun toggleLike(post: Post, currentlyLiked: Boolean): Result<Unit> {
        val uid = try {
            requireUserId()
        } catch (e: Exception) {
            return Result.failure(e)
        }
        val markerPath = "users/$uid/liked_posts/${post.id}"
        return try {
            val markerRef = db.collection("users").document(uid)
                .collection("liked_posts").document(post.id)
            if (currentlyLiked) {
                markerRef.delete().await()
            } else {
                markerRef.set(
                    mapOf(
                        "targetId" to post.id,
                        "label" to post.authorName.take(100),
                        "createdAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            if (!post.showcaseOnly) {
                val delta = if (currentlyLiked) -1L else 1L
                db.collection("posts").document(post.id)
                    .update(
                        mapOf(
                            "likesCount" to FieldValue.increment(delta),
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, markerPath)
            Result.failure(e)
        }
    }

    suspend fun toggleRepost(post: Post, currentlyReposted: Boolean): Result<Unit> {
        val uid = try {
            requireUserId()
        } catch (e: Exception) {
            return Result.failure(e)
        }
        val markerPath = "users/$uid/reposted_posts/${post.id}"
        return try {
            val markerRef = db.collection("users").document(uid)
                .collection("reposted_posts").document(post.id)
            if (currentlyReposted) {
                markerRef.delete().await()
            } else {
                markerRef.set(
                    mapOf(
                        "targetId" to post.id,
                        "label" to post.authorName.take(100),
                        "createdAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            if (!post.showcaseOnly) {
                val delta = if (currentlyReposted) -1L else 1L
                db.collection("posts").document(post.id)
                    .update(
                        mapOf(
                            "repostsCount" to FieldValue.increment(delta),
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, markerPath)
            Result.failure(e)
        }
    }

    suspend fun toggleBookmark(post: Post, currentlyBookmarked: Boolean): Result<Unit> {
        val uid = try {
            requireUserId()
        } catch (e: Exception) {
            return Result.failure(e)
        }
        val path = "users/$uid/bookmarks/${post.id}"
        return try {
            val ref = db.collection("users").document(uid)
                .collection("bookmarks").document(post.id)
            if (currentlyBookmarked) {
                ref.delete().await()
            } else {
                val payload = mapOf(
                    "postId" to post.id,
                    "authorName" to post.authorName.ifBlank { "Creator" }.take(80),
                    "caption" to post.caption.take(500).ifBlank { "Saved dispatch" },
                    "mediaKey" to post.mediaKey.take(500).takeIf { it.isNotEmpty() },
                    "category" to post.category.ifBlank { "Editorial" }.take(40),
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                ).filterValues { it != null } as Map<String, Any>
                ref.set(payload).await()
            }
            if (!post.showcaseOnly) {
                val delta = if (currentlyBookmarked) -1L else 1L
                db.collection("posts").document(post.id)
                    .update(
                        mapOf(
                            "bookmarksCount" to FieldValue.increment(delta),
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun addComment(
        post: Post,
        authorName: String,
        authorHandle: String,
        text: String
    ): Result<Unit> {
        val cleanText = text.trim()
        if (cleanText.isEmpty() || cleanText.length > 600) {
            return Result.failure(IllegalArgumentException("Comment must be between 1 and 600 characters."))
        }
        val path = "posts/${post.id}/comments"
        return try {
            val uid = requireUserId()
            val commentRef = db.collection("posts").document(post.id).collection("comments").document()
            commentRef.set(
                mapOf(
                    "postId" to post.id,
                    "postAuthorId" to post.authorId,
                    "postVisibility" to post.visibility,
                    "authorId" to uid,
                    "authorName" to authorName.ifBlank { "Member" }.take(80),
                    "authorHandle" to authorHandle.ifBlank { "member" }.take(40),
                    "text" to cleanText,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()

            db.collection("posts").document(post.id)
                .update(
                    mapOf(
                        "commentsCount" to FieldValue.increment(1),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun toggleFollow(creator: CreatorProfile, currentlyFollowing: Boolean): Result<Unit> {
        val uid = try {
            requireUserId()
        } catch (e: Exception) {
            return Result.failure(e)
        }
        val path = "users/$uid/following/${creator.id}"
        return try {
            val ref = db.collection("users").document(uid)
                .collection("following").document(creator.id)
            if (currentlyFollowing) {
                ref.delete().await()
            } else {
                ref.set(
                    mapOf(
                        "targetId" to creator.id,
                        "label" to creator.displayName.take(100),
                        "createdAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            if (!creator.showcaseOnly) {
                val delta = if (currentlyFollowing) -1L else 1L
                db.collection("creator_profiles").document(creator.id)
                    .update(
                        mapOf(
                            "followersCount" to FieldValue.increment(delta),
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun toggleBlockUser(targetId: String, label: String, currentlyBlocked: Boolean): Result<Unit> {
        val uid = try {
            requireUserId()
        } catch (e: Exception) {
            return Result.failure(e)
        }
        val path = "users/$uid/blocked_users/$targetId"
        return try {
            val ref = db.collection("users").document(uid)
                .collection("blocked_users").document(targetId)
            if (currentlyBlocked) {
                ref.delete().await()
            } else {
                ref.set(
                    mapOf(
                        "targetId" to targetId,
                        "label" to label.take(100),
                        "createdAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun submitReport(targetId: String, targetType: String, reason: String): Result<Unit> {
        val cleanReason = reason.trim()
        if (cleanReason.length < 3 || cleanReason.length > 400) {
            return Result.failure(IllegalArgumentException("Please enter a brief report reason (3-400 characters)."))
        }
        var path = "reports"
        return try {
            val uid = requireUserId()
            val ref = db.collection("users").document(uid).collection("reports").document()
            path = ref.path
            ref.set(
                mapOf(
                    "reporterId" to uid,
                    "targetId" to targetId,
                    "targetType" to targetType.takeIf { it in setOf("post", "creator", "message") }.let { it ?: "post" },
                    "reason" to cleanReason,
                    "status" to "open",
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun createStory(
        authorName: String,
        authorHandle: String,
        caption: String,
        mediaKey: String,
        highlightTitle: String
    ): Result<Unit> {
        val cleanCaption = caption.trim()
        if (cleanCaption.isEmpty() || cleanCaption.length > 300) {
            return Result.failure(IllegalArgumentException("Story caption must be between 1 and 300 characters."))
        }
        var path = "stories"
        return try {
            val uid = requireUserId()
            val ref = db.collection("stories").document()
            path = ref.path
            val payload = mapOf(
                "authorId" to uid,
                "authorName" to authorName.ifBlank { "Aurelia Creator" }.take(80),
                "authorHandle" to authorHandle.ifBlank { "member" }.take(40),
                "caption" to cleanCaption,
                "mediaKey" to mediaKey.ifBlank { "img_editorial_atelier" }.take(500),
                "highlightTitle" to highlightTitle.trim().take(60).takeIf { it.isNotEmpty() },
                "visibility" to "public",
                "viewsCount" to 1L,
                "reactionsCount" to 0L,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            ).filterValues { it != null } as Map<String, Any>
            ref.set(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun reactToStory(story: Story): Result<Unit> {
        if (story.showcaseOnly) return Result.success(Unit)
        val path = "stories/${story.id}"
        return try {
            requireUserId()
            db.collection("stories").document(story.id)
                .update(
                    mapOf(
                        "reactionsCount" to FieldValue.increment(1),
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

    suspend fun createConversation(
        title: String,
        groupThread: Boolean,
        extraParticipantUids: List<String>,
        initialMessage: String,
        senderName: String
    ): Result<String> {
        val cleanTitle = title.trim()
        if (cleanTitle.isEmpty() || cleanTitle.length > 100) {
            return Result.failure(IllegalArgumentException("Conversation title must be 1 to 100 characters."))
        }
        var path = "conversations"
        return try {
            val uid = requireUserId()
            val participants = (listOf(uid) + extraParticipantUids.filter { it.isNotBlank() }).distinct().take(20)
            val convRef = db.collection("conversations").document()
            path = convRef.path
            val msgPreview = initialMessage.trim().ifBlank { "Started a private Aurelia dialogue." }.take(500)

            convRef.set(
                mapOf(
                    "title" to cleanTitle,
                    "groupThread" to groupThread,
                    "participantUids" to participants,
                    "lastMessage" to msgPreview,
                    "lastSenderName" to senderName.ifBlank { "Member" }.take(80),
                    "unreadCount" to 0L,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()

            convRef.collection("messages").document().set(
                mapOf(
                    "conversationId" to convRef.id,
                    "participantUids" to participants,
                    "senderId" to uid,
                    "senderName" to senderName.ifBlank { "Member" }.take(80),
                    "text" to msgPreview,
                    "attachmentType" to "none",
                    "edited" to false,
                    "deleted" to false,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()

            Result.success(convRef.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun sendMessage(
        conversation: Conversation,
        senderName: String,
        text: String,
        attachmentType: String = "none",
        attachmentLabel: String = ""
    ): Result<Unit> {
        val cleanText = text.trim()
        if (cleanText.isEmpty() || cleanText.length > 1500) {
            return Result.failure(IllegalArgumentException("Message must be 1 to 1500 characters."))
        }
        val path = "conversations/${conversation.id}/messages"
        return try {
            val uid = requireUserId()
            val msgRef = db.collection("conversations").document(conversation.id)
                .collection("messages").document()
            val payload = mapOf(
                "conversationId" to conversation.id,
                "participantUids" to conversation.participantUids.ifEmpty { listOf(uid) },
                "senderId" to uid,
                "senderName" to senderName.ifBlank { "Member" }.take(80),
                "text" to cleanText,
                "attachmentType" to attachmentType.takeIf { it in setOf("none", "image", "voice", "file") }.let { it ?: "none" },
                "attachmentLabel" to attachmentLabel.trim().take(200).takeIf { it.isNotEmpty() },
                "edited" to false,
                "deleted" to false,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            ).filterValues { it != null } as Map<String, Any>

            msgRef.set(payload).await()

            db.collection("conversations").document(conversation.id)
                .update(
                    mapOf(
                        "lastMessage" to cleanText.take(500),
                        "lastSenderName" to senderName.ifBlank { "Member" }.take(80),
                        "unreadCount" to 0L,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()

            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun editOrDeleteMessage(
        conversationId: String,
        messageId: String,
        newText: String,
        markDeleted: Boolean
    ): Result<Unit> {
        val path = "conversations/$conversationId/messages/$messageId"
        return try {
            requireUserId()
            db.collection("conversations").document(conversationId)
                .collection("messages").document(messageId)
                .update(
                    mapOf(
                        "text" to if (markDeleted) "Message removed" else newText.trim().take(1500),
                        "edited" to !markDeleted,
                        "deleted" to markDeleted,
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

    suspend fun reactToMessage(
        conversationId: String,
        messageId: String,
        reaction: String
    ): Result<Unit> {
        val path = "conversations/$conversationId/messages/$messageId"
        return try {
            requireUserId()
            db.collection("conversations").document(conversationId)
                .collection("messages").document(messageId)
                .update(
                    mapOf(
                        "reaction" to reaction.take(20),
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

    suspend fun updateProfile(
        displayName: String,
        handle: String,
        bio: String,
        category: String,
        avatarKey: String,
        coverKey: String
    ): Result<Unit> {
        val cleanName = displayName.trim()
        val cleanHandle = handle.trim().lowercase().replace(Regex("[^a-z0-9_]"), "_")
        if (cleanName.isEmpty() || cleanName.length > 80) {
            return Result.failure(IllegalArgumentException("Display name must be 1 to 80 characters."))
        }
        if (cleanHandle.length < 2 || cleanHandle.length > 40) {
            return Result.failure(IllegalArgumentException("Handle must be 2 to 40 alphanumeric/underscore characters."))
        }
        var path = "users"
        return try {
            val uid = requireUserId()
            path = "users/$uid"
            db.collection("users").document(uid)
                .update(
                    mapOf(
                        "displayName" to cleanName,
                        "handle" to cleanHandle,
                        "bio" to bio.trim().take(300),
                        "avatarKey" to avatarKey.take(200),
                        "coverKey" to coverKey.take(200),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()

            db.collection("creator_profiles").document(uid)
                .update(
                    mapOf(
                        "displayName" to cleanName,
                        "handle" to cleanHandle,
                        "bio" to bio.trim().take(300),
                        "category" to category.ifBlank { "Editorial" }.take(40),
                        "avatarKey" to avatarKey.take(200),
                        "coverKey" to coverKey.take(200),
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

    suspend fun updatePrivacySettings(
        privateAccount: Boolean,
        notificationsEnabled: Boolean,
        aiPersonalizationEnabled: Boolean,
        creatorTier: CreatorTier
    ): Result<Unit> {
        val uid = try {
            requireUserId()
        } catch (e: Exception) {
            return Result.failure(e)
        }
        val path = "users/$uid"
        return try {
            db.collection("users").document(uid)
                .update(
                    mapOf(
                        "privateAccount" to privateAccount,
                        "notificationsEnabled" to notificationsEnabled,
                        "aiPersonalizationEnabled" to aiPersonalizationEnabled,
                        "creatorTier" to creatorTier.name,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()

            db.collection("creator_profiles").document(uid)
                .update(
                    mapOf(
                        "visibility" to if (privateAccount) "private" else "public",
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

    suspend fun markNotificationRead(notificationId: String): Result<Unit> {
        val uid = try {
            requireUserId()
        } catch (e: Exception) {
            return Result.failure(e)
        }
        val path = "users/$uid/notifications/$notificationId"
        return try {
            db.collection("users").document(uid)
                .collection("notifications").document(notificationId)
                .update(
                    mapOf(
                        "unread" to false,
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

    suspend fun adminToggleCreatorVerification(creatorId: String, nextVerified: Boolean): Result<Unit> {
        val path = "creator_profiles/$creatorId"
        return try {
            requireUserId()
            db.collection("creator_profiles").document(creatorId)
                .update(
                    mapOf(
                        "verified" to nextVerified,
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

    suspend fun adminFlagPost(postId: String, flag: Boolean): Result<Unit> {
        val path = "posts/$postId"
        return try {
            requireUserId()
            db.collection("posts").document(postId)
                .update(
                    mapOf(
                        "status" to if (flag) "flagged" else "published",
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
}
