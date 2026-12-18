package com.example.ui.screens

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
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
import androidx.compose.material.icons.rounded.AutoFixHigh
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.CloudUpload
import androidx.compose.material.icons.rounded.OndemandVideo
import androidx.compose.material.icons.rounded.VideoLibrary
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.data.model.Category
import com.example.data.model.Lecture
import com.example.data.model.MediaType
import com.example.data.model.Scholar
import com.example.media.MediaMetadataHelper
import com.example.ui.theme.LocalKhutabColors
import kotlinx.coroutines.launch

@Composable
fun DeviceVideoUploadDialog(
    scholars: List<Scholar>,
    isArabic: Boolean,
    isImporting: Boolean,
    onDismiss: () -> Unit,
    onImportSelected: (uri: Uri, title: String, scholarName: String) -> Unit
) {
    val khutabColors = LocalKhutabColors.current
    var pickedUri by remember { mutableStateOf<Uri?>(null) }
    var title by remember { mutableStateOf("") }
    var scholarName by remember {
        mutableStateOf(
            scholars.firstOrNull()?.let { if (isArabic) it.arabicName else it.fullName }
                ?: if (isArabic) "الشيخ خالد بن محمد الراشد" else "Sheikh Khalid Al-Rashed"
        )
    }

    val onVideoUriPicked: (Uri?) -> Unit = { uri ->
        if (uri != null) {
            pickedUri = uri
            if (title.isBlank()) {
                val inferred = uri.lastPathSegment
                    ?.substringAfterLast('/')
                    ?.substringBeforeLast('.')
                    ?.takeIf { it.isNotBlank() && !it.all(Char::isDigit) }
                if (!inferred.isNullOrBlank()) {
                    title = inferred
                }
            }
        }
    }

    val videoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia(),
        onResult = onVideoUriPicked
    )
    val fileBrowserPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument(),
        onResult = onVideoUriPicked
    )

    AlertDialog(
        onDismissRequest = { if (!isImporting) onDismiss() },
        title = {
            Text(
                text = if (isArabic) "رفع فيديو من الجهاز" else "Upload Video from Device",
                fontWeight = FontWeight.Bold
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = if (isArabic) {
                        "اختر أي فيديو من المعرض أو ملفات الهاتف ليُحفظ داخل التطبيق ويُعرض فوراً في مشغل الفيديو دون مغادرة التطبيق ودون إنترنت."
                    } else {
                        "Pick any video from your gallery or phone files to save inside Khutab and watch immediately in the in-app player."
                    },
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedButton(
                        onClick = {
                            videoPicker.launch(
                                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.VideoOnly)
                            )
                        },
                        enabled = !isImporting,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("pick_device_video_btn")
                    ) {
                        Icon(Icons.Rounded.VideoLibrary, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(if (isArabic) "المعرض" else "Gallery")
                    }

                    OutlinedButton(
                        onClick = {
                            fileBrowserPicker.launch(arrayOf("video/*"))
                        },
                        enabled = !isImporting,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("browse_device_video_btn")
                    ) {
                        Icon(Icons.Rounded.OndemandVideo, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(if (isArabic) "الملفات" else "Files")
                    }
                }

                if (pickedUri != null) {
                    Surface(
                        color = khutabColors.verifiedBadge.copy(alpha = 0.14f),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(Icons.Rounded.CheckCircle, contentDescription = null, tint = khutabColors.verifiedBadge, modifier = Modifier.size(18.dp))
                            Text(
                                text = pickedUri?.lastPathSegment?.substringAfterLast('/') ?: "Video ready",
                                style = MaterialTheme.typography.labelMedium,
                                maxLines = 1
                            )
                        }
                    }
                }

                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text(if (isArabic) "عنوان الفيديو / الخطبة" else "Video / Khutbah Title") },
                    singleLine = true,
                    enabled = !isImporting,
                    modifier = Modifier.fillMaxWidth()
                )

                OutlinedTextField(
                    value = scholarName,
                    onValueChange = { scholarName = it },
                    label = { Text(if (isArabic) "اسم الشيخ أو المحاضر" else "Scholar / Speaker Name") },
                    singleLine = true,
                    enabled = !isImporting,
                    modifier = Modifier.fillMaxWidth()
                )

                if (isImporting) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        CircularProgressIndicator(modifier = Modifier.size(20.dp), strokeWidth = 2.dp)
                        Text(
                            text = if (isArabic) "جاري استيراد الفيديو وتجهيز المشغل..." else "Importing video and preparing player...",
                            style = MaterialTheme.typography.bodyMedium
                        )
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val uri = pickedUri ?: return@Button
                    onImportSelected(uri, title, scholarName)
                },
                enabled = pickedUri != null && title.isNotBlank() && !isImporting,
                modifier = Modifier.testTag("confirm_device_video_upload")
            ) {
                Icon(Icons.Rounded.CloudUpload, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text(if (isArabic) "حفظ ومشاهدة" else "Save & Watch")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss, enabled = !isImporting) {
                Text(if (isArabic) "إلغاء" else "Cancel")
            }
        }
    )
}

@Composable
fun LectureEditorDialog(
    initial: Lecture? = null,
    scholars: List<Scholar>,
    categories: List<Category>,
    isArabic: Boolean,
    onDismiss: () -> Unit,
    onSave: (Lecture) -> Unit,
    onImportLocalVideo: ((Uri, String, String) -> Unit)? = null
) {
    val khutabColors = LocalKhutabColors.current
    val scope = rememberCoroutineScope()

    var selectedScholar by remember {
        mutableStateOf(
            scholars.firstOrNull { it.id == initial?.scholarId }
                ?: scholars.firstOrNull()
        )
    }
    var title by remember { mutableStateOf(initial?.title.orEmpty()) }
    var arabicTitle by remember { mutableStateOf(initial?.arabicTitle.orEmpty()) }
    var description by remember { mutableStateOf(initial?.description.orEmpty()) }
    var mediaType by remember { mutableStateOf(initial?.mediaType ?: MediaType.YOUTUBE.name) }
    var category by remember { mutableStateOf(initial?.category ?: categories.firstOrNull()?.name ?: "Friday Khutbahs") }
    var youtubeUrlOrId by remember { mutableStateOf(initial?.youtubeVideoId.orEmpty()) }
    var audioUrl by remember { mutableStateOf(initial?.audioUrl.orEmpty()) }
    var videoUrl by remember { mutableStateOf(initial?.videoUrl.orEmpty()) }
    var externalUrl by remember { mutableStateOf(initial?.externalUrl.orEmpty()) }
    var transcriptAr by remember { mutableStateOf(initial?.transcriptAr.orEmpty()) }
    var verifiedSource by remember { mutableStateOf(initial?.verifiedSource ?: true) }
    var featured by remember { mutableStateOf(initial?.featured ?: false) }

    var isFetchingYoutube by remember { mutableStateOf(false) }
    var youtubeFetchNote by remember { mutableStateOf<String?>(null) }

    val parsedYoutubeId = remember(youtubeUrlOrId) {
        MediaMetadataHelper.extractYoutubeId(youtubeUrlOrId)
    }
    val normalizedDirectVideo = remember(videoUrl) {
        MediaMetadataHelper.normalizeDirectVideoUrl(videoUrl)
    }

    val deviceVideoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null && onImportLocalVideo != null) {
            val scName = selectedScholar?.let { if (isArabic) it.arabicName else it.fullName }
                ?: if (isArabic) "الشيخ خالد بن محمد الراشد" else "Sheikh Khalid Al-Rashed"
            val vidTitle = arabicTitle.ifBlank { title }.ifBlank {
                uri.lastPathSegment?.substringAfterLast('/')?.substringBeforeLast('.') ?: "Khutab Video"
            }
            onImportLocalVideo(uri, vidTitle, scName)
            onDismiss()
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = when {
                    initial != null && isArabic -> "تعديل المادة / الفيديو"
                    initial != null -> "Edit Lecture / Video"
                    isArabic -> "نشر فيديو يوتيوب أو محاضرة"
                    else -> "Publish YouTube / Video / Lecture"
                },
                fontWeight = FontWeight.Bold
            )
        },
        text = {
            LazyColumn(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                item {
                    Text(
                        text = if (isArabic) "اختر الشيخ:" else "Scholar:",
                        style = MaterialTheme.typography.labelLarge
                    )
                    Spacer(Modifier.height(4.dp))
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        items(scholars, key = { it.id }) { sc ->
                            FilterChip(
                                selected = selectedScholar?.id == sc.id,
                                onClick = { selectedScholar = sc },
                                label = { Text(if (isArabic) sc.arabicName else sc.fullName) }
                            )
                        }
                    }
                }

                item {
                    Text(
                        text = if (isArabic) "نوع المحتوى:" else "Content Format:",
                        style = MaterialTheme.typography.labelLarge
                    )
                    Spacer(Modifier.height(4.dp))
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        items(MediaType.entries) { mt ->
                            val label = when (mt) {
                                MediaType.YOUTUBE -> if (isArabic) "يوتيوب (داخل التطبيق)" else "YouTube (In-App)"
                                MediaType.VIDEO -> if (isArabic) "فيديو مباشر MP4" else "Direct Video MP4"
                                MediaType.KHUTBAH -> if (isArabic) "خطبة" else "Khutbah"
                                MediaType.AUDIO -> if (isArabic) "صوتية MP3" else "Audio MP3"
                            }
                            FilterChip(
                                selected = mediaType == mt.name,
                                onClick = { mediaType = mt.name },
                                label = { Text(label) }
                            )
                        }
                    }
                }

                if (mediaType == MediaType.YOUTUBE.name || youtubeUrlOrId.isNotBlank()) {
                    item {
                        OutlinedTextField(
                            value = youtubeUrlOrId,
                            onValueChange = {
                                youtubeUrlOrId = it
                                youtubeFetchNote = null
                            },
                            label = {
                                Text(
                                    if (isArabic) "رابط يوتيوب (عادي أو Shorts أو بث مباشر)" else "YouTube Link (Watch, Shorts, Live, or ID)"
                                )
                            },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                        if (parsedYoutubeId != null) {
                            Spacer(Modifier.height(6.dp))
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(120.dp)
                                    .clip(RoundedCornerShape(12.dp))
                            ) {
                                AsyncImage(
                                    model = "https://img.youtube.com/vi/$parsedYoutubeId/hqdefault.jpg",
                                    contentDescription = "YouTube Thumbnail Preview",
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier.fillMaxWidth()
                                )
                            }
                            Spacer(Modifier.height(6.dp))
                            OutlinedButton(
                                onClick = {
                                    scope.launch {
                                        isFetchingYoutube = true
                                        youtubeFetchNote = null
                                        MediaMetadataHelper.fetchYoutubeInfo(youtubeUrlOrId)
                                            .onSuccess { info ->
                                                if (info.title.isNotBlank()) {
                                                    if (title.isBlank()) title = info.title
                                                    if (arabicTitle.isBlank()) arabicTitle = info.title
                                                    youtubeFetchNote = if (isArabic) "تم جلب العنوان والصورة بنجاح" else "Fetched video title & thumbnail"
                                                } else {
                                                    youtubeFetchNote = if (isArabic) "تم التعرف على المعرف: ${info.videoId}" else "Detected Video ID: ${info.videoId}"
                                                }
                                            }
                                            .onFailure {
                                                youtubeFetchNote = it.localizedMessage
                                            }
                                        isFetchingYoutube = false
                                    }
                                },
                                enabled = !isFetchingYoutube,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                if (isFetchingYoutube) {
                                    CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                                } else {
                                    Icon(Icons.Rounded.AutoFixHigh, contentDescription = null, modifier = Modifier.size(16.dp))
                                }
                                Spacer(Modifier.width(6.dp))
                                Text(if (isArabic) "جلب عنوان الفيديو تلقائياً" else "Auto-Fetch YouTube Title")
                            }
                        }
                        if (!youtubeFetchNote.isNullOrBlank()) {
                            Spacer(Modifier.height(4.dp))
                            Text(youtubeFetchNote.orEmpty(), style = MaterialTheme.typography.labelMedium, color = khutabColors.verifiedBadge)
                        }
                    }
                }

                if (mediaType == MediaType.VIDEO.name || videoUrl.isNotBlank()) {
                    item {
                        OutlinedTextField(
                            value = videoUrl,
                            onValueChange = { videoUrl = it },
                            label = {
                                Text(
                                    if (isArabic) "رابط فيديو مباشر (MP4 / HLS / Google Drive / Dropbox)" else "Direct Video URL (MP4 / HLS / Google Drive)"
                                )
                            },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                        if (normalizedDirectVideo != null && normalizedDirectVideo != videoUrl.trim()) {
                            Spacer(Modifier.height(4.dp))
                            Text(
                                text = if (isArabic) "تم تحويل رابط السحابة لبث مباشر داخل المشغل ✓" else "Normalized cloud share link for in-app streaming ✓",
                                style = MaterialTheme.typography.labelSmall,
                                color = khutabColors.verifiedBadge
                            )
                        }
                        if (onImportLocalVideo != null) {
                            Spacer(Modifier.height(6.dp))
                            OutlinedButton(
                                onClick = {
                                    deviceVideoPicker.launch(
                                        PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.VideoOnly)
                                    )
                                },
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Icon(Icons.Rounded.OndemandVideo, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(6.dp))
                                Text(if (isArabic) "أو استيراد فيديو من هاتفك (محلياً)" else "Or Pick Local Video from Phone")
                            }
                        }
                    }
                }

                if (mediaType == MediaType.AUDIO.name || mediaType == MediaType.KHUTBAH.name || audioUrl.isNotBlank()) {
                    item {
                        OutlinedTextField(
                            value = audioUrl,
                            onValueChange = { audioUrl = it },
                            label = { Text(if (isArabic) "رابط صوتي مباشر (MP3/M4A)" else "Direct Audio URL (MP3/M4A)") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }

                item {
                    OutlinedTextField(
                        value = arabicTitle,
                        onValueChange = { arabicTitle = it },
                        label = { Text(if (isArabic) "العنوان بالعربية" else "Arabic Title") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
                item {
                    OutlinedTextField(
                        value = title,
                        onValueChange = { title = it },
                        label = { Text(if (isArabic) "العنوان بالإنجليزية (أو نفس العربي)" else "Title (EN)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
                item {
                    OutlinedTextField(
                        value = category,
                        onValueChange = { category = it },
                        label = { Text(if (isArabic) "التصنيف" else "Category") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
                item {
                    OutlinedTextField(
                        value = description,
                        onValueChange = { description = it },
                        label = { Text(if (isArabic) "الوصف" else "Description") },
                        minLines = 2,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
                item {
                    OutlinedTextField(
                        value = transcriptAr,
                        onValueChange = { transcriptAr = it },
                        label = { Text(if (isArabic) "نص الخطبة أو التفريغ (اختياري)" else "Arabic Text / Transcript (Optional)") },
                        minLines = 2,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
                item {
                    OutlinedTextField(
                        value = externalUrl,
                        onValueChange = { externalUrl = it },
                        label = { Text(if (isArabic) "رابط مصدر رسمي إضافي (اختياري)" else "Authorized External Link (Optional)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
                item {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Checkbox(checked = verifiedSource, onCheckedChange = { verifiedSource = it })
                        Text(if (isArabic) "مصدر ديني موثق" else "Verified Religious Source")
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Checkbox(checked = featured, onCheckedChange = { featured = it })
                        Text(if (isArabic) "تمييز في الصفحة الرئيسية" else "Feature on Home")
                    }
                }
            }
        },
        confirmButton = {
            val effectiveEn = title.ifBlank { arabicTitle }
            val effectiveAr = arabicTitle.ifBlank { title }
            Button(
                onClick = {
                    val sc = selectedScholar ?: return@Button
                    val base = initial ?: Lecture()
                    onSave(
                        base.copy(
                            scholarId = sc.id,
                            scholarName = sc.fullName,
                            scholarArabicName = sc.arabicName,
                            title = effectiveEn,
                            arabicTitle = effectiveAr,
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
                enabled = selectedScholar != null && (title.isNotBlank() || arabicTitle.isNotBlank()) &&
                    (youtubeUrlOrId.isNotBlank() || videoUrl.isNotBlank() || audioUrl.isNotBlank() || transcriptAr.isNotBlank() || externalUrl.isNotBlank())
            ) {
                Text(if (isArabic) "نشر الآن" else "Publish")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(if (isArabic) "إلغاء" else "Cancel")
            }
        }
    )
}
