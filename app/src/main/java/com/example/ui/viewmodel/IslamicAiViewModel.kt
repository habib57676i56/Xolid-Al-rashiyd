package com.example.ui.viewmodel

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.model.SermonDraft
import com.example.data.model.SermonType
import com.example.data.repository.IslamicAiRepository
import com.example.data.repository.IslamicAiTask
import com.example.data.repository.KhutabRepository
import com.example.data.repository.StructuredKhutbahResult
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

private const val TAG = "IslamicAiVM"

sealed interface AiGenerationState {
    data object Idle : AiGenerationState
    data object Loading : AiGenerationState
    data class Streaming(val text: String) : AiGenerationState
    data class Success(val text: String) : AiGenerationState
    data class StructuredSuccess(val khutbah: StructuredKhutbahResult) : AiGenerationState
    data class Error(val message: String) : AiGenerationState
}

class IslamicAiViewModel(
    private val aiRepository: IslamicAiRepository,
    private val khutabRepository: KhutabRepository
) : ViewModel() {

    private val _selectedTask = MutableStateFlow(IslamicAiTask.FRIDAY_KHUTBAH_DRAFT)
    val selectedTask: StateFlow<IslamicAiTask> = _selectedTask.asStateFlow()

    private val _selectedDialect = MutableStateFlow("Modern Standard Arabic (Fusha)")
    val selectedDialect: StateFlow<String> = _selectedDialect.asStateFlow()

    private val _inputText = MutableStateFlow("")
    val inputText: StateFlow<String> = _inputText.asStateFlow()

    private val _sourceAttribution = MutableStateFlow("")
    val sourceAttribution: StateFlow<String> = _sourceAttribution.asStateFlow()

    private val _aiState = MutableStateFlow<AiGenerationState>(AiGenerationState.Idle)
    val aiState: StateFlow<AiGenerationState> = _aiState.asStateFlow()

    private val _savedMessage = MutableStateFlow<String?>(null)
    val savedMessage: StateFlow<String?> = _savedMessage.asStateFlow()

    val supportedDialects = listOf(
        "Modern Standard Arabic (Fusha)",
        "English",
        "Bilingual (Arabic + English)",
        "Gulf Arabic (خليجي)",
        "Egyptian Arabic (مصري)",
        "Levantine Arabic (شامي)",
        "Maghrebi Arabic (مغربي)"
    )

    fun selectTask(task: IslamicAiTask) {
        _selectedTask.value = task
    }

    fun selectDialect(dialect: String) {
        _selectedDialect.value = dialect
    }

    fun updateInput(text: String, attribution: String = _sourceAttribution.value) {
        _inputText.value = text
        _sourceAttribution.value = attribution
    }

    fun clearSavedMessage() {
        _savedMessage.value = null
    }

    fun runTask() {
        val input = _inputText.value.trim()
        if (input.isBlank()) {
            _aiState.value = AiGenerationState.Error("Please enter a topic, lecture transcript, or notes first.")
            return
        }
        val task = _selectedTask.value
        val dialect = _selectedDialect.value
        val attribution = _sourceAttribution.value

        if (task == IslamicAiTask.FRIDAY_KHUTBAH_DRAFT) {
            generateStructuredFridayKhutbah(input, dialect)
            return
        }

        viewModelScope.launch {
            _aiState.value = AiGenerationState.Loading
            try {
                var finalOutput = ""
                aiRepository.streamTaskResponse(task, input, dialect, attribution).collect { partial ->
                    finalOutput = partial
                    _aiState.value = AiGenerationState.Streaming(partial)
                }
                if (finalOutput.isNotBlank()) {
                    _aiState.value = AiGenerationState.Success(finalOutput)
                } else {
                    _aiState.value = AiGenerationState.Error("AI returned an empty response.")
                }
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "AI generation timed out", e)
                _aiState.value = AiGenerationState.Error("Generation timed out. Please try again.")
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "AI generation failed", e)
                _aiState.value = AiGenerationState.Error(formatAiError(e, "Failed to generate Islamic AI output."))
            }
        }
    }

    private fun generateStructuredFridayKhutbah(topic: String, dialect: String) {
        viewModelScope.launch {
            _aiState.value = AiGenerationState.Loading
            try {
                val result = aiRepository.generateStructuredKhutbah(topic, dialect, 20)
                _aiState.value = AiGenerationState.StructuredSuccess(result)
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "Structured khutbah timed out", e)
                _aiState.value = AiGenerationState.Error("Generation timed out. Please try again.")
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Structured khutbah failed", e)
                _aiState.value = AiGenerationState.Error(formatAiError(e, "Failed to generate Friday Khutbah draft."))
            }
        }
    }

    private fun formatAiError(e: Exception, fallback: String): String {
        val raw = e.localizedMessage?.takeIf { it.isNotBlank() } ?: e.message ?: fallback
        val lower = raw.lowercase()
        return if ("app check" in lower || "attest" in lower || "403" in lower || "recaptcha" in lower || "token" in lower) {
            "تعذر التحقق من الأمان (App Check Token).\n" +
                "تأكد من تحديث خدمات Google Play والاتصال بالإنترنت، أو ثبّت أحدث نسخة من التطبيق.\n\n" +
                "Details: $raw"
        } else {
            raw
        }
    }

    fun saveStructuredKhutbahToArchive(result: StructuredKhutbahResult) {
        viewModelScope.launch {
            val draft = SermonDraft(
                title = result.title,
                sermonType = SermonType.FRIDAY_KHUTBAH.name,
                language = if (_selectedDialect.value.contains("English")) "en" else "ar",
                firstPart = result.firstPart,
                secondPart = result.secondPart,
                quranReferences = result.quranReferences,
                hadithReferences = result.hadithReferences,
                aiGenerated = true,
                verificationStatus = "DRAFT",
                estimatedMinutes = 20L
            )
            khutabRepository.saveSermon(draft)
                .onSuccess { _savedMessage.value = "Draft saved to Khateeb Sermon Archive." }
                .onFailure { _savedMessage.value = it.localizedMessage ?: "Failed to save draft." }
        }
    }

    fun saveTextResultAsPostPrayer(title: String, body: String) {
        viewModelScope.launch {
            val draft = SermonDraft(
                title = title.ifBlank { "AI Post-Prayer Draft" },
                sermonType = SermonType.POST_PRAYER.name,
                language = if (_selectedDialect.value.contains("English")) "en" else "ar",
                firstPart = body,
                secondPart = "",
                aiGenerated = true,
                verificationStatus = "DRAFT",
                estimatedMinutes = 5L
            )
            khutabRepository.saveSermon(draft)
                .onSuccess { _savedMessage.value = "Saved to Khateeb Archive as Draft." }
                .onFailure { _savedMessage.value = it.localizedMessage ?: "Failed to save draft." }
        }
    }
}
