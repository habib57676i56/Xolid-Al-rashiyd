package com.example.ui.screens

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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material.icons.rounded.Save
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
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
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.model.AppConfig
import com.example.data.repository.IslamicAiTask
import com.example.ui.components.AiVerificationNoticeCard
import com.example.ui.components.LiquidGlassCard
import com.example.ui.components.SectionHeader
import com.example.ui.components.StatusPill
import com.example.ui.theme.AmiriFontFamily
import com.example.ui.theme.LocalKhutabColors
import com.example.ui.viewmodel.AiGenerationState
import com.example.ui.viewmodel.IslamicAiViewModel

@Composable
fun IslamicAiScreen(
    viewModel: IslamicAiViewModel,
    selectedTask: IslamicAiTask,
    selectedDialect: String,
    inputText: String,
    sourceAttribution: String,
    aiState: AiGenerationState,
    appConfig: AppConfig,
    isArabic: Boolean
) {
    val khutabColors = LocalKhutabColors.current
    val clipboard = LocalClipboardManager.current
    var showDialectMenu by remember { mutableStateOf(false) }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            SectionHeader(
                title = if (isArabic) "المساعد الإسلامي الذكي للأئمة" else "Intelligent Islamic AI Studio",
                subtitle = if (isArabic) "تلخيص • إعداد خطب • استخراج فوائد ومراجع • العربية والإنجليزية واللهجات" else "Summaries, khutbah drafts, reference extraction & Telegram posts"
            )
        }

        if (appConfig.requireVerificationBanner) {
            item {
                AiVerificationNoticeCard(isArabic = isArabic)
            }
        }

        if (!appConfig.aiEnabled) {
            item {
                LiquidGlassCard(modifier = Modifier.fillMaxWidth()) {
                    Text(
                        text = if (isArabic) "تم تعطيل ميزات الذكاء الاصطناعي حالياً من قبل الإدارة." else "AI features are currently paused by the administrator.",
                        color = MaterialTheme.colorScheme.error
                    )
                }
            }
            return@LazyColumn
        }

        // 10 AI Capabilities Chips
        item {
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(IslamicAiTask.entries) { task ->
                    FilterChip(
                        selected = selectedTask == task,
                        onClick = { viewModel.selectTask(task) },
                        label = { Text(if (isArabic) task.titleAr else task.titleEn) },
                        modifier = Modifier.testTag("ai_task_${task.name}")
                    )
                }
            }
        }

        // Dialect / Language selector
        item {
            Box {
                AssistChip(
                    onClick = { showDialectMenu = true },
                    label = { Text(selectedDialect) },
                    leadingIcon = { Icon(Icons.Rounded.Language, contentDescription = null, modifier = Modifier.size(18.dp)) }
                )
                DropdownMenu(expanded = showDialectMenu, onDismissRequest = { showDialectMenu = false }) {
                    viewModel.supportedDialects.forEach { dialect ->
                        DropdownMenuItem(
                            text = { Text(dialect) },
                            onClick = {
                                viewModel.selectDialect(dialect)
                                showDialectMenu = false
                            }
                        )
                    }
                }
            }
        }

        // Input Box
        item {
            OutlinedTextField(
                value = inputText,
                onValueChange = { viewModel.updateInput(it, sourceAttribution) },
                label = {
                    Text(
                        when (selectedTask) {
                            IslamicAiTask.FRIDAY_KHUTBAH_DRAFT -> if (isArabic) "موضوع خطبة الجمعة" else "Friday Khutbah Topic"
                            IslamicAiTask.POST_PRAYER_SERMON -> if (isArabic) "موضوع الموعظة بعد الصلاة" else "Post-Prayer Sermon Topic"
                            IslamicAiTask.SUGGEST_TOPICS -> if (isArabic) "الجمهور المستهدف أو الموسم (مثل رمضان / الشباب)" else "Audience or Season (e.g. Youth, Ramadan)"
                            else -> if (isArabic) "أدخل نص المحاضرة أو التفريغ أو الملاحظات" else "Paste lecture transcript, notes, or topic"
                        }
                    )
                },
                minLines = 4,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("ai_prompt_input")
            )

            if (sourceAttribution.isNotBlank()) {
                Spacer(Modifier.height(6.dp))
                StatusPill(
                    label = "${if (isArabic) "المصدر الأصلي:" else "Original Attribution:"} $sourceAttribution",
                    color = khutabColors.verifiedBadge,
                    isVerified = true
                )
            }
        }

        item {
            Button(
                onClick = { viewModel.runTask() },
                enabled = aiState !is AiGenerationState.Loading,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp)
                    .testTag("ai_generate_button")
            ) {
                if (aiState is AiGenerationState.Loading) {
                    CircularProgressIndicator(modifier = Modifier.size(20.dp), strokeWidth = 2.dp, color = MaterialTheme.colorScheme.onPrimary)
                } else {
                    Icon(Icons.Rounded.AutoAwesome, contentDescription = null, modifier = Modifier.size(20.dp))
                    Spacer(Modifier.width(8.dp))
                    Text(if (isArabic) "إنشاء بالذكاء الاصطناعي" else "Generate with Islamic AI")
                }
            }
        }

        // Output Section with clear AI-Generated badge
        when (aiState) {
            is AiGenerationState.Idle -> Unit
            is AiGenerationState.Loading -> {
                item {
                    LiquidGlassCard(modifier = Modifier.fillMaxWidth()) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                            CircularProgressIndicator(color = khutabColors.goldAccent)
                            Text(if (isArabic) "جاري الصياغة والمراجعة..." else "Generating AI draft...")
                        }
                    }
                }
            }
            is AiGenerationState.Streaming -> {
                item {
                    LiquidGlassCard(modifier = Modifier.fillMaxWidth(), highlightGold = true) {
                        StatusPill(
                            label = if (isArabic) "مسودة ذكاء اصطناعي (جاري البث)" else "AI-Generated Draft (Streaming)",
                            color = khutabColors.aiDraftBadge,
                            isAiDraft = true
                        )
                        Spacer(Modifier.height(10.dp))
                        Text(
                            text = aiState.text,
                            style = MaterialTheme.typography.bodyLarge.copy(fontFamily = AmiriFontFamily)
                        )
                    }
                }
            }
            is AiGenerationState.Success -> {
                item {
                    LiquidGlassCard(modifier = Modifier.fillMaxWidth(), highlightGold = true) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            StatusPill(
                                label = if (isArabic) "مخرجات ذكاء اصطناعي — ليست فتوى" else "AI-Generated Output — Review Required",
                                color = khutabColors.aiDraftBadge,
                                isAiDraft = true
                            )
                        }
                        Spacer(Modifier.height(10.dp))
                        Text(
                            text = aiState.text,
                            style = MaterialTheme.typography.bodyLarge.copy(fontFamily = AmiriFontFamily)
                        )
                        Spacer(Modifier.height(12.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedButton(
                                onClick = { clipboard.setText(AnnotatedString(aiState.text)) },
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(Icons.Rounded.ContentCopy, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(6.dp))
                                Text(if (isArabic) "نسخ" else "Copy")
                            }
                            Button(
                                onClick = { viewModel.saveTextResultAsPostPrayer(inputText.take(60), aiState.text) },
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(Icons.Rounded.Save, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(6.dp))
                                Text(if (isArabic) "حفظ بالأرشيف" else "Save Draft")
                            }
                        }
                    }
                }
            }
            is AiGenerationState.StructuredSuccess -> {
                val k = aiState.khutbah
                item {
                    LiquidGlassCard(modifier = Modifier.fillMaxWidth(), highlightGold = true) {
                        StatusPill(
                            label = if (isArabic) "مسودة خطبة ذكية — تحقق قبل الإلقاء" else "AI Khutbah Draft — Verify Before Delivery",
                            color = khutabColors.aiDraftBadge,
                            isAiDraft = true
                        )
                        Spacer(Modifier.height(10.dp))
                        Text(k.title, style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold)
                        Spacer(Modifier.height(8.dp))
                        Text(
                            text = if (isArabic) "الخطبة الأولى" else "First Part (الخطبة الأولى)",
                            style = MaterialTheme.typography.titleMedium,
                            color = khutabColors.goldAccent
                        )
                        Text(k.firstPart, style = MaterialTheme.typography.bodyLarge.copy(fontFamily = AmiriFontFamily))
                        Spacer(Modifier.height(10.dp))
                        Text(
                            text = if (isArabic) "الخطبة الثانية" else "Second Part (الخطبة الثانية)",
                            style = MaterialTheme.typography.titleMedium,
                            color = khutabColors.goldAccent
                        )
                        Text(k.secondPart, style = MaterialTheme.typography.bodyLarge.copy(fontFamily = AmiriFontFamily))

                        if (k.quranReferences.isNotEmpty()) {
                            Spacer(Modifier.height(10.dp))
                            Text("Quran Citations:", style = MaterialTheme.typography.labelLarge)
                            k.quranReferences.forEach { Text("• $it", style = MaterialTheme.typography.bodyMedium) }
                        }
                        if (k.hadithReferences.isNotEmpty()) {
                            Spacer(Modifier.height(8.dp))
                            Text("Hadith Citations:", style = MaterialTheme.typography.labelLarge)
                            k.hadithReferences.forEach { Text("• $it", style = MaterialTheme.typography.bodyMedium) }
                        }
                        Spacer(Modifier.height(8.dp))
                        Text(k.verificationWarning, style = MaterialTheme.typography.labelSmall, color = khutabColors.aiDraftBadge)

                        Spacer(Modifier.height(12.dp))
                        Button(
                            onClick = { viewModel.saveStructuredKhutbahToArchive(k) },
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Icon(Icons.Rounded.Save, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(8.dp))
                            Text(if (isArabic) "حفظ في أرشيف الخطيب" else "Save to Khateeb Sermon Archive")
                        }
                    }
                }
            }
            is AiGenerationState.Error -> {
                item {
                    LiquidGlassCard(modifier = Modifier.fillMaxWidth()) {
                        Text(aiState.message, color = MaterialTheme.colorScheme.error)
                    }
                }
            }
        }

        item { Spacer(Modifier.height(72.dp)) }
    }
}
