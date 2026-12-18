package com.example.ui.screens

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AdminPanelSettings
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.model.Announcement
import com.example.data.model.AppConfig
import com.example.data.model.Category
import com.example.data.model.Lecture
import com.example.data.model.MediaType
import com.example.data.model.Playlist
import com.example.data.model.ReferenceType
import com.example.data.model.Scholar
import com.example.data.model.UserRole
import com.example.data.model.VerifiedSource
import com.example.ui.components.LiquidGlassCard
import com.example.ui.components.SectionHeader
import com.example.ui.components.StatusPill
import com.example.ui.theme.LocalKhutabColors
import com.example.ui.viewmodel.AdminDashboardViewModel

@Composable
fun AdminDashboardScreen(
    viewModel: AdminDashboardViewModel,
    appConfig: AppConfig,
    isAdmin: Boolean,
    isArabic: Boolean
) {
    if (!isAdmin) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .then(Modifier),
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            LiquidGlassCard {
                Icon(Icons.Rounded.AdminPanelSettings, contentDescription = null, tint = MaterialTheme.colorScheme.error)
                Spacer(Modifier.height(8.dp))
                Text(
                    text = if (isArabic) "هذه الصفحة مخصصة للمشرفين المعتمدين فقط." else "Admin access required (habiybullohy@gmail.com or delegated admin).",
                    style = MaterialTheme.typography.titleMedium
                )
            }
        }
        return
    }

    val scholars by viewModel.allScholars.collectAsStateWithLifecycle()
    val lectures by viewModel.allLectures.collectAsStateWithLifecycle()
    val categories by viewModel.allCategories.collectAsStateWithLifecycle()
    val playlists by viewModel.allPlaylists.collectAsStateWithLifecycle()
    val announcements by viewModel.allAnnouncements.collectAsStateWithLifecycle()
    val verifiedSources by viewModel.allVerifiedSources.collectAsStateWithLifecycle()
    val reports by viewModel.allReports.collectAsStateWithLifecycle()
    val users by viewModel.allUsers.collectAsStateWithLifecycle()

    val khutabColors = LocalKhutabColors.current
    var activeTab by remember { mutableIntStateOf(0) }
    var showScholarDialog by remember { mutableStateOf<Scholar?>(null) }
    var showLectureDialog by remember { mutableStateOf(false) }
    var showCategoryDialog by remember { mutableStateOf(false) }
    var showAnnouncementDialog by remember { mutableStateOf(false) }
    var showVerifiedSourceDialog by remember { mutableStateOf(false) }
    var showPlaylistDialog by remember { mutableStateOf(false) }

    showScholarDialog?.let { editing ->
        ScholarEditorDialog(
            initial = editing,
            isArabic = isArabic,
            onDismiss = { showScholarDialog = null },
            onSave = {
                viewModel.saveScholar(it)
                showScholarDialog = null
            }
        )
    }

    if (showLectureDialog) {
        LectureEditorDialog(
            scholars = scholars,
            categories = categories,
            isArabic = isArabic,
            onDismiss = { showLectureDialog = false },
            onSave = {
                viewModel.saveLecture(it)
                showLectureDialog = false
            }
        )
    }

    if (showCategoryDialog) {
        SimpleCategoryDialog(
            onDismiss = { showCategoryDialog = false },
            onSave = {
                viewModel.saveCategory(it)
                showCategoryDialog = false
            }
        )
    }

    if (showAnnouncementDialog) {
        SimpleAnnouncementDialog(
            onDismiss = { showAnnouncementDialog = false },
            onSave = {
                viewModel.saveAnnouncement(it)
                showAnnouncementDialog = false
            }
        )
    }

    if (showVerifiedSourceDialog) {
        SimpleVerifiedSourceDialog(
            onDismiss = { showVerifiedSourceDialog = false },
            onSave = {
                viewModel.saveVerifiedSource(it)
                showVerifiedSourceDialog = false
            }
        )
    }

    if (showPlaylistDialog) {
        SimplePlaylistDialog(
            scholars = scholars,
            lectures = lectures,
            onDismiss = { showPlaylistDialog = false },
            onSave = {
                viewModel.savePlaylist(it)
                showPlaylistDialog = false
            }
        )
    }

    Column(modifier = Modifier.fillMaxSize()) {
        LazyRow(
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            val tabs = listOf(
                0 to (if (isArabic) "العلماء" else "Scholars"),
                1 to (if (isArabic) "المحاضرات والميديا" else "Lectures & YouTube"),
                2 to (if (isArabic) "التصنيفات والمصادر" else "Categories & Sources"),
                3 to (if (isArabic) "المستخدمون والبلاغات" else "Users & Reports"),
                4 to (if (isArabic) "إعدادات الذكاء" else "AI Settings")
            )
            items(tabs) { (idx, label) ->
                FilterChip(
                    selected = activeTab == idx,
                    onClick = { activeTab = idx },
                    label = { Text(label) },
                    modifier = Modifier.testTag("admin_tab_$idx")
                )
            }
        }

        when (activeTab) {
            0 -> {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    item {
                        SectionHeader(
                            title = if (isArabic) "إدارة العلماء والدعاة" else "Manage Scholars & Preachers",
                            actionLabel = if (isArabic) "+ إضافة عالم" else "+ Add Scholar",
                            onActionClick = { showScholarDialog = Scholar() }
                        )
                    }
                    items(scholars, key = { it.id }) { scholar ->
                        LiquidGlassCard(modifier = Modifier.fillMaxWidth(), highlightGold = scholar.featured) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(scholar.fullName, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                                    Text(scholar.arabicName, style = MaterialTheme.typography.bodyMedium, color = khutabColors.goldAccent)
                                    Text("Rank: ${scholar.priorityRank} • ${scholar.visibility}", style = MaterialTheme.typography.labelSmall)
                                }
                                IconButton(onClick = { showScholarDialog = scholar }) {
                                    Icon(Icons.Rounded.Star, contentDescription = "Edit Scholar", tint = khutabColors.goldAccent)
                                }
                                IconButton(onClick = { viewModel.toggleScholarVisibility(scholar) }) {
                                    Icon(
                                        imageVector = if (scholar.visibility == "published") Icons.Rounded.Visibility else Icons.Rounded.VisibilityOff,
                                        contentDescription = "Toggle Visibility"
                                    )
                                }
                                IconButton(onClick = { viewModel.deleteScholar(scholar.id) }) {
                                    Icon(Icons.Rounded.Delete, contentDescription = "Delete Scholar")
                                }
                            }
                        }
                    }
                    item { Spacer(Modifier.height(72.dp)) }
                }
            }

            1 -> {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    item {
                        SectionHeader(
                            title = if (isArabic) "المحاضرات والخطب ويوتيوب" else "Khutbahs, Audio, YouTube & Videos",
                            actionLabel = if (isArabic) "+ نشر مادة" else "+ Add Lecture",
                            onActionClick = { showLectureDialog = true }
                        )
                    }
                    items(lectures, key = { it.id }) { lec ->
                        LiquidGlassCard(modifier = Modifier.fillMaxWidth()) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(lec.title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                                    Text("${lec.scholarName} • ${lec.mediaType} • ${lec.visibility}", style = MaterialTheme.typography.bodyMedium)
                                }
                                IconButton(onClick = { viewModel.toggleLectureFeatured(lec) }) {
                                    Icon(
                                        Icons.Rounded.Star,
                                        contentDescription = "Feature",
                                        tint = if (lec.featured) khutabColors.goldAccent else MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                IconButton(onClick = { viewModel.toggleLectureVisibility(lec) }) {
                                    Icon(
                                        if (lec.visibility == "published") Icons.Rounded.Visibility else Icons.Rounded.VisibilityOff,
                                        contentDescription = "Toggle Visibility"
                                    )
                                }
                                IconButton(onClick = { viewModel.deleteLecture(lec.id) }) {
                                    Icon(Icons.Rounded.Delete, contentDescription = "Delete")
                                }
                            }
                        }
                    }
                    item { Spacer(Modifier.height(72.dp)) }
                }
            }

            2 -> {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    item {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Button(onClick = { showCategoryDialog = true }, modifier = Modifier.weight(1f)) {
                                Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("Category")
                            }
                            Button(onClick = { showPlaylistDialog = true }, modifier = Modifier.weight(1f)) {
                                Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("Playlist")
                            }
                        }
                        Spacer(Modifier.height(8.dp))
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedButton(onClick = { showAnnouncementDialog = true }, modifier = Modifier.weight(1f)) {
                                Text("Announcement")
                            }
                            OutlinedButton(onClick = { showVerifiedSourceDialog = true }, modifier = Modifier.weight(1f)) {
                                Text("Verified Source")
                            }
                        }
                    }

                    item { SectionHeader(title = "Categories (${categories.size})") }
                    items(categories, key = { it.id }) { cat ->
                        LiquidGlassCard(modifier = Modifier.fillMaxWidth()) {
                            Text("${cat.name} / ${cat.arabicName}", style = MaterialTheme.typography.titleMedium)
                            Text(cat.description, style = MaterialTheme.typography.bodyMedium)
                        }
                    }

                    item { SectionHeader(title = "Playlists (${playlists.size})") }
                    items(playlists, key = { it.id }) { pl ->
                        LiquidGlassCard(modifier = Modifier.fillMaxWidth()) {
                            Text("${pl.title} (${pl.lectureIds.size} lectures)", style = MaterialTheme.typography.titleMedium)
                        }
                    }

                    item { SectionHeader(title = "Announcements (${announcements.size})") }
                    items(announcements, key = { it.id }) { ann ->
                        LiquidGlassCard(modifier = Modifier.fillMaxWidth()) {
                            Text(ann.title, style = MaterialTheme.typography.titleMedium)
                            Text(ann.message, style = MaterialTheme.typography.bodyMedium)
                        }
                    }

                    item { SectionHeader(title = "Verified Religious Sources (${verifiedSources.size})") }
                    items(verifiedSources, key = { it.id }) { src ->
                        LiquidGlassCard(modifier = Modifier.fillMaxWidth()) {
                            StatusPill(label = "${src.referenceType} • ${src.grading}", color = khutabColors.verifiedBadge, isVerified = true)
                            Spacer(Modifier.height(6.dp))
                            Text(src.title, style = MaterialTheme.typography.titleMedium)
                            Text(src.arabicText, style = MaterialTheme.typography.bodyMedium)
                            Text(src.citation, style = MaterialTheme.typography.labelSmall, color = khutabColors.goldAccent)
                        }
                    }
                    item { Spacer(Modifier.height(72.dp)) }
                }
            }

            3 -> {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    item { SectionHeader(title = "Accuracy & Content Reports (${reports.size})") }
                    items(reports, key = { it.id }) { rep ->
                        LiquidGlassCard(modifier = Modifier.fillMaxWidth()) {
                            StatusPill(
                                label = "${rep.targetType} • ${rep.status}",
                                color = if (rep.status == "RESOLVED") khutabColors.verifiedBadge else khutabColors.aiDraftBadge
                            )
                            Spacer(Modifier.height(6.dp))
                            Text(rep.targetTitle, style = MaterialTheme.typography.titleMedium)
                            Text(rep.reason, style = MaterialTheme.typography.bodyMedium)
                            if (rep.status != "RESOLVED") {
                                Spacer(Modifier.height(8.dp))
                                Button(onClick = { viewModel.resolveReport(rep.id, "RESOLVED", "Reviewed by Admin") }) {
                                    Icon(Icons.Rounded.Check, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text("Mark Resolved")
                                }
                            }
                        }
                    }

                    item { SectionHeader(title = "Users & Roles (${users.size})") }
                    items(users, key = { it.userId }) { user ->
                        LiquidGlassCard(modifier = Modifier.fillMaxWidth()) {
                            Text(user.displayName, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                            Text("${user.email} • Current: ${user.role}", style = MaterialTheme.typography.bodyMedium)
                            Spacer(Modifier.height(8.dp))
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                UserRole.entries.forEach { r ->
                                    FilterChip(
                                        selected = user.parsedRole == r,
                                        onClick = { viewModel.updateUserRole(user, r) },
                                        label = { Text(r.name) }
                                    )
                                }
                            }
                        }
                    }
                    item { Spacer(Modifier.height(72.dp)) }
                }
            }

            else -> {
                var aiEnabled by remember(appConfig) { mutableStateOf(appConfig.aiEnabled) }
                var bannerReq by remember(appConfig) { mutableStateOf(appConfig.requireVerificationBanner) }
                var dialect by remember(appConfig) { mutableStateOf(appConfig.defaultDialect) }
                var guidance by remember(appConfig) { mutableStateOf(appConfig.systemGuidanceNote) }

                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    item {
                        SectionHeader(title = if (isArabic) "إعدادات الذكاء الاصطناعي والموثوقية" else "AI & Religious Safety Settings")
                    }
                    item {
                        LiquidGlassCard(modifier = Modifier.fillMaxWidth()) {
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                Text("Enable Islamic AI Studio")
                                Switch(checked = aiEnabled, onCheckedChange = { aiEnabled = it })
                            }
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                Text("Require Non-Fatwa Verification Banner")
                                Switch(checked = bannerReq, onCheckedChange = { bannerReq = it })
                            }
                            Spacer(Modifier.height(8.dp))
                            OutlinedTextField(value = dialect, onValueChange = { dialect = it }, label = { Text("Default Dialect") }, modifier = Modifier.fillMaxWidth())
                            Spacer(Modifier.height(8.dp))
                            OutlinedTextField(value = guidance, onValueChange = { guidance = it }, label = { Text("Guidance Note") }, minLines = 3, modifier = Modifier.fillMaxWidth())
                            Spacer(Modifier.height(12.dp))
                            Button(
                                onClick = {
                                    viewModel.saveAppConfig(
                                        appConfig.copy(
                                            aiEnabled = aiEnabled,
                                            requireVerificationBanner = bannerReq,
                                            defaultDialect = dialect,
                                            systemGuidanceNote = guidance
                                        )
                                    )
                                },
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text("Save AI Configuration")
                            }
                        }
                    }
                    item { Spacer(Modifier.height(72.dp)) }
                }
            }
        }
    }
}

@Composable
private fun ScholarEditorDialog(
    initial: Scholar,
    isArabic: Boolean,
    onDismiss: () -> Unit,
    onSave: (Scholar) -> Unit
) {
    var fullName by remember { mutableStateOf(initial.fullName) }
    var arabicName by remember { mutableStateOf(initial.arabicName) }
    var title by remember { mutableStateOf(initial.title) }
    var shortBio by remember { mutableStateOf(initial.shortBio) }
    var intro by remember { mutableStateOf(initial.introduction) }
    var photoUrl by remember { mutableStateOf(initial.photoUrl.orEmpty()) }
    var categoriesCsv by remember { mutableStateOf(initial.categories.joinToString(", ")) }
    var officialLinksCsv by remember { mutableStateOf(initial.officialLinks.joinToString(", ")) }
    var socialLinksCsv by remember { mutableStateOf(initial.socialLinks.joinToString(", ")) }
    var featured by remember { mutableStateOf(initial.featured) }
    var priorityRank by remember { mutableStateOf(initial.priorityRank.toString()) }

    val photoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        uri?.let { photoUrl = it.toString() }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (initial.id.isBlank()) "Add Scholar" else "Edit Scholar") },
        text = {
            LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                item { OutlinedTextField(value = fullName, onValueChange = { fullName = it }, label = { Text("Full Name (EN)") }, singleLine = true) }
                item { OutlinedTextField(value = arabicName, onValueChange = { arabicName = it }, label = { Text("Arabic Name") }, singleLine = true) }
                item { OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text("Title / Role") }, singleLine = true) }
                item { OutlinedTextField(value = shortBio, onValueChange = { shortBio = it }, label = { Text("Short Biography") }, minLines = 2) }
                item { OutlinedTextField(value = intro, onValueChange = { intro = it }, label = { Text("Detailed Introduction") }, minLines = 3) }
                item {
                    OutlinedTextField(value = photoUrl, onValueChange = { photoUrl = it }, label = { Text("Photo URL") }, singleLine = true)
                    Spacer(Modifier.height(4.dp))
                    OutlinedButton(onClick = {
                        photoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                    }) {
                        Icon(Icons.Rounded.PhotoLibrary, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Pick Photo")
                    }
                }
                item { OutlinedTextField(value = categoriesCsv, onValueChange = { categoriesCsv = it }, label = { Text("Categories (comma-separated)") }) }
                item { OutlinedTextField(value = officialLinksCsv, onValueChange = { officialLinksCsv = it }, label = { Text("Official Links (comma-separated)") }) }
                item { OutlinedTextField(value = socialLinksCsv, onValueChange = { socialLinksCsv = it }, label = { Text("Verified Social Links") }) }
                item { OutlinedTextField(value = priorityRank, onValueChange = { priorityRank = it }, label = { Text("Priority Rank (1 = top)") }, singleLine = true) }
                item {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Checkbox(checked = featured, onCheckedChange = { featured = it })
                        Text("Featured on Home")
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    onSave(
                        initial.copy(
                            fullName = fullName,
                            arabicName = arabicName,
                            title = title,
                            shortBio = shortBio,
                            introduction = intro,
                            photoUrl = photoUrl.takeIf { it.isNotBlank() },
                            featured = featured,
                            priorityRank = priorityRank.toLongOrNull() ?: 100L,
                            categories = categoriesCsv.split(",").map { it.trim() }.filter { it.isNotBlank() },
                            officialLinks = officialLinksCsv.split(",").map { it.trim() }.filter { it.isNotBlank() },
                            socialLinks = socialLinksCsv.split(",").map { it.trim() }.filter { it.isNotBlank() }
                        )
                    )
                },
                enabled = fullName.isNotBlank() && arabicName.isNotBlank()
            ) {
                Text(if (isArabic) "حفظ" else "Save")
            }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}

@Composable
private fun LectureEditorDialog(
    scholars: List<Scholar>,
    categories: List<Category>,
    isArabic: Boolean,
    onDismiss: () -> Unit,
    onSave: (Lecture) -> Unit
) {
    var selectedScholar by remember { mutableStateOf(scholars.firstOrNull()) }
    var title by remember { mutableStateOf("") }
    var arabicTitle by remember { mutableStateOf("") }
    var description by remember { mutableStateOf("") }
    var mediaType by remember { mutableStateOf(MediaType.YOUTUBE.name) }
    var category by remember { mutableStateOf(categories.firstOrNull()?.name ?: "Friday Khutbahs") }
    var youtubeUrlOrId by remember { mutableStateOf("") }
    var audioUrl by remember { mutableStateOf("") }
    var videoUrl by remember { mutableStateOf("") }
    var externalUrl by remember { mutableStateOf("") }
    var transcriptAr by remember { mutableStateOf("") }
    var verifiedSource by remember { mutableStateOf(true) }
    var featured by remember { mutableStateOf(false) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Publish Lecture / Khutbah / Video") },
        text = {
            LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                item {
                    Text("Scholar:", style = MaterialTheme.typography.labelLarge)
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        items(scholars, key = { it.id }) { sc ->
                            FilterChip(
                                selected = selectedScholar?.id == sc.id,
                                onClick = { selectedScholar = sc },
                                label = { Text(sc.fullName) }
                            )
                        }
                    }
                }
                item {
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        items(MediaType.entries) { mt ->
                            FilterChip(
                                selected = mediaType == mt.name,
                                onClick = { mediaType = mt.name },
                                label = { Text(mt.name) }
                            )
                        }
                    }
                }
                item { OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text("Title (EN)") }, singleLine = true) }
                item { OutlinedTextField(value = arabicTitle, onValueChange = { arabicTitle = it }, label = { Text("Arabic Title") }, singleLine = true) }
                item { OutlinedTextField(value = category, onValueChange = { category = it }, label = { Text("Category") }, singleLine = true) }
                item { OutlinedTextField(value = youtubeUrlOrId, onValueChange = { youtubeUrlOrId = it }, label = { Text("YouTube URL or Video ID") }, singleLine = true) }
                item { OutlinedTextField(value = audioUrl, onValueChange = { audioUrl = it }, label = { Text("Direct Audio URL (MP3/M4A)") }, singleLine = true) }
                item { OutlinedTextField(value = videoUrl, onValueChange = { videoUrl = it }, label = { Text("Direct Video URL (MP4/HLS)") }, singleLine = true) }
                item { OutlinedTextField(value = externalUrl, onValueChange = { externalUrl = it }, label = { Text("Authorized External Link") }, singleLine = true) }
                item { OutlinedTextField(value = description, onValueChange = { description = it }, label = { Text("Description") }, minLines = 2) }
                item { OutlinedTextField(value = transcriptAr, onValueChange = { transcriptAr = it }, label = { Text("Arabic Text / Transcript") }, minLines = 3) }
                item {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Checkbox(checked = verifiedSource, onCheckedChange = { verifiedSource = it })
                        Text("Verified Religious Source")
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Checkbox(checked = featured, onCheckedChange = { featured = it })
                        Text("Feature on Home")
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val sc = selectedScholar ?: return@Button
                    onSave(
                        Lecture(
                            scholarId = sc.id,
                            scholarName = sc.fullName,
                            scholarArabicName = sc.arabicName,
                            title = title,
                            arabicTitle = arabicTitle.ifBlank { title },
                            description = description,
                            mediaType = mediaType,
                            category = category,
                            youtubeVideoId = youtubeUrlOrId.takeIf { it.isNotBlank() },
                            audioUrl = audioUrl.takeIf { it.isNotBlank() },
                            videoUrl = videoUrl.takeIf { it.isNotBlank() },
                            externalUrl = externalUrl.takeIf { it.isNotBlank() },
                            transcriptAr = transcriptAr.takeIf { it.isNotBlank() },
                            verifiedSource = verifiedSource,
                            featured = featured
                        )
                    )
                },
                enabled = selectedScholar != null && title.isNotBlank()
            ) {
                Text(if (isArabic) "نشر" else "Publish")
            }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}

@Composable
private fun SimpleCategoryDialog(onDismiss: () -> Unit, onSave: (Category) -> Unit) {
    var name by remember { mutableStateOf("") }
    var arName by remember { mutableStateOf("") }
    var desc by remember { mutableStateOf("") }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Add Category") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("Name (EN)") })
                OutlinedTextField(value = arName, onValueChange = { arName = it }, label = { Text("Arabic Name") })
                OutlinedTextField(value = desc, onValueChange = { desc = it }, label = { Text("Description") })
            }
        },
        confirmButton = {
            Button(onClick = { onSave(Category(name = name, arabicName = arName.ifBlank { name }, description = desc)) }, enabled = name.isNotBlank()) {
                Text("Save")
            }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}

@Composable
private fun SimpleAnnouncementDialog(onDismiss: () -> Unit, onSave: (Announcement) -> Unit) {
    var title by remember { mutableStateOf("") }
    var arTitle by remember { mutableStateOf("") }
    var msg by remember { mutableStateOf("") }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Publish Announcement") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text("Title (EN)") })
                OutlinedTextField(value = arTitle, onValueChange = { arTitle = it }, label = { Text("Arabic Title") })
                OutlinedTextField(value = msg, onValueChange = { msg = it }, label = { Text("Message") }, minLines = 3)
            }
        },
        confirmButton = {
            Button(onClick = { onSave(Announcement(title = title, arabicTitle = arTitle.ifBlank { title }, message = msg)) }, enabled = title.isNotBlank() && msg.isNotBlank()) {
                Text("Publish")
            }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}

@Composable
private fun SimpleVerifiedSourceDialog(onDismiss: () -> Unit, onSave: (VerifiedSource) -> Unit) {
    var title by remember { mutableStateOf("") }
    var refType by remember { mutableStateOf(ReferenceType.HADITH.name) }
    var arabicText by remember { mutableStateOf("") }
    var translation by remember { mutableStateOf("") }
    var citation by remember { mutableStateOf("") }
    var grading by remember { mutableStateOf("") }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Add Verified Religious Source") },
        text = {
            LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                item {
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        items(ReferenceType.entries) { rt ->
                            FilterChip(selected = refType == rt.name, onClick = { refType = rt.name }, label = { Text(rt.name) })
                        }
                    }
                }
                item { OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text("Title") }) }
                item { OutlinedTextField(value = arabicText, onValueChange = { arabicText = it }, label = { Text("Arabic Text") }, minLines = 2) }
                item { OutlinedTextField(value = translation, onValueChange = { translation = it }, label = { Text("Translation") }, minLines = 2) }
                item { OutlinedTextField(value = citation, onValueChange = { citation = it }, label = { Text("Citation (e.g. Sahih al-Bukhari 1)") }) }
                item { OutlinedTextField(value = grading, onValueChange = { grading = it }, label = { Text("Grading (e.g. Sahih)") }) }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    onSave(
                        VerifiedSource(
                            title = title,
                            referenceType = refType,
                            arabicText = arabicText,
                            translation = translation,
                            citation = citation,
                            grading = grading
                        )
                    )
                },
                enabled = title.isNotBlank() && arabicText.isNotBlank() && citation.isNotBlank()
            ) {
                Text("Save")
            }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}

@Composable
private fun SimplePlaylistDialog(
    scholars: List<Scholar>,
    lectures: List<Lecture>,
    onDismiss: () -> Unit,
    onSave: (Playlist) -> Unit
) {
    var title by remember { mutableStateOf("") }
    var arTitle by remember { mutableStateOf("") }
    var desc by remember { mutableStateOf("") }
    var scholarId by remember { mutableStateOf(scholars.firstOrNull()?.id.orEmpty()) }
    var selectedLectureIds by remember { mutableStateOf(setOf<String>()) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Create Playlist") },
        text = {
            LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                item { OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text("Playlist Title (EN)") }) }
                item { OutlinedTextField(value = arTitle, onValueChange = { arTitle = it }, label = { Text("Arabic Title") }) }
                item { OutlinedTextField(value = desc, onValueChange = { desc = it }, label = { Text("Description") }) }
                item {
                    Text("Include Lectures:", style = MaterialTheme.typography.labelLarge)
                }
                items(lectures.take(15), key = { it.id }) { lec ->
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Checkbox(
                            checked = lec.id in selectedLectureIds,
                            onCheckedChange = { checked ->
                                selectedLectureIds = if (checked) selectedLectureIds + lec.id else selectedLectureIds - lec.id
                            }
                        )
                        Text(lec.title, style = MaterialTheme.typography.bodyMedium)
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    onSave(
                        Playlist(
                            title = title,
                            arabicTitle = arTitle.ifBlank { title },
                            description = desc,
                            scholarId = scholarId,
                            category = "General",
                            lectureIds = selectedLectureIds.toList()
                        )
                    )
                },
                enabled = title.isNotBlank()
            ) {
                Text("Create")
            }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}
