package com.example.model

import androidx.annotation.Keep
import com.example.R
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

sealed interface UiState<out T> {
    data object Loading : UiState<Nothing>
    data class Success<T>(val data: T) : UiState<T>
    data class Error(val message: String) : UiState<Nothing>
}

enum class CreatorTier(val label: String) {
    MEMBER("Member"),
    ATELIER("Atelier Creator"),
    PATRON("Founding Patron");

    companion object {
        fun safeParse(raw: String): CreatorTier =
            entries.firstOrNull { it.name == raw } ?: MEMBER
    }
}

@Keep
@IgnoreExtraProperties
data class UserAccount(
    @DocumentId val id: String = "",
    val userId: String = "",
    val email: String = "",
    val displayName: String = "",
    val handle: String = "",
    val bio: String = "",
    val avatarKey: String = "img_aurelia_mark",
    val coverKey: String = "img_aurelia_hero",
    val privateAccount: Boolean = false,
    val notificationsEnabled: Boolean = true,
    val aiPersonalizationEnabled: Boolean = true,
    val creatorTier: String = CreatorTier.ATELIER.name,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class CreatorProfile(
    @DocumentId val id: String = "",
    val userId: String = "",
    val displayName: String = "",
    val handle: String = "",
    val bio: String = "",
    val category: String = "Editorial",
    val avatarKey: String = "img_aurelia_mark",
    val coverKey: String = "img_aurelia_hero",
    val verified: Boolean = false,
    val followersCount: Long = 0L,
    val followingCount: Long = 0L,
    val postsCount: Long = 0L,
    val visibility: String = "public",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
    val showcaseOnly: Boolean = false
)

@Keep
@IgnoreExtraProperties
data class Post(
    @DocumentId val id: String = "",
    val authorId: String = "",
    val authorName: String = "",
    val authorHandle: String = "",
    val authorVerified: Boolean = false,
    val caption: String = "",
    val category: String = "Editorial",
    val location: String = "",
    val mediaKey: String = "",
    val mediaType: String = "image",
    val hashtags: List<String> = emptyList(),
    val visibility: String = "public",
    val status: String = "published",
    val likesCount: Long = 0L,
    val commentsCount: Long = 0L,
    val repostsCount: Long = 0L,
    val bookmarksCount: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
    val showcaseOnly: Boolean = false
)

@Keep
@IgnoreExtraProperties
data class PostComment(
    @DocumentId val id: String = "",
    val postId: String = "",
    val postAuthorId: String = "",
    val postVisibility: String = "public",
    val authorId: String = "",
    val authorName: String = "",
    val authorHandle: String = "",
    val text: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class Story(
    @DocumentId val id: String = "",
    val authorId: String = "",
    val authorName: String = "",
    val authorHandle: String = "",
    val caption: String = "",
    val mediaKey: String = "img_editorial_atelier",
    val highlightTitle: String = "",
    val visibility: String = "public",
    val viewsCount: Long = 0L,
    val reactionsCount: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
    val showcaseOnly: Boolean = false
)

@Keep
@IgnoreExtraProperties
data class Conversation(
    @DocumentId val id: String = "",
    val title: String = "",
    val groupThread: Boolean = false,
    val participantUids: List<String> = emptyList(),
    val lastMessage: String = "",
    val lastSenderName: String = "",
    val unreadCount: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class DirectMessage(
    @DocumentId val id: String = "",
    val conversationId: String = "",
    val participantUids: List<String> = emptyList(),
    val senderId: String = "",
    val senderName: String = "",
    val text: String = "",
    val attachmentType: String = "none",
    val attachmentLabel: String = "",
    val reaction: String = "",
    val edited: Boolean = false,
    val deleted: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class BookmarkItem(
    @DocumentId val id: String = "",
    val postId: String = "",
    val authorName: String = "",
    val caption: String = "",
    val mediaKey: String = "",
    val category: String = "Editorial",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class EngagementMarker(
    @DocumentId val id: String = "",
    val targetId: String = "",
    val label: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class NotificationItem(
    @DocumentId val id: String = "",
    val category: String = "system",
    val actorName: String = "",
    val actorHandle: String = "",
    val message: String = "",
    val targetId: String = "",
    val unread: Boolean = true,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class SafetyReport(
    @DocumentId val id: String = "",
    val reporterId: String = "",
    val targetId: String = "",
    val targetType: String = "post",
    val reason: String = "",
    val status: String = "open",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

object AureliaMediaRegistry {
    val curatedKeys = listOf(
        "img_editorial_architecture" to "Travertine Gallery",
        "img_editorial_fashion" to "Obsidian Silhouette",
        "img_editorial_atelier" to "Atelier Workbench",
        "img_aurelia_hero" to "Champagne Obsidian"
    )

    fun drawableForKey(key: String): Int? = when (key) {
        "img_editorial_architecture" -> R.drawable.img_editorial_architecture
        "img_editorial_fashion" -> R.drawable.img_editorial_fashion
        "img_editorial_atelier" -> R.drawable.img_editorial_atelier
        "img_aurelia_hero" -> R.drawable.img_aurelia_hero
        "img_aurelia_mark" -> R.drawable.img_aurelia_mark
        else -> null
    }
}

object CuratedShowcaseCatalog {
    val categories = listOf(
        "All",
        "Architecture",
        "Fashion",
        "Atelier",
        "Cinema",
        "Design"
    )

    val creators = listOf(
        CreatorProfile(
            id = "curator_elena",
            userId = "curator_elena",
            displayName = "Elena Vance",
            handle = "elena_vance",
            bio = "Architectural photographer & curator of Brutalist limestone spaces in Milan.",
            category = "Architecture",
            avatarKey = "img_editorial_architecture",
            coverKey = "img_editorial_architecture",
            verified = true,
            followersCount = 48200L,
            followingCount = 312L,
            postsCount = 128L,
            visibility = "public",
            showcaseOnly = true
        ),
        CreatorProfile(
            id = "curator_camille",
            userId = "curator_camille",
            displayName = "Camille Laurent",
            handle = "camille_atelier",
            bio = "Creative Director exploring silhouette, raw wool, and chiaroscuro studio lighting.",
            category = "Fashion",
            avatarKey = "img_editorial_fashion",
            coverKey = "img_editorial_fashion",
            verified = true,
            followersCount = 91400L,
            followingCount = 194L,
            postsCount = 246L,
            visibility = "public",
            showcaseOnly = true
        ),
        CreatorProfile(
            id = "curator_kenji",
            userId = "curator_kenji",
            displayName = "Kenji Sato",
            handle = "kenji_ceramics",
            bio = "Master ceramicist & industrial designer crafting matte obsidian vessels in Kyoto.",
            category = "Atelier",
            avatarKey = "img_editorial_atelier",
            coverKey = "img_editorial_atelier",
            verified = true,
            followersCount = 36900L,
            followingCount = 148L,
            postsCount = 94L,
            visibility = "public",
            showcaseOnly = true
        ),
        CreatorProfile(
            id = "curator_soren",
            userId = "curator_soren",
            displayName = "Soren Lindqvist",
            handle = "soren_cinema",
            bio = "Director of photography & visual essayist studying nocturnal light and symmetry.",
            category = "Cinema",
            avatarKey = "img_aurelia_hero",
            coverKey = "img_aurelia_hero",
            verified = true,
            followersCount = 64500L,
            followingCount = 220L,
            postsCount = 175L,
            visibility = "public",
            showcaseOnly = true
        )
    )

    val posts = listOf(
        Post(
            id = "showcase_arch_01",
            authorId = "curator_elena",
            authorName = "Elena Vance",
            authorHandle = "elena_vance",
            authorVerified = true,
            caption = "Afternoon geometry inside Fondazione Travertino. When the sun drops below 18 degrees, the concrete colonnade turns into a sundial of quiet shadow.",
            category = "Architecture",
            location = "Milan, Italy",
            mediaKey = "img_editorial_architecture",
            mediaType = "image",
            hashtags = listOf("#Brutalism", "#Travertine", "#LightStudy", "#AureliaEditorial"),
            visibility = "public",
            status = "published",
            likesCount = 1842L,
            commentsCount = 64L,
            repostsCount = 219L,
            bookmarksCount = 412L,
            createdAt = Timestamp(1796000000L, 0),
            showcaseOnly = true
        ),
        Post(
            id = "showcase_fashion_02",
            authorId = "curator_camille",
            authorName = "Camille Laurent",
            authorHandle = "camille_atelier",
            authorVerified = true,
            caption = "Study IV — Tailored double-faced obsidian wool against raw limestone. Restraint is the highest form of ornament.",
            category = "Fashion",
            location = "Place Vendôme, Paris",
            mediaKey = "img_editorial_fashion",
            mediaType = "reel",
            hashtags = listOf("#MinimalCouture", "#ParisAtelier", "#Monochrome", "#Silhouette"),
            visibility = "public",
            status = "published",
            likesCount = 3290L,
            commentsCount = 118L,
            repostsCount = 405L,
            bookmarksCount = 876L,
            createdAt = Timestamp(1795980000L, 0),
            showcaseOnly = true
        ),
        Post(
            id = "showcase_atelier_03",
            authorId = "curator_kenji",
            authorName = "Kenji Sato",
            authorHandle = "kenji_ceramics",
            authorVerified = true,
            caption = "Morning bench notes: firing black basalt stoneware at 1,280°C and measuring rim symmetry with solid brass calipers before the autumn exhibition.",
            category = "Atelier",
            location = "Higashiyama, Kyoto",
            mediaKey = "img_editorial_atelier",
            mediaType = "image",
            hashtags = listOf("#KyotoCraft", "#ObsidianCeramics", "#DesignStudio", "#Tactile"),
            visibility = "public",
            status = "published",
            likesCount = 1420L,
            commentsCount = 52L,
            repostsCount = 164L,
            bookmarksCount = 530L,
            createdAt = Timestamp(1795950000L, 0),
            showcaseOnly = true
        ),
        Post(
            id = "showcase_cinema_04",
            authorId = "curator_soren",
            authorName = "Soren Lindqvist",
            authorHandle = "soren_cinema",
            authorVerified = true,
            caption = "Nocturnal frame tests for Aurelia's winter anthology: liquid champagne reflections over dark basalt. Shot on 65mm anamorphic prime.",
            category = "Cinema",
            location = "Stockholm, Sweden",
            mediaKey = "img_aurelia_hero",
            mediaType = "reel",
            hashtags = listOf("#Anamorphic", "#Chiaroscuro", "#VisualEssay", "#AureliaCinema"),
            visibility = "public",
            status = "published",
            likesCount = 2610L,
            commentsCount = 87L,
            repostsCount = 310L,
            bookmarksCount = 695L,
            createdAt = Timestamp(1795920000L, 0),
            showcaseOnly = true
        )
    )

    val stories = listOf(
        Story(
            id = "story_elena",
            authorId = "curator_elena",
            authorName = "Elena Vance",
            authorHandle = "elena_vance",
            caption = "06:40 AM golden light across the Milan gallery atrium.",
            mediaKey = "img_editorial_architecture",
            highlightTitle = "Milan Light",
            visibility = "public",
            viewsCount = 4120L,
            reactionsCount = 389L,
            showcaseOnly = true
        ),
        Story(
            id = "story_camille",
            authorId = "curator_camille",
            authorName = "Camille Laurent",
            authorHandle = "camille_atelier",
            caption = "Backstage fitting before the private Paris salon.",
            mediaKey = "img_editorial_fashion",
            highlightTitle = "Paris Salon",
            visibility = "public",
            viewsCount = 6890L,
            reactionsCount = 712L,
            showcaseOnly = true
        ),
        Story(
            id = "story_kenji",
            authorId = "curator_kenji",
            authorName = "Kenji Sato",
            authorHandle = "kenji_ceramics",
            caption = "First glaze pull from the Kyoto wood-fired kiln.",
            mediaKey = "img_editorial_atelier",
            highlightTitle = "Kyoto Kiln",
            visibility = "public",
            viewsCount = 3150L,
            reactionsCount = 294L,
            showcaseOnly = true
        ),
        Story(
            id = "story_soren",
            authorId = "curator_soren",
            authorName = "Soren Lindqvist",
            authorHandle = "soren_cinema",
            caption = "Color-grading obsidian highlights in 16-bit RAW.",
            mediaKey = "img_aurelia_hero",
            highlightTitle = "Color Suite",
            visibility = "public",
            viewsCount = 5240L,
            reactionsCount = 498L,
            showcaseOnly = true
        )
    )

    val showcaseComments: Map<String, List<PostComment>> = mapOf(
        "showcase_arch_01" to listOf(
            PostComment(
                id = "sc_1",
                postId = "showcase_arch_01",
                authorId = "curator_kenji",
                authorName = "Kenji Sato",
                authorHandle = "kenji_ceramics",
                text = "The stillness of that limestone shadow line is extraordinary."
            ),
            PostComment(
                id = "sc_2",
                postId = "showcase_arch_01",
                authorId = "curator_camille",
                authorName = "Camille Laurent",
                authorHandle = "camille_atelier",
                text = "Pure architectural poise. Saving this to my winter moodboard."
            )
        ),
        "showcase_fashion_02" to listOf(
            PostComment(
                id = "sc_3",
                postId = "showcase_fashion_02",
                authorId = "curator_soren",
                authorName = "Soren Lindqvist",
                authorHandle = "soren_cinema",
                text = "The rim light separation against the alabaster wall feels sculptural."
            )
        )
    )
}
