package com.example.ui.viewmodel

import android.content.Context
import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.model.PreachingPlanItem
import com.example.data.model.SermonDraft
import com.example.data.model.SermonType
import com.example.data.repository.IslamicAiRepository
import com.example.data.repository.KhutabRepository
import com.example.tools.AudioRecorderHelper
import com.example.tools.SermonExportHelper
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import java.io.File

private const val TAG = "KhateebStudioVM"

class KhateebStudioViewModel(
    private val repository: KhutabRepository,
    private val aiRepository: IslamicAiRepository,
    private val currentUserId: String
) : ViewModel() {

    val sermonsState: StateFlow<UiState<List<SermonDraft>>> = repository.observeSermons(currentUserId)
        .map<List<SermonDraft>, UiState<List<SermonDraft>>> { UiState.Success(it) }
        .catch { error ->
            val fe = generateSequence(error) { it.cause }.filterIsInstance<FirebaseFirestoreException>().firstOrNull()
            if (fe == null && error is CancellationException) throw error
            emit(UiState.Error((fe ?: error).message ?: "Failed to load sermon archive"))
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), UiState.Loading)

    val preachingPlan: StateFlow<List<PreachingPlanItem>> = repository.observePreachingPlan(currentUserId)
        .catch { error ->
            val fe = generateSequence(error) { it.cause }.filterIsInstance<FirebaseFirestoreException>().firstOrNull()
            if (fe == null && error is CancellationException) throw error
            emit(emptyList())
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    // Editor state
    private val _editingSermon = MutableStateFlow(
        SermonDraft(
            title = "",
            sermonType = SermonType.FRIDAY_KHUTBAH.name,
            language = "ar",
            estimatedMinutes = 20L
        )
    )
    val editingSermon: StateFlow<SermonDraft> = _editingSermon.asStateFlow()

    // Timer state
    private val _timerRunning = MutableStateFlow(false)
    val timerRunning: StateFlow<Boolean> = _timerRunning.asStateFlow()

    private val _elapsedSeconds = MutableStateFlow(0L)
    val elapsedSeconds: StateFlow<Long> = _elapsedSeconds.asStateFlow()

    private var timerJob: Job? = null

    // Teleprompter state
    private val _autoScrollActive = MutableStateFlow(false)
    val autoScrollActive: StateFlow<Boolean> = _autoScrollActive.asStateFlow()

    // Audio Recording & Transcription
    private var recorderHelper: AudioRecorderHelper? = null
    private val _isRecording = MutableStateFlow(false)
    val isRecording: StateFlow<Boolean> = _isRecording.asStateFlow()

    private val _isTranscribing = MutableStateFlow(false)
    val isTranscribing: StateFlow<Boolean> = _isTranscribing.asStateFlow()

    private val _lastRecordedFile = MutableStateFlow<File?>(null)
    val lastRecordedFile: StateFlow<File?> = _lastRecordedFile.asStateFlow()

    private val _statusMessage = MutableStateFlow<String?>(null)
    val statusMessage: StateFlow<String?> = _statusMessage.asStateFlow()

    fun updateEditingSermon(transform: (SermonDraft) -> SermonDraft) {
        _editingSermon.value = transform(_editingSermon.value)
    }

    fun loadSermonForEditing(draft: SermonDraft) {
        _editingSermon.value = draft
    }

    fun resetNewSermon(type: SermonType = SermonType.FRIDAY_KHUTBAH) {
        _editingSermon.value = SermonDraft(
            title = "",
            sermonType = type.name,
            language = "ar",
            estimatedMinutes = if (type == SermonType.POST_PRAYER) 5L else 20L
        )
    }

    fun saveCurrentSermon() {
        val draft = _editingSermon.value
        if (draft.title.isBlank()) {
            _statusMessage.value = "Please enter a sermon title first."
            return
        }
        viewModelScope.launch {
            repository.saveSermon(draft)
                .onSuccess { newId ->
                    _editingSermon.value = draft.copy(id = newId)
                    _statusMessage.value = "Sermon saved to your personal archive."
                }
                .onFailure {
                    _statusMessage.value = it.localizedMessage ?: "Failed to save sermon."
                }
        }
    }

    fun deleteSermon(id: String) {
        viewModelScope.launch {
            repository.deleteSermon(id)
                .onSuccess { _statusMessage.value = "Sermon removed from archive." }
        }
    }

    fun toggleTimer() {
        if (_timerRunning.value) {
            timerJob?.cancel()
            _timerRunning.value = false
        } else {
            _timerRunning.value = true
            timerJob = viewModelScope.launch {
                while (isActive) {
                    delay(1000L)
                    _elapsedSeconds.value += 1L
                }
            }
        }
    }

    fun resetTimer() {
        timerJob?.cancel()
        _timerRunning.value = false
        _elapsedSeconds.value = 0L
    }

    fun toggleAutoScroll() {
        _autoScrollActive.value = !_autoScrollActive.value
    }

    fun savePreachingPlanItem(item: PreachingPlanItem) {
        viewModelScope.launch {
            repository.savePreachingPlan(item)
                .onSuccess { _statusMessage.value = "Weekly plan updated." }
                .onFailure { _statusMessage.value = it.localizedMessage ?: "Could not save plan." }
        }
    }

    fun deletePreachingPlanItem(id: String) {
        viewModelScope.launch {
            repository.deletePreachingPlan(id)
        }
    }

    fun startRecording(context: Context) {
        val helper = recorderHelper ?: AudioRecorderHelper(context.applicationContext).also { recorderHelper = it }
        helper.startRecording()
            .onSuccess { file ->
                _lastRecordedFile.value = file
                _isRecording.value = true
                _statusMessage.value = "Recording audio..."
            }
            .onFailure {
                _statusMessage.value = it.localizedMessage ?: "Microphone recording failed."
            }
    }

    fun stopAndTranscribe(appendToFirstPart: Boolean = true) {
        val file = recorderHelper?.stopRecording()
        _isRecording.value = false
        if (file == null || !file.exists()) {
            _statusMessage.value = "No recording captured."
            return
        }
        _lastRecordedFile.value = file
        _isTranscribing.value = true
        viewModelScope.launch {
            try {
                val bytes = file.readBytes()
                val arabicTranscript = aiRepository.transcribeAudioToArabic(bytes, "audio/mp4")
                val current = _editingSermon.value
                _editingSermon.value = if (appendToFirstPart) {
                    current.copy(
                        firstPart = listOf(current.firstPart, arabicTranscript).filter { it.isNotBlank() }.joinToString("\n\n"),
                        aiGenerated = true
                    )
                } else {
                    current.copy(
                        secondPart = listOf(current.secondPart, arabicTranscript).filter { it.isNotBlank() }.joinToString("\n\n"),
                        aiGenerated = true
                    )
                }
                _statusMessage.value = "Arabic transcription ready (AI draft — please review)."
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Transcription failed", e)
                _statusMessage.value = e.localizedMessage ?: "Transcription failed."
            } finally {
                _isTranscribing.value = false
            }
        }
    }

    fun exportPdf(context: Context) {
        val sermon = _editingSermon.value
        viewModelScope.launch {
            SermonExportHelper.exportToPdf(context, sermon)
                .onSuccess { file ->
                    SermonExportHelper.shareExportedFile(context, file, "application/pdf")
                    _statusMessage.value = "PDF exported: ${file.name}"
                }
                .onFailure { _statusMessage.value = it.localizedMessage ?: "PDF export failed" }
        }
    }

    fun exportDocx(context: Context) {
        val sermon = _editingSermon.value
        viewModelScope.launch {
            SermonExportHelper.exportToDocx(context, sermon)
                .onSuccess { file ->
                    SermonExportHelper.shareExportedFile(
                        context,
                        file,
                        "application/vnd.openxmlformats-officedocument.wordprocessingml.document"
                    )
                    _statusMessage.value = "DOCX exported: ${file.name}"
                }
                .onFailure { _statusMessage.value = it.localizedMessage ?: "DOCX export failed" }
        }
    }

    fun clearStatus() {
        _statusMessage.value = null
    }

    override fun onCleared() {
        super.onCleared()
        timerJob?.cancel()
        recorderHelper?.release()
    }
}
