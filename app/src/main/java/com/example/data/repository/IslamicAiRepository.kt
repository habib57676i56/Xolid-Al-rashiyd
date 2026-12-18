package com.example.data.repository

import android.util.Log
import com.google.firebase.Firebase
import com.google.firebase.ai.GenerativeModel
import com.google.firebase.ai.ai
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
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.withTimeout
import org.json.JSONObject

private const val TAG = "IslamicAiRepo"
private const val PRIMARY_MODEL = "gemini-4-hydrogen"
private const val FALLBACK_MODEL = "gemini-3.5-flash-lite"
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

enum class IslamicAiTask(val titleEn: String, val titleAr: String) {
    SUMMARIZE_LECTURE("Summarize Lecture", "تلخيص المحاضرة"),
    TRANSCRIBE_ARABIC("Transcribe Recording to Arabic", "تفريغ التسجيل إلى نص عربي"),
    EXTRACT_LESSONS("Extract Key Lessons", "استخراج الفوائد والدروس"),
    FRIDAY_KHUTBAH_DRAFT("Prepare Friday Khutbah Draft", "إعداد مسودة خطبة جمعة"),
    POST_PRAYER_SERMON("Post-Prayer Short Sermon", "موعظة قصيرة بعد الصلاة"),
    EXTRACT_REFERENCES("Extract Quran & Hadith References", "استخراج الآيات والأحاديث"),
    SUGGEST_TOPICS("Suggest Sermon Topics", "اقتراح موضوعات للخطب"),
    EDUCATIONAL_QUESTIONS("Generate Educational Questions", "توليد أسئلة تعليمية"),
    TELEGRAM_POST("Create Telegram Post", "صياغة منشور تيليجرام"),
    SHORT_REMINDER("Convert to Short Reminder", "تحويل إلى تذكرة قصيرة")
}

data class StructuredKhutbahResult(
    val title: String,
    val firstPart: String,
    val secondPart: String,
    val quranReferences: List<String>,
    val hadithReferences: List<String>,
    val verificationWarning: String
)

class IslamicAiRepository {

    private val systemGuidance = content("system") {
        text(
            """
            You are an expert Islamic scholarly assistant helping Imams, Khateebs, and students of knowledge.
            CRITICAL ACCURACY & ETHICS RULES:
            1. NEVER fabricate Quranic verses, Surah names/ayah numbers, Hadith texts, or Hadith gradings.
            2. If you are not 100% certain of an exact verse number or Hadith grading/chain, explicitly state "[Needs Verification against Mushaf / Authentic Hadith Collection]".
            3. Do NOT issue binding religious verdicts (fatwa). Frame suggestions clearly as "AI-Assisted Draft for Khateeb Review".
            4. Clearly separate any direct Quran/Hadith quotations or original scholar quotes from AI-generated commentary.
            5. Respect the user's selected language or Arabic dialect (Modern Standard Arabic Fusha, Gulf, Egyptian, Levantine, Maghrebi, or English).
            """.trimIndent()
        )
    }

    private fun createTextModel(modelName: String, level: ThinkingLevel): GenerativeModel =
        Firebase.ai.generativeModel(
            modelName = modelName,
            systemInstruction = systemGuidance,
            generationConfig = generationConfig {
                thinkingConfig = thinkingConfig {
                    thinkingLevel = level
                }
            }
        )

    private val khutbahSchema = Schema.obj(
        properties = mapOf(
            "title" to Schema.string("Sermon title"),
            "firstPart" to Schema.string("First part of the Friday khutbah with praise, Quranic/Hadith anchors, and exhortation"),
            "secondPart" to Schema.string("Second part of the Friday khutbah with closing admonitions and Dua"),
            "quranReferences" to Schema.array(Schema.string(), "List of referenced Surah and Ayah citations marked with verification note"),
            "hadithReferences" to Schema.array(Schema.string(), "List of referenced Hadith sources and grading only when well-known and authentic"),
            "verificationWarning" to Schema.string("Explicit reminder to verify references before delivering")
        )
    )

    private fun createKhutbahJsonModel(modelName: String, level: ThinkingLevel): GenerativeModel =
        Firebase.ai.generativeModel(
            modelName = modelName,
            systemInstruction = systemGuidance,
            generationConfig = generationConfig {
                responseMimeType = "application/json"
                responseSchema = khutbahSchema
                maxOutputTokens = 8192
                thinkingConfig = thinkingConfig {
                    thinkingLevel = level
                }
            }
        )

    private val primaryTextModel by lazy { createTextModel(PRIMARY_MODEL, ThinkingLevel.LOW) }
    private val fallbackTextModel by lazy { createTextModel(FALLBACK_MODEL, ThinkingLevel.MINIMAL) }
    private val primaryJsonModel by lazy { createKhutbahJsonModel(PRIMARY_MODEL, ThinkingLevel.LOW) }
    private val fallbackJsonModel by lazy { createKhutbahJsonModel(FALLBACK_MODEL, ThinkingLevel.MINIMAL) }

    private fun isTransientAiFailure(e: Exception): Boolean {
        if (e is RequestTimeoutException || e is QuotaExceededException) return true
        if (e is ServerException) {
            val message = e.message.orEmpty().lowercase()
            if ("app check" in message || NON_TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(message)) {
                return false
            }
            return TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(message) ||
                TRANSIENT_SERVER_ERROR_PHRASES.any { it in message }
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
            if (!isTransientAiFailure(e)) throw e
            Log.w(TAG, "Primary model hit transient error; falling back", e)
        }
        return withTimeout(FALLBACK_TIMEOUT_MS) { block(fallback) }
    }

    fun streamTaskResponse(
        task: IslamicAiTask,
        inputText: String,
        targetLanguageOrDialect: String,
        sourceAttribution: String = ""
    ): Flow<String> = flow {
        val prompt = buildPromptForTask(task, inputText, targetLanguageOrDialect, sourceAttribution)
        val fullBuffer = StringBuilder()
        var emittedAnything = false
        try {
            withTimeout(PRIMARY_TIMEOUT_MS) {
                primaryTextModel.generateContentStream(prompt).collect { chunk ->
                    val delta = chunk.text
                    if (!delta.isNullOrEmpty()) {
                        emittedAnything = true
                        fullBuffer.append(delta)
                        emit(fullBuffer.toString())
                    }
                }
            }
            if (!emittedAnything) error("Primary model emitted no text")
        } catch (e: TimeoutCancellationException) {
            currentCoroutineContext().ensureActive()
            if (emittedAnything) throw e
            Log.w(TAG, "Streaming timed out on primary; falling back", e)
            emitFallbackStream(prompt) { emit(it) }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (emittedAnything || !isTransientAiFailure(e)) throw e
            Log.w(TAG, "Streaming failed transiently on primary; falling back", e)
            emitFallbackStream(prompt) { emit(it) }
        }
    }

    private suspend fun emitFallbackStream(prompt: String, onUpdate: suspend (String) -> Unit) {
        val buffer = StringBuilder()
        withTimeout(FALLBACK_TIMEOUT_MS) {
            fallbackTextModel.generateContentStream(prompt).collect { chunk ->
                val delta = chunk.text
                if (!delta.isNullOrEmpty()) {
                    buffer.append(delta)
                    onUpdate(buffer.toString())
                }
            }
        }
    }

    suspend fun generateStructuredKhutbah(
        topic: String,
        languageOrDialect: String,
        durationMinutes: Int
    ): StructuredKhutbahResult {
        val prompt = """
            Prepare a structured two-part Friday Khutbah draft on the topic: "$topic".
            Target language/style: $languageOrDialect.
            Target delivery duration: approximately $durationMinutes minutes.
            Include verified Surah/Ayah references only when certain (otherwise mark [Verify Ayah]), and Hadith references with grading only when authentically established in Sahih al-Bukhari, Sahih Muslim, or well-known authenticated collections.
        """.trimIndent()

        val jsonString = runWithFallback(primaryJsonModel, fallbackJsonModel) { model ->
            val buffer = StringBuilder()
            model.generateContentStream(prompt).collect { chunk ->
                buffer.append(chunk.text.orEmpty())
            }
            buffer.toString()
        }
        val json = JSONObject(jsonString)
        val quranArr = json.optJSONArray("quranReferences")
        val hadithArr = json.optJSONArray("hadithReferences")
        val quranList = if (quranArr != null) (0 until quranArr.length()).map { quranArr.getString(it) } else emptyList()
        val hadithList = if (hadithArr != null) (0 until hadithArr.length()).map { hadithArr.getString(it) } else emptyList()

        return StructuredKhutbahResult(
            title = json.optString("title", topic),
            firstPart = json.optString("firstPart", ""),
            secondPart = json.optString("secondPart", ""),
            quranReferences = quranList,
            hadithReferences = hadithList,
            verificationWarning = json.optString(
                "verificationWarning",
                "AI-Assisted Draft: Verify all Quranic verses and Hadith gradings before delivery."
            )
        )
    }

    suspend fun transcribeAudioToArabic(audioBytes: ByteArray, mimeType: String = "audio/mp4"): String {
        require(audioBytes.isNotEmpty()) { "Audio recording is empty." }
        require(audioBytes.size <= 18 * 1024 * 1024) { "Audio exceeds 18MB inline payload limit." }
        val inputContent = content {
            inlineData(audioBytes, mimeType)
            text(
                """
                Transcribe this Islamic lecture or khutbah recording accurately into clear Arabic text (with proper punctuation and Quranic/Hadith quotation formatting where spoken).
                Do not invent words not spoken in the recording. If any segment is unclear, mark [غير واضح].
                Label the output clearly as an AI transcription requiring human review.
                """.trimIndent()
            )
        }
        return runWithFallback(primaryTextModel, fallbackTextModel) { model ->
            val buffer = StringBuilder()
            model.generateContentStream(inputContent).collect { chunk ->
                buffer.append(chunk.text.orEmpty())
            }
            buffer.toString()
        }
    }

    private fun buildPromptForTask(
        task: IslamicAiTask,
        input: String,
        dialect: String,
        sourceAttribution: String
    ): String {
        val attributionNote = if (sourceAttribution.isNotBlank()) {
            "Original source attribution: $sourceAttribution\n"
        } else ""
        return when (task) {
            IslamicAiTask.SUMMARIZE_LECTURE ->
                "${attributionNote}Summarize the following lecture clearly in $dialect. Separate [Original Scholar Quote/Topic] from [AI-Generated Summary].\n\nContent:\n$input"
            IslamicAiTask.TRANSCRIBE_ARABIC ->
                "${attributionNote}Clean, structure, and format the following transcript into eloquent Arabic (Fusha) while preserving original meaning without adding fabricated quotes:\n\n$input"
            IslamicAiTask.EXTRACT_LESSONS ->
                "${attributionNote}Extract actionable spiritual and practical lessons (فوائد مستنبطة) in $dialect from:\n\n$input"
            IslamicAiTask.FRIDAY_KHUTBAH_DRAFT ->
                "Draft a complete two-part Friday Khutbah (الخطبة الأولى والخطبة الثانية) in $dialect on: $input. Include opening praise, well-verified Quran/Hadith anchors (mark any uncertain reference as [Needs Verification]), and closing Dua."
            IslamicAiTask.POST_PRAYER_SERMON ->
                "Write a concise 3-to-5-minute post-prayer reminder (كلمة بعد الصلاة) in $dialect on: $input. Keep it heartfelt, practical, and grounded."
            IslamicAiTask.EXTRACT_REFERENCES ->
                "Identify all Quranic verses and Hadith references mentioned or relevant to the text below in $dialect. For every reference, explicitly provide its verified status or mark [Verify Exact Reference & Grading]. Never invent Hadith numbers.\n\nText:\n$input"
            IslamicAiTask.SUGGEST_TOPICS ->
                "Suggest 8 timely, spiritually uplifting Friday Khutbah and lesson topics in $dialect tailored to: $input. Include key objectives and verified thematic anchors for each."
            IslamicAiTask.EDUCATIONAL_QUESTIONS ->
                "Generate thoughtful educational study questions & answers (with reflection prompts for circles of knowledge) in $dialect based on:\n\n$input"
            IslamicAiTask.TELEGRAM_POST ->
                "Format the following sermon or lecture notes into an engaging, well-structured Telegram channel post in $dialect with clean bullet points, a verified reminder, and source attribution ($sourceAttribution):\n\n$input"
            IslamicAiTask.SHORT_REMINDER ->
                "Distill the following lecture into a concise, powerful 90-second reminder / khutbah takeaway in $dialect:\n\n$input"
        }
    }
}
