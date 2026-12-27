package com.example.data.ai

import android.util.Log
import com.example.data.model.InstalledApp
import com.example.data.model.WindowGroupItem
import com.example.data.model.WindowSymbol
import com.google.firebase.Firebase
import com.google.firebase.ai.GenerativeModel
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.QuotaExceededException
import com.google.firebase.ai.type.RequestTimeoutException
import com.google.firebase.ai.type.ResponseStoppedException
import com.google.firebase.ai.type.Schema
import com.google.firebase.ai.type.ServerException
import com.google.firebase.ai.type.ThinkingLevel
import com.google.firebase.ai.type.generationConfig
import com.google.firebase.ai.type.thinkingConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withTimeout
import org.json.JSONObject
import java.net.ConnectException
import java.net.SocketTimeoutException
import java.net.UnknownHostException

data class AiSuggestedWindow(
    val id: String,
    val title: String,
    val symbol: WindowSymbol,
    val isNewWindow: Boolean,
    val existingGroupId: String?,
    val appKeys: List<String>,
    val selected: Boolean = true,
)

data class AiSortPlan(
    val summary: String,
    val windows: List<AiSuggestedWindow>,
)

sealed interface AiSortUiState {
    data object Idle : AiSortUiState
    data object Loading : AiSortUiState
    data class Ready(val plan: AiSortPlan) : AiSortUiState
    data class Error(val message: String) : AiSortUiState
}

private const val TAG = "AiSmartSort"
private const val PRIMARY_TIMEOUT_MS = 25_000L
private const val FALLBACK_TIMEOUT_MS = 35_000L

private val TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:429|503|504)\\b")
private val NON_TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:400|401|403)\\b")
private val TRANSIENT_SERVER_ERROR_PHRASES = listOf(
    "unavailable",
    "overloaded",
    "high demand",
    "resource exhausted",
    "resource_exhausted",
    "quota",
    "rate limit",
    "too many requests",
    "deadline exceeded",
)

class AiSmartSortService {

    private val responseSchema = Schema.obj(
        properties = mapOf(
            "summary" to Schema.string(
                description = "One short sentence describing how apps were organized into retro desktop windows."
            ),
            "categories" to Schema.array(
                description = "Suggested app group windows with clean concise titles.",
                items = Schema.obj(
                    properties = mapOf(
                        "title" to Schema.string(
                            description = "Short 1-2 word retro desktop window title, e.g. Social, Finance, Dev Tools, Travel, Health, Reading."
                        ),
                        "symbol" to Schema.enumeration(
                            values = WindowSymbol.entries.map { it.key },
                            description = "Best matching pixel emblem key for the window."
                        ),
                        "appIds" to Schema.array(
                            items = Schema.integer(),
                            description = "Exact numeric app IDs from the input list assigned to this window."
                        ),
                    ),
                ),
            ),
        ),
    )

    private fun buildConfig(level: ThinkingLevel) = generationConfig {
        responseMimeType = "application/json"
        responseSchema = this@AiSmartSortService.responseSchema
        maxOutputTokens = 8192
        thinkingConfig = thinkingConfig {
            thinkingLevel = level
        }
    }

    private val primaryModel by lazy {
        // gemini-4-hydrogen requires LOW (rejects MINIMAL with HTTP 400).
        Firebase.ai.generativeModel(
            modelName = "gemini-4-hydrogen",
            generationConfig = buildConfig(ThinkingLevel.LOW),
        )
    }

    private val fallbackModel by lazy {
        Firebase.ai.generativeModel(
            modelName = "gemini-3.5-flash-lite",
            generationConfig = buildConfig(ThinkingLevel.MINIMAL),
        )
    }

    private fun isTransientAiFailure(e: Exception): Boolean {
        if (e is RequestTimeoutException || e is QuotaExceededException) {
            return true
        }
        if (e is ServerException) {
            val message = e.message.orEmpty().lowercase()
            if ("app check" in message || NON_TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(message)) {
                return false
            }
            return TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(message) ||
                TRANSIENT_SERVER_ERROR_PHRASES.any { phrase -> phrase in message }
        }
        return false
    }

    private suspend fun <T> runWithFallback(
        block: suspend (GenerativeModel) -> T,
    ): T {
        try {
            return withTimeout(PRIMARY_TIMEOUT_MS) { block(primaryModel) }
        } catch (e: TimeoutCancellationException) {
            currentCoroutineContext().ensureActive()
            Log.w(TAG, "Primary model timed out after ${PRIMARY_TIMEOUT_MS}ms; falling back", e)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (!isTransientAiFailure(e)) {
                throw e
            }
            Log.w(TAG, "Primary model hit transient error; falling back", e)
        }
        return withTimeout(FALLBACK_TIMEOUT_MS) { block(fallbackModel) }
    }

    suspend fun suggestCategories(
        apps: List<InstalledApp>,
        existingGroups: List<WindowGroupItem>,
    ): AiSortPlan {
        if (apps.isEmpty()) {
            return AiSortPlan("No installed apps found to organize.", emptyList())
        }

        val existingByTitle = existingGroups.associateBy { it.title.trim().lowercase() }
        val existingTitlesList = existingGroups.joinToString(", ") { it.title }
        // Compact numeric IDs shrink JSON output ~8-10x on phones with 100-300+ apps.
        val appLines = apps.mapIndexed { index, app ->
            "$index|${app.label}|${app.packageName}"
        }.joinToString("\n")

        val prompt = """
            You are organizing Android apps into Windows 3.1 Program Manager group windows.
            Existing windows: [$existingTitlesList]

            Apps (id|Label|Package):
            $appLines

            Rules:
            - Group every app into the single best category window using real-world knowledge of what each app does.
            - Reuse an existing window title verbatim when it fits well; create crisp new 1-2 word category window titles (for example: Social, Finance, Shopping, Reading, Health, Dev Tools, Photo, Travel, Food, Notes) when apps deserve clearer groups.
            - Aim for clean, useful windows (prefer 5 to 12 balanced windows total).
            - Use exact numeric id values from the left column in appIds. Never invent IDs.
            - Place each numeric id in at most one category.
            - Do NOT include vague bucket names like "Other" or "Misc".
        """.trimIndent()

        val rawJson = runWithFallback { model ->
            val buffer = StringBuilder()
            model.generateContentStream(prompt).collect { chunk ->
                val text = chunk.text
                if (!text.isNullOrEmpty()) {
                    buffer.append(text)
                }
            }
            buffer.toString()
        }

        if (rawJson.isBlank()) {
            throw IllegalStateException("AI returned an empty categorization response.")
        }

        return parsePlan(rawJson, apps, existingByTitle)
    }

    private fun parsePlan(
        rawJson: String,
        apps: List<InstalledApp>,
        existingByTitle: Map<String, WindowGroupItem>,
    ): AiSortPlan {
        val root = JSONObject(rawJson)
        val summary = root.optString("summary", "Suggested smart window organization.").trim()
        val categories = root.optJSONArray("categories")
            ?: throw IllegalStateException("AI response did not contain a categories list.")

        val assignedIndices = HashSet<Int>()
        val windows = ArrayList<AiSuggestedWindow>(categories.length())

        for (i in 0 until categories.length()) {
            val obj = categories.optJSONObject(i) ?: continue
            val rawTitle = obj.optString("title").trim().take(24)
            if (rawTitle.isEmpty()) continue
            val symbol = WindowSymbol.fromKey(obj.optString("symbol").trim().lowercase())
            val idsJson = obj.optJSONArray("appIds") ?: continue
            val cleanKeys = ArrayList<String>(idsJson.length())
            for (j in 0 until idsJson.length()) {
                val appId = idsJson.optInt(j, -1)
                if (appId in apps.indices && assignedIndices.add(appId)) {
                    cleanKeys.add(apps[appId].componentKey)
                }
            }
            if (cleanKeys.isEmpty()) continue

            val existing = existingByTitle[rawTitle.lowercase()]
            windows.add(
                AiSuggestedWindow(
                    id = existing?.id ?: "ai_new_${i}_${rawTitle.lowercase().replace(Regex("[^a-z0-9]"), "_")}",
                    title = existing?.title ?: rawTitle,
                    symbol = existing?.symbol ?: symbol,
                    isNewWindow = existing == null,
                    existingGroupId = existing?.id,
                    appKeys = cleanKeys,
                    selected = true,
                )
            )
        }

        if (windows.isEmpty()) {
            throw IllegalStateException("AI returned no valid app groups. Please try again.")
        }

        return AiSortPlan(
            summary = summary.ifEmpty { "Suggested ${windows.size} category windows." },
            windows = windows,
        )
    }

    companion object {
        /**
         * Unwraps opaque Firebase AI messages (e.g. UnknownException: "Something unexpected happened.")
         * to show the real underlying reason clearly in the UI.
         */
        fun formatError(e: Exception): String {
            val chain = generateSequence<Throwable>(e) { it.cause }.take(6).toList()
            val combinedText = chain
                .mapNotNull { t -> t.message?.takeIf { it.isNotBlank() }?.let { "${t.javaClass.simpleName}: $it" } }
                .joinToString(" | ")
            val lower = combinedText.lowercase()

            return when {
                chain.any { it is UnknownHostException || it is ConnectException } ->
                    "No internet connection. Connect to Wi-Fi or mobile data and tap Retry."

                chain.any { it is SocketTimeoutException } ->
                    "Connection timed out while contacting Gemini. Check your network and tap Retry."

                e is ResponseStoppedException ->
                    "AI stopped early (${e.localizedMessage ?: "output limit reached"}). Tap Retry."

                "app check" in lower || "appcheck" in lower || "attestation" in lower || "403" in lower ->
                    "App Check / permission error (403).\n${appCheckDiagnosticHint()}\n\nDetail: ${combinedText.take(220)}"

                "429" in lower || "quota" in lower || "resource_exhausted" in lower ->
                    "AI quota reached temporarily. Wait a moment and tap Retry."

                "503" in lower || "overloaded" in lower || "high demand" in lower ->
                    "Gemini is temporarily busy (503). Tap Retry in a moment."

                else -> {
                    val cause = e.cause
                    val raw = e.localizedMessage?.trim().orEmpty()
                    if (raw.isEmpty() || raw.equals("Something unexpected happened.", ignoreCase = true)) {
                        if (cause != null) {
                            val detail = cause.message?.takeIf { it.isNotBlank() } ?: cause.javaClass.simpleName
                            "Gemini call failed (${cause.javaClass.simpleName}): $detail"
                        } else {
                            "Gemini call failed (${e.javaClass.simpleName}). Check connection and tap Retry."
                        }
                    } else {
                        raw
                    }
                }
            }
        }
    }
}
