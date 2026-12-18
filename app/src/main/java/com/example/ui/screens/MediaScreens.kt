package com.example.ui.screens

import android.annotation.SuppressLint
import android.content.Intent
import android.content.pm.ActivityInfo
import android.net.Uri
import android.view.View
import android.view.ViewGroup
import android.webkit.CookieManager
import android.webkit.WebChromeClient
import android.webkit.WebResourceRequest
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import android.widget.FrameLayout
import androidx.activity.compose.BackHandler
import androidx.annotation.OptIn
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CloseFullscreen
import androidx.compose.material.icons.rounded.CloudUpload
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.Flag
import androidx.compose.material.icons.rounded.Forward10
import androidx.compose.material.icons.rounded.Fullscreen
import androidx.compose.material.icons.rounded.HighQuality
import androidx.compose.material.icons.rounded.OpenInNew
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.PlayCircle
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Replay10
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material.icons.rounded.VideoLibrary
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.media3.common.Player
import androidx.media3.common.util.UnstableApi
import androidx.media3.ui.AspectRatioFrameLayout
import androidx.media3.ui.PlayerView
import coil.compose.AsyncImage
import com.example.auth.findActivity
import com.example.data.local.OfflineLectureEntity
import com.example.data.model.Category
import com.example.data.model.FavoriteItem
import com.example.data.model.Lecture
import com.example.data.model.MediaType
import com.example.data.model.Playlist
import com.example.data.model.Scholar
import com.example.media.MediaMetadataHelper
import com.example.media.PlayerUiState
import com.example.media.VideoQualityOption
import com.example.ui.components.LiquidGlassCard
import com.example.ui.components.ReportDialog
import com.example.ui.components.SectionHeader
import com.example.ui.components.StatusPill
import com.example.ui.components.formatDuration
import com.example.ui.theme.LocalKhutabColors
import java.io.File

@Composable
fun MediaLibraryScreen(
    lectures: List<Lecture>,
    playlists: List<Playlist>,
    categories: List<Category>,
    scholars: List<Scholar>,
    favorites: List<FavoriteItem>,
    offlineLectures: List<OfflineLectureEntity>,
    initialFilter: String?,
    isArabic: Boolean,
    isAdmin: Boolean,
    isImportingMedia: Boolean,
    onOpenLecture: (Lecture) -> Unit,
    onToggleFavorite: (Lecture, Boolean) -> Unit,
    onImportDeviceVideo: (Uri, String, String, (Lecture) -> Unit) -> Unit,
    onPublishAdminLecture: (Lecture) -> Unit,
    onRemoveOffline: (String) -> Unit
) {
    val khutabColors = LocalKhutabColors.current
    var selectedType by remember(initialFilter) {
        mutableStateOf(if (initialFilter in listOf("KHUTBAH", "AUDIO", "VIDEO", "DEVICE")) initialFilter!! else "ALL")
    }
    var selectedCategory by remember(initialFilter) {
        mutableStateOf(if (initialFilter != null && initialFilter !in listOf("KHUTBAH", "AUDIO", "VIDEO", "DEVICE")) initialFilter else null)
    }
    var query by remember { mutableStateOf("") }
    var showDeviceUploadDialog by remember { mutableStateOf(false) }
    var showAdminPublishDialog by remember { mutableStateOf(false) }

    val favIds = remember(favorites) { favorites.map { it.lectureId }.toSet() }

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
                    description = "Device Video",
                    mediaType = MediaType.VIDEO.name,
                    category = "Uploaded Videos",
                    videoUrl = entity.localFilePath,
                    thumbnailUrl = entity.transcriptAr?.takeIf { File(it).exists() },
                    verifiedSource = true
                )
            }
    }

    if (showDeviceUploadDialog) {
        DeviceVideoUploadDialog(
            scholars = scholars,
            isArabic = isArabic,
            isImporting = isImportingMedia,
            onDismiss = { showDeviceUploadDialog = false },
            onImportSelected = { uri, title, scholarName ->
                onImportDeviceVideo(uri, title, scholarName) { created ->
                    showDeviceUploadDialog = false
                    onOpenLecture(created)
                }
            }
        )
    }

    if (showAdminPublishDialog) {
        LectureEditorDialog(
            scholars = scholars,
            categories = categories,
            isArabic = isArabic,
            onDismiss = { showAdminPublishDialog = false },
            onSave = { lecture ->
                onPublishAdminLecture(lecture)
                showAdminPublishDialog = false
            },
            onImportLocalVideo = { uri, title, scholarName ->
                onImportDeviceVideo(uri, title, scholarName) { created ->
                    onOpenLecture(created)
                }
            }
        )
    }

    val combinedLectures = remember(lectures, localDeviceLectures) {
        localDeviceLectures + lectures
    }

    val filtered = remember(combinedLectures, selectedType, selectedCategory, query) {
        combinedLectures.filter { lec ->
            val typeMatch = when (selectedType) {
                "KHUTBAH" -> lec.parsedMediaType == MediaType.KHUTBAH
                "AUDIO" -> lec.parsedMediaType == MediaType.AUDIO
                "VIDEO" -> lec.parsedMediaType == MediaType.YOUTUBE || lec.parsedMediaType == MediaType.VIDEO
                "DEVICE" -> lec.scholarId == "local_device"
                else -> true
            }
            val catMatch = selectedCategory == null || lec.category.equals(selectedCategory, ignoreCase = true)
            val qMatch = query.isBlank() ||
                lec.title.contains(query, ignoreCase = true) ||
                lec.arabicTitle.contains(query, ignoreCase = true) ||
                lec.scholarName.contains(query, ignoreCase = true) ||
                lec.category.contains(query, ignoreCase = true)
            typeMatch && catMatch && qMatch
        }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            SectionHeader(
                title = if (isArabic) "مكتبة المرئيات والصوتيات والخطب" else "Video, Audio & Khutbah Library",
                subtitle = if (isArabic) "شاهد يوتيوب والفيديوهات المرفوعة مباشرة داخل التطبيق" else "Watch YouTube & uploaded videos directly inside Khutab"
            )
            Spacer(Modifier.height(8.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Button(
                    onClick = { showDeviceUploadDialog = true },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("library_upload_device_video_btn")
                ) {
                    Icon(Icons.Rounded.CloudUpload, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = if (isArabic) "رفع فيديو من الجهاز" else "Upload Device Video",
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                if (isAdmin) {
                    OutlinedButton(
                        onClick = { showAdminPublishDialog = true },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("library_publish_youtube_btn")
                    ) {
                        Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(
                            text = if (isArabic) "نشر يوتيوب / رابط" else "Publish YouTube",
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
            Spacer(Modifier.height(10.dp))
            OutlinedTextField(
                value = query,
                onValueChange = { query = it },
                placeholder = { Text(if (isArabic) "ابحث بالعنوان أو الشيخ..." else "Search by title or scholar...") },
                leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = "Search") },
                singleLine = true,
                shape = RoundedCornerShape(18.dp),
                modifier = Modifier.fillMaxWidth()
            )
        }

        item {
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                val typeChips = listOf(
                    "ALL" to (if (isArabic) "الكل" else "All"),
                    "VIDEO" to (if (isArabic) "فيديو ويوتيوب" else "Videos & YouTube"),
                    "KHUTBAH" to (if (isArabic) "خطب" else "Khutbahs"),
                    "AUDIO" to (if (isArabic) "صوتيات" else "Audio"),
                    "DEVICE" to (if (isArabic) "فيديوهات جهازي (${localDeviceLectures.size})" else "My Device (${localDeviceLectures.size})")
                )
                items(typeChips) { (key, label) ->
                    FilterChip(
                        selected = selectedType == key,
                        onClick = { selectedType = key },
                        label = { Text(label) }
                    )
                }
            }
            if (categories.isNotEmpty()) {
                Spacer(Modifier.height(6.dp))
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    item {
                        FilterChip(
                            selected = selectedCategory == null,
                            onClick = { selectedCategory = null },
                            label = { Text(if (isArabic) "كل التصنيفات" else "All Topics") }
                        )
                    }
                    items(categories, key = { it.id }) { cat ->
                        FilterChip(
                            selected = selectedCategory == cat.name,
                            onClick = { selectedCategory = if (selectedCategory == cat.name) null else cat.name },
                            label = { Text(if (isArabic) cat.arabicName else cat.name) }
                        )
                    }
                }
            }
        }

        if (playlists.isNotEmpty()) {
            item {
                SectionHeader(title = if (isArabic) "قوائم التشغيل" else "Curated Playlists")
                Spacer(Modifier.height(6.dp))
                LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    items(playlists, key = { it.id }) { playlist ->
                        LiquidGlassCard(modifier = Modifier.width(210.dp)) {
                            Text(if (isArabic) playlist.arabicTitle else playlist.title, style = MaterialTheme.typography.titleMedium)
                            Text(
                                "${playlist.lectureIds.size} ${if (isArabic) "مادة" else "items"}",
                                style = MaterialTheme.typography.labelSmall,
                                color = khutabColors.goldAccent
                            )
                            Text(playlist.description, style = MaterialTheme.typography.bodyMedium, maxLines = 2, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                }
            }
        }

        if (filtered.isEmpty()) {
            item {
                LiquidGlassCard(modifier = Modifier.fillMaxWidth()) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(Icons.Rounded.VideoLibrary, contentDescription = null, tint = khutabColors.goldAccent)
                        Text(
                            text = if (isArabic) {
                                "لا توجد مواد في هذا التصنيف حالياً. يمكنك رفع فيديو من جهازك بالضغط على الزر أعلاه."
                            } else {
                                "No items match the current filter. Tap Upload Device Video above to watch your videos inside Khutab."
                            },
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        } else {
            items(filtered, key = { it.id }) { lec ->
                if (lec.scholarId == "local_device") {
                    DeviceUploadedVideoRow(
                        lecture = lec,
                        isArabic = isArabic,
                        onPlay = { onOpenLecture(lec) },
                        onDelete = { onRemoveOffline(lec.id) }
                    )
                } else if (lec.parsedMediaType == MediaType.YOUTUBE || lec.parsedMediaType == MediaType.VIDEO) {
                    KhutabYouTubeFeedCard(
                        video = lec,
                        isFavorited = lec.id in favIds,
                        isArabic = isArabic,
                        onClick = { onOpenLecture(lec) },
                        onToggleFavorite = { onToggleFavorite(lec, lec.id in favIds) }
                    )
                } else {
                    LectureRowCard(
                        lecture = lec,
                        isFavorited = lec.id in favIds,
                        isArabic = isArabic,
                        onClick = { onOpenLecture(lec) },
                        onToggleFavorite = { onToggleFavorite(lec, lec.id in favIds) }
                    )
                }
            }
        }

        item { Spacer(Modifier.height(72.dp)) }
    }
}

@Composable
private fun DeviceUploadedVideoRow(
    lecture: Lecture,
    isArabic: Boolean,
    onPlay: () -> Unit,
    onDelete: () -> Unit
) {
    val khutabColors = LocalKhutabColors.current
    LiquidGlassCard(modifier = Modifier.fillMaxWidth(), onClick = onPlay) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(width = 86.dp, height = 56.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(khutabColors.heroGradientStart),
                contentAlignment = Alignment.Center
            ) {
                if (!lecture.thumbnailUrl.isNullOrBlank()) {
                    AsyncImage(
                        model = File(lecture.thumbnailUrl),
                        contentDescription = lecture.title,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                }
                Icon(
                    Icons.Rounded.PlayCircle,
                    contentDescription = "Play",
                    tint = Color.White,
                    modifier = Modifier.size(30.dp)
                )
            }
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                Text(
                    text = lecture.title,
                    style = MaterialTheme.typography.titleMedium,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = lecture.scholarName,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1
                )
                StatusPill(
                    label = if (isArabic) "فيديو مرفوع محلياً" else "Uploaded on Device",
                    color = khutabColors.verifiedBadge
                )
            }
            IconButton(onClick = onDelete) {
                Icon(Icons.Rounded.DeleteOutline, contentDescription = "Delete local video")
            }
        }
    }
}

@SuppressLint("SetJavaScriptEnabled")
@OptIn(UnstableApi::class)
@Composable
fun MediaPlayerScreen(
    lecture: Lecture,
    playerState: PlayerUiState,
    exoPlayerOrNull: Player?,
    isFavorited: Boolean,
    offlineEntity: OfflineLectureEntity?,
    relatedLectures: List<Lecture> = emptyList(),
    isArabic: Boolean,
    onBack: () -> Unit,
    onTogglePlay: () -> Unit,
    onSeekTo: (Long) -> Unit,
    onSkipBy: (Long) -> Unit,
    onSetSpeed: (Float) -> Unit,
    onSetQuality: (VideoQualityOption) -> Unit,
    onToggleFavorite: () -> Unit,
    onDownloadOffline: () -> Unit,
    onRemoveOffline: () -> Unit,
    onOpenRelatedLecture: (Lecture) -> Unit = {},
    onSummarizeWithAi: (String, String) -> Unit,
    onSubmitReport: (String) -> Unit
) {
    BackHandler(onBack = onBack)
    val context = LocalContext.current
    val khutabColors = LocalKhutabColors.current
    var showQualityMenu by remember { mutableStateOf(false) }
    var showSpeedMenu by remember { mutableStateOf(false) }
    var showReportDialog by remember { mutableStateOf(false) }
    var isExoFullscreen by remember { mutableStateOf(false) }

    val resolvedYoutubeId = remember(lecture.youtubeVideoId, lecture.videoUrl) {
        MediaMetadataHelper.extractYoutubeId(lecture.youtubeVideoId)
            ?: MediaMetadataHelper.extractYoutubeId(lecture.videoUrl)
    }
    val hasPlayableVideoFile = remember(lecture.videoUrl, lecture.mediaType, offlineEntity?.localFilePath) {
        !lecture.videoUrl.isNullOrBlank() ||
            (offlineEntity?.localFilePath != null &&
                (lecture.parsedMediaType == MediaType.VIDEO ||
                    offlineEntity.localFilePath.endsWith(".mp4", ignoreCase = true) ||
                    offlineEntity.localFilePath.endsWith(".mkv", ignoreCase = true) ||
                    offlineEntity.localFilePath.endsWith(".webm", ignoreCase = true)))
    }

    if (showReportDialog) {
        ReportDialog(
            targetTitle = lecture.title,
            isArabic = isArabic,
            onDismiss = { showReportDialog = false },
            onSubmit = { reason ->
                onSubmitReport(reason)
                showReportDialog = false
            }
        )
    }

    // In-App ExoPlayer Fullscreen Cinema Dialog
    if (isExoFullscreen && exoPlayerOrNull != null) {
        val activity = remember(context) { context.findActivity() }
        DisposableEffect(Unit) {
            activity?.requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_SENSOR_LANDSCAPE
            onDispose {
                activity?.requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED
            }
        }
        Dialog(
            onDismissRequest = { isExoFullscreen = false },
            properties = DialogProperties(usePlatformDefaultWidth = false, decorFitsSystemWindows = false)
        ) {
            BackHandler { isExoFullscreen = false }
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black)
            ) {
                AndroidView(
                    factory = { ctx ->
                        PlayerView(ctx).apply {
                            player = exoPlayerOrNull
                            useController = true
                            resizeMode = AspectRatioFrameLayout.RESIZE_MODE_FIT
                            setShowBuffering(PlayerView.SHOW_BUFFERING_WHEN_PLAYING)
                        }
                    },
                    update = { view -> view.player = exoPlayerOrNull },
                    modifier = Modifier.fillMaxSize()
                )
                IconButton(
                    onClick = { isExoFullscreen = false },
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(16.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.CloseFullscreen,
                        contentDescription = "Exit Fullscreen",
                        tint = Color.White
                    )
                }
            }
        }
    }

    val upNext = remember(relatedLectures, lecture.id, lecture.scholarId) {
        relatedLectures
            .filter { it.id != lecture.id }
            .sortedWith(
                compareByDescending<Lecture> { it.scholarId == lecture.scholarId }
                    .thenByDescending { it.parsedMediaType == MediaType.YOUTUBE || it.parsedMediaType == MediaType.VIDEO }
            )
            .take(8)
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = onBack, modifier = Modifier.testTag("player_back_btn")) {
                    Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back")
                }
                Row {
                    IconButton(onClick = onToggleFavorite) {
                        Icon(
                            imageVector = if (isFavorited) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
                            contentDescription = "Favorite",
                            tint = if (isFavorited) khutabColors.goldAccent else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    IconButton(onClick = { showReportDialog = true }) {
                        Icon(Icons.Rounded.Flag, contentDescription = "Report")
                    }
                }
            }
        }

        // Video Player Area (In-App YouTube IFrame Cinema OR ExoPlayer Cinema)
        if (!resolvedYoutubeId.isNullOrBlank()) {
            item {
                InAppYouTubePlayerCard(
                    youtubeVideoId = resolvedYoutubeId,
                    isArabic = isArabic,
                    onOpenExternalFallback = {
                        runCatching {
                            context.startActivity(
                                Intent(Intent.ACTION_VIEW, Uri.parse("https://www.youtube.com/watch?v=$resolvedYoutubeId"))
                            )
                        }
                    }
                )
            }
        } else if (hasPlayableVideoFile) {
            item {
                LiquidGlassCard(modifier = Modifier.fillMaxWidth(), highlightGold = true) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .aspectRatio(16f / 9f)
                            .clip(RoundedCornerShape(14.dp))
                            .background(Color.Black),
                        contentAlignment = Alignment.Center
                    ) {
                        if (exoPlayerOrNull != null && !isExoFullscreen) {
                            AndroidView(
                                factory = { ctx ->
                                    PlayerView(ctx).apply {
                                        player = exoPlayerOrNull
                                        useController = true
                                        resizeMode = AspectRatioFrameLayout.RESIZE_MODE_FIT
                                        setShowBuffering(PlayerView.SHOW_BUFFERING_WHEN_PLAYING)
                                    }
                                },
                                update = { view -> view.player = exoPlayerOrNull },
                                modifier = Modifier.fillMaxSize()
                            )
                        } else {
                            CircularProgressIndicator(color = khutabColors.goldAccent)
                        }
                    }
                    Spacer(Modifier.height(10.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedButton(
                            onClick = { isExoFullscreen = true },
                            enabled = exoPlayerOrNull != null,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("video_fullscreen_btn")
                        ) {
                            Icon(Icons.Rounded.Fullscreen, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(8.dp))
                            Text(if (isArabic) "ملء الشاشة داخل التطبيق" else "In-App Cinema Fullscreen")
                        }
                    }
                }
            }
        }

        // Metadata & Audio Controls
        item {
            LiquidGlassCard(modifier = Modifier.fillMaxWidth()) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    StatusPill(
                        label = if (lecture.verifiedSource) {
                            if (isArabic) "محتوى أصلي موثق" else "Original Scholar Content"
                        } else {
                            if (isArabic) "يتطلب مراجعة" else "Unverified Source"
                        },
                        color = if (lecture.verifiedSource) khutabColors.verifiedBadge else khutabColors.aiDraftBadge,
                        isVerified = lecture.verifiedSource
                    )
                    if (playerState.isOfflineFile || offlineEntity != null) {
                        StatusPill(label = if (isArabic) "متاح دون اتصال" else "Offline Ready", color = khutabColors.goldAccent)
                    }
                }
                Spacer(Modifier.height(10.dp))
                Text(
                    text = if (isArabic) lecture.arabicTitle else lecture.title,
                    style = MaterialTheme.typography.headlineMedium,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = if (isArabic) lecture.scholarArabicName else lecture.scholarName,
                    style = MaterialTheme.typography.titleMedium,
                    color = khutabColors.goldAccent
                )
                if (lecture.description.isNotBlank()) {
                    Spacer(Modifier.height(8.dp))
                    Text(lecture.description, style = MaterialTheme.typography.bodyLarge)
                }

                if (!lecture.audioUrl.isNullOrBlank() || hasPlayableVideoFile) {
                    Spacer(Modifier.height(14.dp))
                    val duration = playerState.durationMs.coerceAtLeast(1L)
                    val position = playerState.currentPositionMs.coerceIn(0L, duration)
                    Slider(
                        value = position.toFloat(),
                        onValueChange = { onSeekTo(it.toLong()) },
                        valueRange = 0f..duration.toFloat(),
                        colors = SliderDefaults.colors(
                            thumbColor = khutabColors.goldAccent,
                            activeTrackColor = khutabColors.goldAccent
                        )
                    )
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text(formatDuration(position / 1000), style = MaterialTheme.typography.labelSmall)
                        Text(formatDuration(duration / 1000), style = MaterialTheme.typography.labelSmall)
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceEvenly,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box {
                            AssistChip(
                                onClick = { showSpeedMenu = true },
                                label = { Text("${playerState.playbackSpeed}x") },
                                leadingIcon = { Icon(Icons.Rounded.Speed, contentDescription = null, modifier = Modifier.size(16.dp)) }
                            )
                            DropdownMenu(expanded = showSpeedMenu, onDismissRequest = { showSpeedMenu = false }) {
                                listOf(0.75f, 1.0f, 1.25f, 1.5f, 2.0f).forEach { spd ->
                                    DropdownMenuItem(
                                        text = { Text("${spd}x") },
                                        onClick = {
                                            onSetSpeed(spd)
                                            showSpeedMenu = false
                                        }
                                    )
                                }
                            }
                        }

                        IconButton(onClick = { onSkipBy(-10_000L) }) {
                            Icon(Icons.Rounded.Replay10, contentDescription = "Replay 10 seconds")
                        }
                        IconButton(
                            onClick = onTogglePlay,
                            modifier = Modifier
                                .size(56.dp)
                                .clip(RoundedCornerShape(50))
                                .background(khutabColors.goldAccent)
                        ) {
                            Icon(
                                imageVector = if (playerState.isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                                contentDescription = if (playerState.isPlaying) "Pause" else "Play",
                                tint = Color(0xFF050A08),
                                modifier = Modifier.size(30.dp)
                            )
                        }
                        IconButton(onClick = { onSkipBy(10_000L) }) {
                            Icon(Icons.Rounded.Forward10, contentDescription = "Forward 10 seconds")
                        }

                        Box {
                            AssistChip(
                                onClick = { showQualityMenu = true },
                                label = { Text(playerState.selectedQuality.label) },
                                leadingIcon = { Icon(Icons.Rounded.HighQuality, contentDescription = null, modifier = Modifier.size(16.dp)) }
                            )
                            DropdownMenu(expanded = showQualityMenu, onDismissRequest = { showQualityMenu = false }) {
                                VideoQualityOption.entries.forEach { q ->
                                    DropdownMenuItem(
                                        text = { Text(q.label) },
                                        onClick = {
                                            onSetQuality(q)
                                            showQualityMenu = false
                                        }
                                    )
                                }
                            }
                        }
                    }
                }

                if (!playerState.errorMessage.isNullOrBlank()) {
                    Spacer(Modifier.height(8.dp))
                    Text(playerState.errorMessage, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodyMedium)
                }

                Spacer(Modifier.height(12.dp))
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    if (offlineEntity == null) {
                        OutlinedButton(
                            onClick = onDownloadOffline,
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(Icons.Rounded.Download, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(if (isArabic) "حفظ دون اتصال" else "Save Offline")
                        }
                    } else {
                        OutlinedButton(
                            onClick = onRemoveOffline,
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(Icons.Rounded.DeleteOutline, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(if (isArabic) "إزالة من الجهاز" else "Remove Offline")
                        }
                    }

                    Button(
                        onClick = {
                            val textForAi = listOfNotNull(
                                lecture.title,
                                lecture.description,
                                lecture.transcriptAr,
                                lecture.transcriptEn
                            ).joinToString("\n\n")
                            onSummarizeWithAi(textForAi, "${lecture.scholarName} — ${lecture.title}")
                        },
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(Icons.Rounded.AutoAwesome, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(if (isArabic) "تلخيص بالذكاء" else "Summarize AI")
                    }
                }

                if (!lecture.externalUrl.isNullOrBlank()) {
                    Spacer(Modifier.height(8.dp))
                    OutlinedButton(
                        onClick = {
                            runCatching {
                                context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(lecture.externalUrl)))
                            }
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(Icons.Rounded.OpenInNew, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text(if (isArabic) "فتح الرابط الرسمي الخارجي" else "Open Authorized External Link")
                    }
                }
            }
        }

        // Transcript Section
        val transcript = if (lecture.scholarId == "local_device") {
            null
        } else if (isArabic) {
            lecture.transcriptAr ?: lecture.transcriptEn
        } else {
            lecture.transcriptEn ?: lecture.transcriptAr
        }
        if (!transcript.isNullOrBlank()) {
            item {
                LiquidGlassCard(modifier = Modifier.fillMaxWidth()) {
                    Text(
                        text = if (isArabic) "نص المحاضرة / الخطبة" else "Transcript / Khutbah Text",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold
                    )
                    Spacer(Modifier.height(8.dp))
                    Text(transcript, style = MaterialTheme.typography.bodyLarge)
                }
            }
        }

        if (upNext.isNotEmpty()) {
            item {
                SectionHeader(
                    title = if (isArabic) "شاهد أيضاً (التالي داخل التطبيق)" else "Up Next in Khutab",
                    subtitle = if (isArabic) "خطب وفيديوهات ذات صلة" else "Recommended khutbahs & videos"
                )
            }
            items(upNext, key = { "upnext_${it.id}" }) { nextLec ->
                UpNextCompactCard(
                    lecture = nextLec,
                    isArabic = isArabic,
                    onClick = { onOpenRelatedLecture(nextLec) }
                )
            }
        }

        item { Spacer(Modifier.height(72.dp)) }
    }
}

@Composable
private fun UpNextCompactCard(
    lecture: Lecture,
    isArabic: Boolean,
    onClick: () -> Unit
) {
    val khutabColors = LocalKhutabColors.current
    val resolvedYt = remember(lecture.youtubeVideoId, lecture.videoUrl) {
        MediaMetadataHelper.extractYoutubeId(lecture.youtubeVideoId)
            ?: MediaMetadataHelper.extractYoutubeId(lecture.videoUrl)
    }
    val thumbModel: Any? = remember(lecture.thumbnailUrl, resolvedYt) {
        val raw = lecture.thumbnailUrl
        when {
            !raw.isNullOrBlank() && raw.startsWith("/") -> File(raw)
            !raw.isNullOrBlank() -> raw
            !resolvedYt.isNullOrBlank() -> "https://img.youtube.com/vi/$resolvedYt/hqdefault.jpg"
            else -> null
        }
    }
    LiquidGlassCard(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("up_next_${lecture.id}"),
        onClick = onClick
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(width = 112.dp, height = 66.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(khutabColors.heroGradientStart),
                contentAlignment = Alignment.Center
            ) {
                if (thumbModel != null) {
                    AsyncImage(
                        model = thumbModel,
                        contentDescription = lecture.title,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                }
                Icon(
                    imageVector = Icons.Rounded.PlayCircle,
                    contentDescription = "Play",
                    tint = Color.White,
                    modifier = Modifier.size(30.dp)
                )
            }
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                Text(
                    text = if (isArabic) lecture.arabicTitle.ifBlank { lecture.title } else lecture.title.ifBlank { lecture.arabicTitle },
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = if (isArabic) lecture.scholarArabicName else lecture.scholarName,
                    style = MaterialTheme.typography.bodyMedium,
                    color = khutabColors.goldAccent,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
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
    }
}

@SuppressLint("SetJavaScriptEnabled")
@Composable
private fun InAppYouTubePlayerCard(
    youtubeVideoId: String,
    isArabic: Boolean,
    onOpenExternalFallback: () -> Unit
) {
    val context = LocalContext.current
    val activity = remember(context) { context.findActivity() }
    val khutabColors = LocalKhutabColors.current

    var useStandardDomain by remember { mutableStateOf(false) }
    var reloadNonce by remember { mutableIntStateOf(0) }
    var customFullscreenView by remember { mutableStateOf<View?>(null) }
    var customViewCallback by remember { mutableStateOf<WebChromeClient.CustomViewCallback?>(null) }
    var webViewRef by remember { mutableStateOf<WebView?>(null) }

    val baseOrigin = if (useStandardDomain) "https://www.youtube.com" else "https://www.youtube-nocookie.com"
    val embedHtml = remember(youtubeVideoId, useStandardDomain, reloadNonce) {
        val embedSrc = "$baseOrigin/embed/$youtubeVideoId?playsinline=1&rel=0&modestbranding=1&fs=1&enablejsapi=1&origin=$baseOrigin"
        """
        <!DOCTYPE html>
        <html>
        <head>
          <meta name="viewport" content="width=device-width, initial-scale=1.0, maximum-scale=1.0, user-scalable=no">
          <style>
            html, body {
              margin: 0;
              padding: 0;
              width: 100%;
              height: 100%;
              background-color: #050A08;
              overflow: hidden;
            }
            iframe {
              position: absolute;
              top: 0;
              left: 0;
              width: 100%;
              height: 100%;
              border: 0;
            }
          </style>
        </head>
        <body>
          <iframe
            src="$embedSrc"
            allow="accelerometer; autoplay; clipboard-write; encrypted-media; gyroscope; picture-in-picture; web-share; fullscreen"
            allowfullscreen
            referrerpolicy="strict-origin-when-cross-origin">
          </iframe>
        </body>
        </html>
        """.trimIndent()
    }

    DisposableEffect(Unit) {
        onDispose {
            runCatching {
                customViewCallback?.onCustomViewHidden()
                customFullscreenView = null
                activity?.requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED
                webViewRef?.apply {
                    stopLoading()
                    onPause()
                    destroy()
                }
            }
        }
    }

    if (customFullscreenView != null) {
        DisposableEffect(customFullscreenView) {
            activity?.requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_SENSOR_LANDSCAPE
            onDispose {
                activity?.requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED
            }
        }
        Dialog(
            onDismissRequest = {
                customViewCallback?.onCustomViewHidden()
                customFullscreenView = null
                customViewCallback = null
            },
            properties = DialogProperties(usePlatformDefaultWidth = false, decorFitsSystemWindows = false)
        ) {
            BackHandler {
                customViewCallback?.onCustomViewHidden()
                customFullscreenView = null
                customViewCallback = null
            }
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black)
            ) {
                AndroidView(
                    factory = { ctx ->
                        FrameLayout(ctx).apply {
                            val view = customFullscreenView
                            (view?.parent as? ViewGroup)?.removeView(view)
                            if (view != null) {
                                addView(
                                    view,
                                    FrameLayout.LayoutParams(
                                        ViewGroup.LayoutParams.MATCH_PARENT,
                                        ViewGroup.LayoutParams.MATCH_PARENT
                                    )
                                )
                            }
                        }
                    },
                    modifier = Modifier.fillMaxSize()
                )
            }
        }
    }

    LiquidGlassCard(modifier = Modifier.fillMaxWidth(), highlightGold = true) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            StatusPill(
                label = if (isArabic) "تشغيل يوتيوب داخل التطبيق" else "In-App YouTube Player",
                color = khutabColors.goldAccent
            )
            Row {
                IconButton(onClick = { reloadNonce++ }) {
                    Icon(Icons.Rounded.Refresh, contentDescription = "Reload Video", tint = khutabColors.goldSoft)
                }
            }
        }
        Spacer(Modifier.height(8.dp))
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(16f / 9f)
                .clip(RoundedCornerShape(14.dp))
                .background(Color(0xFF050A08))
        ) {
            AndroidView(
                factory = { ctx ->
                    WebView(ctx).apply {
                        webViewRef = this
                        setBackgroundColor(android.graphics.Color.parseColor("#050A08"))
                        CookieManager.getInstance().setAcceptCookie(true)
                        CookieManager.getInstance().setAcceptThirdPartyCookies(this, true)
                        settings.apply {
                            javaScriptEnabled = true
                            domStorageEnabled = true
                            mediaPlaybackRequiresUserGesture = false
                            useWideViewPort = true
                            loadWithOverviewMode = true
                            allowFileAccess = false
                            allowContentAccess = false
                            mixedContentMode = WebSettings.MIXED_CONTENT_NEVER_ALLOW
                        }
                        webChromeClient = object : WebChromeClient() {
                            override fun onShowCustomView(view: View?, callback: CustomViewCallback?) {
                                if (view == null) return
                                customFullscreenView = view
                                customViewCallback = callback
                            }

                            override fun onHideCustomView() {
                                customViewCallback?.onCustomViewHidden()
                                customFullscreenView = null
                                customViewCallback = null
                            }
                        }
                        webViewClient = object : WebViewClient() {
                            override fun shouldOverrideUrlLoading(view: WebView?, request: WebResourceRequest?): Boolean {
                                val host = request?.url?.host?.lowercase().orEmpty()
                                val path = request?.url?.path?.lowercase().orEmpty()
                                val allowInside = (host.contains("youtube-nocookie.com") || host.contains("youtube.com")) &&
                                    (path.startsWith("/embed") || path.startsWith("/iframe_api") || path.startsWith("/s/player"))
                                return !allowInside
                            }
                        }
                        loadDataWithBaseURL(baseOrigin, embedHtml, "text/html", "UTF-8", null)
                    }
                },
                update = { webView ->
                    val currentTag = "$youtubeVideoId|$useStandardDomain|$reloadNonce"
                    if (webView.tag != currentTag) {
                        webView.tag = currentTag
                        webView.loadDataWithBaseURL(baseOrigin, embedHtml, "text/html", "UTF-8", null)
                    }
                },
                modifier = Modifier
                    .fillMaxSize()
                    .testTag("in_app_youtube_webview")
            )
        }
        Spacer(Modifier.height(10.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            OutlinedButton(
                onClick = { useStandardDomain = !useStandardDomain },
                modifier = Modifier.weight(1f)
            ) {
                Icon(Icons.Rounded.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(6.dp))
                Text(
                    text = if (isArabic) {
                        if (useStandardDomain) "الوضع الخصوصي" else "تبديل السيرفر"
                    } else {
                        if (useStandardDomain) "Use Privacy Embed" else "Switch Embed Server"
                    },
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            OutlinedButton(
                onClick = onOpenExternalFallback,
                modifier = Modifier.weight(1f)
            ) {
                Icon(Icons.Rounded.OpenInNew, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(6.dp))
                Text(
                    text = if (isArabic) "فتح في يوتيوب" else "YouTube App",
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}
