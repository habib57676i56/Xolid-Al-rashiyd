package com.example.data.repository

import android.content.Context
import android.util.Log
import com.example.data.local.OfflineDao
import com.example.data.local.OfflineLectureEntity
import com.example.data.model.Announcement
import com.example.data.model.AppConfig
import com.example.data.model.Category
import com.example.data.model.ContentReport
import com.example.data.model.FavoriteItem
import com.example.data.model.Lecture
import com.example.data.model.PlaybackHistoryItem
import com.example.data.model.Playlist
import com.example.data.model.PreachingPlanItem
import com.example.data.model.Scholar
import com.example.data.model.SermonDraft
import com.example.data.model.UserProfile
import com.example.data.model.UserRole
import com.example.data.model.VerifiedSource
import com.example.data.remote.OperationType
import com.example.data.remote.handleFirestoreError
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.File
import java.io.FileOutputStream

private const val TAG = "KhutabRepo"
const val PRIMARY_ADMIN_EMAIL = "habiybullohy@gmail.com"

class KhutabRepository(
    private val db: FirebaseFirestore,
    private val offlineDao: OfflineDao,
    private val appContext: Context,
    private val auth: FirebaseAuth = Firebase.auth
) {
    private val httpClient by lazy { OkHttpClient() }

    private fun requireUserId(): String =
        auth.currentUser?.uid
            ?: throw IllegalStateException("User must be signed in with Google before accessing Firestore.")

    fun isCurrentUserPrimaryAdmin(): Boolean {
        val user = auth.currentUser ?: return false
        return user.isEmailVerified && user.email.equals(PRIMARY_ADMIN_EMAIL, ignoreCase = true)
    }

    private inline fun <reified T> observeCatalogCollection(
        collectionPath: String,
        includeHiddenForPrimaryAdmin: Boolean = false
    ): Flow<List<T>> = flow {
        requireUserId()
        val query = if (includeHiddenForPrimaryAdmin && isCurrentUserPrimaryAdmin()) {
            db.collection(collectionPath)
        } else {
            db.collection(collectionPath).whereEqualTo("visibility", "published")
        }
        emitAll(
            query.snapshots()
                .map { snap ->
                    snap.toObjects(T::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val toLog = firestoreError ?: (error as? Exception)
                    if (toLog != null && auth.currentUser != null) {
                        handleFirestoreError(toLog, OperationType.LIST, collectionPath)
                    }
                    throw error
                }
        )
    }

    fun observeScholars(includeHiddenForAdmin: Boolean = false): Flow<List<Scholar>> =
        observeCatalogCollection<Scholar>("scholars", includeHiddenForAdmin)
            .map { list -> list.sortedWith(compareBy<Scholar> { it.priorityRank }.thenByDescending { it.featured }) }

    fun observeLectures(includeHiddenForAdmin: Boolean = false): Flow<List<Lecture>> =
        observeCatalogCollection<Lecture>("lectures", includeHiddenForAdmin)
            .map { list -> list.sortedByDescending { it.createdAt?.seconds ?: 0L } }

    fun observePlaylists(includeHiddenForAdmin: Boolean = false): Flow<List<Playlist>> =
        observeCatalogCollection<Playlist>("playlists", includeHiddenForAdmin)

    fun observeCategories(includeHiddenForAdmin: Boolean = false): Flow<List<Category>> =
        observeCatalogCollection<Category>("categories", includeHiddenForAdmin)
            .map { list -> list.sortedBy { it.sortOrder } }

    fun observeAnnouncements(includeHiddenForAdmin: Boolean = false): Flow<List<Announcement>> =
        observeCatalogCollection<Announcement>("announcements", includeHiddenForAdmin)
            .map { list -> list.sortedByDescending { it.createdAt?.seconds ?: 0L } }

    fun observeVerifiedSources(includeHiddenForAdmin: Boolean = false): Flow<List<VerifiedSource>> =
        observeCatalogCollection<VerifiedSource>("verifiedSources", includeHiddenForAdmin)
            .map { list -> list.sortedByDescending { it.createdAt?.seconds ?: 0L } }

    fun observeAppConfig(): Flow<AppConfig?> = flow {
        requireUserId()
        val path = "appConfig/ai_settings"
        emitAll(
            db.collection("appConfig").document("ai_settings")
                .snapshots()
                .map { snap ->
                    if (snap.exists()) snap.toObject(AppConfig::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    else AppConfig()
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    if (auth.currentUser != null) handleFirestoreError(firestoreError ?: error, OperationType.GET, path)
                    emit(AppConfig())
                }
        )
    }

    fun observeUserProfile(userId: String): Flow<UserProfile?> = flow {
        val uid = requireUserId()
        check(uid == userId)
        val path = "users/$uid"
        emitAll(
            db.collection("users").document(uid)
                .snapshots()
                .map { it.toObject(UserProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    if (auth.currentUser?.uid == uid) {
                        handleFirestoreError(firestoreError ?: error, OperationType.GET, path)
                    }
                    throw error
                }
        )
    }

    fun observeFavorites(userId: String): Flow<List<FavoriteItem>> = flow {
        val uid = requireUserId()
        check(uid == userId)
        val path = "users/$uid/favorites"
        emitAll(
            db.collection("users").document(uid).collection("favorites")
                .snapshots()
                .map { it.toObjects(FavoriteItem::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
                .catch { error ->
                    val fe = generateSequence(error) { it.cause }.filterIsInstance<FirebaseFirestoreException>().firstOrNull()
                    if (fe == null && error is CancellationException) throw error
                    if (auth.currentUser?.uid == uid) handleFirestoreError(fe ?: error, OperationType.LIST, path)
                    throw error
                }
        )
    }

    fun observePlaybackHistory(userId: String): Flow<List<PlaybackHistoryItem>> = flow {
        val uid = requireUserId()
        check(uid == userId)
        val path = "users/$uid/playbackHistory"
        emitAll(
            db.collection("users").document(uid).collection("playbackHistory")
                .snapshots()
                .map { snap ->
                    snap.toObjects(PlaybackHistoryItem::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.updatedAt?.seconds ?: 0L }
                }
                .catch { error ->
                    val fe = generateSequence(error) { it.cause }.filterIsInstance<FirebaseFirestoreException>().firstOrNull()
                    if (fe == null && error is CancellationException) throw error
                    if (auth.currentUser?.uid == uid) handleFirestoreError(fe ?: error, OperationType.LIST, path)
                    throw error
                }
        )
    }

    fun observeSermons(userId: String): Flow<List<SermonDraft>> = flow {
        val uid = requireUserId()
        check(uid == userId)
        val path = "users/$uid/sermons"
        emitAll(
            db.collection("users").document(uid).collection("sermons")
                .snapshots()
                .map { snap ->
                    snap.toObjects(SermonDraft::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.updatedAt?.seconds ?: 0L }
                }
                .catch { error ->
                    val fe = generateSequence(error) { it.cause }.filterIsInstance<FirebaseFirestoreException>().firstOrNull()
                    if (fe == null && error is CancellationException) throw error
                    if (auth.currentUser?.uid == uid) handleFirestoreError(fe ?: error, OperationType.LIST, path)
                    throw error
                }
        )
    }

    fun observePreachingPlan(userId: String): Flow<List<PreachingPlanItem>> = flow {
        val uid = requireUserId()
        check(uid == userId)
        val path = "users/$uid/preachingPlan"
        emitAll(
            db.collection("users").document(uid).collection("preachingPlan")
                .snapshots()
                .map { snap ->
                    snap.toObjects(PreachingPlanItem::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.updatedAt?.seconds ?: 0L }
                }
                .catch { error ->
                    val fe = generateSequence(error) { it.cause }.filterIsInstance<FirebaseFirestoreException>().firstOrNull()
                    if (fe == null && error is CancellationException) throw error
                    if (auth.currentUser?.uid == uid) handleFirestoreError(fe ?: error, OperationType.LIST, path)
                    throw error
                }
        )
    }

    fun observeReports(userId: String, asAdmin: Boolean): Flow<List<ContentReport>> = flow {
        val uid = requireUserId()
        val query = if (asAdmin && isCurrentUserPrimaryAdmin()) {
            db.collection("reports")
        } else {
            db.collection("reports").whereEqualTo("userId", uid)
        }
        emitAll(
            query.snapshots()
                .map { snap ->
                    snap.toObjects(ContentReport::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt?.seconds ?: 0L }
                }
                .catch { error ->
                    val fe = generateSequence(error) { it.cause }.filterIsInstance<FirebaseFirestoreException>().firstOrNull()
                    if (fe == null && error is CancellationException) throw error
                    if (auth.currentUser?.uid == userId) handleFirestoreError(fe ?: error, OperationType.LIST, "reports")
                    throw error
                }
        )
    }

    fun observeAllUsersAdmin(): Flow<List<UserProfile>> = flow {
        requireUserId()
        if (!isCurrentUserPrimaryAdmin()) {
            emit(emptyList())
            return@flow
        }
        emitAll(
            db.collection("users")
                .snapshots()
                .map { it.toObjects(UserProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
                .catch { error ->
                    val fe = generateSequence(error) { it.cause }.filterIsInstance<FirebaseFirestoreException>().firstOrNull()
                    if (fe == null && error is CancellationException) throw error
                    handleFirestoreError(fe ?: error, OperationType.LIST, "users")
                    throw error
                }
        )
    }

    fun observeOfflineLectures(): Flow<List<OfflineLectureEntity>> = offlineDao.observeAll()

    // --- User Initialization & Seeding ---

    suspend fun ensureUserProfile(user: FirebaseUser, preferredLanguage: String = "en"): Result<Unit> {
        val path = "users/${user.uid}"
        return try {
            val docRef = db.collection("users").document(user.uid)
            val existing = docRef.get().await()
            val isPrimary = user.isEmailVerified && user.email.equals(PRIMARY_ADMIN_EMAIL, ignoreCase = true)
            if (!existing.exists()) {
                val payload = buildMap<String, Any> {
                    put("userId", user.uid)
                    put("displayName", (user.displayName ?: user.email?.substringBefore("@") ?: "Khutab Member").take(120))
                    put("email", (user.email ?: "").take(200))
                    user.photoUrl?.toString()?.takeIf { it.isNotBlank() }?.let { put("photoUrl", it.take(1500)) }
                    put("role", if (isPrimary) UserRole.ADMIN.name else UserRole.KHATEEB.name)
                    put("preferredLanguage", if (preferredLanguage == "ar") "ar" else "en")
                    put("createdAt", FieldValue.serverTimestamp())
                    put("updatedAt", FieldValue.serverTimestamp())
                }
                docRef.set(payload).await()
            }
            if (isPrimary) {
                seedPrimaryScholarAndTaxonomyIfMissing(user.uid)
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    /**
     * Seeds ONLY Sheikh Khalid Al-Rashed's verified introductory profile and core Islamic category
     * taxonomy when the primary administrator signs in for the first time, without fabricating URLs.
     */
    suspend fun seedPrimaryScholarAndTaxonomyIfMissing(adminUid: String): Result<Unit> {
        return try {
            val khalidRef = db.collection("scholars").document("khalid_al_rashed")
            if (!khalidRef.get().await().exists()) {
                val khalid = Scholar(
                    fullName = "Sheikh Khalid Al-Rashed",
                    arabicName = "الشيخ خالد بن محمد الراشد",
                    title = "Primary Featured Scholar & Khateeb",
                    shortBio = "Renowned contemporary preacher and Friday khateeb known for moving admonitions and sermons on repentance, steadfastness, and returning to Allah.",
                    introduction = "Sheikh Khalid bin Muhammad Al-Rashed is widely recognized across the Muslim world for impactful Friday khutbahs and spiritual reminders calling hearts to sincerity, repentance, and devotion to the Quran and Sunnah. Authorized administrators can attach verified audio recordings, YouTube lectures, and official links directly from the Admin Dashboard.",
                    featured = true,
                    priorityRank = 1L,
                    categories = listOf("Friday Khutbahs", "Repentance", "Heart Softeners", "Aqeedah"),
                    officialLinks = emptyList(),
                    socialLinks = emptyList(),
                    visibility = "published"
                )
                khalidRef.set(khalid.toCreateMap(adminUid)).await()
            }

            val starterCategories = listOf(
                Category(id = "friday_khutbahs", name = "Friday Khutbahs", arabicName = "خطب الجمعة", description = "Two-part Jumu'ah sermons and minbar addresses", iconName = "mosque", sortOrder = 1L),
                Category(id = "repentance", name = "Repentance & Tazkiyah", arabicName = "التوبة وتزكية النفس", description = "Purification of the heart and returning to Allah", iconName = "favorite", sortOrder = 2L),
                Category(id = "quran_tafsir", name = "Quran & Tafsir", arabicName = "القرآن والتفسير", description = "Reflections on the Book of Allah", iconName = "menu_book", sortOrder = 3L),
                Category(id = "seerah", name = "Prophetic Seerah", arabicName = "السيرة النبوية", description = "Lessons from the life of Prophet Muhammad", iconName = "auto_stories", sortOrder = 4L),
                Category(id = "family_youth", name = "Family & Youth", arabicName = "الأسرة والشباب", description = "Guidance for households and young Muslims", iconName = "groups", sortOrder = 5L),
                Category(id = "aqeedah", name = "Aqeedah & Iman", arabicName = "العقيدة والإيمان", description = "Foundations of Islamic creed", iconName = "star", sortOrder = 6L)
            )
            for (cat in starterCategories) {
                val catRef = db.collection("categories").document(cat.id)
                if (!catRef.get().await().exists()) {
                    catRef.set(cat.toCreateMap(adminUid)).await()
                }
            }

            val configRef = db.collection("appConfig").document("ai_settings")
            if (!configRef.get().await().exists()) {
                configRef.set(
                    mapOf(
                        "aiEnabled" to true,
                        "requireVerificationBanner" to true,
                        "defaultModel" to "gemini-4-hydrogen",
                        "defaultDialect" to "Modern Standard Arabic (Fusha)",
                        "systemGuidanceNote" to "Never fabricate Quranic verses or Hadith grading. Clearly mark AI drafts as non-fatwa.",
                        "visibility" to "published",
                        "updatedBy" to adminUid,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, "scholars/khalid_al_rashed")
            Result.failure(e)
        }
    }

    // --- User Actions (Favorites, History, Sermons, Planner, Reports, Offline) ---

    suspend fun toggleFavorite(lecture: Lecture, currentlyFavorited: Boolean): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Not signed in"))
        val path = "users/$uid/favorites/${lecture.id}"
        return try {
            val docRef = db.collection("users").document(uid).collection("favorites").document(lecture.id)
            if (currentlyFavorited) {
                docRef.delete().await()
            } else {
                docRef.set(
                    mapOf(
                        "lectureId" to lecture.id,
                        "scholarId" to lecture.scholarId,
                        "scholarName" to lecture.scholarName.take(150),
                        "title" to lecture.title.take(250),
                        "mediaType" to lecture.mediaType,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun recordPlaybackProgress(
        lecture: Lecture,
        positionMs: Long,
        durationMs: Long
    ): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Not signed in"))
        val path = "users/$uid/playbackHistory/${lecture.id}"
        return try {
            val docRef = db.collection("users").document(uid).collection("playbackHistory").document(lecture.id)
            val snap = docRef.get().await()
            val safeDuration = durationMs.coerceAtLeast(0L)
            val safePos = positionMs.coerceAtLeast(0L)
            val completed = safeDuration > 0 && safePos >= (safeDuration * 0.92).toLong()
            if (snap.exists()) {
                docRef.update(
                    mapOf(
                        "scholarName" to lecture.scholarName.take(150),
                        "title" to lecture.title.take(250),
                        "positionMs" to safePos,
                        "durationMs" to safeDuration,
                        "completed" to completed,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            } else {
                docRef.set(
                    mapOf(
                        "lectureId" to lecture.id,
                        "scholarId" to lecture.scholarId,
                        "scholarName" to lecture.scholarName.take(150),
                        "title" to lecture.title.take(250),
                        "mediaType" to lecture.mediaType,
                        "positionMs" to safePos,
                        "durationMs" to safeDuration,
                        "completed" to completed,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun saveSermon(draft: SermonDraft): Result<String> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Not signed in"))
        val colRef = db.collection("users").document(uid).collection("sermons")
        val docRef = if (draft.id.isBlank()) colRef.document() else colRef.document(draft.id)
        return try {
            if (draft.id.isBlank() || !docRef.get().await().exists()) {
                docRef.set(draft.toCreateMap()).await()
            } else {
                val updates = buildMap<String, Any> {
                    put("title", draft.title.trim().ifBlank { "Untitled Sermon" }.take(250))
                    put("sermonType", draft.sermonType)
                    put("language", draft.language)
                    put("firstPart", draft.firstPart.take(100000))
                    put("secondPart", draft.secondPart.take(100000))
                    put("quranReferences", draft.quranReferences.take(20))
                    put("hadithReferences", draft.hadithReferences.take(20))
                    put("aiGenerated", draft.aiGenerated)
                    put("verificationStatus", draft.verificationStatus)
                    draft.scheduledDate?.takeIf { it.isNotBlank() }?.let { put("scheduledDate", it.take(40)) }
                    put("estimatedMinutes", draft.estimatedMinutes.coerceIn(1L, 180L))
                    put("updatedAt", FieldValue.serverTimestamp())
                }
                docRef.update(updates).await()
            }
            Result.success(docRef.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docRef.path)
            Result.failure(e)
        }
    }

    suspend fun deleteSermon(sermonId: String): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Not signed in"))
        val docRef = db.collection("users").document(uid).collection("sermons").document(sermonId)
        return try {
            docRef.delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docRef.path)
            Result.failure(e)
        }
    }

    suspend fun savePreachingPlan(item: PreachingPlanItem): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Not signed in"))
        val colRef = db.collection("users").document(uid).collection("preachingPlan")
        val docRef = if (item.id.isBlank()) colRef.document() else colRef.document(item.id)
        return try {
            if (item.id.isBlank() || !docRef.get().await().exists()) {
                docRef.set(item.toCreateMap()).await()
            } else {
                val updates = buildMap<String, Any> {
                    put("dayOfWeek", item.dayOfWeek.trim().take(30))
                    put("dateLabel", item.dateLabel.trim().take(40))
                    put("topic", item.topic.trim().take(250))
                    put("mosqueName", item.mosqueName.trim().take(200))
                    item.sermonId?.takeIf { it.isNotBlank() }?.let { put("sermonId", it.take(128)) }
                    put("notes", item.notes.trim().take(3000))
                    put("completed", item.completed)
                    put("updatedAt", FieldValue.serverTimestamp())
                }
                docRef.update(updates).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docRef.path)
            Result.failure(e)
        }
    }

    suspend fun deletePreachingPlan(planId: String): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Not signed in"))
        val docRef = db.collection("users").document(uid).collection("preachingPlan").document(planId)
        return try {
            docRef.delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docRef.path)
            Result.failure(e)
        }
    }

    suspend fun submitReport(
        targetType: String,
        targetId: String,
        targetTitle: String,
        reason: String
    ): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Not signed in"))
        val docRef = db.collection("reports").document()
        return try {
            require(reason.trim().length >= 3) { "Please provide a brief reason for the report." }
            docRef.set(
                mapOf(
                    "userId" to uid,
                    "targetType" to targetType,
                    "targetId" to targetId.take(128),
                    "targetTitle" to targetTitle.take(250),
                    "reason" to reason.trim().take(2000),
                    "status" to "OPEN",
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docRef.path)
            Result.failure(e)
        }
    }

    // --- Legal Offline Downloads & Device Video Imports ---

    suspend fun downloadLectureForOffline(lecture: Lecture): Result<Unit> = withContext(Dispatchers.IO) {
        try {
            var localMediaPath: String? = null
            val normalizedVideo = com.example.media.MediaMetadataHelper.normalizeDirectVideoUrl(lecture.videoUrl)
                ?.takeIf { it.startsWith("https://") || it.startsWith("http://") }
            val audioUrl = lecture.audioUrl?.takeIf { it.startsWith("https://") || it.startsWith("http://") }

            val downloadTarget: Pair<String, String>? = when {
                normalizedVideo != null && audioUrl == null -> normalizedVideo to "mp4"
                audioUrl != null -> audioUrl to "mp3"
                normalizedVideo != null -> normalizedVideo to "mp4"
                else -> null
            }

            if (downloadTarget != null) {
                val (url, ext) = downloadTarget
                val dir = File(appContext.filesDir, "offline_media").apply { mkdirs() }
                val targetFile = File(dir, "${lecture.id}.$ext")
                val request = Request.Builder().url(url).build()
                httpClient.newCall(request).execute().use { response ->
                    if (!response.isSuccessful) {
                        error("Media download failed with HTTP ${response.code}")
                    }
                    response.body?.byteStream()?.use { input ->
                        FileOutputStream(targetFile).use { output ->
                            input.copyTo(output)
                        }
                    }
                }
                localMediaPath = targetFile.absolutePath
            }
            offlineDao.upsert(
                OfflineLectureEntity(
                    lectureId = lecture.id,
                    scholarId = lecture.scholarId,
                    scholarName = lecture.scholarName,
                    title = lecture.title,
                    arabicTitle = lecture.arabicTitle,
                    mediaType = lecture.mediaType,
                    localFilePath = localMediaPath,
                    transcriptAr = lecture.transcriptAr,
                    transcriptEn = lecture.transcriptEn,
                    downloadedAtMillis = System.currentTimeMillis()
                )
            )
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "Offline download failed", e)
            Result.failure(e)
        }
    }

    suspend fun saveImportedDeviceVideo(
        imported: com.example.media.ImportedDeviceVideo,
        scholarName: String,
        titleOverride: String
    ): Result<Lecture> = withContext(Dispatchers.IO) {
        try {
            val cleanTitle = titleOverride.trim().ifBlank { imported.displayTitle }
            val entity = OfflineLectureEntity(
                lectureId = imported.id,
                scholarId = "local_device",
                scholarName = scholarName.trim().ifBlank { "Device Video" },
                title = cleanTitle,
                arabicTitle = cleanTitle,
                mediaType = com.example.data.model.MediaType.VIDEO.name,
                localFilePath = imported.localVideoPath,
                transcriptAr = imported.thumbnailPath, // optional local poster path reference
                transcriptEn = null,
                downloadedAtMillis = System.currentTimeMillis()
            )
            offlineDao.upsert(entity)
            Result.success(
                Lecture(
                    id = imported.id,
                    scholarId = "local_device",
                    scholarName = entity.scholarName,
                    scholarArabicName = entity.scholarName,
                    title = cleanTitle,
                    arabicTitle = cleanTitle,
                    description = "Uploaded from device storage",
                    mediaType = com.example.data.model.MediaType.VIDEO.name,
                    category = "Uploaded Videos",
                    videoUrl = imported.localVideoPath,
                    thumbnailUrl = imported.thumbnailPath,
                    durationSeconds = imported.durationSeconds,
                    verifiedSource = true
                )
            )
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun removeOfflineDownload(lectureId: String): Result<Unit> = withContext(Dispatchers.IO) {
        try {
            offlineDao.getById(lectureId)?.let { entity ->
                entity.localFilePath?.let { path ->
                    File(path).takeIf { it.exists() }?.delete()
                }
                if (entity.scholarId == "local_device") {
                    entity.transcriptAr?.let { thumb ->
                        File(thumb).takeIf { it.exists() }?.delete()
                    }
                }
            }
            offlineDao.deleteById(lectureId)
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    // --- Admin Management Operations ---

    suspend fun saveScholarAdmin(scholar: Scholar): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Not signed in"))
        val col = db.collection("scholars")
        val docRef = if (scholar.id.isBlank()) col.document() else col.document(scholar.id)
        return try {
            if (scholar.id.isBlank() || !docRef.get().await().exists()) {
                docRef.set(scholar.toCreateMap(uid)).await()
            } else {
                val updates = buildMap<String, Any> {
                    put("fullName", scholar.fullName.trim().take(150))
                    put("arabicName", scholar.arabicName.trim().take(150))
                    put("title", scholar.title.trim().take(200))
                    put("shortBio", scholar.shortBio.trim().take(1000))
                    put("introduction", scholar.introduction.trim().take(5000))
                    scholar.photoUrl?.takeIf { it.isNotBlank() }?.let { put("photoUrl", it.trim().take(2000)) }
                    put("featured", scholar.featured)
                    put("priorityRank", scholar.priorityRank.coerceIn(1L, 10000L))
                    put("categories", scholar.categories.take(10))
                    put("officialLinks", scholar.officialLinks.take(10))
                    put("socialLinks", scholar.socialLinks.take(10))
                    put("visibility", scholar.visibility)
                    put("updatedAt", FieldValue.serverTimestamp())
                }
                docRef.update(updates).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docRef.path)
            Result.failure(e)
        }
    }

    suspend fun deleteScholarAdmin(scholarId: String): Result<Unit> {
        val docRef = db.collection("scholars").document(scholarId)
        return try {
            docRef.delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docRef.path)
            Result.failure(e)
        }
    }

    suspend fun saveLectureAdmin(lecture: Lecture): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Not signed in"))
        val col = db.collection("lectures")
        val docRef = if (lecture.id.isBlank()) col.document() else col.document(lecture.id)
        return try {
            if (lecture.id.isBlank() || !docRef.get().await().exists()) {
                docRef.set(lecture.toCreateMap(uid)).await()
            } else {
                val updates = buildMap<String, Any> {
                    put("scholarId", lecture.scholarId.trim())
                    put("scholarName", lecture.scholarName.trim().take(150))
                    put("scholarArabicName", lecture.scholarArabicName.trim().take(150))
                    put("title", lecture.title.trim().take(250))
                    put("arabicTitle", lecture.arabicTitle.trim().take(250))
                    put("description", lecture.description.trim().take(5000))
                    put("mediaType", lecture.mediaType)
                    put("category", lecture.category.trim().take(100))
                    lecture.youtubeVideoId?.takeIf { it.isNotBlank() }?.let { put("youtubeVideoId", it.trim().take(64)) }
                    lecture.audioUrl?.takeIf { it.isNotBlank() }?.let { put("audioUrl", it.trim().take(1500)) }
                    lecture.videoUrl?.takeIf { it.isNotBlank() }?.let { put("videoUrl", it.trim().take(1500)) }
                    lecture.externalUrl?.takeIf { it.isNotBlank() }?.let { put("externalUrl", it.trim().take(1500)) }
                    lecture.thumbnailUrl?.takeIf { it.isNotBlank() }?.let { put("thumbnailUrl", it.trim().take(1500)) }
                    lecture.transcriptAr?.takeIf { it.isNotBlank() }?.let { put("transcriptAr", it.trim().take(100000)) }
                    lecture.transcriptEn?.takeIf { it.isNotBlank() }?.let { put("transcriptEn", it.trim().take(100000)) }
                    put("durationSeconds", lecture.durationSeconds.coerceIn(0L, 86400L))
                    put("featured", lecture.featured)
                    put("verifiedSource", lecture.verifiedSource)
                    lecture.verificationNote?.takeIf { it.isNotBlank() }?.let { put("verificationNote", it.trim().take(500)) }
                    put("visibility", lecture.visibility)
                    put("updatedAt", FieldValue.serverTimestamp())
                }
                docRef.update(updates).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docRef.path)
            Result.failure(e)
        }
    }

    suspend fun deleteLectureAdmin(lectureId: String): Result<Unit> {
        val docRef = db.collection("lectures").document(lectureId)
        return try {
            docRef.delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docRef.path)
            Result.failure(e)
        }
    }

    suspend fun savePlaylistAdmin(playlist: Playlist): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Not signed in"))
        val docRef = if (playlist.id.isBlank()) db.collection("playlists").document() else db.collection("playlists").document(playlist.id)
        return try {
            if (playlist.id.isBlank() || !docRef.get().await().exists()) {
                docRef.set(playlist.toCreateMap(uid)).await()
            } else {
                docRef.update(
                    mapOf(
                        "title" to playlist.title.trim().take(200),
                        "arabicTitle" to playlist.arabicTitle.trim().take(200),
                        "description" to playlist.description.trim().take(2000),
                        "scholarId" to playlist.scholarId.trim(),
                        "category" to playlist.category.trim(),
                        "lectureIds" to playlist.lectureIds.take(50),
                        "visibility" to playlist.visibility,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docRef.path)
            Result.failure(e)
        }
    }

    suspend fun saveCategoryAdmin(category: Category): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Not signed in"))
        val docRef = if (category.id.isBlank()) db.collection("categories").document() else db.collection("categories").document(category.id)
        return try {
            if (category.id.isBlank() || !docRef.get().await().exists()) {
                docRef.set(category.toCreateMap(uid)).await()
            } else {
                docRef.update(
                    mapOf(
                        "name" to category.name.trim().take(100),
                        "arabicName" to category.arabicName.trim().take(100),
                        "description" to category.description.trim().take(500),
                        "iconName" to category.iconName.trim().take(60),
                        "sortOrder" to category.sortOrder.coerceIn(0L, 1000L),
                        "visibility" to category.visibility,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docRef.path)
            Result.failure(e)
        }
    }

    suspend fun saveAnnouncementAdmin(announcement: Announcement): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Not signed in"))
        val docRef = if (announcement.id.isBlank()) db.collection("announcements").document() else db.collection("announcements").document(announcement.id)
        return try {
            if (announcement.id.isBlank() || !docRef.get().await().exists()) {
                docRef.set(announcement.toCreateMap(uid)).await()
            } else {
                docRef.update(
                    mapOf(
                        "title" to announcement.title.trim().take(200),
                        "arabicTitle" to announcement.arabicTitle.trim().take(200),
                        "message" to announcement.message.trim().take(3000),
                        "visibility" to announcement.visibility,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docRef.path)
            Result.failure(e)
        }
    }

    suspend fun saveVerifiedSourceAdmin(source: VerifiedSource): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Not signed in"))
        val docRef = if (source.id.isBlank()) db.collection("verifiedSources").document() else db.collection("verifiedSources").document(source.id)
        return try {
            if (source.id.isBlank() || !docRef.get().await().exists()) {
                docRef.set(source.toCreateMap(uid)).await()
            } else {
                val updates = buildMap<String, Any> {
                    put("title", source.title.trim().take(200))
                    put("referenceType", source.referenceType)
                    put("arabicText", source.arabicText.trim().take(5000))
                    put("translation", source.translation.trim().take(5000))
                    put("citation", source.citation.trim().take(300))
                    put("grading", source.grading.trim().take(200))
                    source.sourceUrl?.takeIf { it.isNotBlank() }?.let { put("sourceUrl", it.trim().take(1000)) }
                    put("visibility", source.visibility)
                    put("updatedAt", FieldValue.serverTimestamp())
                }
                docRef.update(updates).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docRef.path)
            Result.failure(e)
        }
    }

    suspend fun updateReportStatusAdmin(reportId: String, status: String, notes: String): Result<Unit> {
        val docRef = db.collection("reports").document(reportId)
        return try {
            val updates = buildMap<String, Any> {
                put("status", status)
                if (notes.isNotBlank()) put("adminNotes", notes.trim().take(2000))
                put("updatedAt", FieldValue.serverTimestamp())
            }
            docRef.update(updates).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docRef.path)
            Result.failure(e)
        }
    }

    suspend fun updateUserRoleAdmin(targetUid: String, targetEmail: String, newRole: UserRole): Result<Unit> {
        val adminUid = requireUserId()
        val userRef = db.collection("users").document(targetUid)
        return try {
            userRef.update(
                mapOf(
                    "role" to newRole.name,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            val adminDoc = db.collection("admins").document(targetUid)
            if (newRole == UserRole.ADMIN) {
                adminDoc.set(
                    mapOf(
                        "email" to targetEmail,
                        "assignedBy" to adminUid,
                        "createdAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            } else {
                adminDoc.delete().await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, userRef.path)
            Result.failure(e)
        }
    }

    suspend fun saveAppConfigAdmin(config: AppConfig): Result<Unit> {
        val uid = requireUserId()
        val docRef = db.collection("appConfig").document("ai_settings")
        return try {
            val snap = docRef.get().await()
            if (snap.exists()) {
                docRef.update(
                    mapOf(
                        "aiEnabled" to config.aiEnabled,
                        "requireVerificationBanner" to config.requireVerificationBanner,
                        "defaultModel" to config.defaultModel,
                        "defaultDialect" to config.defaultDialect,
                        "systemGuidanceNote" to config.systemGuidanceNote,
                        "visibility" to "published",
                        "updatedBy" to uid,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            } else {
                docRef.set(
                    mapOf(
                        "aiEnabled" to config.aiEnabled,
                        "requireVerificationBanner" to config.requireVerificationBanner,
                        "defaultModel" to config.defaultModel,
                        "defaultDialect" to config.defaultDialect,
                        "systemGuidanceNote" to config.systemGuidanceNote,
                        "visibility" to "published",
                        "updatedBy" to uid,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docRef.path)
            Result.failure(e)
        }
    }
}
