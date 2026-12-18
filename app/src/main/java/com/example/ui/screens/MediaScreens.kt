package com.example.ui.screens

import android.annotation.SuppressLint
import android.content.Intent
import android.net.Uri
import android.webkit.WebChromeClient
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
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
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.DownloadDone
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.Flag
import androidx.compose.material.icons.rounded.Forward10
import androidx.compose.material.icons.rounded.HighQuality
import androidx.compose.material.icons.rounded.OpenInNew
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Replay10
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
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
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.media3.common.Player
import androidx.media3.ui.PlayerView
import com.example.data.local.OfflineLectureEntity
import com.example.data.model.Category
import com.example.data.model.FavoriteItem
import com.example.data.model.Lecture
import com.example.data.model.MediaType
import com.example.data.model.Playlist
import com.example.media.PlayerUiState
import com.example.media.VideoQualityOption
import com.example.ui.components.LiquidGlassCard
import com.example.ui.components.ReportDialog
import com.example.ui.components.SectionHeader
import com.example.ui.components.StatusPill
import com.example.ui.components.formatDuration
import com.example.ui.theme.LocalKhutabColors

@Composable
fun MediaLibraryScreen(
    lectures: List<Lecture>,
    playlists: List<Playlist>,
    categories: List<Category>,
    favorites: List<FavoriteItem>,
    initialFilter: String?,
    isArabic: Boolean,
    onOpenLecture: (Lecture) -> Unit,
    onToggleFavorite: (Lecture, Boolean) -> Unit
) {
    val khutabColors = LocalKhutabColors.current
    var selectedType by remember(initialFilter) {
        mutableStateOf(if (initialFilter in listOf("KHUTBAH", "AUDIO", "VIDEO")) initialFilter!! else "ALL")
    }
    var selectedCategory by remember(initialFilter) {
        mutableStateOf(if (initialFilter != null && initialFilter !in listOf("KHUTBAH", "AUDIO", "VIDEO")) initialFilter else null)
    }
    var query by remember { mutableStateOf("") }
    val favIds = remember(favorites) { favorites.map { it.lectureId }.toSet() }

    val filtered = remember(lectures, selectedType, selectedCategory, query) {
        lectures.filter { lec ->
            val typeMatch = when (selectedType) {
                "KHUTBAH" -> lec.parsedMediaType == MediaType.KHUTBAH
                "AUDIO" -> lec.parsedMediaType == MediaType.AUDIO
                "VIDEO" -> lec.parsedMediaType == MediaType.YOUTUBE || lec.parsedMediaType == MediaType.VIDEO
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
                subtitle = if (isArabic) "ابحث حسب الشيخ أو التصنيف أو النوع" else "Filter by scholar, topic, or media format"
            )
            Spacer(Modifier.height(8.dp))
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
                    "KHUTBAH" to (if (isArabic) "خطب" else "Khutbahs"),
                    "VIDEO" to (if (isArabic) "فيديو ويوتيوب" else "Videos & YouTube"),
                    "AUDIO" to (if (isArabic) "صوتيات" else "Audio")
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
                    Text(
                        text = if (isArabic) "لا توجد مواد منشورة في هذا التصنيف حالياً." else "No published items match the current filter.",
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        } else {
            items(filtered, key = { it.id }) { lec ->
                LectureRowCard(
                    lecture = lec,
                    isFavorited = lec.id in favIds,
                    isArabic = isArabic,
                    onClick = { onOpenLecture(lec) },
                    onToggleFavorite = { onToggleFavorite(lec, lec.id in favIds) }
                )
            }
        }

        item { Spacer(Modifier.height(72.dp)) }
    }
}

@SuppressLint("SetJavaScriptEnabled")
@Composable
fun MediaPlayerScreen(
    lecture: Lecture,
    playerState: PlayerUiState,
    exoPlayerOrNull: Player?,
    isFavorited: Boolean,
    offlineEntity: OfflineLectureEntity?,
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
    onSummarizeWithAi: (String, String) -> Unit,
    onSubmitReport: (String) -> Unit
) {
    BackHandler(onBack = onBack)
    val context = LocalContext.current
    val khutabColors = LocalKhutabColors.current
    var showQualityMenu by remember { mutableStateOf(false) }
    var showSpeedMenu by remember { mutableStateOf(false) }
    var showReportDialog by remember { mutableStateOf(false) }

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

        // Video Player Area (YouTube embed OR ExoPlayer video)
        if (!lecture.youtubeVideoId.isNullOrBlank()) {
            item {
                val ytId = lecture.youtubeVideoId
                LiquidGlassCard(modifier = Modifier.fillMaxWidth(), highlightGold = true) {
                    AndroidView(
                        factory = { ctx ->
                            WebView(ctx).apply {
                                settings.javaScriptEnabled = true
                                settings.domStorageEnabled = true
                                settings.mediaPlaybackRequiresUserGesture = false
                                webChromeClient = WebChromeClient()
                                webViewClient = WebViewClient()
                                loadUrl("https://www.youtube-nocookie.com/embed/$ytId?playsinline=1&rel=0")
                            }
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(220.dp)
                            .clip(RoundedCornerShape(14.dp))
                    )
                    Spacer(Modifier.height(10.dp))
                    OutlinedButton(
                        onClick = {
                            runCatching {
                                context.startActivity(
                                    Intent(Intent.ACTION_VIEW, Uri.parse("https://www.youtube.com/watch?v=$ytId"))
                                )
                            }
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(Icons.Rounded.OpenInNew, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text(if (isArabic) "مشاهدة على يوتيوب" else "Open in YouTube App")
                    }
                }
            }
        } else if (!lecture.videoUrl.isNullOrBlank() && exoPlayerOrNull != null) {
            item {
                LiquidGlassCard(modifier = Modifier.fillMaxWidth(), highlightGold = true) {
                    AndroidView(
                        factory = { ctx ->
                            PlayerView(ctx).apply {
                                player = exoPlayerOrNull
                                useController = true
                            }
                        },
                        update = { view -> view.player = exoPlayerOrNull },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(220.dp)
                            .clip(RoundedCornerShape(14.dp))
                    )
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

                if (!lecture.audioUrl.isNullOrBlank() || !lecture.videoUrl.isNullOrBlank() || offlineEntity?.localFilePath != null) {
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
        val transcript = if (isArabic) {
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

        item { Spacer(Modifier.height(72.dp)) }
    }
}
