package com.example.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AutoStories
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PictureAsPdf
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Save
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material.icons.rounded.Verified
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import com.example.core.UserPreferences
import com.example.data.model.PreachingPlanItem
import com.example.data.model.SermonDraft
import com.example.data.model.SermonType
import com.example.ui.components.LiquidGlassCard
import com.example.ui.components.SectionHeader
import com.example.ui.components.StatusPill
import com.example.ui.components.formatDuration
import com.example.ui.theme.AmiriFontFamily
import com.example.ui.theme.LocalKhutabColors
import com.example.ui.viewmodel.KhateebStudioViewModel
import com.example.ui.viewmodel.UiState
import kotlinx.coroutines.delay

@Composable
fun KhateebToolsScreen(
    viewModel: KhateebStudioViewModel,
    sermonsState: UiState<List<SermonDraft>>,
    preachingPlan: List<PreachingPlanItem>,
    editingSermon: SermonDraft,
    timerRunning: Boolean,
    elapsedSeconds: Long,
    autoScrollActive: Boolean,
    isRecording: Boolean,
    isTranscribing: Boolean,
    prefs: UserPreferences,
    isArabic: Boolean,
    onUpdateFontSize: (Float) -> Unit,
    onUpdateScrollSpeed: (Float) -> Unit
) {
    val context = LocalContext.current
    val khutabColors = LocalKhutabColors.current
    var activeTab by remember { mutableIntStateOf(0) }
    var showPlannerDialog by remember { mutableStateOf(false) }

    val micPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            viewModel.startRecording(context)
        }
    }

    if (showPlannerDialog) {
        AddPlanDialog(
            isArabic = isArabic,
            onDismiss = { showPlannerDialog = false },
            onSave = { item ->
                viewModel.savePreachingPlanItem(item)
                showPlannerDialog = false
            }
        )
    }

    Column(modifier = Modifier.fillMaxSize()) {
        // Sub-navigation tabs
        LazyRow(
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            val tabs = listOf(
                0 to (if (isArabic) "محرر الخطبة" else "Khutbah Editor"),
                1 to (if (isArabic) "وضع القراءة والمؤقت" else "Teleprompter & Timer"),
                2 to (if (isArabic) "أرشيفي" else "My Archive"),
                3 to (if (isArabic) "جدول الخطابة الأسبوعي" else "Weekly Planner")
            )
            items(tabs) { (idx, label) ->
                FilterChip(
                    selected = activeTab == idx,
                    onClick = { activeTab = idx },
                    label = { Text(label) },
                    modifier = Modifier.testTag("khateeb_tab_$idx")
                )
            }
        }

        when (activeTab) {
            0 -> {
                // TWO-PART KHUTBAH & POST-PRAYER EDITOR + AUDIO RECORDING + EXPORT
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    item {
                        SectionHeader(
                            title = if (isArabic) "إعداد الخطبة والموعظة" else "Khutbah & Sermon Preparation",
                            subtitle = if (isArabic) "خطبة الجمعة من جزأين أو كلمة بعد الصلاة" else "Two-part Friday khutbah or post-prayer reminder"
                        )
                    }

                    item {
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            items(SermonType.entries) { type ->
                                FilterChip(
                                    selected = editingSermon.sermonType == type.name,
                                    onClick = { viewModel.updateEditingSermon { it.copy(sermonType = type.name) } },
                                    label = {
                                        Text(
                                            when (type) {
                                                SermonType.FRIDAY_KHUTBAH -> if (isArabic) "خطبة جمعة" else "Friday Khutbah"
                                                SermonType.POST_PRAYER -> if (isArabic) "بعد الصلاة" else "Post-Prayer"
                                                SermonType.REMINDER -> if (isArabic) "تذكرة" else "Reminder"
                                            }
                                        )
                                    }
                                )
                            }
                        }
                    }

                    item {
                        OutlinedTextField(
                            value = editingSermon.title,
                            onValueChange = { v -> viewModel.updateEditingSermon { it.copy(title = v) } },
                            label = { Text(if (isArabic) "عنوان الخطبة" else "Sermon Title") },
                            singleLine = true,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("sermon_title_input")
                        )
                    }

                    // Audio Recording & Gemini Arabic Transcription Bar
                    item {
                        LiquidGlassCard(modifier = Modifier.fillMaxWidth(), highlightGold = true) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = if (isArabic) "التسجيل الصوتي والتفريغ العربي" else "Audio Recording & Arabic Transcription",
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Text(
                                        text = if (isArabic) "سجل فكرتك أو خطبتك وحولها لنص عربي" else "Record audio & transcribe to Arabic with AI",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                if (isTranscribing) {
                                    CircularProgressIndicator(modifier = Modifier.size(28.dp), color = khutabColors.goldAccent)
                                } else {
                                    Button(
                                        onClick = {
                                            if (isRecording) {
                                                viewModel.stopAndTranscribe(appendToFirstPart = true)
                                            } else {
                                                val granted = ContextCompat.checkSelfPermission(
                                                    context,
                                                    Manifest.permission.RECORD_AUDIO
                                                ) == PackageManager.PERMISSION_GRANTED
                                                if (granted) viewModel.startRecording(context)
                                                else micPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
                                            }
                                        },
                                        colors = ButtonDefaults.buttonColors(
                                            containerColor = if (isRecording) MaterialTheme.colorScheme.error else khutabColors.goldAccent
                                        ),
                                        modifier = Modifier.testTag("khateeb_record_btn")
                                    ) {
                                        Icon(
                                            imageVector = if (isRecording) Icons.Rounded.Stop else Icons.Rounded.Mic,
                                            contentDescription = "Record Audio"
                                        )
                                        Spacer(Modifier.width(6.dp))
                                        Text(if (isRecording) (if (isArabic) "إيقاف وتفريغ" else "Stop & Transcribe") else (if (isArabic) "تسجيل" else "Record"))
                                    }
                                }
                            }
                        }
                    }

                    item {
                        OutlinedTextField(
                            value = editingSermon.firstPart,
                            onValueChange = { v -> viewModel.updateEditingSermon { it.copy(firstPart = v) } },
                            label = { Text(if (isArabic) "الخطبة الأولى / النص الرئيسي" else "First Part (الخطبة الأولى)") },
                            minLines = 6,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("sermon_part1_input")
                        )
                    }

                    if (editingSermon.sermonType == SermonType.FRIDAY_KHUTBAH.name) {
                        item {
                            OutlinedTextField(
                                value = editingSermon.secondPart,
                                onValueChange = { v -> viewModel.updateEditingSermon { it.copy(secondPart = v) } },
                                label = { Text(if (isArabic) "الخطبة الثانية والدعاء" else "Second Part & Dua (الخطبة الثانية)") },
                                minLines = 5,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("sermon_part2_input")
                            )
                        }
                    }

                    item {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            FilterChip(
                                selected = editingSermon.verificationStatus == "VERIFIED_BY_KHATEEB",
                                onClick = {
                                    val next = if (editingSermon.verificationStatus == "VERIFIED_BY_KHATEEB") "DRAFT" else "VERIFIED_BY_KHATEEB"
                                    viewModel.updateEditingSermon { it.copy(verificationStatus = next) }
                                },
                                label = {
                                    Text(
                                        if (editingSermon.verificationStatus == "VERIFIED_BY_KHATEEB") {
                                            if (isArabic) "تم التحقق من المراجع" else "Verified by Khateeb"
                                        } else {
                                            if (isArabic) "مسودة قيد المراجعة" else "Mark References Verified"
                                        }
                                    )
                                },
                                leadingIcon = { Icon(Icons.Rounded.Verified, contentDescription = null, modifier = Modifier.size(16.dp)) }
                            )
                        }
                    }

                    // Action Buttons: Save, PDF, DOCX, New
                    item {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Button(
                                onClick = { viewModel.saveCurrentSermon() },
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("save_sermon_btn")
                            ) {
                                Icon(Icons.Rounded.Save, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text(if (isArabic) "حفظ" else "Save")
                            }
                            OutlinedButton(
                                onClick = { viewModel.resetNewSermon() },
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text(if (isArabic) "جديد" else "New")
                            }
                        }
                        Spacer(Modifier.height(8.dp))
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedButton(
                                onClick = { viewModel.exportPdf(context) },
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("export_pdf_btn")
                            ) {
                                Icon(Icons.Rounded.PictureAsPdf, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Export PDF")
                            }
                            OutlinedButton(
                                onClick = { viewModel.exportDocx(context) },
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("export_docx_btn")
                            ) {
                                Icon(Icons.Rounded.Description, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Export DOCX")
                            }
                        }
                    }

                    item { Spacer(Modifier.height(72.dp)) }
                }
            }

            1 -> {
                // LARGE ARABIC TELEPROMPTER + SERMON TIMER + AUTO-SCROLL
                val scrollState = rememberScrollState()
                LaunchedEffect(autoScrollActive, prefs.autoScrollSpeedPx) {
                    while (autoScrollActive) {
                        delay(50L)
                        val step = (prefs.autoScrollSpeedPx / 15f).toInt().coerceAtLeast(1)
                        val next = scrollState.value + step
                        if (next <= scrollState.maxValue) {
                            scrollState.scrollTo(next)
                        }
                    }
                }

                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    // Timer & Controls Card
                    LiquidGlassCard(modifier = Modifier.fillMaxWidth(), highlightGold = true) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Rounded.Timer, contentDescription = null, tint = khutabColors.goldAccent)
                                Spacer(Modifier.width(8.dp))
                                Text(
                                    text = formatDuration(elapsedSeconds),
                                    style = MaterialTheme.typography.headlineMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = if (elapsedSeconds >= editingSermon.estimatedMinutes * 60) {
                                        MaterialTheme.colorScheme.error
                                    } else {
                                        khutabColors.goldAccent
                                    }
                                )
                            }
                            Row {
                                IconButton(onClick = { viewModel.toggleTimer() }, modifier = Modifier.testTag("sermon_timer_toggle")) {
                                    Icon(
                                        imageVector = if (timerRunning) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                                        contentDescription = "Start/Pause Timer"
                                    )
                                }
                                IconButton(onClick = { viewModel.resetTimer() }) {
                                    Icon(Icons.Rounded.Refresh, contentDescription = "Reset Timer")
                                }
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            FilterChip(
                                selected = autoScrollActive,
                                onClick = { viewModel.toggleAutoScroll() },
                                label = {
                                    Text(if (autoScrollActive) (if (isArabic) "إيقاف التمرير" else "Stop Auto-Scroll") else (if (isArabic) "تمرير تلقائي" else "Auto-Scroll"))
                                },
                                modifier = Modifier.testTag("teleprompter_autoscroll_btn")
                            )
                            Text(
                                text = "${prefs.teleprompterFontSizeSp.toInt()}sp",
                                style = MaterialTheme.typography.labelLarge
                            )
                        }

                        Text(
                            text = if (isArabic) "حجم الخط العربي" else "Arabic Reading Font Size",
                            style = MaterialTheme.typography.labelSmall
                        )
                        Slider(
                            value = prefs.teleprompterFontSizeSp,
                            onValueChange = onUpdateFontSize,
                            valueRange = 20f..44f
                        )
                        Text(
                            text = if (isArabic) "سرعة التمرير التلقائي" else "Auto-Scroll Speed",
                            style = MaterialTheme.typography.labelSmall
                        )
                        Slider(
                            value = prefs.autoScrollSpeedPx,
                            onValueChange = onUpdateScrollSpeed,
                            valueRange = 12f..100f
                        )
                    }

                    // Large Reading Canvas
                    LiquidGlassCard(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f)
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxSize()
                                .verticalScroll(scrollState),
                            verticalArrangement = Arrangement.spacedBy(16.dp)
                        ) {
                            Text(
                                text = editingSermon.title.ifBlank { if (isArabic) "خطبة الجمعة" else "Friday Khutbah" },
                                style = MaterialTheme.typography.headlineLarge.copy(
                                    fontFamily = AmiriFontFamily,
                                    fontSize = (prefs.teleprompterFontSizeSp + 4).sp
                                ),
                                color = khutabColors.goldAccent
                            )
                            val readingText = buildString {
                                appendLine(editingSermon.firstPart.ifBlank {
                                    if (isArabic) "أدخل نص الخطبة في المحرر للبدء في وضع القراءة الكبير."
                                    else "Enter or generate your sermon text in the Editor tab to display it here in Large Arabic Reading Mode."
                                })
                                if (editingSermon.secondPart.isNotBlank()) {
                                    appendLine()
                                    appendLine("— — — — —")
                                    appendLine()
                                    appendLine(editingSermon.secondPart)
                                }
                            }
                            Text(
                                text = readingText,
                                style = MaterialTheme.typography.bodyLarge.copy(
                                    fontFamily = AmiriFontFamily,
                                    fontSize = prefs.teleprompterFontSizeSp.sp,
                                    lineHeight = (prefs.teleprompterFontSizeSp * 1.6f).sp
                                )
                            )
                        }
                    }
                }
            }

            2 -> {
                // PERSONAL SERMON ARCHIVE
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    item {
                        SectionHeader(
                            title = if (isArabic) "أرشيف الخطب الشخصي" else "Personal Sermon Archive",
                            subtitle = if (isArabic) "محفوظة في السحابة ويمكن تصديرها" else "Synced to your account with PDF/DOCX export"
                        )
                    }
                    when (sermonsState) {
                        is UiState.Loading -> item { CircularProgressIndicator() }
                        is UiState.Error -> item { Text(sermonsState.message, color = MaterialTheme.colorScheme.error) }
                        is UiState.Success -> {
                            if (sermonsState.data.isEmpty()) {
                                item {
                                    LiquidGlassCard(modifier = Modifier.fillMaxWidth()) {
                                        Text(
                                            text = if (isArabic) "لا توجد خطب محفوظة بعد." else "No saved sermons yet. Create one in the Editor or Islamic AI tab.",
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                            } else {
                                items(sermonsState.data, key = { it.id }) { sermon ->
                                    LiquidGlassCard(
                                        modifier = Modifier.fillMaxWidth(),
                                        onClick = {
                                            viewModel.loadSermonForEditing(sermon)
                                            activeTab = 0
                                        }
                                    ) {
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            Icon(Icons.Rounded.AutoStories, contentDescription = null, tint = khutabColors.goldAccent)
                                            Spacer(Modifier.width(10.dp))
                                            Column(modifier = Modifier.weight(1f)) {
                                                Text(sermon.title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                                                Text("${sermon.sermonType} • ${sermon.estimatedMinutes} min", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                            }
                                            StatusPill(
                                                label = if (sermon.aiGenerated) "AI Draft" else "Original",
                                                color = if (sermon.aiGenerated) khutabColors.aiDraftBadge else khutabColors.verifiedBadge
                                            )
                                            IconButton(onClick = {
                                                viewModel.loadSermonForEditing(sermon)
                                                activeTab = 1
                                            }) {
                                                Icon(Icons.Rounded.Edit, contentDescription = "Open in Teleprompter")
                                            }
                                            IconButton(onClick = { viewModel.deleteSermon(sermon.id) }) {
                                                Icon(Icons.Rounded.Delete, contentDescription = "Delete Sermon")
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

            else -> {
                // WEEKLY PREACHING PLANNER
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    item {
                        SectionHeader(
                            title = if (isArabic) "مخطط الخطابة الأسبوعي" else "Weekly Preaching Planner",
                            actionLabel = if (isArabic) "+ إضافة موعد" else "+ Add Schedule",
                            onActionClick = { showPlannerDialog = true }
                        )
                    }
                    if (preachingPlan.isEmpty()) {
                        item {
                            LiquidGlassCard(modifier = Modifier.fillMaxWidth()) {
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                    Icon(Icons.Rounded.CalendarMonth, contentDescription = null, tint = khutabColors.goldAccent)
                                    Text(
                                        text = if (isArabic) "أضف جدول خطب الجمعة والدروس الأسبوعية هنا." else "Plan your Friday khutbahs, mosque assignments, and post-prayer reminders.",
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    } else {
                        items(preachingPlan, key = { it.id }) { item ->
                            LiquidGlassCard(modifier = Modifier.fillMaxWidth()) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Checkbox(
                                        checked = item.completed,
                                        onCheckedChange = { checked ->
                                            viewModel.savePreachingPlanItem(item.copy(completed = checked))
                                        }
                                    )
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text("${item.dayOfWeek} • ${item.dateLabel}", style = MaterialTheme.typography.labelLarge, color = khutabColors.goldAccent)
                                        Text(item.topic, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                                        if (item.mosqueName.isNotBlank()) {
                                            Text(item.mosqueName, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                        }
                                        if (item.notes.isNotBlank()) {
                                            Text(item.notes, style = MaterialTheme.typography.bodyMedium)
                                        }
                                    }
                                    IconButton(onClick = { viewModel.deletePreachingPlanItem(item.id) }) {
                                        Icon(Icons.Rounded.Delete, contentDescription = "Delete plan item")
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
}

@Composable
private fun AddPlanDialog(
    isArabic: Boolean,
    onDismiss: () -> Unit,
    onSave: (PreachingPlanItem) -> Unit
) {
    var dayOfWeek by remember { mutableStateOf("Friday") }
    var dateLabel by remember { mutableStateOf("") }
    var topic by remember { mutableStateOf("") }
    var mosque by remember { mutableStateOf("") }
    var notes by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (isArabic) "إضافة موعد خطابة" else "Add Preaching Schedule") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(value = dayOfWeek, onValueChange = { dayOfWeek = it }, label = { Text("Day (e.g. Friday)") }, singleLine = true)
                OutlinedTextField(value = dateLabel, onValueChange = { dateLabel = it }, label = { Text("Date") }, singleLine = true)
                OutlinedTextField(value = topic, onValueChange = { topic = it }, label = { Text("Topic") }, singleLine = true)
                OutlinedTextField(value = mosque, onValueChange = { mosque = it }, label = { Text("Mosque") }, singleLine = true)
                OutlinedTextField(value = notes, onValueChange = { notes = it }, label = { Text("Notes") }, minLines = 2)
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (topic.isNotBlank()) {
                        onSave(PreachingPlanItem(dayOfWeek = dayOfWeek, dateLabel = dateLabel, topic = topic, mosqueName = mosque, notes = notes))
                    }
                },
                enabled = topic.isNotBlank()
            ) {
                Icon(Icons.Rounded.CheckCircle, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(6.dp))
                Text(if (isArabic) "حفظ" else "Save")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(if (isArabic) "إلغاء" else "Cancel") }
        }
    )
}
