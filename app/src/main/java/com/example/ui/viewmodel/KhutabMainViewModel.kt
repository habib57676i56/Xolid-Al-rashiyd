package com.example.ui.viewmodel

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.local.OfflineLectureEntity
import com.example.data.model.Announcement
import com.example.data.model.AppConfig
import com.example.data.model.Category
import com.example.data.model.FavoriteItem
import com.example.data.model.Lecture
import com.example.data.model.PlaybackHistoryItem
import com.example.data.model.Playlist
import com.example.data.model.Scholar
import com.example.data.model.UserProfile
import com.example.data.model.UserRole
import com.example.data.model.VerifiedSource
import com.example.data.repository.KhutabRepository
import com.example.data.repository.PRIMARY_ADMIN_EMAIL
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

sealed interface UiState<out T> {
    data object Loading : UiState<Nothing>
    data class Success<T>(val data: T) : UiState<T>
    data class Error(val message: String) : UiState<Nothing>
}

data class CatalogSnapshot(
    val scholars: List<Scholar> = emptyList(),
    val lectures: List<Lecture> = emptyList(),
    val playlists: List<Playlist> = emptyList(),
    val categories: List<Category> = emptyList(),
    val announcements: List<Announcement> = emptyList(),
    val verifiedSources: List<VerifiedSource> = emptyList()
)

class KhutabMainViewModel(
    private val repository: KhutabRepository,
    private val currentUserId: String
) : ViewModel() {

    private companion object {
        const val TAG = "KhutabMainVM"
        const val STOP_TIMEOUT_MS = 5000L
    }

    init {
        viewModelScope.launch {
            Firebase.auth.currentUser?.let { user ->
                repository.ensureUserProfile(user)
            }
        }
    }

    val catalogState: StateFlow<UiState<CatalogSnapshot>> = combine(
        repository.observeScholars(includeHiddenForAdmin = false),
        repository.observeLectures(includeHiddenForAdmin = false),
        repository.observePlaylists(includeHiddenForAdmin = false),
        repository.observeCategories(includeHiddenForAdmin = false),
        repository.observeAnnouncements(includeHiddenForAdmin = false),
        repository.observeVerifiedSources(includeHiddenForAdmin = false)
    ) { values ->
        @Suppress("UNCHECKED_CAST")
        CatalogSnapshot(
            scholars = values[0] as List<Scholar>,
            lectures = values[1] as List<Lecture>,
            playlists = values[2] as List<Playlist>,
            categories = values[3] as List<Category>,
            announcements = values[4] as List<Announcement>,
            verifiedSources = values[5] as List<VerifiedSource>
        )
    }
        .map<CatalogSnapshot, UiState<CatalogSnapshot>> { UiState.Success(it) }
        .catch { error ->
            val firestoreError = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (firestoreError == null && error is CancellationException) throw error
            val rootError = firestoreError ?: error
            Log.w(TAG, "Error observing catalog", rootError)
            emit(UiState.Error(rootError.message ?: "Failed to load Khutab catalog"))
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), UiState.Loading)

    val userProfile: StateFlow<UserProfile?> = repository.observeUserProfile(currentUserId)
        .catch { error ->
            val fe = generateSequence(error) { it.cause }.filterIsInstance<FirebaseFirestoreException>().firstOrNull()
            if (fe == null && error is CancellationException) throw error
            Log.w(TAG, "Error observing user profile", fe ?: error)
            emit(null)
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), null)

    val favorites: StateFlow<List<FavoriteItem>> = repository.observeFavorites(currentUserId)
        .catch { error ->
            val fe = generateSequence(error) { it.cause }.filterIsInstance<FirebaseFirestoreException>().firstOrNull()
            if (fe == null && error is CancellationException) throw error
            emit(emptyList())
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), emptyList())

    val playbackHistory: StateFlow<List<PlaybackHistoryItem>> = repository.observePlaybackHistory(currentUserId)
        .catch { error ->
            val fe = generateSequence(error) { it.cause }.filterIsInstance<FirebaseFirestoreException>().firstOrNull()
            if (fe == null && error is CancellationException) throw error
            emit(emptyList())
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), emptyList())

    val offlineLectures: StateFlow<List<OfflineLectureEntity>> = repository.observeOfflineLectures()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), emptyList())

    val appConfig: StateFlow<AppConfig> = repository.observeAppConfig()
        .map { it ?: AppConfig() }
        .catch { emit(AppConfig()) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), AppConfig())

    val isAdminUser: StateFlow<Boolean> = userProfile.map { profile ->
        val authUser = Firebase.auth.currentUser
        val isPrimary = authUser?.isEmailVerified == true &&
            authUser.email.equals(PRIMARY_ADMIN_EMAIL, ignoreCase = true)
        isPrimary || profile?.parsedRole == UserRole.ADMIN
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), repository.isCurrentUserPrimaryAdmin())

    private val _searchQuery = MutableStateFlow("")
    val searchQuery: StateFlow<String> = _searchQuery.asStateFlow()

    private val _selectedCategory = MutableStateFlow<String?>(null)
    val selectedCategory: StateFlow<String?> = _selectedCategory.asStateFlow()

    private val _feedbackMessage = MutableStateFlow<String?>(null)
    val feedbackMessage: StateFlow<String?> = _feedbackMessage.asStateFlow()

    private val _isImportingMedia = MutableStateFlow(false)
    val isImportingMedia: StateFlow<Boolean> = _isImportingMedia.asStateFlow()

    fun updateSearchQuery(q: String) {
        _searchQuery.value = q
    }

    fun selectCategory(category: String?) {
        _selectedCategory.value = category
    }

    fun clearFeedback() {
        _feedbackMessage.value = null
    }

    fun importDeviceVideo(
        context: android.content.Context,
        uri: android.net.Uri,
        title: String,
        scholarName: String,
        onImported: (Lecture) -> Unit = {}
    ) {
        viewModelScope.launch {
            _isImportingMedia.value = true
            _feedbackMessage.value = "Importing video into Khutab library..."
            val importedRes = com.example.media.MediaMetadataHelper.importDeviceVideo(
                context = context,
                sourceUri = uri,
                suggestedTitle = title
            )
            importedRes.fold(
                onSuccess = { imported ->
                    repository.saveImportedDeviceVideo(
                        imported = imported,
                        scholarName = scholarName,
                        titleOverride = title
                    ).onSuccess { lecture ->
                        _feedbackMessage.value = "Video ready inside app!"
                        onImported(lecture)
                    }.onFailure { err ->
                        _feedbackMessage.value = err.localizedMessage ?: "Failed to save video"
                    }
                },
                onFailure = { err ->
                    _feedbackMessage.value = err.localizedMessage ?: "Failed to import video"
                }
            )
            _isImportingMedia.value = false
        }
    }

    fun toggleFavorite(lecture: Lecture, currentlyFavorited: Boolean) {
        viewModelScope.launch {
            repository.toggleFavorite(lecture, currentlyFavorited)
                .onFailure { _feedbackMessage.value = it.localizedMessage ?: "Could not update favorite" }
        }
    }

    fun savePlaybackProgress(lecture: Lecture, positionMs: Long, durationMs: Long) {
        viewModelScope.launch {
            repository.recordPlaybackProgress(lecture, positionMs, durationMs)
        }
    }

    fun downloadOffline(lecture: Lecture) {
        viewModelScope.launch {
            _feedbackMessage.value = "Downloading for offline access..."
            repository.downloadLectureForOffline(lecture)
                .onSuccess { _feedbackMessage.value = "Saved to Offline Downloads" }
                .onFailure { _feedbackMessage.value = it.localizedMessage ?: "Download failed" }
        }
    }

    fun removeOffline(lectureId: String) {
        viewModelScope.launch {
            repository.removeOfflineDownload(lectureId)
                .onSuccess { _feedbackMessage.value = "Removed from offline storage" }
        }
    }

    fun submitReport(targetType: String, targetId: String, targetTitle: String, reason: String) {
        viewModelScope.launch {
            repository.submitReport(targetType, targetId, targetTitle, reason)
                .onSuccess { _feedbackMessage.value = "Accuracy report submitted for admin review." }
                .onFailure { _feedbackMessage.value = it.localizedMessage ?: "Failed to submit report" }
        }
    }
}
