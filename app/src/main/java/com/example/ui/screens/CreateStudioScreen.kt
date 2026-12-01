package com.example.ui.screens

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.model.AureliaMediaRegistry
import com.example.model.CuratedShowcaseCatalog
import com.example.model.Post
import com.example.model.UiState
import com.example.ui.components.MediaVisualSurface
import com.example.ui.components.PostEditorialCard
import com.example.ui.theme.SageVerified
import com.example.ui.viewmodel.AureliaViewModel

@Composable
fun CreateStudioScreen(
    viewModel: AureliaViewModel,
    onPostPublished: () -> Unit
) {
    var caption by remember { mutableStateOf("") }
    var location by remember { mutableStateOf("") }
    var hashtagsRaw by remember { mutableStateOf("#AureliaEditorial #VisualCraft") }
    var category by remember { mutableStateOf("Architecture") }
    var mediaType by remember { mutableStateOf("image") }
    var visibility by remember { mutableStateOf("public") }
    var selectedMediaKey by remember { mutableStateOf(AureliaMediaRegistry.curatedKeys.first().first) }
    var showPreview by remember { mutableStateOf(false) }

    val aiStudioState by viewModel.aiStudioState.collectAsStateWithLifecycle()
    val aiModerationState by viewModel.aiModerationState.collectAsStateWithLifecycle()

    // Compliant zero-permission Android Photo Picker
    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            selectedMediaKey = uri.toString()
        }
    }

    val parsedTags = remember(hashtagsRaw) {
        hashtagsRaw.split(" ", ",")
            .map { it.trim() }
            .filter { it.isNotEmpty() }
            .map { if (it.startsWith("#")) it else "#$it" }
            .take(10)
    }

    Box(modifier = Modifier.fillMaxSize()) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 680.dp)
                .align(Alignment.TopCenter),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item(key = "studio_header") {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column {
                        Text("Content Creation Studio", style = MaterialTheme.typography.headlineMedium)
                        Text(
                            text = "Compose dispatches, reels, drafts & scheduled posts",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    OutlinedButton(
                        onClick = { showPreview = !showPreview },
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.testTag("studio_preview_toggle")
                    ) {
                        Icon(Icons.Rounded.Visibility, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(if (showPreview) "Edit" else "Preview")
                    }
                }
            }

            if (showPreview) {
                item(key = "studio_preview") {
                    val previewPost = Post(
                        id = "preview",
                        authorId = viewModel.currentUserId,
                        authorName = "You",
                        authorHandle = "your_atelier",
                        caption = caption.ifBlank { "Your editorial dispatch preview will appear here." },
                        category = category,
                        location = location,
                        mediaKey = selectedMediaKey,
                        mediaType = mediaType,
                        hashtags = parsedTags,
                        visibility = visibility,
                        status = "published",
                        showcaseOnly = true
                    )
                    PostEditorialCard(
                        post = previewPost,
                        isLiked = false,
                        isReposted = false,
                        isBookmarked = false,
                        isOwnPost = true,
                        onLikeClick = {},
                        onCommentClick = {},
                        onRepostClick = {},
                        onBookmarkClick = {},
                        onMediaClick = {},
                        onReportClick = {},
                        onBlockAuthorClick = {}
                    )
                }
            } else {
                // Format & Media Picker
                item(key = "studio_format") {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text("FORMAT", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            listOf("image" to "Photo", "reel" to "Short Reel", "text" to "Editorial Note").forEach { (key, label) ->
                                val selected = mediaType == key
                                Surface(
                                    color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant,
                                    shape = RoundedCornerShape(14.dp),
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(14.dp))
                                        .clickable { mediaType = key }
                                ) {
                                    Text(
                                        text = label,
                                        style = MaterialTheme.typography.labelLarge,
                                        color = if (selected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 9.dp)
                                    )
                                }
                            }
                        }

                        if (mediaType != "text") {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .aspectRatio(16f / 9f)
                                    .clip(RoundedCornerShape(18.dp))
                            ) {
                                MediaVisualSurface(
                                    mediaKey = selectedMediaKey,
                                    contentDescription = "Selected media preview",
                                    modifier = Modifier.fillMaxSize()
                                )
                            }
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                OutlinedButton(
                                    onClick = {
                                        photoPickerLauncher.launch(
                                            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageAndVideo)
                                        )
                                    },
                                    shape = RoundedCornerShape(14.dp),
                                    modifier = Modifier.testTag("studio_pick_media")
                                ) {
                                    Icon(Icons.Rounded.PhotoLibrary, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("Device Photo Picker")
                                }
                            }
                            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                items(AureliaMediaRegistry.curatedKeys) { (key, title) ->
                                    val selected = selectedMediaKey == key
                                    Surface(
                                        color = if (selected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceVariant,
                                        shape = RoundedCornerShape(12.dp),
                                        border = if (selected) BorderStroke(1.dp, MaterialTheme.colorScheme.primary) else null,
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(12.dp))
                                            .clickable { selectedMediaKey = key }
                                    ) {
                                        Text(
                                            text = title,
                                            style = MaterialTheme.typography.bodySmall,
                                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                // Caption, Hashtags, Location
                item(key = "studio_fields") {
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        OutlinedTextField(
                            value = caption,
                            onValueChange = { caption = it },
                            label = { Text("Editorial Caption / Topic") },
                            placeholder = { Text("Share an observation, technique, or studio note...") },
                            minLines = 3,
                            maxLines = 6,
                            shape = RoundedCornerShape(16.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("studio_caption_input")
                        )
                        OutlinedTextField(
                            value = hashtagsRaw,
                            onValueChange = { hashtagsRaw = it },
                            label = { Text("Hashtags") },
                            shape = RoundedCornerShape(16.dp),
                            modifier = Modifier.fillMaxWidth()
                        )
                        OutlinedTextField(
                            value = location,
                            onValueChange = { location = it },
                            label = { Text("Location (Optional)") },
                            placeholder = { Text("Milan, Tokyo, Paris...") },
                            singleLine = true,
                            shape = RoundedCornerShape(16.dp),
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }

                // Category & Visibility
                item(key = "studio_meta") {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text("CATEGORY", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            items(CuratedShowcaseCatalog.categories.drop(1)) { cat ->
                                val selected = category == cat
                                Surface(
                                    color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant,
                                    shape = RoundedCornerShape(14.dp),
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(14.dp))
                                        .clickable { category = cat }
                                ) {
                                    Text(
                                        text = cat,
                                        style = MaterialTheme.typography.labelLarge,
                                        color = if (selected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp)
                                    )
                                }
                            }
                        }

                        Text("AUDIENCE VISIBILITY", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            listOf("public" to "Public", "followers" to "Followers", "private" to "Private").forEach { (key, label) ->
                                val selected = visibility == key
                                Surface(
                                    color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant,
                                    shape = RoundedCornerShape(14.dp),
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(14.dp))
                                        .clickable { visibility = key }
                                ) {
                                    Text(
                                        text = label,
                                        style = MaterialTheme.typography.labelLarge,
                                        color = if (selected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp)
                                    )
                                }
                            }
                        }
                    }
                }

                // Gemini AI Studio Assistant & Moderation Check
                item(key = "studio_ai_card") {
                    Surface(
                        color = MaterialTheme.colorScheme.surface,
                        shape = RoundedCornerShape(18.dp),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.4f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Rounded.AutoAwesome, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                                Spacer(modifier = Modifier.width(8.dp))
                                Text("Gemini AI Editorial Studio", style = MaterialTheme.typography.titleMedium)
                            }
                            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                Button(
                                    onClick = { viewModel.generateAiCaption(caption, mediaType, location) },
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier.testTag("ai_caption_button")
                                ) {
                                    Text("Polish Caption & Tags")
                                }
                                OutlinedButton(
                                    onClick = { viewModel.runAiSafetyCheck(caption) },
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier.testTag("ai_safety_check_button")
                                ) {
                                    Icon(Icons.Rounded.Shield, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("Safety Check")
                                }
                            }

                            when (val aiState = aiStudioState) {
                                is UiState.Loading -> {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                                        Spacer(modifier = Modifier.width(10.dp))
                                        Text("Refining editorial tone...", style = MaterialTheme.typography.bodySmall)
                                    }
                                }
                                is UiState.Error -> {
                                    Text(aiState.message, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
                                }
                                is UiState.Success -> {
                                    val suggestion = aiState.data
                                    Surface(
                                        color = MaterialTheme.colorScheme.surfaceVariant,
                                        shape = RoundedCornerShape(12.dp),
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Column(modifier = Modifier.padding(12.dp)) {
                                            Text(suggestion.refinedCaption, style = MaterialTheme.typography.bodyMedium)
                                            Spacer(modifier = Modifier.height(6.dp))
                                            Text(
                                                text = "${suggestion.category} · ${suggestion.hashtags.joinToString(" ")}",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.primary
                                            )
                                            Spacer(modifier = Modifier.height(8.dp))
                                            OutlinedButton(onClick = {
                                                caption = suggestion.refinedCaption
                                                category = suggestion.category
                                                hashtagsRaw = suggestion.hashtags.joinToString(" ")
                                                viewModel.showSnack("Applied AI Studio suggestion")
                                            }) {
                                                Text("Apply to Composer")
                                            }
                                        }
                                    }
                                }
                                null -> Unit
                            }

                            when (val modState = aiModerationState) {
                                is UiState.Loading -> {
                                    Text("Running AI Trust & Safety evaluation...", style = MaterialTheme.typography.bodySmall)
                                }
                                is UiState.Error -> {
                                    Text(modState.message, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
                                }
                                is UiState.Success -> {
                                    val res = modState.data
                                    Text(
                                        text = "${if (res.approved) "Approved" else "Flagged"} (${res.category}): ${res.safetyNote}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = if (res.approved) SageVerified else MaterialTheme.colorScheme.error
                                    )
                                }
                                null -> Unit
                            }
                        }
                    }
                }
            }

            // Publish / Draft / Schedule Actions
            item(key = "studio_actions") {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedButton(
                        onClick = {
                            viewModel.publishOrSavePost(
                                caption = caption,
                                category = category,
                                location = location,
                                mediaKey = if (mediaType == "text") "" else selectedMediaKey,
                                mediaType = mediaType,
                                hashtags = parsedTags,
                                visibility = "private",
                                status = "draft"
                            ) {
                                viewModel.clearAiStudioStates()
                                caption = ""
                                onPostPublished()
                            }
                        },
                        enabled = caption.isNotBlank(),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("save_draft_button")
                    ) {
                        Text("Draft")
                    }
                    OutlinedButton(
                        onClick = {
                            viewModel.publishOrSavePost(
                                caption = caption,
                                category = category,
                                location = location,
                                mediaKey = if (mediaType == "text") "" else selectedMediaKey,
                                mediaType = mediaType,
                                hashtags = parsedTags,
                                visibility = visibility,
                                status = "scheduled"
                            ) {
                                viewModel.clearAiStudioStates()
                                caption = ""
                                onPostPublished()
                            }
                        },
                        enabled = caption.isNotBlank(),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("schedule_post_button")
                    ) {
                        Text("Schedule")
                    }
                    Button(
                        onClick = {
                            viewModel.publishOrSavePost(
                                caption = caption,
                                category = category,
                                location = location,
                                mediaKey = if (mediaType == "text") "" else selectedMediaKey,
                                mediaType = mediaType,
                                hashtags = parsedTags,
                                visibility = visibility,
                                status = "published"
                            ) {
                                viewModel.clearAiStudioStates()
                                caption = ""
                                onPostPublished()
                            }
                        },
                        enabled = caption.isNotBlank(),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .weight(1.3f)
                            .testTag("publish_post_button")
                    ) {
                        Text("Publish")
                    }
                }
            }
        }
    }
}
