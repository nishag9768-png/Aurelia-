package com.example.ui.screens

import android.content.Intent
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.rounded.AdminPanelSettings
import androidx.compose.material.icons.rounded.Analytics
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Verified
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.auth.signOut
import com.example.model.AureliaMediaRegistry
import com.example.model.CreatorTier
import com.example.model.UiState
import com.example.ui.components.EditorialAvatar
import com.example.ui.components.MediaVisualSurface
import com.example.ui.components.VerifiedBadge
import com.example.ui.components.formatCompactCount
import com.example.ui.theme.SageVerified
import com.example.ui.theme.TerracottaRose
import com.example.ui.viewmodel.AureliaViewModel

enum class ProfileTab(val label: String) {
    POSTS("Dispatches"),
    SAVED("Saved"),
    ANALYTICS("Creator"),
    NOTIFICATIONS("Alerts"),
    TRUST("Trust & BI")
}

@Composable
fun ProfileAndStudioScreen(
    viewModel: AureliaViewModel,
    initialTab: ProfileTab = ProfileTab.POSTS
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }

    val accountState by viewModel.userAccountState.collectAsStateWithLifecycle()
    val myPostsState by viewModel.myPostsState.collectAsStateWithLifecycle()
    val bookmarksState by viewModel.bookmarksState.collectAsStateWithLifecycle()
    val notificationsState by viewModel.notificationsState.collectAsStateWithLifecycle()
    val creatorsState by viewModel.creatorsState.collectAsStateWithLifecycle()
    val feedState by viewModel.feedPostsState.collectAsStateWithLifecycle()
    val reportsState by viewModel.reportsState.collectAsStateWithLifecycle()
    val followingIds by viewModel.followingIds.collectAsStateWithLifecycle()
    val blockedIds by viewModel.blockedIds.collectAsStateWithLifecycle()

    var selectedTab by remember(initialTab) { mutableStateOf(initialTab) }
    var showEditProfile by remember { mutableStateOf(false) }

    val account = (accountState as? UiState.Success)?.data
    val myPosts = (myPostsState as? UiState.Success)?.data.orEmpty()
    val bookmarks = (bookmarksState as? UiState.Success)?.data.orEmpty()
    val notifications = (notificationsState as? UiState.Success)?.data.orEmpty()
    val creators = (creatorsState as? UiState.Success)?.data.orEmpty()
    val feedPosts = (feedState as? UiState.Success)?.data.orEmpty()
    val reports = (reportsState as? UiState.Success)?.data.orEmpty()

    val myCreatorProfile = creators.firstOrNull { it.userId == viewModel.currentUserId }
    val displayName = account?.displayName?.ifBlank { "Aurelia Member" } ?: "Aurelia Member"
    val handle = account?.handle?.ifBlank { "aurelia_member" } ?: "aurelia_member"

    Box(modifier = Modifier.fillMaxSize()) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 680.dp)
                .align(Alignment.TopCenter),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Cover + Profile Identity Card
            item(key = "profile_header") {
                Surface(
                    color = MaterialTheme.colorScheme.surface,
                    shape = RoundedCornerShape(22.dp),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(132.dp)
                                .clip(RoundedCornerShape(topStart = 22.dp, topEnd = 22.dp))
                        ) {
                            MediaVisualSurface(
                                mediaKey = account?.coverKey ?: "img_aurelia_hero",
                                contentDescription = "Profile cover artwork",
                                modifier = Modifier.fillMaxSize()
                            )
                            IconButton(
                                onClick = {
                                    signOut(credentialManager, scope) {
                                        viewModel.showSnack("Signed out cleanly")
                                    }
                                },
                                modifier = Modifier
                                    .align(Alignment.TopEnd)
                                    .padding(8.dp)
                                    .testTag("sign_out_button")
                            ) {
                                Surface(
                                    color = MaterialTheme.colorScheme.surface.copy(alpha = 0.85f),
                                    shape = RoundedCornerShape(12.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Rounded.Logout,
                                        contentDescription = "Sign out",
                                        modifier = Modifier.padding(8.dp)
                                    )
                                }
                            }
                        }

                        Column(modifier = Modifier.padding(16.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    EditorialAvatar(
                                        mediaKey = account?.avatarKey ?: "img_aurelia_mark",
                                        displayName = displayName,
                                        size = 64.dp,
                                        hasGoldRing = true
                                    )
                                    Spacer(modifier = Modifier.width(12.dp))
                                    Column {
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            Text(displayName, style = MaterialTheme.typography.titleLarge)
                                            if (myCreatorProfile?.verified == true) {
                                                Spacer(modifier = Modifier.width(5.dp))
                                                VerifiedBadge()
                                            }
                                        }
                                        Text(
                                            text = "@$handle · ${CreatorTier.safeParse(account?.creatorTier ?: "ATELIER").label}",
                                            style = MaterialTheme.typography.labelMedium,
                                            color = MaterialTheme.colorScheme.primary
                                        )
                                    }
                                }
                            }

                            Spacer(modifier = Modifier.height(10.dp))
                            Text(
                                text = account?.bio.orEmpty().ifBlank { "Curating visual architecture and thoughtful craftsmanship on Aurelia." },
                                style = MaterialTheme.typography.bodyMedium
                            )

                            Spacer(modifier = Modifier.height(14.dp))
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceEvenly
                            ) {
                                ProfileMetricItem("Dispatches", myPosts.size.toString())
                                ProfileMetricItem("Followers", formatCompactCount(myCreatorProfile?.followersCount ?: 124L))
                                ProfileMetricItem("Following", followingIds.size.toString())
                                ProfileMetricItem("Saved", bookmarks.size.toString())
                            }

                            Spacer(modifier = Modifier.height(14.dp))
                            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                OutlinedButton(
                                    onClick = { showEditProfile = true },
                                    shape = RoundedCornerShape(14.dp),
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("edit_profile_button")
                                ) {
                                    Icon(Icons.Rounded.Edit, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("Edit Profile")
                                }
                                OutlinedButton(
                                    onClick = {
                                        val shareIntent = Intent(Intent.ACTION_SEND).apply {
                                            putExtra(Intent.EXTRA_TEXT, "Connect with $displayName (@$handle) on Aurelia.")
                                            type = "text/plain"
                                        }
                                        context.startActivity(Intent.createChooser(shareIntent, "Share Profile"))
                                    },
                                    shape = RoundedCornerShape(14.dp),
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Icon(Icons.Rounded.Share, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("Share")
                                }
                            }
                        }
                    }
                }
            }

            // Tab Strip
            item(key = "profile_tabs") {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(ProfileTab.entries) { tab ->
                        val selected = selectedTab == tab
                        Surface(
                            color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant,
                            shape = RoundedCornerShape(16.dp),
                            modifier = Modifier
                                .clip(RoundedCornerShape(16.dp))
                                .clickable { selectedTab = tab }
                                .testTag("profile_tab_${tab.name.lowercase()}")
                        ) {
                            Text(
                                text = tab.label,
                                style = MaterialTheme.typography.labelLarge,
                                color = if (selected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 9.dp)
                            )
                        }
                    }
                }
            }

            when (selectedTab) {
                ProfileTab.POSTS -> {
                    if (myPosts.isEmpty()) {
                        item(key = "empty_my_posts") {
                            EmptySectionCard("No dispatches yet", "Open Studio to publish your first editorial post, reel, or draft.")
                        }
                    } else {
                        items(myPosts, key = { "my_${it.id}" }) { post ->
                            Surface(
                                color = MaterialTheme.colorScheme.surface,
                                shape = RoundedCornerShape(18.dp),
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(modifier = Modifier.padding(14.dp)) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = "${post.status.uppercase()} · ${post.category}",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.primary
                                        )
                                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                            if (post.status != "published") {
                                                TextButton(onClick = { viewModel.publishDraft(post.id) }) {
                                                    Text("Publish")
                                                }
                                            }
                                            TextButton(onClick = { viewModel.deletePost(post.id) }) {
                                                Text("Delete", color = TerracottaRose)
                                            }
                                        }
                                    }
                                    Text(post.caption, style = MaterialTheme.typography.bodyMedium)
                                    Spacer(modifier = Modifier.height(6.dp))
                                    Text(
                                        text = "${post.likesCount} likes · ${post.commentsCount} comments · ${post.visibility}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    }
                }

                ProfileTab.SAVED -> {
                    if (bookmarks.isEmpty()) {
                        item(key = "empty_bookmarks") {
                            EmptySectionCard("No saved bookmarks", "Tap the bookmark icon on any dispatch in your feed to save it here.")
                        }
                    } else {
                        items(bookmarks, key = { "bm_${it.id}" }) { item ->
                            Surface(
                                color = MaterialTheme.colorScheme.surface,
                                shape = RoundedCornerShape(18.dp),
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(modifier = Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                                    Icon(Icons.Rounded.Bookmark, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                                    Spacer(modifier = Modifier.width(10.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = "${item.authorName} · ${item.category}",
                                            style = MaterialTheme.typography.labelMedium,
                                            color = MaterialTheme.colorScheme.primary
                                        )
                                        Text(
                                            text = item.caption,
                                            style = MaterialTheme.typography.bodyMedium,
                                            maxLines = 2,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                ProfileTab.ANALYTICS -> {
                    item(key = "creator_economy_dashboard") {
                        val totalLikes = myPosts.sumOf { it.likesCount }
                        val totalComments = myPosts.sumOf { it.commentsCount }
                        val totalSaves = myPosts.sumOf { it.bookmarksCount }
                        val engagementRate = if (myPosts.isEmpty()) "0.0%" else String.format(
                            "%.1f%%",
                            ((totalLikes + totalComments + totalSaves).toDouble() / (myPosts.size * 100.0).coerceAtLeast(1.0)) * 100.0
                        )

                        Surface(
                            color = MaterialTheme.colorScheme.surface,
                            shape = RoundedCornerShape(20.dp),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(Icons.Rounded.Analytics, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text("Creator Economy & Insights", style = MaterialTheme.typography.titleLarge)
                                }
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    ProfileMetricItem("Total Likes", totalLikes.toString())
                                    ProfileMetricItem("Engagement", engagementRate)
                                    ProfileMetricItem("Followers", formatCompactCount(myCreatorProfile?.followersCount ?: 124L))
                                }
                                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                                Text(
                                    text = "Patron Tier: ${CreatorTier.safeParse(account?.creatorTier ?: "ATELIER").label}",
                                    style = MaterialTheme.typography.titleSmall,
                                    color = MaterialTheme.colorScheme.primary
                                )
                                Text(
                                    text = "Creator subscriptions, exclusive salon drops, and brand collaboration inquiries are governed by verified creator status and Play-compliant billing.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }

                ProfileTab.NOTIFICATIONS -> {
                    if (notifications.isEmpty()) {
                        item(key = "empty_notifs") {
                            EmptySectionCard("All caught up", "New followers, comments, mentions, and system updates appear here.")
                        }
                    } else {
                        items(notifications, key = { "notif_${it.id}" }) { notif ->
                            Surface(
                                color = if (notif.unread) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.35f) else MaterialTheme.colorScheme.surface,
                                shape = RoundedCornerShape(16.dp),
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(16.dp))
                                    .clickable {
                                        if (notif.unread) viewModel.markNotificationRead(notif.id)
                                    }
                            ) {
                                Row(modifier = Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                                    Icon(
                                        imageVector = Icons.Rounded.Notifications,
                                        contentDescription = null,
                                        tint = if (notif.unread) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    Spacer(modifier = Modifier.width(12.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = "${notif.actorName} · ${notif.category.uppercase()}",
                                            style = MaterialTheme.typography.labelMedium,
                                            color = MaterialTheme.colorScheme.primary
                                        )
                                        Text(notif.message, style = MaterialTheme.typography.bodyMedium)
                                    }
                                }
                            }
                        }
                    }
                }

                ProfileTab.TRUST -> {
                    item(key = "privacy_controls") {
                        var privateAccount by remember(account) { mutableStateOf(account?.privateAccount ?: false) }
                        var notificationsEnabled by remember(account) { mutableStateOf(account?.notificationsEnabled ?: true) }
                        var aiEnabled by remember(account) { mutableStateOf(account?.aiPersonalizationEnabled ?: true) }

                        Surface(
                            color = MaterialTheme.colorScheme.surface,
                            shape = RoundedCornerShape(20.dp),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(Icons.Rounded.Lock, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text("Privacy, AI & Trust Controls", style = MaterialTheme.typography.titleLarge)
                                }
                                ToggleSettingRow("Private Creator Profile", privateAccount) {
                                    privateAccount = it
                                    viewModel.updatePrivacySettings(it, notificationsEnabled, aiEnabled, CreatorTier.safeParse(account?.creatorTier ?: "ATELIER"))
                                }
                                ToggleSettingRow("Real-Time Notifications", notificationsEnabled) {
                                    notificationsEnabled = it
                                    viewModel.updatePrivacySettings(privateAccount, it, aiEnabled, CreatorTier.safeParse(account?.creatorTier ?: "ATELIER"))
                                }
                                ToggleSettingRow("AI Feed Personalization", aiEnabled) {
                                    aiEnabled = it
                                    viewModel.updatePrivacySettings(privateAccount, notificationsEnabled, it, CreatorTier.safeParse(account?.creatorTier ?: "ATELIER"))
                                }
                                Text(
                                    text = "Blocked Users: ${blockedIds.size} · Safety Reports Submitted: ${reports.size}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }

                    if (viewModel.isAdminUser) {
                        item(key = "admin_bi_console") {
                            val liveCreators = creators.filter { !it.showcaseOnly }
                            val livePosts = feedPosts.filter { !it.showcaseOnly }

                            Surface(
                                color = MaterialTheme.colorScheme.surface,
                                shape = RoundedCornerShape(20.dp),
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.5f)),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Icon(Icons.Rounded.AdminPanelSettings, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                                        Spacer(modifier = Modifier.width(8.dp))
                                        Text("Admin Governance & BI", style = MaterialTheme.typography.titleLarge)
                                    }
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        ProfileMetricItem("Live Creators", liveCreators.size.toString())
                                        ProfileMetricItem("Live Posts", livePosts.size.toString())
                                        ProfileMetricItem("Open Reports", reports.count { it.status == "open" }.toString())
                                    }
                                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                                    Text("CREATOR VERIFICATION", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
                                    liveCreators.forEach { creator ->
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Text("${creator.displayName} (@${creator.handle})", style = MaterialTheme.typography.bodyMedium)
                                            OutlinedButton(onClick = { viewModel.adminToggleVerify(creator) }) {
                                                Icon(Icons.Rounded.Verified, contentDescription = null, modifier = Modifier.size(16.dp))
                                                Spacer(modifier = Modifier.width(4.dp))
                                                Text(if (creator.verified) "Verified" else "Verify")
                                            }
                                        }
                                    }
                                    if (livePosts.isNotEmpty()) {
                                        Text("CONTENT MODERATION", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
                                        livePosts.take(5).forEach { post ->
                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                horizontalArrangement = Arrangement.SpaceBetween,
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                Text(
                                                    text = post.caption,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis,
                                                    modifier = Modifier.weight(1f),
                                                    style = MaterialTheme.typography.bodySmall
                                                )
                                                Spacer(modifier = Modifier.width(8.dp))
                                                TextButton(
                                                    onClick = { viewModel.adminToggleFlagPost(post) },
                                                    colors = ButtonDefaults.textButtonColors(contentColor = SageVerified)
                                                ) {
                                                    Text(if (post.status == "flagged") "Restore" else "Flag")
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showEditProfile) {
        var nameInput by remember { mutableStateOf(displayName) }
        var handleInput by remember { mutableStateOf(handle) }
        var bioInput by remember { mutableStateOf(account?.bio.orEmpty()) }
        var selectedAvatar by remember { mutableStateOf(account?.avatarKey ?: "img_aurelia_mark") }

        AlertDialog(
            onDismissRequest = { showEditProfile = false },
            title = { Text("Customize Profile") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = nameInput,
                        onValueChange = { nameInput = it },
                        label = { Text("Display Name") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = handleInput,
                        onValueChange = { handleInput = it },
                        label = { Text("Handle") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = bioInput,
                        onValueChange = { bioInput = it },
                        label = { Text("Biography") },
                        maxLines = 3,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Text("Avatar Artwork", style = MaterialTheme.typography.labelMedium)
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(AureliaMediaRegistry.curatedKeys) { (key, title) ->
                            Surface(
                                color = if (selectedAvatar == key) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant,
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier.clickable { selectedAvatar = key }
                            ) {
                                Text(
                                    text = title,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = if (selectedAvatar == key) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                                )
                            }
                        }
                    }
                }
            },
            confirmButton = {
                Button(onClick = {
                    viewModel.updateProfile(
                        displayName = nameInput,
                        handle = handleInput,
                        bio = bioInput,
                        category = myCreatorProfile?.category ?: "Editorial",
                        avatarKey = selectedAvatar,
                        coverKey = account?.coverKey ?: "img_aurelia_hero"
                    )
                    showEditProfile = false
                }) {
                    Text("Save")
                }
            },
            dismissButton = {
                TextButton(onClick = { showEditProfile = false }) { Text("Cancel") }
            }
        )
    }
}

@Composable
private fun ProfileMetricItem(label: String, value: String) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(text = value, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
        Text(text = label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

@Composable
private fun ToggleSettingRow(label: String, checked: Boolean, onCheckedChange: (Boolean) -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(label, style = MaterialTheme.typography.bodyMedium)
        Switch(checked = checked, onCheckedChange = onCheckedChange)
    }
}

@Composable
private fun EmptySectionCard(title: String, subtitle: String) {
    Surface(
        color = MaterialTheme.colorScheme.surface,
        shape = RoundedCornerShape(18.dp),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(title, style = MaterialTheme.typography.titleMedium)
            Spacer(modifier = Modifier.height(6.dp))
            Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}
