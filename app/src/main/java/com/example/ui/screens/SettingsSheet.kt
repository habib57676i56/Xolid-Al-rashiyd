package com.example.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.DownloadDone
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.VerifiedUser
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.local.OfflineLectureEntity
import com.example.data.model.UserProfile
import com.example.ui.components.LiquidGlassCard
import com.example.ui.components.StatusPill
import com.example.ui.theme.LocalKhutabColors

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsSheet(
    userProfile: UserProfile?,
    userEmail: String?,
    isAdmin: Boolean,
    darkTheme: Boolean,
    isArabic: Boolean,
    offlineLectures: List<OfflineLectureEntity>,
    onToggleTheme: (Boolean) -> Unit,
    onToggleLanguage: () -> Unit,
    onRemoveOffline: (String) -> Unit,
    onSignOut: () -> Unit,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val khutabColors = LocalKhutabColors.current

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surface
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item {
                Text(
                    text = if (isArabic) "الإعدادات والحساب" else "Settings & Account",
                    style = MaterialTheme.typography.headlineMedium,
                    fontWeight = FontWeight.Bold
                )
            }

            item {
                LiquidGlassCard(modifier = Modifier.fillMaxWidth(), highlightGold = isAdmin) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Icon(
                            imageVector = if (isAdmin) Icons.Rounded.VerifiedUser else Icons.Rounded.Person,
                            contentDescription = null,
                            tint = khutabColors.goldAccent,
                            modifier = Modifier.size(32.dp)
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = userProfile?.displayName?.ifBlank { "Khutab Member" } ?: "Khutab Member",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = userEmail ?: userProfile?.email.orEmpty(),
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        StatusPill(
                            label = if (isAdmin) (if (isArabic) "مشرف" else "ADMIN") else (userProfile?.role ?: "USER"),
                            color = if (isAdmin) khutabColors.goldAccent else khutabColors.verifiedBadge,
                            isVerified = isAdmin
                        )
                    }
                }
            }

            item {
                LiquidGlassCard(modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Icon(Icons.Rounded.DarkMode, contentDescription = null, tint = khutabColors.goldAccent)
                            Column {
                                Text(
                                    text = if (isArabic) "الوضع الليلي الزمردي" else "Midnight Emerald Dark Theme",
                                    style = MaterialTheme.typography.titleMedium
                                )
                                Text(
                                    text = if (darkTheme) (if (isArabic) "مفعل" else "Dark mode active") else (if (isArabic) "الوضع الفاتح" else "Light mode active"),
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                        Switch(
                            checked = darkTheme,
                            onCheckedChange = onToggleTheme,
                            modifier = Modifier.testTag("settings_theme_switch")
                        )
                    }

                    HorizontalDivider(modifier = Modifier.padding(vertical = 12.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Icon(Icons.Rounded.Language, contentDescription = null, tint = khutabColors.goldAccent)
                            Column {
                                Text(
                                    text = if (isArabic) "اللغة واتجاه الواجهة" else "Language & Layout Direction",
                                    style = MaterialTheme.typography.titleMedium
                                )
                                Text(
                                    text = if (isArabic) "العربية (من اليمين لليسار RTL)" else "English (LTR)",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                        OutlinedButton(
                            onClick = onToggleLanguage,
                            modifier = Modifier.testTag("settings_language_btn")
                        ) {
                            Text(if (isArabic) "English" else "العربية")
                        }
                    }
                }
            }

            item {
                Text(
                    text = if (isArabic) "التنزيلات المحفوظة (${offlineLectures.size})" else "Offline Downloads (${offlineLectures.size})",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
            }

            if (offlineLectures.isEmpty()) {
                item {
                    LiquidGlassCard(modifier = Modifier.fillMaxWidth()) {
                        Text(
                            text = if (isArabic) "لا توجد ملفات محفوظة على الجهاز حالياً." else "No offline audio or video files saved on this device.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            } else {
                items(offlineLectures, key = { it.lectureId }) { item ->
                    LiquidGlassCard(modifier = Modifier.fillMaxWidth()) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Rounded.DownloadDone, contentDescription = null, tint = khutabColors.verifiedBadge)
                            Spacer(Modifier.width(10.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(if (isArabic) item.arabicTitle else item.title, style = MaterialTheme.typography.titleMedium)
                                Text(item.scholarName, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            IconButton(onClick = { onRemoveOffline(item.lectureId) }) {
                                Icon(Icons.Rounded.DeleteOutline, contentDescription = "Delete offline download")
                            }
                        }
                    }
                }
            }

            item {
                Spacer(Modifier.height(6.dp))
                Button(
                    onClick = onSignOut,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.error,
                        contentColor = MaterialTheme.colorScheme.onError
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp)
                        .testTag("settings_sign_out_btn")
                ) {
                    Icon(Icons.AutoMirrored.Rounded.Logout, contentDescription = null, modifier = Modifier.size(20.dp))
                    Spacer(Modifier.width(8.dp))
                    Text(if (isArabic) "تسجيل الخروج" else "Sign Out")
                }
            }
        }
    }
}
