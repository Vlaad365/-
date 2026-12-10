package com.example.data.firebase

import android.util.Log
import com.google.firebase.Firebase
import com.google.firebase.ai.GenerativeModel
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.Content
import com.google.firebase.ai.type.QuotaExceededException
import com.google.firebase.ai.type.RequestTimeoutException
import com.google.firebase.ai.type.Schema
import com.google.firebase.ai.type.ServerException
import com.google.firebase.ai.type.ThinkingLevel
import com.google.firebase.ai.type.content
import com.google.firebase.ai.type.generationConfig
import com.google.firebase.ai.type.thinkingConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withTimeout
import org.json.JSONObject

data class HealthAiRecommendation(
    val category: String,
    val title: String,
    val action: String,
    val priority: String
)

data class HealthAiReport(
    val overallScore: Int,
    val headline: String,
    val summary: String,
    val strengths: List<String>,
    val watchOuts: List<String>,
    val recommendations: List<HealthAiRecommendation>,
    val disclaimer: String
)

private const val TAG = "AiAdvisorRepo"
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

class AiAdvisorRepository {

    private val reportSchema = Schema.obj(
        properties = mapOf(
            "overallScore" to Schema.integer(description = "Wellness balance score from 0 to 100"),
            "headline" to Schema.string(description = "Short uplifting Russian summary headline"),
            "summary" to Schema.string(description = "2-3 sentence holistic analysis in Russian referencing real metrics"),
            "strengths" to Schema.array(
                items = Schema.string(),
                description = "2 to 3 positive patterns observed in the user's metrics"
            ),
            "watchOuts" to Schema.array(
                items = Schema.string(),
                description = "1 to 3 gentle areas needing attention"
            ),
            "recommendations" to Schema.array(
                items = Schema.obj(
                    properties = mapOf(
                        "category" to Schema.string(description = "Module name in Russian (Сон, Вода, Активность, Питание, Баланс, Показатели)"),
                        "title" to Schema.string(description = "Short action title in Russian"),
                        "action" to Schema.string(description = "Specific practical step for today in Russian"),
                        "priority" to Schema.enumeration(listOf("HIGH", "MEDIUM", "LOW"))
                    )
                ),
                description = "3 to 4 concrete actionable recommendations"
            ),
            "disclaimer" to Schema.string(description = "Brief reminder in Russian that recommendations are informational and not a medical diagnosis")
        )
    )

    private val systemPrompt = content {
        text(
            "Ты — внимательный и научно грамотный ИИ-аналитик персонального благополучия в приложении «Здоровье». " +
                "Отвечай исключительно на русском языке. Анализируй предоставленные реальные метрики пользователя " +
                "(активность, сон, вода, питание, лекарства, пульс/давление/вес, настроение/стресс, цикл). " +
                "Находи практические взаимосвязи между показателями. Не ставь медицинских диагнозов и при тревожных " +
                "симптомах или высоком давлении мягко рекомендуй обратиться к врачу."
        )
    }

    private fun reportConfig(level: ThinkingLevel) = generationConfig {
        responseMimeType = "application/json"
        responseSchema = reportSchema
        maxOutputTokens = 4096
        thinkingConfig = thinkingConfig {
            thinkingLevel = level
        }
    }

    private fun chatConfig(level: ThinkingLevel) = generationConfig {
        maxOutputTokens = 2048
        thinkingConfig = thinkingConfig {
            thinkingLevel = level
        }
    }

    private val primaryReportModel: GenerativeModel by lazy {
        Firebase.ai.generativeModel(
            modelName = "gemini-4-hydrogen",
            generationConfig = reportConfig(ThinkingLevel.LOW),
            systemInstruction = systemPrompt
        )
    }

    private val fallbackReportModel: GenerativeModel by lazy {
        Firebase.ai.generativeModel(
            modelName = "gemini-3.5-flash-lite",
            generationConfig = reportConfig(ThinkingLevel.MINIMAL),
            systemInstruction = systemPrompt
        )
    }

    private val primaryChatModel: GenerativeModel by lazy {
        Firebase.ai.generativeModel(
            modelName = "gemini-4-hydrogen",
            generationConfig = chatConfig(ThinkingLevel.LOW),
            systemInstruction = systemPrompt
        )
    }

    private val fallbackChatModel: GenerativeModel by lazy {
        Firebase.ai.generativeModel(
            modelName = "gemini-3.5-flash-lite",
            generationConfig = chatConfig(ThinkingLevel.MINIMAL),
            systemInstruction = systemPrompt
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
        primary: GenerativeModel,
        fallback: GenerativeModel,
        block: suspend (GenerativeModel) -> T
    ): T {
        try {
            return withTimeout(PRIMARY_TIMEOUT_MS) { block(primary) }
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
        return withTimeout(FALLBACK_TIMEOUT_MS) { block(fallback) }
    }

    suspend fun generateHealthReport(
        focusTopic: String,
        healthSnapshotPrompt: String
    ): HealthAiReport {
        val fullPrompt = "Тема анализа: $focusTopic\n\nАктуальная сводка данных пользователя:\n$healthSnapshotPrompt"
        val jsonString = runWithFallback(
            primary = primaryReportModel,
            fallback = fallbackReportModel
        ) { model ->
            val buffer = StringBuilder()
            model.generateContentStream(fullPrompt).collect { chunk ->
                val delta = chunk.text
                if (!delta.isNullOrEmpty()) {
                    buffer.append(delta)
                }
            }
            buffer.toString()
        }

        if (jsonString.isBlank()) {
            throw IllegalStateException("Модель вернула пустой ответ.")
        }

        val json = JSONObject(jsonString)
        val strengthsArr = json.optJSONArray("strengths")
        val strengths = buildList {
            if (strengthsArr != null) {
                for (i in 0 until strengthsArr.length()) {
                    add(strengthsArr.getString(i))
                }
            }
        }
        val watchOutsArr = json.optJSONArray("watchOuts")
        val watchOuts = buildList {
            if (watchOutsArr != null) {
                for (i in 0 until watchOutsArr.length()) {
                    add(watchOutsArr.getString(i))
                }
            }
        }
        val recsArr = json.optJSONArray("recommendations")
        val recs = buildList {
            if (recsArr != null) {
                for (i in 0 until recsArr.length()) {
                    val obj = recsArr.getJSONObject(i)
                    add(
                        HealthAiRecommendation(
                            category = obj.optString("category", "Здоровье"),
                            title = obj.optString("title", "Рекомендация"),
                            action = obj.optString("action", ""),
                            priority = obj.optString("priority", "MEDIUM")
                        )
                    )
                }
            }
        }

        return HealthAiReport(
            overallScore = json.optInt("overallScore", 75).coerceIn(0, 100),
            headline = json.optString("headline", "Анализ состояния здоровья"),
            summary = json.optString("summary", ""),
            strengths = strengths,
            watchOuts = watchOuts,
            recommendations = recs,
            disclaimer = json.optString(
                "disclaimer",
                "Рекомендации носят информационный характер и не заменяют консультацию врача."
            )
        )
    }

    suspend fun streamAdvisorChat(
        history: List<Content>,
        healthContext: String,
        userQuestion: String,
        onChunk: (String) -> Unit
    ): String {
        val messageWithContext = if (history.isEmpty()) {
            "Контекст моих показателей здоровья:\n$healthContext\n\nМой вопрос: $userQuestion"
        } else {
            userQuestion
        }

        return runWithFallback(
            primary = primaryChatModel,
            fallback = fallbackChatModel
        ) { model ->
            val chat = model.startChat(history = history)
            val accumulated = StringBuilder()
            chat.sendMessageStream(messageWithContext).collect { chunk ->
                val delta = chunk.text
                if (!delta.isNullOrEmpty()) {
                    accumulated.append(delta)
                    onChunk(accumulated.toString())
                }
            }
            accumulated.toString()
        }
    }
}
