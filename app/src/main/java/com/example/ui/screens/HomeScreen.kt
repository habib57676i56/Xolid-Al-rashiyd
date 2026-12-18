package com.example.ui.screens

import android.net.Uri
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Campaign
import androidx.compose.material.icons.rounded.CloudUpload
import androidx.compose.material.icons.rounded.DownloadDone
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.Headphones
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.MenuBook
import androidx.compose.material.icons.rounded.Mosque
import androidx.compose.material.icons.rounded.PlayCircle
import androidx.compose.material.icons.rounded.RecordVoiceOver
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.VideoLibrary
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.R
import com.example.data.local.OfflineLectureEntity
import com.example.data.model.Announcement
import com.example.data.model.Category
import com.example.data.model.FavoriteItem
import com.example.data.model.Lecture
import com.example.data.model.MediaType
import com.example.data.model.PlaybackHistoryItem
import com.example.data.model.Scholar
import com.example.media.MediaMetadataHelper
import com.example.ui.components.LiquidGlassCard
import com.example.ui.components.SectionHeader
import com.example.ui.components.StatusPill
import com.example.ui.components.formatDuration
import com.example.ui.theme.LocalKhutabColors
import com.example.ui.viewmodel.CatalogSnapshot
import com.example.ui.viewmodel.UiState
import java.io.File

@Composable
fun HomeScreen(
    catalogState: UiState<CatalogSnapshot>,
    favorites: List<FavoriteItem>,
    playbackHistory: List<PlaybackHistoryItem>,
    offlineLectures: List<OfflineLectureEntity>,
    isArabic: Boolean,
    isAdmin: Boolean,
    isImportingMedia: Boolean,
    onOpenScholar: (Scholar) -> Unit,
    onOpenLecture: (Lecture, Long) -> Unit,
    onToggleFavorite: (Lecture, Boolean) -> Unit,
    onImportDeviceVideo: (Uri, String, String, (Lecture) -> Unit) -> Unit,
    onPublishAdminLecture: (Lecture) -> Unit,
    onOpenDirectory: () -> Unit,
    onOpenMediaLibrary: (String?) -> Unit,
    onOpenAiStudio: (Boolean) -> Unit,
    onOpenKhateebTools: () -> Unit,
    onOpenAdminDashboard: () -> Unit
) {
    val khutabColors = LocalKhutabColors.current
    var searchFilter by remember { mutableStateOf("") }
    var showHomeUploadDialog by remember { mutableStateOf(false) }
    var showHomePublishDialog by remember { mutableStateOf(false) }

    when (catalogState) {
        is UiState.Loading -> {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                CircularProgressIndicator(color = khutabColors.goldAccent)
            }
        }
        is UiState.Error -> {
            Box(modifier = Modifier.fillMaxSize().padding(24.dp), contentAlignment = Alignment.Center) {
                LiquidGlassCard {
                    Text(
                        text = catalogState.message,
                        color = MaterialTheme.colorScheme.error,
                        style = MaterialTheme.typography.bodyLarge
                    )
                }
            }
        }
        is UiState.Success -> {
            val catalog = catalogState.data
            val primaryScholar = catalog.scholars.firstOrNull {
                it.id == "khalid_al_rashed" ||
                    it.fullName.contains("Khalid Al-Rashed", ignoreCase = true) ||
                    it.arabicName.contains("خالد")
            } ?: Scholar(
                id = "khalid_al_rashed",
                fullName = "Sheikh Khalid Al-Rashed",
                arabicName = "الشيخ خالد بن محمد الراشد",
                title = if (isArabic) "الشيخ المميز الرئيسي" else "Primary Featured Scholar & Khateeb",
                shortBio = if (isArabic) {
                    "داعية وخطيب معروف بخطبه المؤثرة ومحاضراته في التوبة والثبات والعودة إلى الله."
                } else {
                    "Renowned contemporary preacher and Friday khateeb known for moving admonitions and sermons on repentance and steadfastness."
                },
                featured = true,
                priorityRank = 1L,
                categories = listOf("Friday Khutbahs", "Repentance", "Heart Softeners")
            )

            val localDeviceLectures = remember(offlineLectures) {
                offlineLectures.filter { it.scholarId == "local_device" && it.localFilePath != null }
                    .map { entity ->
                        Lecture(
                            id = entity.lectureId,
                            scholarId = entity.scholarId,
                            scholarName = entity.scholarName,
                            scholarArabicName = entity.scholarName,
                            title = entity.title,
                            arabicTitle = entity.arabicTitle,
                            description = if (isArabic) "فيديو مرفوع من الجهاز" else "Uploaded from Device",
                            mediaType = MediaType.VIDEO.name,
                            category = if (isArabic) "فيديوهات جهازي" else "Uploaded Videos",
                            videoUrl = entity.localFilePath,
                            thumbnailUrl = entity.transcriptAr?.takeIf { File(it).exists() },
                            verifiedSource = true
                        )
                    }
            }

            val khalidLectures = catalog.lectures.filter { it.scholarId == primaryScholar.id }
            val otherFeaturedScholars = catalog.scholars.filter { it.id != primaryScholar.id }
            val latestKhutbahs = catalog.lectures.filter { it.parsedMediaType == MediaType.KHUTBAH }
            val latestVideos = remember(localDeviceLectures, catalog.lectures) {
                (localDeviceLectures + catalog.lectures.filter {
                    it.parsedMediaType == MediaType.YOUTUBE ||
                        it.parsedMediaType == MediaType.VIDEO ||
                        !it.youtubeVideoId.isNullOrBlank() ||
                        !it.videoUrl.isNullOrBlank()
                }).distinctBy { it.id }
            }
            val audioLectures = catalog.lectures.filter { it.parsedMediaType == MediaType.AUDIO }
            val favIds = remember(favorites) { favorites.map { it.lectureId }.toSet() }

            if (showHomeUploadDialog) {
                DeviceVideoUploadDialog(
                    scholars = catalog.scholars,
                    isArabic = isArabic,
                    isImporting = isImportingMedia,
                    onDismiss = { showHomeUploadDialog = false },
                    onImportSelected = { uri, title, scholarName ->
                        onImportDeviceVideo(uri, title, scholarName) { created ->
                            showHomeUploadDialog = false
                            onOpenLecture(created, 0L)
                        }
                    }
                )
            }

            if (showHomePublishDialog) {
                LectureEditorDialog(
                    scholars = catalog.scholars,
                    categories = catalog.categories,
                    isArabic = isArabic,
                    onDismiss = { showHomePublishDialog = false },
                    onSave = { lecture ->
                        onPublishAdminLecture(lecture)
                        showHomePublishDialog = false
                    },
                    onImportLocalVideo = { uri, title, scholarName ->
                        onImportDeviceVideo(uri, title, scholarName) { created ->
                            onOpenLecture(created, 0L)
                        }
                    }
                )
            }

            val filteredLectures = remember(searchFilter, catalog.lectures, localDeviceLectures) {
                if (searchFilter.isBlank()) emptyList()
                else (localDeviceLectures + catalog.lectures).filter {
                    it.title.contains(searchFilter, ignoreCase = true) ||
                        it.arabicTitle.contains(searchFilter, ignoreCase = true) ||
                        it.scholarName.contains(searchFilter, ignoreCase = true) ||
                        it.category.contains(searchFilter, ignoreCase = true)
                }
            }

            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(20.dp)
            ) {
                // Quick Search Bar + YouTube-style Instant Upload & Publish Strip
                item {
                    OutlinedTextField(
                        value = searchFilter,
                        onValueChange = { searchFilter = it },
                        placeholder = {
                            Text(if (isArabic) "ابحث في الخطب والمحاضرات والفيديو..." else "Search khutbahs, scholars, videos, topics...")
                        },
                        leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = "Search") },
                        singleLine = true,
                        shape = RoundedCornerShape(18.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("home_search_input")
                    )
                    Spacer(Modifier.height(10.dp))
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        item {
                            Button(
                                onClick = { showHomeUploadDialog = true },
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = khutabColors.goldAccent,
                                    contentColor = Color(0xFF050A08)
                                ),
                                modifier = Modifier.testTag("home_upload_device_video_btn")
                            ) {
                                Icon(Icons.Rounded.CloudUpload, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text(
                                    text = if (isArabic) "رفع فيديو من الجهاز" else "Upload Device Video",
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                        if (isAdmin) {
                            item {
                                OutlinedButton(
                                    onClick = { showHomePublishDialog = true },
                                    border = BorderStroke(1.dp, khutabColors.goldAccent),
                                    modifier = Modifier.testTag("home_publish_youtube_btn")
                                ) {
                                    Icon(Icons.Rounded.Add, contentDescription = null, tint = khutabColors.goldAccent, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text(if (isArabic) "نشر يوتيوب / رابط" else "Publish YouTube")
                                }
                            }
                        }
                        item {
                            OutlinedButton(
                                onClick = { onOpenMediaLibrary("VIDEO") },
                                modifier = Modifier.testTag("home_video_library_btn")
                            ) {
                                Icon(Icons.Rounded.VideoLibrary, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text(if (isArabic) "كل الفيديوهات" else "All Videos")
                            }
                        }
                    }
                }

                if (searchFilter.isNotBlank()) {
                    item {
                        SectionHeader(
                            title = if (isArabic) "نتائج البحث (${filteredLectures.size})" else "Search Results (${filteredLectures.size})"
                        )
                    }
                    if (filteredLectures.isEmpty()) {
                        item {
                            LiquidGlassCard(modifier = Modifier.fillMaxWidth()) {
                                Text(
                                    text = if (isArabic) "لا توجد نتائج مطابقة." else "No matching lectures found.",
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    } else {
                        items(filteredLectures, key = { it.id }) { lecture ->
                            LectureRowCard(
                                lecture = lecture,
                                isFavorited = lecture.id in favIds,
                                isArabic = isArabic,
                                onClick = { onOpenLecture(lecture, 0L) },
                                onToggleFavorite = { onToggleFavorite(lecture, lecture.id in favIds) }
                            )
                        }
                    }
                }

                // Announcements (if any)
                if (catalog.announcements.isNotEmpty()) {
                    item {
                        AnnouncementBanner(catalog.announcements.first(), isArabic)
                    }
                }

                // 1. FEATURED SHEIKH KHALID AL-RASHED SECTION (PRIMARY PRIORITY)
                item {
                    FeaturedKhalidHeroCard(
                        scholar = primaryScholar,
                        lecturesCount = khalidLectures.size,
                        khalidLectures = khalidLectures,
                        isArabic = isArabic,
                        isAdmin = isAdmin,
                        onOpenScholar = { onOpenScholar(primaryScholar) },
                        onOpenLecture = { onOpenLecture(it, 0L) },
                        onOpenAdmin = onOpenAdminDashboard
                    )
                }

                // 7 & 8. AI SERMON ASSISTANT & POST-PRAYER SERMON GENERATOR QUICK CARDS
                item {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        LiquidGlassCard(
                            modifier = Modifier
                                .weight(1f)
                                .testTag("home_ai_assistant_card"),
                            highlightGold = true,
                            onClick = { onOpenAiStudio(false) }
                        ) {
                            Icon(
                                Icons.Rounded.AutoAwesome,
                                contentDescription = null,
                                tint = khutabColors.goldAccent,
                                modifier = Modifier.size(26.dp)
                            )
                            Spacer(Modifier.height(8.dp))
                            Text(
                                text = if (isArabic) "مساعد الخطيب الذكي" else "AI Sermon Assistant",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
                            )
                            Spacer(Modifier.height(4.dp))
                            Text(
                                text = if (isArabic) "إعداد الخطب وتلخيص الدروس" else "Draft khutbahs & summaries",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }

                        LiquidGlassCard(
                            modifier = Modifier
                                .weight(1f)
                                .testTag("home_post_prayer_card"),
                            onClick = { onOpenAiStudio(true) }
                        ) {
                            Icon(
                                Icons.Rounded.RecordVoiceOver,
                                contentDescription = null,
                                tint = khutabColors.verifiedBadge,
                                modifier = Modifier.size(26.dp)
                            )
                            Spacer(Modifier.height(8.dp))
                            Text(
                                text = if (isArabic) "موعظة بعد الصلاة" else "Post-Prayer Sermon",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
                            )
                            Spacer(Modifier.height(4.dp))
                            Text(
                                text = if (isArabic) "كلمات قصيرة مؤثرة" else "Generate 3-min reminders",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }

                // Khateeb Workspace Shortcut + Offline Summary
                item {
                    LiquidGlassCard(
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("home_khateeb_studio_card"),
                        onClick = onOpenKhateebTools
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(14.dp)
                        ) {
                            Image(
                                painter = painterResource(id = R.drawable.img_khateeb_studio),
                                contentDescription = "Khateeb Studio",
                                contentScale = ContentScale.Crop,
                                modifier = Modifier
                                    .size(68.dp)
                                    .clip(RoundedCornerShape(14.dp))
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = if (isArabic) "استوديو الخطيب والإمام" else "Khateeb & Imam Workspace",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = if (isArabic) {
                                        "محرر الخطبتين • المؤقت • التمرير التلقائي • تصدير PDF و DOCX"
                                    } else {
                                        "Two-part editor • Sermon timer • Auto-scroll • PDF & DOCX export"
                                    },
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            if (offlineLectures.isNotEmpty()) {
                                StatusPill(
                                    label = "${offlineLectures.size} Offline",
                                    color = khutabColors.verifiedBadge
                                )
                            }
                        }
                    }
                }

                // 9. CONTINUE LISTENING
                if (playbackHistory.isNotEmpty()) {
                    item {
                        SectionHeader(
                            title = if (isArabic) "متابعة الاستماع" else "Continue Listening",
                            subtitle = if (isArabic) "استأنف من حيث توقفت" else "Resume from your last position"
                        )
                        Spacer(Modifier.height(8.dp))
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                            items(playbackHistory.take(8), key = { it.lectureId }) { hist ->
                                val linkedLecture = catalog.lectures.firstOrNull { it.id == hist.lectureId }
                                LiquidGlassCard(
                                    modifier = Modifier.width(230.dp),
                                    onClick = {
                                        if (linkedLecture != null) {
                                            onOpenLecture(linkedLecture, hist.positionMs)
                                        }
                                    }
                                ) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Icon(Icons.Rounded.History, contentDescription = null, tint = khutabColors.goldAccent)
                                        Spacer(Modifier.width(6.dp))
                                        Text(
                                            text = hist.mediaType,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = khutabColors.goldAccent
                                        )
                                    }
                                    Spacer(Modifier.height(6.dp))
                                    Text(
                                        text = hist.title,
                                        style = MaterialTheme.typography.titleMedium,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = hist.scholarName,
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1
                                    )
                                    Spacer(Modifier.height(6.dp))
                                    Text(
                                        text = "${formatDuration(hist.positionMs / 1000)} / ${formatDuration(hist.durationMs / 1000)}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = khutabColors.verifiedBadge
                                    )
                                }
                            }
                        }
                    }
                }

                // 2. FEATURED SCHOLARS & PREACHERS
                item {
                    SectionHeader(
                        title = if (isArabic) "العلماء والدعاة المميزون" else "Featured Scholars & Preachers",
                        actionLabel = if (isArabic) "الدليل الكامل" else "View All",
                        onActionClick = onOpenDirectory
                    )
                    Spacer(Modifier.height(8.dp))
                    if (otherFeaturedScholars.isEmpty()) {
                        LiquidGlassCard(modifier = Modifier.fillMaxWidth()) {
                            Text(
                                text = if (isArabic) {
                                    "الشيخ خالد الراشد معروض في الصدارة. يمكن للإدارة إضافة علماء ودعاة آخرين من لوحة التحكم دون تحديث التطبيق."
                                } else {
                                    "Sheikh Khalid Al-Rashed is featured above. Admins can add additional verified scholars directly from the Admin Dashboard."
                                },
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    } else {
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                            items(otherFeaturedScholars, key = { it.id }) { scholar ->
                                ScholarCarouselCard(scholar = scholar, isArabic = isArabic) {
                                    onOpenScholar(scholar)
                                }
                            }
                        }
                    }
                }

                // 6. ISLAMIC TOPICS & CATEGORIES
                if (catalog.categories.isNotEmpty()) {
                    item {
                        SectionHeader(
                            title = if (isArabic) "الموضوعات والتصنيفات الإسلامية" else "Islamic Topics & Categories",
                            actionLabel = if (isArabic) "المكتبة" else "Browse",
                            onActionClick = { onOpenMediaLibrary(null) }
                        )
                        Spacer(Modifier.height(8.dp))
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            items(catalog.categories, key = { it.id }) { cat ->
                                CategoryChipCard(cat, isArabic) {
                                    onOpenMediaLibrary(cat.name)
                                }
                            }
                        }
                    }
                }

                // 3. LATEST KHUTBAHS
                item {
                    SectionHeader(
                        title = if (isArabic) "أحدث خطب الجمعة" else "Latest Khutbahs",
                        actionLabel = if (isArabic) "الكل" else "See All",
                        onActionClick = { onOpenMediaLibrary("KHUTBAH") }
                    )
                    Spacer(Modifier.height(8.dp))
                    if (latestKhutbahs.isEmpty()) {
                        EmptyCatalogNotice(isArabic, isAdmin, onOpenAdminDashboard)
                    } else {
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            latestKhutbahs.take(4).forEach { lecture ->
                                LectureRowCard(
                                    lecture = lecture,
                                    isFavorited = lecture.id in favIds,
                                    isArabic = isArabic,
                                    onClick = { onOpenLecture(lecture, 0L) },
                                    onToggleFavorite = { onToggleFavorite(lecture, lecture.id in favIds) }
                                )
                            }
                        }
                    }
                }

                // 4. YOUTUBE-STYLE KHUTBAH & VIDEO FEED (IN-APP CINEMA)
                item {
                    SectionHeader(
                        title = if (isArabic) "قناة الخطب والمرئيات (داخل التطبيق)" else "Khutbah & Video Feed (Watch In-App)",
                        subtitle = if (isArabic) "اضغط للمشاهدة فوراً داخل التطبيق بجودة عالية" else "Tap any video to watch natively inside Khutab",
                        actionLabel = if (isArabic) "المكتبة" else "See All",
                        onActionClick = { onOpenMediaLibrary("VIDEO") }
                    )
                    Spacer(Modifier.height(10.dp))
                    if (latestVideos.isEmpty()) {
                        LiquidGlassCard(
                            modifier = Modifier.fillMaxWidth(),
                            highlightGold = true,
                            onClick = { showHomeUploadDialog = true }
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                                Icon(Icons.Rounded.CloudUpload, contentDescription = null, tint = khutabColors.goldAccent, modifier = Modifier.size(30.dp))
                                Text(
                                    text = if (isArabic) {
                                        "لا توجد مقاطع منشورة بعد. اضغط هنا لرفع فيديو من جهازك ومشاهدته داخل التطبيق."
                                    } else {
                                        "No videos yet. Tap here to upload a video from your device or publish a YouTube sermon."
                                    },
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    } else {
                        Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                            latestVideos.take(10).forEach { video ->
                                KhutabYouTubeFeedCard(
                                    video = video,
                                    isFavorited = video.id in favIds,
                                    isArabic = isArabic,
                                    onClick = { onOpenLecture(video, 0L) },
                                    onToggleFavorite = { onToggleFavorite(video, video.id in favIds) }
                                )
                            }
                        }
                    }
                }

                // 5. POPULAR AUDIO LECTURES
                if (audioLectures.isNotEmpty()) {
                    item {
                        SectionHeader(
                            title = if (isArabic) "محاضرات صوتية مختارة" else "Popular Audio Lectures",
                            actionLabel = if (isArabic) "الصوتيات" else "Audio",
                            onActionClick = { onOpenMediaLibrary("AUDIO") }
                        )
                        Spacer(Modifier.height(8.dp))
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            audioLectures.take(4).forEach { lecture ->
                                LectureRowCard(
                                    lecture = lecture,
                                    isFavorited = lecture.id in favIds,
                                    isArabic = isArabic,
                                    onClick = { onOpenLecture(lecture, 0L) },
                                    onToggleFavorite = { onToggleFavorite(lecture, lecture.id in favIds) }
                                )
                            }
                        }
                    }
                }

                // 10. PERSONAL FAVORITES
                item {
                    SectionHeader(
                        title = if (isArabic) "المفضلة الشخصية" else "Personal Favorites"
                    )
                    Spacer(Modifier.height(8.dp))
                    if (favorites.isEmpty()) {
                        LiquidGlassCard(modifier = Modifier.fillMaxWidth()) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                Icon(Icons.Rounded.FavoriteBorder, contentDescription = null, tint = khutabColors.goldAccent)
                                Text(
                                    text = if (isArabic) "اضغط على القلب لحفظ الخطب والمحاضرات المفضلة لديك." else "Tap the heart icon on any khutbah or lecture to save it here.",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    } else {
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                            items(favorites, key = { it.lectureId }) { fav ->
                                val linked = catalog.lectures.firstOrNull { it.id == fav.lectureId }
                                LiquidGlassCard(
                                    modifier = Modifier.width(210.dp),
                                    onClick = { if (linked != null) onOpenLecture(linked, 0L) }
                                ) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Icon(Icons.Rounded.Favorite, contentDescription = null, tint = khutabColors.goldAccent, modifier = Modifier.size(18.dp))
                                        Spacer(Modifier.width(6.dp))
                                        Text(fav.mediaType, style = MaterialTheme.typography.labelSmall, color = khutabColors.goldAccent)
                                    }
                                    Spacer(Modifier.height(6.dp))
                                    Text(fav.title, style = MaterialTheme.typography.titleMedium, maxLines = 2, overflow = TextOverflow.Ellipsis)
                                    Text(fav.scholarName, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1)
                                }
                            }
                        }
                    }
                }

                // Offline Downloads Summary
                if (offlineLectures.isNotEmpty()) {
                    item {
                        SectionHeader(
                            title = if (isArabic) "التنزيلات المحفوظة دون اتصال" else "Downloaded for Offline Access"
                        )
                        Spacer(Modifier.height(8.dp))
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            offlineLectures.forEach { offline ->
                                val linked = catalog.lectures.firstOrNull { it.id == offline.lectureId }
                                    ?: Lecture(
                                        id = offline.lectureId,
                                        scholarId = offline.scholarId,
                                        scholarName = offline.scholarName,
                                        scholarArabicName = offline.scholarName,
                                        title = offline.title,
                                        arabicTitle = offline.arabicTitle,
                                        mediaType = offline.mediaType,
                                        videoUrl = offline.localFilePath,
                                        transcriptAr = offline.transcriptAr,
                                        transcriptEn = offline.transcriptEn
                                    )
                                LiquidGlassCard(
                                    modifier = Modifier.fillMaxWidth(),
                                    onClick = { onOpenLecture(linked, 0L) }
                                ) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Icon(Icons.Rounded.DownloadDone, contentDescription = null, tint = khutabColors.verifiedBadge)
                                        Spacer(Modifier.width(10.dp))
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(if (isArabic) offline.arabicTitle else offline.title, style = MaterialTheme.typography.titleMedium)
                                            Text(offline.scholarName, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                item { Spacer(Modifier.height(72.dp)) }
            }
        }
    }
}

@Composable
private fun FeaturedKhalidHeroCard(
    scholar: Scholar,
    lecturesCount: Int,
    khalidLectures: List<Lecture>,
    isArabic: Boolean,
    isAdmin: Boolean,
    onOpenScholar: () -> Unit,
    onOpenLecture: (Lecture) -> Unit,
    onOpenAdmin: () -> Unit
) {
    val khutabColors = LocalKhutabColors.current
    Surface(
        shape = RoundedCornerShape(26.dp),
        border = BorderStroke(1.25.dp, khutabColors.goldAccent.copy(alpha = 0.75f)),
        tonalElevation = 6.dp,
        modifier = Modifier
            .fillMaxWidth()
            .testTag("featured_khalid_hero")
    ) {
        Box {
            Image(
                painter = painterResource(id = R.drawable.img_khalid_banner),
                contentDescription = "Sheikh Khalid Al-Rashed Featured Banner",
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(270.dp)
            )
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(270.dp)
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(
                                Color(0x55050A08),
                                Color(0xCC06281E),
                                Color(0xF5050A08)
                            )
                        )
                    )
            )
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    StatusPill(
                        label = if (isArabic) "الشيخ المميز الرئيسي" else "PRIMARY FEATURED SCHOLAR",
                        color = khutabColors.goldSoft,
                        isVerified = true
                    )
                    if (!scholar.photoUrl.isNullOrBlank()) {
                        AsyncImage(
                            model = scholar.photoUrl,
                            contentDescription = scholar.fullName,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .size(54.dp)
                                .clip(CircleShape)
                        )
                    } else {
                        Box(
                            modifier = Modifier
                                .size(50.dp)
                                .clip(CircleShape)
                                .background(khutabColors.goldAccent.copy(alpha = 0.2f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(Icons.Rounded.Mosque, contentDescription = null, tint = khutabColors.goldSoft)
                        }
                    }
                }

                Text(
                    text = if (isArabic) scholar.arabicName else scholar.fullName,
                    style = MaterialTheme.typography.headlineLarge,
                    color = Color.White
                )
                Text(
                    text = if (isArabic) scholar.fullName else scholar.arabicName,
                    style = MaterialTheme.typography.titleMedium,
                    color = khutabColors.goldSoft
                )
                Text(
                    text = scholar.shortBio,
                    style = MaterialTheme.typography.bodyMedium,
                    color = Color(0xFFE0ECE6),
                    maxLines = 3,
                    overflow = TextOverflow.Ellipsis
                )

                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Button(
                        onClick = onOpenScholar,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = khutabColors.goldAccent,
                            contentColor = Color(0xFF050A08)
                        ),
                        modifier = Modifier.testTag("open_khalid_profile_btn")
                    ) {
                        Text(
                            text = if (isArabic) "ملف الشيخ ($lecturesCount)" else "Explore Lectures ($lecturesCount)",
                            fontWeight = FontWeight.Bold
                        )
                    }
                    if (isAdmin) {
                        OutlinedButton(
                            onClick = onOpenAdmin,
                            border = BorderStroke(1.dp, khutabColors.goldSoft)
                        ) {
                            Text(if (isArabic) "إضافة مادة" else "Add Media", color = Color.White)
                        }
                    }
                }

                if (khalidLectures.isNotEmpty()) {
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(khalidLectures.take(5), key = { it.id }) { lec ->
                            AssistChip(
                                onClick = { onOpenLecture(lec) },
                                label = {
                                    Text(
                                        text = if (isArabic) lec.arabicTitle else lec.title,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                },
                                leadingIcon = {
                                    Icon(Icons.Rounded.PlayCircle, contentDescription = null, modifier = Modifier.size(16.dp))
                                }
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun AnnouncementBanner(announcement: Announcement, isArabic: Boolean) {
    val khutabColors = LocalKhutabColors.current
    LiquidGlassCard(modifier = Modifier.fillMaxWidth(), highlightGold = true) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            Icon(Icons.Rounded.Campaign, contentDescription = null, tint = khutabColors.goldAccent)
            Column {
                Text(
                    text = if (isArabic) announcement.arabicTitle else announcement.title,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = announcement.message,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@Composable
private fun ScholarCarouselCard(scholar: Scholar, isArabic: Boolean, onClick: () -> Unit) {
    val khutabColors = LocalKhutabColors.current
    LiquidGlassCard(modifier = Modifier.width(190.dp), onClick = onClick) {
        if (!scholar.photoUrl.isNullOrBlank()) {
            AsyncImage(
                model = scholar.photoUrl,
                contentDescription = scholar.fullName,
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .size(56.dp)
                    .clip(CircleShape)
            )
        } else {
            Box(
                modifier = Modifier
                    .size(56.dp)
                    .clip(CircleShape)
                    .background(khutabColors.goldAccent.copy(alpha = 0.16f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(Icons.Rounded.Mosque, contentDescription = null, tint = khutabColors.goldAccent)
            }
        }
        Spacer(Modifier.height(10.dp))
        Text(
            text = if (isArabic) scholar.arabicName else scholar.fullName,
            style = MaterialTheme.typography.titleMedium,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        Text(
            text = scholar.title,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun CategoryChipCard(category: Category, isArabic: Boolean, onClick: () -> Unit) {
    val khutabColors = LocalKhutabColors.current
    LiquidGlassCard(modifier = Modifier.width(155.dp), onClick = onClick) {
        Icon(Icons.Rounded.MenuBook, contentDescription = null, tint = khutabColors.goldAccent)
        Spacer(Modifier.height(8.dp))
        Text(
            text = if (isArabic) category.arabicName else category.name,
            style = MaterialTheme.typography.titleMedium,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        Text(
            text = category.description,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
fun LectureRowCard(
    lecture: Lecture,
    isFavorited: Boolean,
    isArabic: Boolean,
    onClick: () -> Unit,
    onToggleFavorite: () -> Unit
) {
    val khutabColors = LocalKhutabColors.current
    LiquidGlassCard(modifier = Modifier.fillMaxWidth(), onClick = onClick) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                modifier = Modifier
                    .size(48.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(khutabColors.goldAccent.copy(alpha = 0.16f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = when (lecture.parsedMediaType) {
                        MediaType.YOUTUBE, MediaType.VIDEO -> Icons.Rounded.PlayCircle
                        MediaType.KHUTBAH -> Icons.Rounded.Mosque
                        MediaType.AUDIO -> Icons.Rounded.Headphones
                    },
                    contentDescription = lecture.mediaType,
                    tint = khutabColors.goldAccent
                )
            }
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                Text(
                    text = if (isArabic) lecture.arabicTitle else lecture.title,
                    style = MaterialTheme.typography.titleMedium,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = "${if (isArabic) lecture.scholarArabicName else lecture.scholarName} • ${lecture.category}",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                    StatusPill(
                        label = if (lecture.verifiedSource) {
                            if (isArabic) "مصدر موثق" else "Verified Source"
                        } else {
                            if (isArabic) "غير موثق" else "Needs Review"
                        },
                        color = if (lecture.verifiedSource) khutabColors.verifiedBadge else khutabColors.aiDraftBadge,
                        isVerified = lecture.verifiedSource
                    )
                    if (lecture.durationSeconds > 0L) {
                        Text(
                            text = formatDuration(lecture.durationSeconds),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
            IconButton(onClick = onToggleFavorite) {
                Icon(
                    imageVector = if (isFavorited) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
                    contentDescription = "Favorite",
                    tint = if (isFavorited) khutabColors.goldAccent else MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@Composable
fun KhutabYouTubeFeedCard(
    video: Lecture,
    isFavorited: Boolean,
    isArabic: Boolean,
    onClick: () -> Unit,
    onToggleFavorite: () -> Unit
) {
    val khutabColors = LocalKhutabColors.current
    val resolvedYt = remember(video.youtubeVideoId, video.videoUrl) {
        MediaMetadataHelper.extractYoutubeId(video.youtubeVideoId)
            ?: MediaMetadataHelper.extractYoutubeId(video.videoUrl)
    }
    val thumbModel: Any? = remember(video.thumbnailUrl, resolvedYt) {
        val raw = video.thumbnailUrl
        when {
            !raw.isNullOrBlank() && raw.startsWith("/") -> File(raw)
            !raw.isNullOrBlank() -> raw
            !resolvedYt.isNullOrBlank() -> "https://img.youtube.com/vi/$resolvedYt/hqdefault.jpg"
            else -> null
        }
    }

    LiquidGlassCard(modifier = Modifier.fillMaxWidth(), onClick = onClick) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(16f / 9f)
                .clip(RoundedCornerShape(16.dp))
                .background(
                    Brush.linearGradient(
                        listOf(khutabColors.heroGradientStart, Color(0xFF0A1D16))
                    )
                ),
            contentAlignment = Alignment.Center
        ) {
            if (thumbModel != null) {
                AsyncImage(
                    model = thumbModel,
                    contentDescription = video.title,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.verticalGradient(
                                listOf(Color(0x22000000), Color(0x44000000), Color(0x88050A08))
                            )
                        )
                )
            } else {
                Icon(
                    imageVector = Icons.Rounded.Mosque,
                    contentDescription = null,
                    tint = khutabColors.goldAccent.copy(alpha = 0.28f),
                    modifier = Modifier.size(64.dp)
                )
            }

            Box(
                modifier = Modifier
                    .size(56.dp)
                    .clip(CircleShape)
                    .background(Color(0xAA050A08)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Rounded.PlayCircle,
                    contentDescription = "Play Video",
                    tint = khutabColors.goldAccent,
                    modifier = Modifier.size(44.dp)
                )
            }

            Row(
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .padding(10.dp),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Surface(
                    color = Color(0xCC050A08),
                    shape = RoundedCornerShape(8.dp)
                ) {
                    Text(
                        text = when {
                            video.scholarId == "local_device" -> if (isArabic) "فيديو من جهازي" else "Device Video"
                            !resolvedYt.isNullOrBlank() -> if (isArabic) "يوتيوب • داخل التطبيق" else "YouTube • In-App"
                            else -> if (isArabic) "فيديو مباشر" else "Direct Video"
                        },
                        color = khutabColors.goldSoft,
                        style = MaterialTheme.typography.labelSmall,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                    )
                }
            }

            if (video.durationSeconds > 0L) {
                Surface(
                    color = Color(0xCC050A08),
                    shape = RoundedCornerShape(8.dp),
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .padding(10.dp)
                ) {
                    Text(
                        text = formatDuration(video.durationSeconds),
                        color = Color.White,
                        style = MaterialTheme.typography.labelSmall,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                    )
                }
            }
        }

        Spacer(Modifier.height(12.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(CircleShape)
                    .background(khutabColors.goldAccent.copy(alpha = 0.16f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(Icons.Rounded.Mosque, contentDescription = null, tint = khutabColors.goldAccent, modifier = Modifier.size(20.dp))
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = if (isArabic) video.arabicTitle.ifBlank { video.title } else video.title.ifBlank { video.arabicTitle },
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = "${if (isArabic) video.scholarArabicName else video.scholarName} • ${video.category}",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            if (video.scholarId != "local_device") {
                IconButton(onClick = onToggleFavorite) {
                    Icon(
                        imageVector = if (isFavorited) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
                        contentDescription = "Favorite",
                        tint = if (isFavorited) khutabColors.goldAccent else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}

@Composable
private fun EmptyCatalogNotice(isArabic: Boolean, isAdmin: Boolean, onOpenAdmin: () -> Unit) {
    val khutabColors = LocalKhutabColors.current
    LiquidGlassCard(modifier = Modifier.fillMaxWidth()) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            Icon(Icons.Rounded.Star, contentDescription = null, tint = khutabColors.goldAccent)
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = if (isArabic) "لا توجد خطب منشورة بعد" else "No lectures published yet",
                    style = MaterialTheme.typography.titleMedium
                )
                Text(
                    text = if (isArabic) {
                        "لا يتم اختلاق روابط أو مواد وهمية. يمكن للإدارة نشر الخطب والمحاضرات الموثقة من لوحة التحكم."
                    } else {
                        "No fabricated links or placeholder lectures are shown. Admins can publish verified khutbahs, audio, and YouTube links from the Admin Dashboard."
                    },
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
        if (isAdmin) {
            Spacer(Modifier.height(10.dp))
            Button(onClick = onOpenAdmin) {
                Text(if (isArabic) "نشر محتوى جديد" else "Publish Verified Content")
            }
        }
    }
}
