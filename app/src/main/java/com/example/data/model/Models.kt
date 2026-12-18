package com.example.data.model

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.IgnoreExtraProperties

enum class MediaType {
    KHUTBAH, AUDIO, YOUTUBE, VIDEO;

    companion object {
        fun fromRaw(raw: String): MediaType =
            entries.firstOrNull { it.name == raw } ?: AUDIO
    }
}

enum class UserRole {
    USER, KHATEEB, ADMIN;

    companion object {
        fun fromRaw(raw: String): UserRole =
            entries.firstOrNull { it.name == raw } ?: USER
    }
}

enum class SermonType {
    FRIDAY_KHUTBAH, POST_PRAYER, REMINDER;

    companion object {
        fun fromRaw(raw: String): SermonType =
            entries.firstOrNull { it.name == raw } ?: FRIDAY_KHUTBAH
    }
}

enum class ReferenceType {
    QURAN, HADITH, SCHOLARLY;

    companion object {
        fun fromRaw(raw: String): ReferenceType =
            entries.firstOrNull { it.name == raw } ?: HADITH
    }
}

@Keep
@IgnoreExtraProperties
data class Scholar(
    @DocumentId val id: String = "",
    val fullName: String = "",
    val arabicName: String = "",
    val title: String = "",
    val shortBio: String = "",
    val introduction: String = "",
    val photoUrl: String? = null,
    val featured: Boolean = false,
    val priorityRank: Long = 100L,
    val categories: List<String> = emptyList(),
    val officialLinks: List<String> = emptyList(),
    val socialLinks: List<String> = emptyList(),
    val visibility: String = "published",
    val createdBy: String = "",
    val createdAt: Timestamp? = null,
    val updatedAt: Timestamp? = null
) {
    fun toCreateMap(creatorUid: String): Map<String, Any> = buildMap {
        put("fullName", fullName.trim().take(150))
        put("arabicName", arabicName.trim().take(150))
        put("title", title.trim().take(200))
        put("shortBio", shortBio.trim().take(1000))
        put("introduction", introduction.trim().take(5000))
        photoUrl?.takeIf { it.isNotBlank() }?.let { put("photoUrl", it.trim().take(2000)) }
        put("featured", featured)
        put("priorityRank", priorityRank.coerceIn(1L, 10000L))
        put("categories", categories.take(10).map { it.trim().take(80) })
        put("officialLinks", officialLinks.take(10).map { it.trim().take(500) })
        put("socialLinks", socialLinks.take(10).map { it.trim().take(500) })
        put("visibility", if (visibility == "hidden") "hidden" else "published")
        put("createdBy", creatorUid)
        put("createdAt", FieldValue.serverTimestamp())
        put("updatedAt", FieldValue.serverTimestamp())
    }
}

@Keep
@IgnoreExtraProperties
data class Lecture(
    @DocumentId val id: String = "",
    val scholarId: String = "",
    val scholarName: String = "",
    val scholarArabicName: String = "",
    val title: String = "",
    val arabicTitle: String = "",
    val description: String = "",
    val mediaType: String = MediaType.AUDIO.name,
    val category: String = "",
    val youtubeVideoId: String? = null,
    val audioUrl: String? = null,
    val videoUrl: String? = null,
    val externalUrl: String? = null,
    val thumbnailUrl: String? = null,
    val transcriptAr: String? = null,
    val transcriptEn: String? = null,
    val durationSeconds: Long = 0L,
    val featured: Boolean = false,
    val verifiedSource: Boolean = false,
    val verificationNote: String? = null,
    val visibility: String = "published",
    val createdBy: String = "",
    val createdAt: Timestamp? = null,
    val updatedAt: Timestamp? = null
) {
    val parsedMediaType: MediaType get() = MediaType.fromRaw(mediaType)

    fun toCreateMap(creatorUid: String): Map<String, Any> = buildMap {
        put("scholarId", scholarId.trim())
        put("scholarName", scholarName.trim().take(150))
        put("scholarArabicName", scholarArabicName.trim().take(150))
        put("title", title.trim().take(250))
        put("arabicTitle", arabicTitle.trim().take(250))
        put("description", description.trim().take(5000))
        put("mediaType", MediaType.fromRaw(mediaType).name)
        put("category", category.trim().ifBlank { "General" }.take(100))
        youtubeVideoId?.takeIf { it.isNotBlank() }?.let { put("youtubeVideoId", it.trim().take(64)) }
        audioUrl?.takeIf { it.isNotBlank() }?.let { put("audioUrl", it.trim().take(1500)) }
        videoUrl?.takeIf { it.isNotBlank() }?.let { put("videoUrl", it.trim().take(1500)) }
        externalUrl?.takeIf { it.isNotBlank() }?.let { put("externalUrl", it.trim().take(1500)) }
        thumbnailUrl?.takeIf { it.isNotBlank() }?.let { put("thumbnailUrl", it.trim().take(1500)) }
        transcriptAr?.takeIf { it.isNotBlank() }?.let { put("transcriptAr", it.trim().take(100000)) }
        transcriptEn?.takeIf { it.isNotBlank() }?.let { put("transcriptEn", it.trim().take(100000)) }
        put("durationSeconds", durationSeconds.coerceIn(0L, 86400L))
        put("featured", featured)
        put("verifiedSource", verifiedSource)
        verificationNote?.takeIf { it.isNotBlank() }?.let { put("verificationNote", it.trim().take(500)) }
        put("visibility", if (visibility == "hidden") "hidden" else "published")
        put("createdBy", creatorUid)
        put("createdAt", FieldValue.serverTimestamp())
        put("updatedAt", FieldValue.serverTimestamp())
    }
}

@Keep
@IgnoreExtraProperties
data class Playlist(
    @DocumentId val id: String = "",
    val title: String = "",
    val arabicTitle: String = "",
    val description: String = "",
    val scholarId: String = "",
    val category: String = "",
    val lectureIds: List<String> = emptyList(),
    val visibility: String = "published",
    val createdBy: String = "",
    val createdAt: Timestamp? = null,
    val updatedAt: Timestamp? = null
) {
    fun toCreateMap(creatorUid: String): Map<String, Any> = mapOf(
        "title" to title.trim().take(200),
        "arabicTitle" to arabicTitle.trim().take(200),
        "description" to description.trim().take(2000),
        "scholarId" to scholarId.trim().take(128),
        "category" to category.trim().take(100),
        "lectureIds" to lectureIds.take(50),
        "visibility" to if (visibility == "hidden") "hidden" else "published",
        "createdBy" to creatorUid,
        "createdAt" to FieldValue.serverTimestamp(),
        "updatedAt" to FieldValue.serverTimestamp()
    )
}

@Keep
@IgnoreExtraProperties
data class Category(
    @DocumentId val id: String = "",
    val name: String = "",
    val arabicName: String = "",
    val description: String = "",
    val iconName: String = "menu_book",
    val sortOrder: Long = 10L,
    val visibility: String = "published",
    val createdBy: String = "",
    val createdAt: Timestamp? = null,
    val updatedAt: Timestamp? = null
) {
    fun toCreateMap(creatorUid: String): Map<String, Any> = mapOf(
        "name" to name.trim().take(100),
        "arabicName" to arabicName.trim().take(100),
        "description" to description.trim().take(500),
        "iconName" to iconName.trim().take(60),
        "sortOrder" to sortOrder.coerceIn(0L, 1000L),
        "visibility" to if (visibility == "hidden") "hidden" else "published",
        "createdBy" to creatorUid,
        "createdAt" to FieldValue.serverTimestamp(),
        "updatedAt" to FieldValue.serverTimestamp()
    )
}

@Keep
@IgnoreExtraProperties
data class Announcement(
    @DocumentId val id: String = "",
    val title: String = "",
    val arabicTitle: String = "",
    val message: String = "",
    val visibility: String = "published",
    val createdBy: String = "",
    val createdAt: Timestamp? = null,
    val updatedAt: Timestamp? = null
) {
    fun toCreateMap(creatorUid: String): Map<String, Any> = mapOf(
        "title" to title.trim().take(200),
        "arabicTitle" to arabicTitle.trim().take(200),
        "message" to message.trim().take(3000),
        "visibility" to if (visibility == "hidden") "hidden" else "published",
        "createdBy" to creatorUid,
        "createdAt" to FieldValue.serverTimestamp(),
        "updatedAt" to FieldValue.serverTimestamp()
    )
}

@Keep
@IgnoreExtraProperties
data class VerifiedSource(
    @DocumentId val id: String = "",
    val title: String = "",
    val referenceType: String = ReferenceType.HADITH.name,
    val arabicText: String = "",
    val translation: String = "",
    val citation: String = "",
    val grading: String = "",
    val sourceUrl: String? = null,
    val visibility: String = "published",
    val createdBy: String = "",
    val createdAt: Timestamp? = null,
    val updatedAt: Timestamp? = null
) {
    fun toCreateMap(creatorUid: String): Map<String, Any> = buildMap {
        put("title", title.trim().take(200))
        put("referenceType", ReferenceType.fromRaw(referenceType).name)
        put("arabicText", arabicText.trim().take(5000))
        put("translation", translation.trim().take(5000))
        put("citation", citation.trim().take(300))
        put("grading", grading.trim().take(200))
        sourceUrl?.takeIf { it.isNotBlank() }?.let { put("sourceUrl", it.trim().take(1000)) }
        put("visibility", if (visibility == "hidden") "hidden" else "published")
        put("createdBy", creatorUid)
        put("createdAt", FieldValue.serverTimestamp())
        put("updatedAt", FieldValue.serverTimestamp())
    }
}

@Keep
@IgnoreExtraProperties
data class UserProfile(
    @DocumentId val id: String = "",
    val userId: String = "",
    val displayName: String = "",
    val email: String = "",
    val photoUrl: String? = null,
    val role: String = UserRole.USER.name,
    val preferredLanguage: String = "en",
    val createdAt: Timestamp? = null,
    val updatedAt: Timestamp? = null
) {
    val parsedRole: UserRole get() = UserRole.fromRaw(role)
}

@Keep
@IgnoreExtraProperties
data class FavoriteItem(
    @DocumentId val id: String = "",
    val lectureId: String = "",
    val scholarId: String = "",
    val scholarName: String = "",
    val title: String = "",
    val mediaType: String = MediaType.AUDIO.name,
    val createdAt: Timestamp? = null,
    val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class PlaybackHistoryItem(
    @DocumentId val id: String = "",
    val lectureId: String = "",
    val scholarId: String = "",
    val scholarName: String = "",
    val title: String = "",
    val mediaType: String = MediaType.AUDIO.name,
    val positionMs: Long = 0L,
    val durationMs: Long = 0L,
    val completed: Boolean = false,
    val createdAt: Timestamp? = null,
    val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class SermonDraft(
    @DocumentId val id: String = "",
    val title: String = "",
    val sermonType: String = SermonType.FRIDAY_KHUTBAH.name,
    val language: String = "ar",
    val firstPart: String = "",
    val secondPart: String = "",
    val quranReferences: List<String> = emptyList(),
    val hadithReferences: List<String> = emptyList(),
    val aiGenerated: Boolean = false,
    val verificationStatus: String = "DRAFT",
    val scheduledDate: String? = null,
    val estimatedMinutes: Long = 20L,
    val createdAt: Timestamp? = null,
    val updatedAt: Timestamp? = null
) {
    fun toCreateMap(): Map<String, Any> = buildMap {
        put("title", title.trim().ifBlank { "Untitled Sermon" }.take(250))
        put("sermonType", SermonType.fromRaw(sermonType).name)
        put("language", if (language in listOf("ar", "en", "bilingual")) language else "ar")
        put("firstPart", firstPart.take(100000))
        put("secondPart", secondPart.take(100000))
        put("quranReferences", quranReferences.take(20).map { it.take(400) })
        put("hadithReferences", hadithReferences.take(20).map { it.take(400) })
        put("aiGenerated", aiGenerated)
        put("verificationStatus", if (verificationStatus == "VERIFIED_BY_KHATEEB") "VERIFIED_BY_KHATEEB" else "DRAFT")
        scheduledDate?.takeIf { it.isNotBlank() }?.let { put("scheduledDate", it.take(40)) }
        put("estimatedMinutes", estimatedMinutes.coerceIn(1L, 180L))
        put("createdAt", FieldValue.serverTimestamp())
        put("updatedAt", FieldValue.serverTimestamp())
    }
}

@Keep
@IgnoreExtraProperties
data class PreachingPlanItem(
    @DocumentId val id: String = "",
    val dayOfWeek: String = "",
    val dateLabel: String = "",
    val topic: String = "",
    val mosqueName: String = "",
    val sermonId: String? = null,
    val notes: String = "",
    val completed: Boolean = false,
    val createdAt: Timestamp? = null,
    val updatedAt: Timestamp? = null
) {
    fun toCreateMap(): Map<String, Any> = buildMap {
        put("dayOfWeek", dayOfWeek.trim().ifBlank { "Friday" }.take(30))
        put("dateLabel", dateLabel.trim().take(40))
        put("topic", topic.trim().ifBlank { "Weekly Topic" }.take(250))
        put("mosqueName", mosqueName.trim().take(200))
        sermonId?.takeIf { it.isNotBlank() }?.let { put("sermonId", it.take(128)) }
        put("notes", notes.trim().take(3000))
        put("completed", completed)
        put("createdAt", FieldValue.serverTimestamp())
        put("updatedAt", FieldValue.serverTimestamp())
    }
}

@Keep
@IgnoreExtraProperties
data class ContentReport(
    @DocumentId val id: String = "",
    val userId: String = "",
    val targetType: String = "LECTURE",
    val targetId: String = "",
    val targetTitle: String = "",
    val reason: String = "",
    val status: String = "OPEN",
    val adminNotes: String? = null,
    val createdAt: Timestamp? = null,
    val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class AppConfig(
    @DocumentId val id: String = "ai_settings",
    val aiEnabled: Boolean = true,
    val requireVerificationBanner: Boolean = true,
    val defaultModel: String = "gemini-4-hydrogen",
    val defaultDialect: String = "Modern Standard Arabic (Fusha)",
    val systemGuidanceNote: String = "Never fabricate Quranic verses or Hadith grading. Distinguish AI drafts from scholar originals.",
    val visibility: String = "published",
    val updatedBy: String = "",
    val createdAt: Timestamp? = null,
    val updatedAt: Timestamp? = null
)
