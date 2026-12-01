package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.pager.VerticalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Notifications
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.model.AureliaMediaRegistry
import com.example.model.BookmarkItem
import com.example.model.CreatorProfile
import com.example.model.Post
import com.example.model.PostComment
import com.example.model.Story
import com.example.model.UiState
import com.example.ui.components.AureliaWordmark
import com.example.ui.components.EditorialAvatar
import com.example.ui.components.FullScreenMediaModal
import com.example.ui.components.MediaVisualSurface
import com.example.ui.components.PostEditorialCard
import com.example.ui.components.StoryCarouselItem
import com.example.ui.components.VerifiedBadge
import com.example.ui.viewmodel.AureliaViewModel
import com.example.ui.viewmodel.FeedSegment

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeFeedScreen(
    viewModel: AureliaViewModel,
    onOpenNotifications: () -> Unit,
    onOpenStudio: () -> Unit
) {
    val feedState by viewModel.feedPostsState.collectAsStateWithLifecycle()
    val storiesState by viewModel.storiesState.collectAsStateWithLifecycle()
    val creatorsState by viewModel.creatorsState.collectAsStateWithLifecycle()
    val bookmarksState by viewModel.bookmarksState.collectAsStateWithLifecycle()
    val notificationsState by viewModel.notificationsState.collectAsStateWithLifecycle()
    val likedIds by viewModel.likedPostIds.collectAsStateWithLifecycle()
    val repostedIds by viewModel.repostedPostIds.collectAsStateWithLifecycle()
    val followingIds by viewModel.followingIds.collectAsStateWithLifecycle()
    val segment by viewModel.feedSegment.collectAsStateWithLifecycle()
    val activeCommentsState by viewModel.activeCommentsState.collectAsStateWithLifecycle()

    var inspectingPost by remember { mutableStateOf<Post?>(null) }
    var commentingPost by remember { mutableStateOf<Post?>(null) }
    var reportingPost by remember { mutableStateOf<Post?>(null) }
    var activeStory by remember { mutableStateOf<Story?>(null) }
    var showCreateStoryDialog by remember { mutableStateOf(false) }

    val bookmarkedIds = remember(bookmarksState) {
        ((bookmarksState as? UiState.Success)?.data ?: emptyList<BookmarkItem>())
            .map { it.postId.ifBlank { it.id } }
            .toSet()
    }
    val unreadNotificationsCount = remember(notificationsState) {
        ((notificationsState as? UiState.Success)?.data ?: emptyList()).count { it.unread }
    }

    Box(modifier = Modifier.fillMaxSize()) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 680.dp)
                .align(Alignment.TopCenter)
        ) {
            // Top Editorial Header
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                AureliaWordmark()
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(
                        onClick = onOpenStudio,
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("home_quick_compose")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Add,
                            contentDescription = "Create post",
                            tint = MaterialTheme.colorScheme.onBackground
                        )
                    }
                    IconButton(
                        onClick = onOpenNotifications,
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("home_notifications_button")
                    ) {
                        BadgedBox(
                            badge = {
                                if (unreadNotificationsCount > 0) {
                                    Badge(containerColor = MaterialTheme.colorScheme.primary) {
                                        Text(
                                            text = unreadNotificationsCount.toString(),
                                            color = MaterialTheme.colorScheme.onPrimary
                                        )
                                    }
                                }
                            }
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Notifications,
                                contentDescription = "Notifications",
                                tint = MaterialTheme.colorScheme.onBackground
                            )
                        }
                    }
                }
            }

            // Segmented Feed Tabs (For You / Following / Reels)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 4.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                FeedSegmentPill(
                    label = "For You",
                    selected = segment == FeedSegment.FOR_YOU,
                    testTag = "segment_for_you",
                    onClick = { viewModel.setFeedSegment(FeedSegment.FOR_YOU) }
                )
                FeedSegmentPill(
                    label = "Following",
                    selected = segment == FeedSegment.FOLLOWING,
                    testTag = "segment_following",
                    onClick = { viewModel.setFeedSegment(FeedSegment.FOLLOWING) }
                )
                FeedSegmentPill(
                    label = "Reels",
                    selected = segment == FeedSegment.REELS,
                    testTag = "segment_reels",
                    onClick = { viewModel.setFeedSegment(FeedSegment.REELS) }
                )
            }

            Spacer(modifier = Modifier.height(8.dp))

            when (val state = feedState) {
                is UiState.Loading -> {
                    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        CircularProgressIndicator(color = MaterialTheme.colorScheme.primary)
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
                            text = state.message,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.error
                        )
                    }
                }
                is UiState.Success -> {
                    val allPosts = state.data
                    val filteredPosts = remember(allPosts, segment, followingIds) {
                        when (segment) {
                            FeedSegment.FOR_YOU -> allPosts
                            FeedSegment.FOLLOWING -> allPosts.filter {
                                it.authorId in followingIds || it.authorId == viewModel.currentUserId
                            }
                            FeedSegment.REELS -> allPosts.filter { it.mediaType == "reel" || it.mediaKey.isNotBlank() }
                        }
                    }

                    if (segment == FeedSegment.REELS && filteredPosts.isNotEmpty()) {
                        ReelsVerticalExperience(
                            posts = filteredPosts,
                            likedIds = likedIds,
                            bookmarkedIds = bookmarkedIds,
                            onLikeClick = { viewModel.toggleLike(it) },
                            onCommentClick = {
                                commentingPost = it
                                viewModel.openCommentsFor(it.id)
                            },
                            onBookmarkClick = { viewModel.toggleBookmark(it, it.id in bookmarkedIds) }
                        )
                    } else {
                        LazyColumn(
                            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                            verticalArrangement = Arrangement.spacedBy(16.dp),
                            modifier = Modifier.fillMaxSize()
                        ) {
                            // Stories Horizontal Carousel
                            item(key = "stories_carousel") {
                                val stories = (storiesState as? UiState.Success)?.data.orEmpty()
                                LazyRow(
                                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                                    contentPadding = PaddingValues(horizontal = 4.dp)
                                ) {
                                    item(key = "add_story") {
                                        Column(
                                            horizontalAlignment = Alignment.CenterHorizontally,
                                            modifier = Modifier
                                                .width(78.dp)
                                                .clip(RoundedCornerShape(14.dp))
                                                .clickable { showCreateStoryDialog = true }
                                                .padding(vertical = 4.dp)
                                                .testTag("add_story_button")
                                        ) {
                                            Box(
                                                modifier = Modifier
                                                    .size(64.dp)
                                                    .clip(CircleShape)
                                                    .background(MaterialTheme.colorScheme.surfaceVariant),
                                                contentAlignment = Alignment.Center
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Rounded.Add,
                                                    contentDescription = "Add story",
                                                    tint = MaterialTheme.colorScheme.primary,
                                                    modifier = Modifier.size(26.dp)
                                                )
                                            }
                                            Spacer(modifier = Modifier.height(6.dp))
                                            Text(
                                                text = "Your Story",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                    }
                                    items(stories, key = { it.id }) { story ->
                                        StoryCarouselItem(
                                            story = story,
                                            onClick = { activeStory = story }
                                        )
                                    }
                                }
                            }

                            // Suggested Creators Spotlight Strip
                            item(key = "suggested_creators") {
                                val creators = (creatorsState as? UiState.Success)?.data
                                    .orEmpty()
                                    .filter { it.userId != viewModel.currentUserId }
                                if (creators.isNotEmpty()) {
                                    Column {
                                        Text(
                                            text = "CURATED CREATORS",
                                            style = MaterialTheme.typography.labelMedium,
                                            color = MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.padding(horizontal = 4.dp, vertical = 4.dp)
                                        )
                                        LazyRow(
                                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                                            contentPadding = PaddingValues(vertical = 4.dp)
                                        ) {
                                            items(creators, key = { it.id }) { creator ->
                                                SuggestedCreatorCard(
                                                    creator = creator,
                                                    isFollowing = creator.id in followingIds,
                                                    onToggleFollow = { viewModel.toggleFollow(creator) }
                                                )
                                            }
                                        }
                                    }
                                }
                            }

                            if (filteredPosts.isEmpty()) {
                                item(key = "empty_feed") {
                                    Surface(
                                        color = MaterialTheme.colorScheme.surface,
                                        shape = RoundedCornerShape(20.dp),
                                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Column(
                                            modifier = Modifier.padding(28.dp),
                                            horizontalAlignment = Alignment.CenterHorizontally
                                        ) {
                                            Icon(
                                                imageVector = Icons.Rounded.AutoAwesome,
                                                contentDescription = null,
                                                tint = MaterialTheme.colorScheme.primary,
                                                modifier = Modifier.size(32.dp)
                                            )
                                            Spacer(modifier = Modifier.height(10.dp))
                                            Text(
                                                text = "No dispatches in Following yet",
                                                style = MaterialTheme.typography.titleMedium
                                            )
                                            Spacer(modifier = Modifier.height(6.dp))
                                            Text(
                                                text = "Follow verified creators in Discover or switch to For You.",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                    }
                                }
                            } else {
                                items(filteredPosts, key = { it.id }) { post ->
                                    PostEditorialCard(
                                        post = post,
                                        isLiked = post.id in likedIds,
                                        isReposted = post.id in repostedIds,
                                        isBookmarked = post.id in bookmarkedIds,
                                        isOwnPost = post.authorId == viewModel.currentUserId,
                                        onLikeClick = { viewModel.toggleLike(post) },
                                        onCommentClick = {
                                            commentingPost = post
                                            viewModel.openCommentsFor(post.id)
                                        },
                                        onRepostClick = { viewModel.toggleRepost(post) },
                                        onBookmarkClick = { viewModel.toggleBookmark(post, post.id in bookmarkedIds) },
                                        onMediaClick = { inspectingPost = post },
                                        onReportClick = { reportingPost = post },
                                        onBlockAuthorClick = {
                                            viewModel.toggleBlockUser(post.authorId, post.authorName, false)
                                        },
                                        onDeleteClick = if (post.authorId == viewModel.currentUserId) {
                                            { viewModel.deletePost(post.id) }
                                        } else null
                                    )
                                }
                            }

                            item(key = "feed_footer_spacer") {
                                Spacer(modifier = Modifier.height(16.dp))
                            }
                        }
                    }
                }
            }
        }
    }

    inspectingPost?.let { post ->
        FullScreenMediaModal(post = post, onDismiss = { inspectingPost = null })
    }

    activeStory?.let { story ->
        FullScreenStoryViewer(
            story = story,
            onDismiss = { activeStory = null },
            onReact = { viewModel.reactToStory(story) }
        )
    }

    if (showCreateStoryDialog) {
        CreateStoryDialog(
            onDismiss = { showCreateStoryDialog = false },
            onPublish = { caption, mediaKey, highlight ->
                viewModel.createStory(caption, mediaKey, highlight) {
                    showCreateStoryDialog = false
                }
            }
        )
    }

    commentingPost?.let { post ->
        CommentsBottomSheet(
            post = post,
            commentsState = activeCommentsState,
            onDismiss = {
                commentingPost = null
                viewModel.openCommentsFor(null)
            },
            onSendComment = { text -> viewModel.addComment(post, text) }
        )
    }

    reportingPost?.let { post ->
        var reason by remember { mutableStateOf("Spam or misleading curation") }
        AlertDialog(
            onDismissRequest = { reportingPost = null },
            title = { Text("Report Dispatch") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = "Help keep Aurelia's community authentic. Describe the issue:",
                        style = MaterialTheme.typography.bodySmall
                    )
                    OutlinedTextField(
                        value = reason,
                        onValueChange = { reason = it },
                        label = { Text("Reason") },
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(onClick = {
                    viewModel.submitReport(post.id, "post", reason)
                    reportingPost = null
                }) {
                    Text("Submit Report")
                }
            },
            dismissButton = {
                TextButton(onClick = { reportingPost = null }) {
                    Text("Cancel")
                }
            }
        )
    }
}

@Composable
private fun FeedSegmentPill(
    label: String,
    selected: Boolean,
    testTag: String,
    onClick: () -> Unit
) {
    Surface(
        color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant,
        shape = RoundedCornerShape(20.dp),
        modifier = Modifier
            .minimumInteractiveComponentSize()
            .clip(RoundedCornerShape(20.dp))
            .clickable(onClick = onClick)
            .testTag(testTag)
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelLarge,
            color = if (selected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp)
        )
    }
}

@Composable
private fun SuggestedCreatorCard(
    creator: CreatorProfile,
    isFollowing: Boolean,
    onToggleFollow: () -> Unit
) {
    Surface(
        color = MaterialTheme.colorScheme.surface,
        shape = RoundedCornerShape(18.dp),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier.width(172.dp)
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            EditorialAvatar(
                mediaKey = creator.avatarKey,
                displayName = creator.displayName,
                size = 52.dp
            )
            Spacer(modifier = Modifier.height(8.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = creator.displayName,
                    style = MaterialTheme.typography.titleSmall,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                if (creator.verified) {
                    Spacer(modifier = Modifier.width(4.dp))
                    VerifiedBadge()
                }
            }
            Text(
                text = creator.category,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(modifier = Modifier.height(10.dp))
            OutlinedButton(
                onClick = onToggleFollow,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("follow_creator_${creator.id}")
            ) {
                Text(
                    text = if (isFollowing) "Following" else "Follow",
                    style = MaterialTheme.typography.labelLarge
                )
            }
        }
    }
}

@Composable
private fun ReelsVerticalExperience(
    posts: List<Post>,
    likedIds: Set<String>,
    bookmarkedIds: Set<String>,
    onLikeClick: (Post) -> Unit,
    onCommentClick: (Post) -> Unit,
    onBookmarkClick: (Post) -> Unit
) {
    val pagerState = rememberPagerState(pageCount = { posts.size })
    var isPaused by remember { mutableStateOf(false) }

    VerticalPager(
        state = pagerState,
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 12.dp, vertical = 6.dp)
    ) { page ->
        val post = posts[page]
        val isLiked = post.id in likedIds
        val isBookmarked = post.id in bookmarkedIds

        Box(
            modifier = Modifier
                .fillMaxSize()
                .clip(RoundedCornerShape(24.dp))
                .clickable { isPaused = !isPaused }
        ) {
            MediaVisualSurface(
                mediaKey = post.mediaKey.ifBlank { "img_aurelia_hero" },
                contentDescription = post.caption,
                modifier = Modifier.fillMaxSize()
            )
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            listOf(
                                Color.Black.copy(alpha = 0.25f),
                                Color.Transparent,
                                Color.Black.copy(alpha = 0.85f)
                            )
                        )
                    )
            )
            Surface(
                color = Color.Black.copy(alpha = 0.45f),
                shape = CircleShape,
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(16.dp)
            ) {
                IconButton(onClick = { isPaused = !isPaused }) {
                    Icon(
                        imageVector = if (isPaused) Icons.Rounded.PlayArrow else Icons.Rounded.Pause,
                        contentDescription = if (isPaused) "Resume reel" else "Pause reel",
                        tint = Color.White
                    )
                }
            }
            Column(
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .padding(20.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    EditorialAvatar(post.mediaKey, post.authorName, size = 38.dp, hasGoldRing = true)
                    Spacer(modifier = Modifier.width(10.dp))
                    Text(
                        text = "${post.authorName} · @${post.authorHandle}",
                        style = MaterialTheme.typography.titleMedium,
                        color = Color.White
                    )
                }
                Spacer(modifier = Modifier.height(10.dp))
                Text(
                    text = post.caption,
                    style = MaterialTheme.typography.bodyLarge,
                    color = Color(0xFFF3EFE8),
                    maxLines = 3,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(modifier = Modifier.height(12.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    OutlinedButton(
                        onClick = { onLikeClick(post) },
                        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.45f))
                    ) {
                        Text(
                            text = if (isLiked) "Liked" else "Like",
                            color = Color.White
                        )
                    }
                    OutlinedButton(
                        onClick = { onCommentClick(post) },
                        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.45f))
                    ) {
                        Text("Discuss", color = Color.White)
                    }
                    OutlinedButton(
                        onClick = { onBookmarkClick(post) },
                        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.45f))
                    ) {
                        Text(if (isBookmarked) "Saved" else "Save", color = Color.White)
                    }
                }
            }
        }
    }
}

@Composable
private fun FullScreenStoryViewer(
    story: Story,
    onDismiss: () -> Unit,
    onReact: () -> Unit
) {
    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black)
                .statusBarsPadding()
                .navigationBarsPadding()
        ) {
            MediaVisualSurface(
                mediaKey = story.mediaKey,
                contentDescription = story.caption,
                modifier = Modifier.fillMaxSize()
            )
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            listOf(
                                Color.Black.copy(alpha = 0.65f),
                                Color.Transparent,
                                Color.Black.copy(alpha = 0.85f)
                            )
                        )
                    )
            )
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(18.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    EditorialAvatar(story.mediaKey, story.authorName, size = 40.dp, hasGoldRing = true)
                    Spacer(modifier = Modifier.width(10.dp))
                    Column {
                        Text(story.authorName, color = Color.White, style = MaterialTheme.typography.titleMedium)
                        Text(
                            text = "${story.highlightTitle.ifBlank { "24h Story" }} · ${story.viewsCount} views",
                            color = Color(0xFFD0C9BE),
                            style = MaterialTheme.typography.labelSmall
                        )
                    }
                }
                IconButton(onClick = onDismiss) {
                    Icon(Icons.Rounded.Close, contentDescription = "Close story", tint = Color.White)
                }
            }
            Column(
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .fillMaxWidth()
                    .padding(24.dp)
            ) {
                Text(
                    text = story.caption,
                    style = MaterialTheme.typography.headlineSmall,
                    color = Color.White
                )
                Spacer(modifier = Modifier.height(14.dp))
                Button(onClick = onReact) {
                    Icon(Icons.Rounded.Favorite, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Send Appreciation")
                }
            }
        }
    }
}

@Composable
private fun CreateStoryDialog(
    onDismiss: () -> Unit,
    onPublish: (caption: String, mediaKey: String, highlight: String) -> Unit
) {
    var caption by remember { mutableStateOf("") }
    var highlight by remember { mutableStateOf("Daily Light") }
    var selectedMedia by remember { mutableStateOf(AureliaMediaRegistry.curatedKeys.first().first) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Share 24h Story") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = caption,
                    onValueChange = { caption = it },
                    label = { Text("Story caption") },
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = highlight,
                    onValueChange = { highlight = it },
                    label = { Text("Highlight label") },
                    modifier = Modifier.fillMaxWidth()
                )
                Text("Select Visual Tone", style = MaterialTheme.typography.labelMedium)
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(AureliaMediaRegistry.curatedKeys) { (key, title) ->
                        Surface(
                            color = if (selectedMedia == key) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.clickable { selectedMedia = key }
                        ) {
                            Text(
                                text = title,
                                style = MaterialTheme.typography.bodySmall,
                                color = if (selectedMedia == key) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                            )
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { onPublish(caption, selectedMedia, highlight) },
                enabled = caption.isNotBlank()
            ) {
                Text("Publish Story")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun CommentsBottomSheet(
    post: Post,
    commentsState: UiState<List<PostComment>>,
    onDismiss: () -> Unit,
    onSendComment: (String) -> Unit
) {
    var commentText by remember { mutableStateOf("") }

    ModalBottomSheet(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 8.dp)
                .navigationBarsPadding()
        ) {
            Text(
                text = "Dialogue on ${post.authorName}'s Dispatch",
                style = MaterialTheme.typography.titleLarge
            )
            Spacer(modifier = Modifier.height(12.dp))
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
            Spacer(modifier = Modifier.height(12.dp))

            when (commentsState) {
                is UiState.Loading -> {
                    CircularProgressIndicator(modifier = Modifier.align(Alignment.CenterHorizontally))
                }
                is UiState.Error -> {
                    Text(commentsState.message, color = MaterialTheme.colorScheme.error)
                }
                is UiState.Success -> {
                    val comments = commentsState.data
                    if (comments.isEmpty()) {
                        Text(
                            text = "Begin the conversation with an editorial note.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(vertical = 18.dp)
                        )
                    } else {
                        LazyColumn(
                            verticalArrangement = Arrangement.spacedBy(12.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(220.dp)
                        ) {
                            items(comments, key = { it.id }) { comment ->
                                Column {
                                    Text(
                                        text = "${comment.authorName} · @${comment.authorHandle}",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                    Spacer(modifier = Modifier.height(2.dp))
                                    Text(
                                        text = comment.text,
                                        style = MaterialTheme.typography.bodyMedium
                                    )
                                }
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(12.dp))
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth()
            ) {
                OutlinedTextField(
                    value = commentText,
                    onValueChange = { commentText = it },
                    placeholder = { Text("Add a thoughtful remark...") },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("comment_input_field"),
                    shape = RoundedCornerShape(16.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                IconButton(
                    onClick = {
                        if (commentText.isNotBlank()) {
                            onSendComment(commentText)
                            commentText = ""
                        }
                    },
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("send_comment_button")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.Send,
                        contentDescription = "Send comment",
                        tint = MaterialTheme.colorScheme.primary
                    )
                }
            }
            Spacer(modifier = Modifier.height(16.dp))
        }
    }
}
