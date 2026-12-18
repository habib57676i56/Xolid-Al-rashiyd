package com.example.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.model.Announcement
import com.example.data.model.AppConfig
import com.example.data.model.Category
import com.example.data.model.ContentReport
import com.example.data.model.Lecture
import com.example.data.model.Playlist
import com.example.data.model.Scholar
import com.example.data.model.UserProfile
import com.example.data.model.UserRole
import com.example.data.model.VerifiedSource
import com.example.data.repository.KhutabRepository
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class AdminDashboardViewModel(
    private val repository: KhutabRepository,
    private val currentUserId: String
) : ViewModel() {

    val allScholars: StateFlow<List<Scholar>> = repository.observeScholars(includeHiddenForAdmin = true)
        .catch { e ->
            val fe = generateSequence(e) { it.cause }.filterIsInstance<FirebaseFirestoreException>().firstOrNull()
            if (fe == null && e is CancellationException) throw e
            emit(emptyList())
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val allLectures: StateFlow<List<Lecture>> = repository.observeLectures(includeHiddenForAdmin = true)
        .catch { e ->
            val fe = generateSequence(e) { it.cause }.filterIsInstance<FirebaseFirestoreException>().firstOrNull()
            if (fe == null && e is CancellationException) throw e
            emit(emptyList())
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val allCategories: StateFlow<List<Category>> = repository.observeCategories(includeHiddenForAdmin = true)
        .catch { emit(emptyList()) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val allPlaylists: StateFlow<List<Playlist>> = repository.observePlaylists(includeHiddenForAdmin = true)
        .catch { emit(emptyList()) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val allAnnouncements: StateFlow<List<Announcement>> = repository.observeAnnouncements(includeHiddenForAdmin = true)
        .catch { emit(emptyList()) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val allVerifiedSources: StateFlow<List<VerifiedSource>> = repository.observeVerifiedSources(includeHiddenForAdmin = true)
        .catch { emit(emptyList()) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val allReports: StateFlow<List<ContentReport>> = repository.observeReports(currentUserId, asAdmin = true)
        .catch { emit(emptyList()) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val allUsers: StateFlow<List<UserProfile>> = repository.observeAllUsersAdmin()
        .catch { emit(emptyList()) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    private val _status = MutableStateFlow<String?>(null)
    val status: StateFlow<String?> = _status.asStateFlow()

    fun clearStatus() {
        _status.value = null
    }

    fun saveScholar(scholar: Scholar) {
        viewModelScope.launch {
            repository.saveScholarAdmin(scholar)
                .onSuccess { _status.value = "Scholar saved." }
                .onFailure { _status.value = it.localizedMessage ?: "Failed to save scholar" }
        }
    }

    fun toggleScholarVisibility(scholar: Scholar) {
        val nextVis = if (scholar.visibility == "published") "hidden" else "published"
        saveScholar(scholar.copy(visibility = nextVis))
    }

    fun deleteScholar(scholarId: String) {
        viewModelScope.launch {
            repository.deleteScholarAdmin(scholarId)
                .onSuccess { _status.value = "Scholar removed." }
                .onFailure { _status.value = it.localizedMessage ?: "Failed to delete scholar" }
        }
    }

    fun saveLecture(lecture: Lecture) {
        viewModelScope.launch {
            val rawYoutube = lecture.youtubeVideoId?.takeIf { it.isNotBlank() }
                ?: lecture.videoUrl?.takeIf {
                    it.contains("youtube.com", ignoreCase = true) || it.contains("youtu.be", ignoreCase = true)
                }
                ?: lecture.externalUrl?.takeIf {
                    it.contains("youtube.com", ignoreCase = true) || it.contains("youtu.be", ignoreCase = true)
                }
            val cleanedYoutubeId = extractYoutubeId(rawYoutube.orEmpty())
            val cleanedVideoUrl = if (cleanedYoutubeId != null &&
                (lecture.videoUrl?.contains("youtube", ignoreCase = true) == true ||
                    lecture.videoUrl?.contains("youtu.be", ignoreCase = true) == true)
            ) {
                null
            } else {
                com.example.media.MediaMetadataHelper.normalizeDirectVideoUrl(lecture.videoUrl)
            }
            val resolvedThumb = lecture.thumbnailUrl?.takeIf { it.isNotBlank() }
                ?: cleanedYoutubeId?.let { "https://img.youtube.com/vi/$it/hqdefault.jpg" }
            val normalized = lecture.copy(
                youtubeVideoId = cleanedYoutubeId,
                videoUrl = cleanedVideoUrl,
                mediaType = if (cleanedYoutubeId != null && lecture.mediaType == com.example.data.model.MediaType.VIDEO.name) {
                    com.example.data.model.MediaType.YOUTUBE.name
                } else lecture.mediaType,
                thumbnailUrl = resolvedThumb
            )
            repository.saveLectureAdmin(normalized)
                .onSuccess { _status.value = "Lecture published." }
                .onFailure { _status.value = it.localizedMessage ?: "Failed to save lecture" }
        }
    }

    fun toggleLectureVisibility(lecture: Lecture) {
        val nextVis = if (lecture.visibility == "published") "hidden" else "published"
        saveLecture(lecture.copy(visibility = nextVis))
    }

    fun toggleLectureFeatured(lecture: Lecture) {
        saveLecture(lecture.copy(featured = !lecture.featured))
    }

    fun deleteLecture(lectureId: String) {
        viewModelScope.launch {
            repository.deleteLectureAdmin(lectureId)
                .onSuccess { _status.value = "Lecture deleted." }
        }
    }

    fun saveCategory(category: Category) {
        viewModelScope.launch {
            repository.saveCategoryAdmin(category)
                .onSuccess { _status.value = "Category saved." }
                .onFailure { _status.value = it.localizedMessage ?: "Failed to save category" }
        }
    }

    fun savePlaylist(playlist: Playlist) {
        viewModelScope.launch {
            repository.savePlaylistAdmin(playlist)
                .onSuccess { _status.value = "Playlist saved." }
                .onFailure { _status.value = it.localizedMessage ?: "Failed to save playlist" }
        }
    }

    fun saveAnnouncement(announcement: Announcement) {
        viewModelScope.launch {
            repository.saveAnnouncementAdmin(announcement)
                .onSuccess { _status.value = "Announcement published." }
                .onFailure { _status.value = it.localizedMessage ?: "Failed to publish announcement" }
        }
    }

    fun saveVerifiedSource(source: VerifiedSource) {
        viewModelScope.launch {
            repository.saveVerifiedSourceAdmin(source)
                .onSuccess { _status.value = "Verified source saved." }
                .onFailure { _status.value = it.localizedMessage ?: "Failed to save verified source" }
        }
    }

    fun resolveReport(reportId: String, status: String, notes: String) {
        viewModelScope.launch {
            repository.updateReportStatusAdmin(reportId, status, notes)
                .onSuccess { _status.value = "Report updated to $status." }
        }
    }

    fun updateUserRole(user: UserProfile, role: UserRole) {
        viewModelScope.launch {
            repository.updateUserRoleAdmin(user.userId, user.email, role)
                .onSuccess { _status.value = "Updated ${user.displayName} role to ${role.name}" }
                .onFailure { _status.value = it.localizedMessage ?: "Role update failed" }
        }
    }

    fun saveAppConfig(config: AppConfig) {
        viewModelScope.launch {
            repository.saveAppConfigAdmin(config)
                .onSuccess { _status.value = "AI settings updated." }
                .onFailure { _status.value = it.localizedMessage ?: "Failed to update AI settings" }
        }
    }

    companion object {
        fun extractYoutubeId(raw: String): String? =
            com.example.media.MediaMetadataHelper.extractYoutubeId(raw)
    }
}
