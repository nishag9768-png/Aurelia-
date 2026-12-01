package com.example.ui.viewmodel

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.AiCaptionResult
import com.example.data.AiModerationResult
import com.example.data.AureliaAiService
import com.example.data.AureliaRepository
import com.example.model.BookmarkItem
import com.example.model.Conversation
import com.example.model.CreatorProfile
import com.example.model.CreatorTier
import com.example.model.CuratedShowcaseCatalog
import com.example.model.DirectMessage
import com.example.model.NotificationItem
import com.example.model.Post
import com.example.model.PostComment
import com.example.model.SafetyReport
import com.example.model.Story
import com.example.model.UiState
import com.example.model.UserAccount
import com.google.firebase.Firebase
import com.google.firebase.Timestamp
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

enum class FeedSegment { FOR_YOU, FOLLOWING, REELS }

@OptIn(ExperimentalCoroutinesApi::class)
class AureliaViewModel(
    private val repository: AureliaRepository,
    private val aiService: AureliaAiService,
    val currentUserId: String,
    val currentUserEmail: String?
) : ViewModel() {

    private fun <T> Flow<T>.asUiStateFlow(label: String): StateFlow<UiState<T>> =
        this.map<T, UiState<T>> { UiState.Success(it) }
            .catch { error ->
                val firestoreError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (firestoreError == null && error is CancellationException) throw error
                val rootError = firestoreError ?: error
                Log.w(TAG, "Error observing $label", rootError)
                emit(UiState.Error(rootError.message ?: "Failed to load $label"))
            }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(5000L),
                initialValue = UiState.Loading
            )

    private val _snackMessage = MutableStateFlow<String?>(null)
    val snackMessage: StateFlow<String?> = _snackMessage.asStateFlow()

    private val _feedSegment = MutableStateFlow(FeedSegment.FOR_YOU)
    val feedSegment: StateFlow<FeedSegment> = _feedSegment.asStateFlow()

    private val _selectedCategory = MutableStateFlow("All")
    val selectedCategory: StateFlow<String> = _selectedCategory.asStateFlow()

    private val _searchQuery = MutableStateFlow("")
    val searchQuery: StateFlow<String> = _searchQuery.asStateFlow()

    // Showcase local comment replies so even curated showcase dispatches support commenting seamlessly
    private val _showcaseReplies = MutableStateFlow<Map<String, List<PostComment>>>(emptyMap())

    private val _activeCommentPostId = MutableStateFlow<String?>(null)
    private val _activeConversationId = MutableStateFlow<String?>(null)
    val activeConversationId: StateFlow<String?> = _activeConversationId.asStateFlow()

    // AI Studio states
    private val _aiStudioState = MutableStateFlow<UiState<AiCaptionResult>?>(null)
    val aiStudioState: StateFlow<UiState<AiCaptionResult>?> = _aiStudioState.asStateFlow()

    private val _aiModerationState = MutableStateFlow<UiState<AiModerationResult>?>(null)
    val aiModerationState: StateFlow<UiState<AiModerationResult>?> = _aiModerationState.asStateFlow()

    private val _aiDiscoveryBriefState = MutableStateFlow<UiState<String>?>(null)
    val aiDiscoveryBriefState: StateFlow<UiState<String>?> = _aiDiscoveryBriefState.asStateFlow()

    init {
        viewModelScope.launch {
            val user = Firebase.auth.currentUser
            if (user != null && user.uid == currentUserId) {
                repository.bootstrapAccount(user)
            }
        }
    }

    val userAccountState: StateFlow<UiState<UserAccount?>> =
        repository.observeUserAccount(currentUserId).asUiStateFlow("user account")

    val likedPostIds: StateFlow<Set<String>> =
        repository.observeMarkerIds(currentUserId, "liked_posts")
            .catch { if (it is CancellationException) throw it; emit(emptySet()) }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptySet())

    val repostedPostIds: StateFlow<Set<String>> =
        repository.observeMarkerIds(currentUserId, "reposted_posts")
            .catch { if (it is CancellationException) throw it; emit(emptySet()) }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptySet())

    val followingIds: StateFlow<Set<String>> =
        repository.observeMarkerIds(currentUserId, "following")
            .catch { if (it is CancellationException) throw it; emit(setOf("curator_elena", "curator_camille")) }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptySet())

    val blockedIds: StateFlow<Set<String>> =
        repository.observeMarkerIds(currentUserId, "blocked_users")
            .catch { if (it is CancellationException) throw it; emit(emptySet()) }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptySet())

    val bookmarksState: StateFlow<UiState<List<BookmarkItem>>> =
        repository.observeBookmarks(currentUserId).asUiStateFlow("bookmarks")

    val notificationsState: StateFlow<UiState<List<NotificationItem>>> =
        repository.observeNotifications(currentUserId).asUiStateFlow("notifications")

    val reportsState: StateFlow<UiState<List<SafetyReport>>> =
        repository.observeReports(currentUserId).asUiStateFlow("reports")

    val myPostsState: StateFlow<UiState<List<Post>>> =
        repository.observeMyPosts(currentUserId).asUiStateFlow("my posts")

    val feedPostsState: StateFlow<UiState<List<Post>>> = combine(
        repository.observePublicPosts(currentUserId),
        blockedIds
    ) { livePosts, blocked ->
        val merged = (livePosts + CuratedShowcaseCatalog.posts)
            .distinctBy { it.id }
            .filter { it.authorId !in blocked }
            .sortedByDescending { it.createdAt?.seconds ?: 0L }
        merged
    }.asUiStateFlow("feed")

    val creatorsState: StateFlow<UiState<List<CreatorProfile>>> = combine(
        repository.observePublicCreators(currentUserId),
        blockedIds
    ) { liveCreators, blocked ->
        (liveCreators + CuratedShowcaseCatalog.creators)
            .distinctBy { it.id }
            .filter { it.userId !in blocked }
    }.asUiStateFlow("creators")

    val storiesState: StateFlow<UiState<List<Story>>> = combine(
        repository.observePublicStories(currentUserId),
        blockedIds
    ) { liveStories, blocked ->
        (liveStories + CuratedShowcaseCatalog.stories)
            .distinctBy { it.id }
            .filter { it.authorId !in blocked }
    }.asUiStateFlow("stories")

    val conversationsState: StateFlow<UiState<List<Conversation>>> =
        repository.observeConversations(currentUserId).asUiStateFlow("conversations")

    val activeCommentsState: StateFlow<UiState<List<PostComment>>> =
        _activeCommentPostId.flatMapLatest { postId ->
            if (postId == null) {
                flowOf(emptyList())
            } else if (postId.startsWith("showcase_")) {
                _showcaseReplies.map { localMap ->
                    (CuratedShowcaseCatalog.showcaseComments[postId].orEmpty() + localMap[postId].orEmpty())
                }
            } else {
                repository.observeComments(postId, currentUserId)
            }
        }.asUiStateFlow("comments")

    val activeMessagesState: StateFlow<UiState<List<DirectMessage>>> =
        _activeConversationId.flatMapLatest { convId ->
            if (convId == null) flowOf(emptyList())
            else repository.observeMessages(convId, currentUserId)
        }.asUiStateFlow("messages")

    val isAdminUser: Boolean
        get() = currentUserEmail?.equals("nishag9768@gmail.com", ignoreCase = true) == true

    fun consumeSnack() {
        _snackMessage.value = null
    }

    fun showSnack(message: String) {
        _snackMessage.value = message
    }

    fun setFeedSegment(segment: FeedSegment) {
        _feedSegment.value = segment
    }

    fun setSelectedCategory(category: String) {
        _selectedCategory.value = category
    }

    fun setSearchQuery(query: String) {
        _searchQuery.value = query
    }

    fun openCommentsFor(postId: String?) {
        _activeCommentPostId.value = postId
    }

    fun openConversation(conversationId: String?) {
        _activeConversationId.value = conversationId
    }

    private fun currentDisplayName(): String {
        val account = (userAccountState.value as? UiState.Success)?.data
        return account?.displayName?.takeIf { it.isNotBlank() }
            ?: Firebase.auth.currentUser?.displayName?.takeIf { it.isNotBlank() }
            ?: "Aurelia Member"
    }

    private fun currentHandle(): String {
        val account = (userAccountState.value as? UiState.Success)?.data
        return account?.handle?.takeIf { it.isNotBlank() } ?: "aurelia_member"
    }

    fun toggleLike(post: Post) {
        val currentlyLiked = post.id in likedPostIds.value
        viewModelScope.launch {
            repository.toggleLike(post, currentlyLiked)
                .onFailure { _snackMessage.value = it.localizedMessage ?: "Failed to update like" }
        }
    }

    fun toggleRepost(post: Post) {
        val currentlyReposted = post.id in repostedPostIds.value
        viewModelScope.launch {
            repository.toggleRepost(post, currentlyReposted)
                .onSuccess {
                    if (!currentlyReposted) _snackMessage.value = "Reposted to your circle"
                }
                .onFailure { _snackMessage.value = it.localizedMessage ?: "Failed to update repost" }
        }
    }

    fun toggleBookmark(post: Post, currentlyBookmarked: Boolean) {
        viewModelScope.launch {
            repository.toggleBookmark(post, currentlyBookmarked)
                .onSuccess {
                    _snackMessage.value = if (currentlyBookmarked) "Removed from Saved" else "Saved to Bookmarks"
                }
                .onFailure { _snackMessage.value = it.localizedMessage ?: "Failed to update bookmark" }
        }
    }

    fun addComment(post: Post, text: String) {
        val clean = text.trim()
        if (clean.isEmpty()) return
        if (post.showcaseOnly) {
            val reply = PostComment(
                id = "local_${System.currentTimeMillis()}",
                postId = post.id,
                authorId = currentUserId,
                authorName = currentDisplayName(),
                authorHandle = currentHandle(),
                text = clean,
                createdAt = Timestamp.now()
            )
            val current = _showcaseReplies.value[post.id].orEmpty()
            _showcaseReplies.value = _showcaseReplies.value + (post.id to (current + reply))
            _snackMessage.value = "Comment added"
            return
        }
        viewModelScope.launch {
            repository.addComment(post, currentDisplayName(), currentHandle(), clean)
                .onSuccess { _snackMessage.value = "Comment published" }
                .onFailure { _snackMessage.value = it.localizedMessage ?: "Failed to post comment" }
        }
    }

    fun toggleFollow(creator: CreatorProfile) {
        val currentlyFollowing = creator.id in followingIds.value
        viewModelScope.launch {
            repository.toggleFollow(creator, currentlyFollowing)
                .onSuccess {
                    _snackMessage.value = if (currentlyFollowing) "Unfollowed ${creator.displayName}" else "Following ${creator.displayName}"
                }
                .onFailure { _snackMessage.value = it.localizedMessage ?: "Failed to update follow" }
        }
    }

    fun toggleBlockUser(targetId: String, label: String, currentlyBlocked: Boolean) {
        viewModelScope.launch {
            repository.toggleBlockUser(targetId, label, currentlyBlocked)
                .onSuccess {
                    _snackMessage.value = if (currentlyBlocked) "Unblocked $label" else "Blocked $label"
                }
                .onFailure { _snackMessage.value = it.localizedMessage ?: "Action failed" }
        }
    }

    fun submitReport(targetId: String, targetType: String, reason: String) {
        viewModelScope.launch {
            repository.submitReport(targetId, targetType, reason)
                .onSuccess { _snackMessage.value = "Report submitted for review" }
                .onFailure { _snackMessage.value = it.localizedMessage ?: "Failed to submit report" }
        }
    }

    fun publishOrSavePost(
        caption: String,
        category: String,
        location: String,
        mediaKey: String,
        mediaType: String,
        hashtags: List<String>,
        visibility: String,
        status: String,
        onComplete: () -> Unit
    ) {
        viewModelScope.launch {
            repository.createPost(
                authorName = currentDisplayName(),
                authorHandle = currentHandle(),
                caption = caption,
                category = category,
                location = location,
                mediaKey = mediaKey,
                mediaType = mediaType,
                hashtags = hashtags,
                visibility = visibility,
                status = status
            ).onSuccess {
                _snackMessage.value = when (status) {
                    "draft" -> "Saved to Studio Drafts"
                    "scheduled" -> "Scheduled for upcoming dispatch"
                    else -> "Published to Aurelia"
                }
                onComplete()
            }.onFailure {
                _snackMessage.value = it.localizedMessage ?: "Unable to publish post"
            }
        }
    }

    fun publishDraft(postId: String) {
        viewModelScope.launch {
            repository.publishDraft(postId)
                .onSuccess { _snackMessage.value = "Draft published to feed" }
                .onFailure { _snackMessage.value = it.localizedMessage ?: "Failed to publish draft" }
        }
    }

    fun deletePost(postId: String) {
        viewModelScope.launch {
            repository.deletePost(postId)
                .onSuccess { _snackMessage.value = "Post removed" }
                .onFailure { _snackMessage.value = it.localizedMessage ?: "Failed to delete post" }
        }
    }

    fun createStory(caption: String, mediaKey: String, highlightTitle: String, onComplete: () -> Unit) {
        viewModelScope.launch {
            repository.createStory(currentDisplayName(), currentHandle(), caption, mediaKey, highlightTitle)
                .onSuccess {
                    _snackMessage.value = "Story shared for 24 hours"
                    onComplete()
                }
                .onFailure { _snackMessage.value = it.localizedMessage ?: "Failed to publish story" }
        }
    }

    fun reactToStory(story: Story) {
        viewModelScope.launch {
            repository.reactToStory(story)
                .onSuccess { _snackMessage.value = "Sent appreciation to ${story.authorName}" }
        }
    }

    fun createConversation(title: String, groupThread: Boolean, initialMessage: String) {
        viewModelScope.launch {
            repository.createConversation(
                title = title,
                groupThread = groupThread,
                extraParticipantUids = emptyList(),
                initialMessage = initialMessage,
                senderName = currentDisplayName()
            ).onSuccess { convId ->
                _activeConversationId.value = convId
                _snackMessage.value = "Conversation created"
            }.onFailure {
                _snackMessage.value = it.localizedMessage ?: "Failed to create conversation"
            }
        }
    }

    fun sendMessage(
        conversation: Conversation,
        text: String,
        attachmentType: String = "none",
        attachmentLabel: String = ""
    ) {
        viewModelScope.launch {
            repository.sendMessage(conversation, currentDisplayName(), text, attachmentType, attachmentLabel)
                .onFailure { _snackMessage.value = it.localizedMessage ?: "Failed to send message" }
        }
    }

    fun editMessage(conversationId: String, messageId: String, newText: String) {
        viewModelScope.launch {
            repository.editOrDeleteMessage(conversationId, messageId, newText, markDeleted = false)
                .onSuccess { _snackMessage.value = "Message updated" }
                .onFailure { _snackMessage.value = it.localizedMessage ?: "Edit failed" }
        }
    }

    fun deleteMessage(conversationId: String, messageId: String) {
        viewModelScope.launch {
            repository.editOrDeleteMessage(conversationId, messageId, "", markDeleted = true)
                .onSuccess { _snackMessage.value = "Message deleted" }
                .onFailure { _snackMessage.value = it.localizedMessage ?: "Delete failed" }
        }
    }

    fun reactToMessage(conversationId: String, messageId: String, reaction: String) {
        viewModelScope.launch {
            repository.reactToMessage(conversationId, messageId, reaction)
        }
    }

    fun updateProfile(
        displayName: String,
        handle: String,
        bio: String,
        category: String,
        avatarKey: String,
        coverKey: String
    ) {
        viewModelScope.launch {
            repository.updateProfile(displayName, handle, bio, category, avatarKey, coverKey)
                .onSuccess { _snackMessage.value = "Profile updated" }
                .onFailure { _snackMessage.value = it.localizedMessage ?: "Failed to update profile" }
        }
    }

    fun updatePrivacySettings(
        privateAccount: Boolean,
        notificationsEnabled: Boolean,
        aiPersonalizationEnabled: Boolean,
        creatorTier: CreatorTier
    ) {
        viewModelScope.launch {
            repository.updatePrivacySettings(privateAccount, notificationsEnabled, aiPersonalizationEnabled, creatorTier)
                .onSuccess { _snackMessage.value = "Preferences saved" }
                .onFailure { _snackMessage.value = it.localizedMessage ?: "Failed to save preferences" }
        }
    }

    fun markNotificationRead(notificationId: String) {
        viewModelScope.launch {
            repository.markNotificationRead(notificationId)
        }
    }

    fun adminToggleVerify(creator: CreatorProfile) {
        if (creator.showcaseOnly) {
            _snackMessage.value = "Curated showcase creators are already verified."
            return
        }
        viewModelScope.launch {
            repository.adminToggleCreatorVerification(creator.id, !creator.verified)
                .onSuccess { _snackMessage.value = "Updated verification for ${creator.displayName}" }
                .onFailure { _snackMessage.value = it.localizedMessage ?: "Admin check failed" }
        }
    }

    fun adminToggleFlagPost(post: Post) {
        if (post.showcaseOnly) {
            _snackMessage.value = "Curated showcase dispatches cannot be flagged."
            return
        }
        val willFlag = post.status != "flagged"
        viewModelScope.launch {
            repository.adminFlagPost(post.id, willFlag)
                .onSuccess { _snackMessage.value = if (willFlag) "Post flagged for review" else "Post restored" }
                .onFailure { _snackMessage.value = it.localizedMessage ?: "Moderation action failed" }
        }
    }

    // --- FIREBASE AI LOGIC ---

    fun generateAiCaption(topicOrDraft: String, mediaType: String, location: String) {
        viewModelScope.launch {
            _aiStudioState.value = UiState.Loading
            aiService.generateStudioSuggestion(topicOrDraft, mediaType, location)
                .onSuccess { _aiStudioState.value = UiState.Success(it) }
                .onFailure { _aiStudioState.value = UiState.Error(it.localizedMessage ?: "AI Studio failed") }
        }
    }

    fun runAiSafetyCheck(caption: String) {
        if (caption.isBlank()) {
            _snackMessage.value = "Enter a caption first to run AI safety check."
            return
        }
        viewModelScope.launch {
            _aiModerationState.value = UiState.Loading
            aiService.evaluateSafetyAndCategory(caption)
                .onSuccess { _aiModerationState.value = UiState.Success(it) }
                .onFailure { _aiModerationState.value = UiState.Error(it.localizedMessage ?: "Safety check failed") }
        }
    }

    fun generateDiscoveryBrief(interestQuery: String, selectedCategory: String) {
        viewModelScope.launch {
            _aiDiscoveryBriefState.value = UiState.Loading
            try {
                aiService.streamDiscoveryBrief(interestQuery, selectedCategory).collect { partial ->
                    _aiDiscoveryBriefState.value = UiState.Success(partial)
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "AI discovery brief failed", e)
                _aiDiscoveryBriefState.value = UiState.Error(e.localizedMessage ?: "Discovery brief unavailable")
            }
        }
    }

    fun clearAiStudioStates() {
        _aiStudioState.value = null
        _aiModerationState.value = null
    }

    private companion object {
        const val TAG = "AureliaViewModel"
    }
}
