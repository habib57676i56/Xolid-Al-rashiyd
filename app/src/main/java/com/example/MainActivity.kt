package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AdminPanelSettings
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material.icons.rounded.LightMode
import androidx.compose.material.icons.rounded.MenuBook
import androidx.compose.material.icons.rounded.Mosque
import androidx.compose.material.icons.rounded.RecordVoiceOver
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.VideoLibrary
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.example.auth.authStateFlow
import com.example.auth.signOutUser
import com.example.core.PreferencesManager
import com.example.core.UserPreferences
import com.example.core.configureAppCheck
import com.example.data.local.KhutabDatabase
import com.example.data.model.Lecture
import com.example.data.model.Scholar
import com.example.data.repository.IslamicAiRepository
import com.example.data.repository.IslamicAiTask
import com.example.data.repository.KhutabRepository
import com.example.media.KhutabPlayerController
import com.example.ui.components.MiniAudioPlayerBar
import com.example.ui.screens.AdminDashboardScreen
import com.example.ui.screens.AuthScreen
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.IslamicAiScreen
import com.example.ui.screens.KhateebToolsScreen
import com.example.ui.screens.MediaLibraryScreen
import com.example.ui.screens.MediaPlayerScreen
import com.example.ui.screens.ScholarDetailScreen
import com.example.ui.screens.ScholarsDirectoryScreen
import com.example.ui.screens.SettingsSheet
import com.example.ui.theme.KhutabTheme
import com.example.ui.theme.LocalKhutabColors
import com.example.ui.viewmodel.AdminDashboardViewModel
import com.example.ui.viewmodel.IslamicAiViewModel
import com.example.ui.viewmodel.KhateebStudioViewModel
import com.example.ui.viewmodel.KhutabMainViewModel
import com.example.ui.viewmodel.UiState
import com.google.firebase.Firebase
import com.google.firebase.FirebaseApp
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.launch

private object KhutabRoutes {
    const val HOME = "home"
    const val SCHOLARS = "scholars"
    const val LIBRARY = "library"
    const val KHATEEB = "khateeb"
    const val ISLAMIC_AI = "islamic_ai"
    const val ADMIN = "admin"
    const val SCHOLAR_DETAIL = "scholar_detail/{scholarId}"
    const val MEDIA_PLAYER = "media_player/{lectureId}"

    fun scholarDetail(scholarId: String) = "scholar_detail/$scholarId"
    fun mediaPlayer(lectureId: String) = "media_player/$lectureId"
}

private data class NavDestinationItem(
    val route: String,
    val labelEn: String,
    val labelAr: String,
    val icon: ImageVector
)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        // Initialize Firebase & App Check BEFORE enableEdgeToEdge/setContent or any ViewModel/Firebase op
        configureAppCheck(this, intent)
        enableEdgeToEdge()

        val preferencesManager = PreferencesManager(applicationContext)

        val isFirebaseReady = FirebaseApp.getApps(this).isNotEmpty() ||
            runCatching { FirebaseApp.initializeApp(this) }.getOrNull() != null

        setContent {
            val prefs by preferencesManager.preferencesFlow.collectAsStateWithLifecycle(
                initialValue = UserPreferences(darkTheme = true, languageCode = "ar")
            )
            val isArabic = prefs.languageCode == "ar"
            val scope = rememberCoroutineScope()

            CompositionLocalProvider(
                LocalLayoutDirection provides if (isArabic) LayoutDirection.Rtl else LayoutDirection.Ltr
            ) {
                KhutabTheme(darkTheme = prefs.darkTheme) {
                    if (!isFirebaseReady) {
                        MissingFirebaseConfigScreen(
                            isArabic = isArabic,
                            onToggleLanguage = {
                                scope.launch {
                                    preferencesManager.setLanguageCode(if (isArabic) "en" else "ar")
                                }
                            }
                        )
                    } else {
                        val authUser by remember { Firebase.auth.authStateFlow() }
                            .collectAsStateWithLifecycle(initialValue = Firebase.auth.currentUser)
                        val user = authUser
                        if (user == null) {
                            AuthScreen(
                                isArabic = isArabic,
                                onToggleLanguage = {
                                    scope.launch {
                                        preferencesManager.setLanguageCode(if (isArabic) "en" else "ar")
                                    }
                                },
                                onAuthSuccess = { /* Auth state listener updates automatically */ }
                            )
                        } else {
                            key(user.uid) {
                                AuthenticatedKhutabShell(
                                    currentUserId = user.uid,
                                    userEmail = user.email,
                                    prefs = prefs,
                                    isArabic = isArabic,
                                    onToggleTheme = { enabled ->
                                        scope.launch { preferencesManager.setDarkTheme(enabled) }
                                    },
                                    onToggleLanguage = {
                                        scope.launch {
                                            preferencesManager.setLanguageCode(if (isArabic) "en" else "ar")
                                        }
                                    },
                                    onUpdateFontSize = { size ->
                                        scope.launch { preferencesManager.setTeleprompterFontSize(size) }
                                    },
                                    onUpdateScrollSpeed = { speed ->
                                        scope.launch { preferencesManager.setAutoScrollSpeed(speed) }
                                    }
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun MissingFirebaseConfigScreen(
    isArabic: Boolean,
    onToggleLanguage: () -> Unit
) {
    val khutabColors = LocalKhutabColors.current
    Scaffold(
        containerColor = MaterialTheme.colorScheme.background
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        listOf(
                            khutabColors.heroGradientStart.copy(alpha = 0.45f),
                            MaterialTheme.colorScheme.background
                        )
                    )
                )
                .padding(innerPadding)
                .padding(24.dp)
        ) {
            Column(
                modifier = Modifier.fillMaxSize(),
                verticalArrangement = Arrangement.Center,
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Icon(
                    imageVector = Icons.Rounded.Mosque,
                    contentDescription = null,
                    tint = khutabColors.goldAccent,
                    modifier = Modifier.size(64.dp)
                )
                androidx.compose.foundation.layout.Spacer(Modifier.size(16.dp))
                Text(
                    text = "خُطَب | KHUTAB",
                    style = MaterialTheme.typography.headlineLarge,
                    color = khutabColors.goldSoft,
                    fontWeight = FontWeight.Bold
                )
                androidx.compose.foundation.layout.Spacer(Modifier.size(12.dp))
                com.example.ui.components.LiquidGlassCard(
                    modifier = Modifier.fillMaxWidth(),
                    highlightGold = true
                ) {
                    Text(
                        text = if (isArabic) {
                            "ملف إعدادات Firebase غير مضمّن في هذه النسخة"
                        } else {
                            "Firebase Configuration Missing in This APK Build"
                        },
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.error
                    )
                    androidx.compose.foundation.layout.Spacer(Modifier.size(8.dp))
                    Text(
                        text = if (isArabic) {
                            "تم بناء هذا الـ APK على GitHub بدون ملف app/google-services.json.\n\nلتشغيل التطبيق وتسجيل الدخول وقاعدة البيانات:\n1. افتح Settings ← Secrets and variables ← Actions في مستودع GitHub.\n2. أضف سرّاً باسم GOOGLE_SERVICES_JSON وضع بداخله محتوى ملف app/google-services.json من المشروع.\n3. أعد تشغيل البناء وحمّل النسخة الجديدة من Releases."
                        } else {
                            "This APK was compiled on GitHub without app/google-services.json.\n\nTo enable Google Sign-In, Firestore, and Islamic AI:\n1. Open Settings → Secrets and variables → Actions in your GitHub repository.\n2. Add a secret named GOOGLE_SERVICES_JSON containing your app/google-services.json file.\n3. Re-run the workflow and install the new APK from Releases."
                        },
                        style = MaterialTheme.typography.bodyLarge
                    )
                    androidx.compose.foundation.layout.Spacer(Modifier.size(14.dp))
                    androidx.compose.material3.OutlinedButton(
                        onClick = onToggleLanguage,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(Icons.Rounded.Language, contentDescription = null, modifier = Modifier.size(18.dp))
                        androidx.compose.foundation.layout.Spacer(Modifier.size(8.dp))
                        Text(if (isArabic) "English" else "العربية")
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun AuthenticatedKhutabShell(
    currentUserId: String,
    userEmail: String?,
    prefs: UserPreferences,
    isArabic: Boolean,
    onToggleTheme: (Boolean) -> Unit,
    onToggleLanguage: () -> Unit,
    onUpdateFontSize: (Float) -> Unit,
    onUpdateScrollSpeed: (Float) -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val khutabColors = LocalKhutabColors.current
    val credentialManager = remember { CredentialManager.create(context) }

    val db = remember {
        FirebaseFirestore.getInstance(context.getString(R.string.firestore_database_id))
    }
    val localDb = remember { KhutabDatabase.getInstance(context) }
    val repository = remember(currentUserId) {
        KhutabRepository(db, localDb.offlineDao(), context.applicationContext)
    }
    val aiRepository = remember { IslamicAiRepository() }

    val mainViewModel: KhutabMainViewModel = viewModel(
        key = "main_$currentUserId",
        factory = viewModelFactory {
            initializer { KhutabMainViewModel(repository, currentUserId) }
        }
    )
    val khateebViewModel: KhateebStudioViewModel = viewModel(
        key = "khateeb_$currentUserId",
        factory = viewModelFactory {
            initializer { KhateebStudioViewModel(repository, aiRepository, currentUserId) }
        }
    )
    val aiViewModel: IslamicAiViewModel = viewModel(
        key = "ai_$currentUserId",
        factory = viewModelFactory {
            initializer { IslamicAiViewModel(aiRepository, repository) }
        }
    )
    val adminViewModel: AdminDashboardViewModel = viewModel(
        key = "admin_$currentUserId",
        factory = viewModelFactory {
            initializer { AdminDashboardViewModel(repository, currentUserId) }
        }
    )

    val catalogState by mainViewModel.catalogState.collectAsStateWithLifecycle()
    val userProfile by mainViewModel.userProfile.collectAsStateWithLifecycle()
    val favorites by mainViewModel.favorites.collectAsStateWithLifecycle()
    val playbackHistory by mainViewModel.playbackHistory.collectAsStateWithLifecycle()
    val offlineLectures by mainViewModel.offlineLectures.collectAsStateWithLifecycle()
    val appConfig by mainViewModel.appConfig.collectAsStateWithLifecycle()
    val isAdmin by mainViewModel.isAdminUser.collectAsStateWithLifecycle()

    val mainFeedback by mainViewModel.feedbackMessage.collectAsStateWithLifecycle()
    val isImportingMedia by mainViewModel.isImportingMedia.collectAsStateWithLifecycle()
    val khateebStatus by khateebViewModel.statusMessage.collectAsStateWithLifecycle()
    val aiSavedMsg by aiViewModel.savedMessage.collectAsStateWithLifecycle()
    val adminStatus by adminViewModel.status.collectAsStateWithLifecycle()

    val sermonsState by khateebViewModel.sermonsState.collectAsStateWithLifecycle()
    val preachingPlan by khateebViewModel.preachingPlan.collectAsStateWithLifecycle()
    val editingSermon by khateebViewModel.editingSermon.collectAsStateWithLifecycle()
    val timerRunning by khateebViewModel.timerRunning.collectAsStateWithLifecycle()
    val elapsedSeconds by khateebViewModel.elapsedSeconds.collectAsStateWithLifecycle()
    val autoScrollActive by khateebViewModel.autoScrollActive.collectAsStateWithLifecycle()
    val isRecording by khateebViewModel.isRecording.collectAsStateWithLifecycle()
    val isTranscribing by khateebViewModel.isTranscribing.collectAsStateWithLifecycle()

    val aiTask by aiViewModel.selectedTask.collectAsStateWithLifecycle()
    val aiDialect by aiViewModel.selectedDialect.collectAsStateWithLifecycle()
    val aiInput by aiViewModel.inputText.collectAsStateWithLifecycle()
    val aiAttribution by aiViewModel.sourceAttribution.collectAsStateWithLifecycle()
    val aiState by aiViewModel.aiState.collectAsStateWithLifecycle()

    val playerController = remember(currentUserId) {
        KhutabPlayerController(
            context = context.applicationContext,
            onProgressPersist = { lecture, pos, dur ->
                mainViewModel.savePlaybackProgress(lecture, pos, dur)
            }
        )
    }

    LaunchedEffect(currentUserId) {
        playerController.connect()
    }

    DisposableEffect(currentUserId) {
        onDispose {
            playerController.release()
        }
    }

    // Seed Sheikh Khalid Al-Rashed & core Islamic categories when authorized admin signs in
    LaunchedEffect(isAdmin) {
        if (isAdmin) {
            repository.seedPrimaryScholarAndTaxonomyIfMissing(adminUid = currentUserId)
        }
    }

    val playerState by playerController.state.collectAsStateWithLifecycle()
    val activeExoPlayer by playerController.playerFlow.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(mainFeedback) {
        mainFeedback?.let {
            snackbarHostState.showSnackbar(it)
            mainViewModel.clearFeedback()
        }
    }
    LaunchedEffect(khateebStatus) {
        khateebStatus?.let {
            snackbarHostState.showSnackbar(it)
            khateebViewModel.clearStatus()
        }
    }
    LaunchedEffect(aiSavedMsg) {
        aiSavedMsg?.let {
            snackbarHostState.showSnackbar(it)
            aiViewModel.clearSavedMessage()
        }
    }
    LaunchedEffect(adminStatus) {
        adminStatus?.let {
            snackbarHostState.showSnackbar(it)
            adminViewModel.clearStatus()
        }
    }

    val navController = rememberNavController()
    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = navBackStackEntry?.destination?.route

    var libraryInitialFilter by remember { mutableStateOf<String?>(null) }
    var selectedOfflineLecture by remember { mutableStateOf<Lecture?>(null) }
    var showSettingsSheet by remember { mutableStateOf(false) }

    val catalogData = (catalogState as? UiState.Success)?.data
    val allScholars = catalogData?.scholars.orEmpty()
    val allLectures = catalogData?.lectures.orEmpty()
    val allPlaylists = catalogData?.playlists.orEmpty()
    val allCategories = catalogData?.categories.orEmpty()

    val openLecturePlayer: (Lecture, Long) -> Unit = { lecture, resumeMs ->
        selectedOfflineLecture = lecture
        val offlinePath = offlineLectures.firstOrNull { it.lectureId == lecture.id }?.localFilePath
        playerController.playLecture(lecture, localFilePath = offlinePath, resumePositionMs = resumeMs)
        val existingRoute = navController.currentBackStackEntry?.destination?.route
        if (existingRoute == KhutabRoutes.MEDIA_PLAYER) {
            navController.navigate(KhutabRoutes.mediaPlayer(lecture.id)) {
                popUpTo(KhutabRoutes.MEDIA_PLAYER) { inclusive = true }
                launchSingleTop = true
            }
        } else {
            navController.navigate(KhutabRoutes.mediaPlayer(lecture.id))
        }
    }

    val topDestinations = remember(isAdmin) {
        buildList {
            add(NavDestinationItem(KhutabRoutes.HOME, "Home", "الرئيسية", Icons.Rounded.Home))
            add(NavDestinationItem(KhutabRoutes.SCHOLARS, "Scholars", "العلماء", Icons.Rounded.Mosque))
            add(NavDestinationItem(KhutabRoutes.LIBRARY, "Library", "المكتبة", Icons.Rounded.VideoLibrary))
            add(NavDestinationItem(KhutabRoutes.KHATEEB, "Khateeb", "الخطيب", Icons.Rounded.MenuBook))
            add(NavDestinationItem(KhutabRoutes.ISLAMIC_AI, "AI Studio", "الذكاء", Icons.Rounded.AutoAwesome))
            if (isAdmin) {
                add(NavDestinationItem(KhutabRoutes.ADMIN, "Admin", "الإدارة", Icons.Rounded.AdminPanelSettings))
            }
        }
    }

    if (showSettingsSheet) {
        SettingsSheet(
            userProfile = userProfile,
            userEmail = userEmail,
            isAdmin = isAdmin,
            darkTheme = prefs.darkTheme,
            isArabic = isArabic,
            offlineLectures = offlineLectures,
            onToggleTheme = onToggleTheme,
            onToggleLanguage = onToggleLanguage,
            onRemoveOffline = { mainViewModel.removeOffline(it) },
            onSignOut = {
                showSettingsSheet = false
                signOutUser(credentialManager, scope)
            },
            onDismiss = { showSettingsSheet = false }
        )
    }

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    listOf(
                        khutabColors.heroGradientStart.copy(alpha = if (prefs.darkTheme) 0.35f else 0.08f),
                        MaterialTheme.colorScheme.background
                    )
                )
            )
    ) {
        val useNavigationRail = maxWidth >= 600.dp

        Scaffold(
            containerColor = androidx.compose.ui.graphics.Color.Transparent,
            snackbarHost = { SnackbarHost(snackbarHostState) },
            topBar = {
                TopAppBar(
                    colors = TopAppBarDefaults.topAppBarColors(
                        containerColor = khutabColors.glassFillStrong.copy(alpha = 0.88f),
                        titleContentColor = khutabColors.goldSoft
                    ),
                    title = {
                        Row(
                            verticalAlignment = androidx.compose.ui.Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Mosque,
                                contentDescription = null,
                                tint = khutabColors.goldAccent,
                                modifier = Modifier
                                    .padding(end = 8.dp)
                                    .size(22.dp)
                            )
                            Text(
                                text = "خُطَب | Khutab",
                                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    },
                    actions = {
                        IconButton(
                            onClick = onToggleLanguage,
                            modifier = Modifier.testTag("topbar_language_btn")
                        ) {
                            Icon(
                                Icons.Rounded.Language,
                                contentDescription = if (isArabic) "Switch to English" else "التبديل إلى العربية"
                            )
                        }
                        IconButton(
                            onClick = { onToggleTheme(!prefs.darkTheme) },
                            modifier = Modifier.testTag("topbar_theme_btn")
                        ) {
                            Icon(
                                imageVector = if (prefs.darkTheme) Icons.Rounded.LightMode else Icons.Rounded.DarkMode,
                                contentDescription = "Toggle Dark/Light Theme"
                            )
                        }
                        IconButton(
                            onClick = { showSettingsSheet = true },
                            modifier = Modifier.testTag("topbar_settings_btn")
                        ) {
                            Icon(Icons.Rounded.Settings, contentDescription = "Settings")
                        }
                    }
                )
            },
            bottomBar = {
                Column(modifier = Modifier.fillMaxWidth()) {
                    if (playerState.activeLecture != null && currentRoute?.startsWith("media_player") != true) {
                        MiniAudioPlayerBar(
                            playerState = playerState,
                            onTogglePlay = { playerController.togglePlayPause() },
                            onReplay10 = { playerController.skipBy(-10_000L) },
                            onForward10 = { playerController.skipBy(10_000L) },
                            onOpenPlayer = {
                                playerState.activeLecture?.let { lec ->
                                    selectedOfflineLecture = lec
                                    navController.navigate(KhutabRoutes.mediaPlayer(lec.id))
                                }
                            }
                        )
                    }
                    if (!useNavigationRail) {
                        NavigationBar(
                            containerColor = khutabColors.glassFillStrong,
                            tonalElevation = 8.dp
                        ) {
                            topDestinations.forEach { item ->
                                val selected = currentRoute == item.route
                                NavigationBarItem(
                                    selected = selected,
                                    onClick = {
                                        navController.navigate(item.route) {
                                            popUpTo(KhutabRoutes.HOME) { saveState = true }
                                            launchSingleTop = true
                                            restoreState = true
                                        }
                                    },
                                    icon = { Icon(item.icon, contentDescription = item.labelEn) },
                                    label = {
                                        Text(
                                            text = if (isArabic) item.labelAr else item.labelEn,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    },
                                    colors = NavigationBarItemDefaults.colors(
                                        selectedIconColor = khutabColors.goldAccent,
                                        selectedTextColor = khutabColors.goldAccent,
                                        indicatorColor = khutabColors.goldAccent.copy(alpha = 0.16f)
                                    ),
                                    modifier = Modifier.testTag("nav_${item.route}")
                                )
                            }
                        }
                    }
                }
            }
        ) { innerPadding ->
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                if (useNavigationRail) {
                    NavigationRail(
                        containerColor = khutabColors.glassFillStrong
                    ) {
                        topDestinations.forEach { item ->
                            val selected = currentRoute == item.route
                            NavigationRailItem(
                                selected = selected,
                                onClick = {
                                    navController.navigate(item.route) {
                                        popUpTo(KhutabRoutes.HOME) { saveState = true }
                                        launchSingleTop = true
                                        restoreState = true
                                    }
                                },
                                icon = { Icon(item.icon, contentDescription = item.labelEn) },
                                label = {
                                    Text(if (isArabic) item.labelAr else item.labelEn)
                                },
                                colors = NavigationRailItemDefaults.colors(
                                    selectedIconColor = khutabColors.goldAccent,
                                    selectedTextColor = khutabColors.goldAccent,
                                    indicatorColor = khutabColors.goldAccent.copy(alpha = 0.16f)
                                ),
                                modifier = Modifier.testTag("rail_${item.route}")
                            )
                        }
                    }
                }

                Box(modifier = Modifier.weight(1f).fillMaxSize()) {
                    NavHost(
                        navController = navController,
                        startDestination = KhutabRoutes.HOME
                    ) {
                        composable(KhutabRoutes.HOME) {
                            HomeScreen(
                                catalogState = catalogState,
                                favorites = favorites,
                                playbackHistory = playbackHistory,
                                offlineLectures = offlineLectures,
                                isArabic = isArabic,
                                isAdmin = isAdmin,
                                isImportingMedia = isImportingMedia,
                                onOpenScholar = { scholar ->
                                    navController.navigate(KhutabRoutes.scholarDetail(scholar.id))
                                },
                                onOpenLecture = openLecturePlayer,
                                onToggleFavorite = { lec, fav -> mainViewModel.toggleFavorite(lec, fav) },
                                onImportDeviceVideo = { uri, title, scholarName, onReady ->
                                    mainViewModel.importDeviceVideo(
                                        context = context,
                                        uri = uri,
                                        title = title,
                                        scholarName = scholarName,
                                        onImported = onReady
                                    )
                                },
                                onPublishAdminLecture = { lecture ->
                                    adminViewModel.saveLecture(lecture)
                                },
                                onOpenDirectory = {
                                    navController.navigate(KhutabRoutes.SCHOLARS) {
                                        popUpTo(KhutabRoutes.HOME) { saveState = true }
                                        launchSingleTop = true
                                    }
                                },
                                onOpenMediaLibrary = { filter ->
                                    libraryInitialFilter = filter
                                    navController.navigate(KhutabRoutes.LIBRARY) {
                                        popUpTo(KhutabRoutes.HOME) { saveState = true }
                                        launchSingleTop = true
                                    }
                                },
                                onOpenAiStudio = { postPrayer ->
                                    if (postPrayer) {
                                        aiViewModel.selectTask(IslamicAiTask.POST_PRAYER_SERMON)
                                    } else {
                                        aiViewModel.selectTask(IslamicAiTask.FRIDAY_KHUTBAH_DRAFT)
                                    }
                                    navController.navigate(KhutabRoutes.ISLAMIC_AI) {
                                        popUpTo(KhutabRoutes.HOME) { saveState = true }
                                        launchSingleTop = true
                                    }
                                },
                                onOpenKhateebTools = {
                                    navController.navigate(KhutabRoutes.KHATEEB) {
                                        popUpTo(KhutabRoutes.HOME) { saveState = true }
                                        launchSingleTop = true
                                    }
                                },
                                onOpenAdminDashboard = {
                                    if (isAdmin) {
                                        navController.navigate(KhutabRoutes.ADMIN) {
                                            popUpTo(KhutabRoutes.HOME) { saveState = true }
                                            launchSingleTop = true
                                        }
                                    }
                                }
                            )
                        }

                        composable(KhutabRoutes.SCHOLARS) {
                            ScholarsDirectoryScreen(
                                scholars = allScholars,
                                lectures = allLectures,
                                isArabic = isArabic,
                                onSelectScholar = { scholar ->
                                    navController.navigate(KhutabRoutes.scholarDetail(scholar.id))
                                }
                            )
                        }

                        composable(
                            route = KhutabRoutes.SCHOLAR_DETAIL,
                            arguments = listOf(navArgument("scholarId") { type = NavType.StringType })
                        ) { backStackEntry ->
                            val scholarId = backStackEntry.arguments?.getString("scholarId").orEmpty()
                            val scholar = allScholars.firstOrNull { it.id == scholarId }
                                ?: Scholar(
                                    id = "khalid_al_rashed",
                                    fullName = "Sheikh Khalid Al-Rashed",
                                    arabicName = "الشيخ خالد بن محمد الراشد",
                                    title = "Primary Featured Scholar & Khateeb",
                                    shortBio = context.getString(R.string.sheikh_khalid_bio),
                                    featured = true,
                                    priorityRank = 1L
                                )
                            ScholarDetailScreen(
                                scholar = scholar,
                                lectures = allLectures,
                                playlists = allPlaylists,
                                favorites = favorites,
                                isArabic = isArabic,
                                onBack = { navController.popBackStack() },
                                onOpenLecture = { lec -> openLecturePlayer(lec, 0L) },
                                onToggleFavorite = { lec, fav -> mainViewModel.toggleFavorite(lec, fav) },
                                onSubmitReport = { reason ->
                                    mainViewModel.submitReport("SCHOLAR", scholar.id, scholar.fullName, reason)
                                }
                            )
                        }

                        composable(KhutabRoutes.LIBRARY) {
                            MediaLibraryScreen(
                                lectures = allLectures,
                                playlists = allPlaylists,
                                categories = allCategories,
                                scholars = allScholars,
                                favorites = favorites,
                                offlineLectures = offlineLectures,
                                initialFilter = libraryInitialFilter,
                                isArabic = isArabic,
                                isAdmin = isAdmin,
                                isImportingMedia = isImportingMedia,
                                onOpenLecture = { lec -> openLecturePlayer(lec, 0L) },
                                onToggleFavorite = { lec, fav -> mainViewModel.toggleFavorite(lec, fav) },
                                onImportDeviceVideo = { uri, title, scholarName, onReady ->
                                    mainViewModel.importDeviceVideo(
                                        context = context,
                                        uri = uri,
                                        title = title,
                                        scholarName = scholarName,
                                        onImported = onReady
                                    )
                                },
                                onPublishAdminLecture = { lecture ->
                                    adminViewModel.saveLecture(lecture)
                                },
                                onRemoveOffline = { lectureId ->
                                    mainViewModel.removeOffline(lectureId)
                                }
                            )
                        }

                        composable(
                            route = KhutabRoutes.MEDIA_PLAYER,
                            arguments = listOf(navArgument("lectureId") { type = NavType.StringType })
                        ) { backStackEntry ->
                            val lectureId = backStackEntry.arguments?.getString("lectureId").orEmpty()
                            val offlineEntity = offlineLectures.firstOrNull { it.lectureId == lectureId }
                            val lecture = allLectures.firstOrNull { it.id == lectureId }
                                ?: playerState.activeLecture?.takeIf { it.id == lectureId }
                                ?: selectedOfflineLecture?.takeIf { it.id == lectureId }
                                ?: offlineEntity?.let { ent ->
                                    Lecture(
                                        id = ent.lectureId,
                                        scholarId = ent.scholarId,
                                        scholarName = ent.scholarName,
                                        scholarArabicName = ent.scholarName,
                                        title = ent.title,
                                        arabicTitle = ent.arabicTitle,
                                        mediaType = ent.mediaType,
                                        videoUrl = ent.localFilePath,
                                        verifiedSource = true
                                    )
                                }
                                ?: Lecture(id = lectureId, title = "Khutab Media")
                            val isFav = favorites.any { it.lectureId == lecture.id }
                            val localDeviceForUpNext = remember(offlineLectures) {
                                offlineLectures.filter { it.scholarId == "local_device" && it.localFilePath != null }
                                    .map { ent ->
                                        Lecture(
                                            id = ent.lectureId,
                                            scholarId = ent.scholarId,
                                            scholarName = ent.scholarName,
                                            scholarArabicName = ent.scholarName,
                                            title = ent.title,
                                            arabicTitle = ent.arabicTitle,
                                            mediaType = com.example.data.model.MediaType.VIDEO.name,
                                            videoUrl = ent.localFilePath,
                                            thumbnailUrl = ent.transcriptAr?.takeIf { java.io.File(it).exists() },
                                            verifiedSource = true
                                        )
                                    }
                            }
                            MediaPlayerScreen(
                                lecture = lecture,
                                playerState = playerState,
                                exoPlayerOrNull = activeExoPlayer,
                                isFavorited = isFav,
                                offlineEntity = offlineEntity,
                                relatedLectures = (localDeviceForUpNext + allLectures).distinctBy { it.id },
                                isArabic = isArabic,
                                onBack = { navController.popBackStack() },
                                onTogglePlay = { playerController.togglePlayPause() },
                                onSeekTo = { pos -> playerController.seekTo(pos) },
                                onSkipBy = { delta -> playerController.skipBy(delta) },
                                onSetSpeed = { speed -> playerController.setPlaybackSpeed(speed) },
                                onSetQuality = { quality -> playerController.setVideoQuality(quality) },
                                onToggleFavorite = { mainViewModel.toggleFavorite(lecture, isFav) },
                                onDownloadOffline = { mainViewModel.downloadOffline(lecture) },
                                onRemoveOffline = { mainViewModel.removeOffline(lecture.id) },
                                onOpenRelatedLecture = { nextLec -> openLecturePlayer(nextLec, 0L) },
                                onSummarizeWithAi = { text, attribution ->
                                    aiViewModel.selectTask(IslamicAiTask.SUMMARIZE_LECTURE)
                                    aiViewModel.updateInput(text, attribution)
                                    navController.navigate(KhutabRoutes.ISLAMIC_AI)
                                },
                                onSubmitReport = { reason ->
                                    mainViewModel.submitReport("LECTURE", lecture.id, lecture.title, reason)
                                }
                            )
                        }

                        composable(KhutabRoutes.KHATEEB) {
                            KhateebToolsScreen(
                                viewModel = khateebViewModel,
                                sermonsState = sermonsState,
                                preachingPlan = preachingPlan,
                                editingSermon = editingSermon,
                                timerRunning = timerRunning,
                                elapsedSeconds = elapsedSeconds,
                                autoScrollActive = autoScrollActive,
                                isRecording = isRecording,
                                isTranscribing = isTranscribing,
                                prefs = prefs,
                                isArabic = isArabic,
                                onUpdateFontSize = onUpdateFontSize,
                                onUpdateScrollSpeed = onUpdateScrollSpeed
                            )
                        }

                        composable(KhutabRoutes.ISLAMIC_AI) {
                            IslamicAiScreen(
                                viewModel = aiViewModel,
                                selectedTask = aiTask,
                                selectedDialect = aiDialect,
                                inputText = aiInput,
                                sourceAttribution = aiAttribution,
                                aiState = aiState,
                                appConfig = appConfig,
                                isArabic = isArabic
                            )
                        }

                        composable(KhutabRoutes.ADMIN) {
                            AdminDashboardScreen(
                                viewModel = adminViewModel,
                                appConfig = appConfig,
                                isAdmin = isAdmin,
                                isArabic = isArabic
                            )
                        }
                    }
                }
            }
        }
    }
}
