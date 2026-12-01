package com.example.data

import android.util.Log
import com.google.firebase.Firebase
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.Schema
import com.google.firebase.ai.type.generationConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.withTimeout
import org.json.JSONObject

data class AiCaptionResult(
    val refinedCaption: String,
    val category: String,
    val hashtags: List<String>,
    val editorialHook: String
)

data class AiModerationResult(
    val approved: Boolean,
    val category: String,
    val safetyNote: String
)

class AureliaAiService {

    private val studioSchema = Schema.obj(
        properties = mapOf(
            "refinedCaption" to Schema.string(description = "Refined luxury editorial social caption under 280 characters"),
            "category" to Schema.enumeration(
                values = listOf("Architecture", "Fashion", "Atelier", "Cinema", "Design"),
                description = "Best matching editorial category"
            ),
            "hashtags" to Schema.array(
                items = Schema.string(),
                description = "4 to 6 refined hashtags starting with #"
            ),
            "editorialHook" to Schema.string(description = "One-line visual curation note or story prompt")
        )
    )

    private val moderationSchema = Schema.obj(
        properties = mapOf(
            "approved" to Schema.boolean(description = "True if respectful, authentic, and free of spam or abuse"),
            "category" to Schema.enumeration(
                values = listOf("Architecture", "Fashion", "Atelier", "Cinema", "Design"),
                description = "Classified editorial category"
            ),
            "safetyNote" to Schema.string(description = "Brief transparent trust & safety assessment")
        )
    )

    private val studioModel by lazy {
        Firebase.ai.generativeModel(
            modelName = "gemini-3.8-flash",
            generationConfig = generationConfig {
                responseMimeType = "application/json"
                responseSchema = studioSchema
            }
        )
    }

    private val moderationModel by lazy {
        Firebase.ai.generativeModel(
            modelName = "gemini-3.8-flash",
            generationConfig = generationConfig {
                responseMimeType = "application/json"
                responseSchema = moderationSchema
            }
        )
    }

    private val conciergeModel by lazy {
        Firebase.ai.generativeModel("gemini-3.8-flash")
    }

    suspend fun generateStudioSuggestion(
        topicOrDraft: String,
        mediaType: String,
        location: String
    ): Result<AiCaptionResult> {
        return try {
            val prompt = buildString {
                append("You are the editorial voice director for Aurelia, a luxury minimalist social platform for architecture, fashion, cinema, and design.\n")
                append("Transform the user's draft or topic into an elevated, unhurried, authentic editorial caption (avoid cliches or hype emojis).\n")
                append("Media format: $mediaType\n")
                if (location.isNotBlank()) append("Location: $location\n")
                append("User draft/topic: ${topicOrDraft.ifBlank { "Evening light study in a quiet architectural gallery" }}")
            }

            val response = withTimeout(60_000L) {
                studioModel.generateContent(prompt)
            }
            val raw = response.text ?: throw IllegalStateException("AI returned an empty response.")
            val json = JSONObject(raw)
            val tagsArray = json.getJSONArray("hashtags")
            val tags = (0 until tagsArray.length())
                .map { tagsArray.getString(it).trim() }
                .filter { it.isNotBlank() }
                .take(8)
                .map { if (it.startsWith("#")) it else "#$it" }

            Result.success(
                AiCaptionResult(
                    refinedCaption = json.getString("refinedCaption"),
                    category = json.getString("category"),
                    hashtags = tags,
                    editorialHook = json.optString("editorialHook", "")
                )
            )
        } catch (e: TimeoutCancellationException) {
            Log.e(TAG, "AI studio suggestion timed out", e)
            Result.failure(IllegalStateException("AI Studio timed out after 60 seconds. Please try again."))
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "AI studio suggestion failed", e)
            Result.failure(e)
        }
    }

    suspend fun evaluateSafetyAndCategory(caption: String): Result<AiModerationResult> {
        return try {
            val prompt = """
                Evaluate this social media post caption for Aurelia's Trust & Safety standards.
                Flag spam, harassment, hate speech, deceptive links, or unsafe content (approved = false).
                Otherwise set approved = true, pick the best editorial category, and provide a concise one-sentence transparency note.
                Caption: "$caption"
            """.trimIndent()

            val response = withTimeout(45_000L) {
                moderationModel.generateContent(prompt)
            }
            val raw = response.text ?: throw IllegalStateException("AI moderation returned an empty response.")
            val json = JSONObject(raw)
            Result.success(
                AiModerationResult(
                    approved = json.getBoolean("approved"),
                    category = json.getString("category"),
                    safetyNote = json.getString("safetyNote")
                )
            )
        } catch (e: TimeoutCancellationException) {
            Log.e(TAG, "AI moderation timed out", e)
            Result.failure(IllegalStateException("Safety check timed out. Please try again."))
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "AI moderation failed", e)
            Result.failure(e)
        }
    }

    fun streamDiscoveryBrief(
        interestQuery: String,
        selectedCategory: String
    ): Flow<String> = flow {
        val prompt = buildString {
            append("You are Aurelia Concierge, a refined editorial discovery guide.\n")
            append("Write a concise 3-bullet personalized discovery brief (max 90 words total) recommending visual themes, creator disciplines, and curatorial angles.\n")
            append("Focus category: $selectedCategory.\n")
            if (interestQuery.isNotBlank()) append("User search intent: $interestQuery.\n")
            append("Keep tone calm, editorial, and free of markdown headers.")
        }

        val accumulated = StringBuilder()
        withTimeout(60_000L) {
            conciergeModel.generateContentStream(prompt).collect { chunk ->
                val text = chunk.text.orEmpty()
                if (text.isNotEmpty()) {
                    accumulated.append(text)
                    emit(accumulated.toString())
                }
            }
        }
        if (accumulated.isBlank()) {
            throw IllegalStateException("Aurelia Concierge returned an empty brief.")
        }
    }

    private companion object {
        const val TAG = "AureliaAiService"
    }
}
