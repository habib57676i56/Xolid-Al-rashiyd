package com.example.ui.screens

import android.content.Intent
import android.net.Uri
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Flag
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material.icons.rounded.Mosque
import androidx.compose.material.icons.rounded.PlaylistPlay
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material3.AssistChip
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.data.model.FavoriteItem
import com.example.data.model.Lecture
import com.example.data.model.MediaType
import com.example.data.model.Playlist
import com.example.data.model.Scholar
import com.example.ui.components.LiquidGlassCard
import com.example.ui.components.ReportDialog
import com.example.ui.components.SectionHeader
import com.example.ui.components.StatusPill
import com.example.ui.theme.LocalKhutabColors

@Composable
fun ScholarsDirectoryScreen(
    scholars: List<Scholar>,
    lectures: List<Lecture>,
    isArabic: Boolean,
    onSelectScholar: (Scholar) -> Unit
) {
    val khutabColors = LocalKhutabColors.current
    var query by remember { mutableStateOf("") }

    val filtered = remember(scholars, query) {
        if (query.isBlank()) scholars
        else scholars.filter {
            it.fullName.contains(query, ignoreCase = true) ||
                it.arabicName.contains(query, ignoreCase = true) ||
                it.shortBio.contains(query, ignoreCase = true) ||
                it.categories.any { cat -> cat.contains(query, ignoreCase = true) }
        }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            SectionHeader(
                title = if (isArabic) "دليل العلماء والدعاة" else "Scholars & Preachers Directory",
                subtitle = if (isArabic) "ملفات موثقة ومحاضرات وخطب مصنفة" else "Verified profiles, khutbahs, audio & video collections"
            )
            Spacer(Modifier.height(8.dp))
            OutlinedTextField(
                value = query,
                onValueChange = { query = it },
                placeholder = { Text(if (isArabic) "ابحث عن عالم أو تصنيف..." else "Search scholars or topics...") },
                leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = "Search") },
                singleLine = true,
                shape = RoundedCornerShape(18.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("scholars_search_input")
            )
        }

        if (filtered.isEmpty()) {
            item {
                LiquidGlassCard(modifier = Modifier.fillMaxWidth()) {
                    Text(
                        text = if (isArabic) "لم يتم العثور على علماء مطابقين." else "No scholars match your search.",
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        } else {
            items(filtered, key = { it.id }) { scholar ->
                val count = lectures.count { it.scholarId == scholar.id }
                LiquidGlassCard(
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("scholar_card_${scholar.id}"),
                    highlightGold = scholar.featured || scholar.priorityRank == 1L,
                    onClick = { onSelectScholar(scholar) }
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                        if (!scholar.photoUrl.isNullOrBlank()) {
                            AsyncImage(
                                model = scholar.photoUrl,
                                contentDescription = scholar.fullName,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier
                                    .size(64.dp)
                                    .clip(CircleShape)
                            )
                        } else {
                            Box(
                                modifier = Modifier
                                    .size(64.dp)
                                    .clip(CircleShape)
                                    .background(khutabColors.goldAccent.copy(alpha = 0.16f)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(Icons.Rounded.Mosque, contentDescription = null, tint = khutabColors.goldAccent)
                            }
                        }

                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                Text(
                                    text = if (isArabic) scholar.arabicName else scholar.fullName,
                                    style = MaterialTheme.typography.titleLarge,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                            Text(
                                text = if (isArabic) scholar.fullName else scholar.arabicName,
                                style = MaterialTheme.typography.labelLarge,
                                color = khutabColors.goldAccent
                            )
                            Text(
                                text = scholar.shortBio,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 2
                            )
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                if (scholar.featured) {
                                    StatusPill(
                                        label = if (isArabic) "مميز" else "Featured",
                                        color = khutabColors.goldAccent,
                                        isVerified = true
                                    )
                                }
                                StatusPill(
                                    label = if (isArabic) "$count مادة" else "$count Items",
                                    color = khutabColors.verifiedBadge
                                )
                            }
                        }
                    }
                }
            }
        }
        item { Spacer(Modifier.height(72.dp)) }
    }
}

@Composable
fun ScholarDetailScreen(
    scholar: Scholar,
    lectures: List<Lecture>,
    playlists: List<Playlist>,
    favorites: List<FavoriteItem>,
    isArabic: Boolean,
    onBack: () -> Unit,
    onOpenLecture: (Lecture) -> Unit,
    onToggleFavorite: (Lecture, Boolean) -> Unit,
    onSubmitReport: (String) -> Unit
) {
    BackHandler(onBack = onBack)
    val context = LocalContext.current
    val khutabColors = LocalKhutabColors.current
    var selectedTab by remember { mutableStateOf("ALL") }
    var searchInScholar by remember { mutableStateOf("") }
    var showReportDialog by remember { mutableStateOf(false) }

    val scholarLectures = remember(lectures, scholar.id) {
        lectures.filter { it.scholarId == scholar.id }
    }
    val scholarPlaylists = remember(playlists, scholar.id) {
        playlists.filter { it.scholarId == scholar.id }
    }
    val favIds = remember(favorites) { favorites.map { it.lectureId }.toSet() }

    val displayedLectures = remember(scholarLectures, selectedTab, searchInScholar) {
        scholarLectures.filter { lec ->
            val typeOk = when (selectedTab) {
                "KHUTBAH" -> lec.parsedMediaType == MediaType.KHUTBAH
                "AUDIO" -> lec.parsedMediaType == MediaType.AUDIO
                "VIDEO" -> lec.parsedMediaType == MediaType.YOUTUBE || lec.parsedMediaType == MediaType.VIDEO
                else -> true
            }
            val searchOk = searchInScholar.isBlank() ||
                lec.title.contains(searchInScholar, ignoreCase = true) ||
                lec.arabicTitle.contains(searchInScholar, ignoreCase = true) ||
                lec.category.contains(searchInScholar, ignoreCase = true)
            typeOk && searchOk
        }
    }

    if (showReportDialog) {
        ReportDialog(
            targetTitle = scholar.fullName,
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
                IconButton(onClick = onBack, modifier = Modifier.testTag("scholar_back_btn")) {
                    Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back")
                }
                IconButton(onClick = { showReportDialog = true }, modifier = Modifier.testTag("scholar_report_btn")) {
                    Icon(Icons.Rounded.Flag, contentDescription = "Report accuracy issue")
                }
            }
        }

        // Profile Card
        item {
            LiquidGlassCard(modifier = Modifier.fillMaxWidth(), highlightGold = scholar.featured) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                    if (!scholar.photoUrl.isNullOrBlank()) {
                        AsyncImage(
                            model = scholar.photoUrl,
                            contentDescription = scholar.fullName,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .size(82.dp)
                                .clip(CircleShape)
                        )
                    } else {
                        Box(
                            modifier = Modifier
                                .size(82.dp)
                                .clip(CircleShape)
                                .background(khutabColors.goldAccent.copy(alpha = 0.2f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(Icons.Rounded.Mosque, contentDescription = null, tint = khutabColors.goldAccent, modifier = Modifier.size(36.dp))
                        }
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = if (isArabic) scholar.arabicName else scholar.fullName,
                            style = MaterialTheme.typography.headlineMedium,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = if (isArabic) scholar.fullName else scholar.arabicName,
                            style = MaterialTheme.typography.titleMedium,
                            color = khutabColors.goldAccent
                        )
                        Text(
                            text = scholar.title,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                Spacer(Modifier.height(12.dp))
                Text(
                    text = scholar.introduction.ifBlank { scholar.shortBio },
                    style = MaterialTheme.typography.bodyLarge
                )
                if (scholar.categories.isNotEmpty()) {
                    Spacer(Modifier.height(10.dp))
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(scholar.categories) { cat ->
                            StatusPill(label = cat, color = khutabColors.verifiedBadge)
                        }
                    }
                }
                if (scholar.officialLinks.isNotEmpty() || scholar.socialLinks.isNotEmpty()) {
                    Spacer(Modifier.height(12.dp))
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(scholar.officialLinks + scholar.socialLinks) { url ->
                            OutlinedButton(onClick = {
                                runCatching {
                                    context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)))
                                }
                            }) {
                                Icon(Icons.Rounded.Language, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(6.dp))
                                Text(Uri.parse(url).host ?: "Official Link")
                            }
                        }
                    }
                }
            }
        }

        // Playlists
        if (scholarPlaylists.isNotEmpty()) {
            item {
                SectionHeader(title = if (isArabic) "السلاسل وقوائم التشغيل" else "Playlists & Series")
                Spacer(Modifier.height(8.dp))
                LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    items(scholarPlaylists, key = { it.id }) { pl ->
                        LiquidGlassCard(modifier = Modifier.width(220.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Rounded.PlaylistPlay, contentDescription = null, tint = khutabColors.goldAccent)
                                Spacer(Modifier.width(6.dp))
                                Text("${pl.lectureIds.size} items", style = MaterialTheme.typography.labelSmall)
                            }
                            Spacer(Modifier.height(6.dp))
                            Text(if (isArabic) pl.arabicTitle else pl.title, style = MaterialTheme.typography.titleMedium)
                            Text(pl.description, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 2)
                        }
                    }
                }
            }
        }

        // Filter & Search within scholar
        item {
            OutlinedTextField(
                value = searchInScholar,
                onValueChange = { searchInScholar = it },
                placeholder = { Text(if (isArabic) "ابحث في مواد الشيخ..." else "Search this scholar's content...") },
                leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = "Search") },
                singleLine = true,
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(Modifier.height(10.dp))
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                val tabs = listOf(
                    "ALL" to (if (isArabic) "الكل" else "All"),
                    "KHUTBAH" to (if (isArabic) "الخطب" else "Khutbahs"),
                    "AUDIO" to (if (isArabic) "الصوتيات" else "Audio"),
                    "VIDEO" to (if (isArabic) "المرئيات" else "Videos")
                )
                items(tabs) { (key, label) ->
                    FilterChip(
                        selected = selectedTab == key,
                        onClick = { selectedTab = key },
                        label = { Text(label) }
                    )
                }
            }
        }

        if (displayedLectures.isEmpty()) {
            item {
                LiquidGlassCard(modifier = Modifier.fillMaxWidth()) {
                    Text(
                        text = if (isArabic) "لا توجد مواد منشورة ضمن هذا التصنيف بعد." else "No published recordings or khutbahs in this category yet.",
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        } else {
            items(displayedLectures, key = { it.id }) { lecture ->
                LectureRowCard(
                    lecture = lecture,
                    isFavorited = lecture.id in favIds,
                    isArabic = isArabic,
                    onClick = { onOpenLecture(lecture) },
                    onToggleFavorite = { onToggleFavorite(lecture, lecture.id in favIds) }
                )
            }
        }

        item { Spacer(Modifier.height(72.dp)) }
    }
}
