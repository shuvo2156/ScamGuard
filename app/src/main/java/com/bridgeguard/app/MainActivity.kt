package com.bridgeguard.app

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Divider
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLifecycleOwner
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import com.bridgeguard.app.backup.GoogleCloudBackupManager
import com.bridgeguard.app.domain.engine.AiScamAnalysisService
import com.bridgeguard.app.domain.engine.OfficialSourceVerifier
import com.bridgeguard.app.domain.engine.ScamDetectionEngine
import com.bridgeguard.app.domain.engine.ScamEngineVerifier
import com.bridgeguard.app.domain.engine.VerificationSummary
import com.bridgeguard.app.domain.model.AnalysisResult
import com.bridgeguard.app.domain.model.InterceptedAlert
import com.bridgeguard.app.domain.model.StudentVisaCategory
import com.bridgeguard.app.domain.model.VisaProfileManager
import com.bridgeguard.app.domain.repository.AlertRepository
import com.bridgeguard.app.service.BridgeGuardNotificationListenerService
import com.bridgeguard.app.ui.AnalysisResultCardDark
import com.bridgeguard.app.ui.BgColors
import com.bridgeguard.app.ui.BgIcons
import com.bridgeguard.app.ui.HomeScreen
import com.bridgeguard.app.ui.ProtectScreen
import com.bridgeguard.app.ui.ScanScreen
import com.bridgeguard.app.ui.SettingsScreen
import com.bridgeguard.app.ui.ToolSubView
import com.bridgeguard.app.ui.ToolsScreen
import com.bridgeguard.app.ui.UrlGuardDialog
import com.bridgeguard.app.ui.VisaSelectorDialog
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class MainActivity : ComponentActivity() {

    private val engine = ScamDetectionEngine()
    private var sharedTextState by mutableStateOf<String?>(null)
    private var launchAlertIdState by mutableStateOf<String?>(null)
    private var incomingUrlState by mutableStateOf<String?>(null)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        handleIncomingIntent(intent)

        setContent {
            MaterialTheme {
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = BgColors.DeepBg
                ) {
                    BridgeGuardApp(
                        engine = engine,
                        sharedIncomingText = sharedTextState,
                        onConsumeSharedText = { sharedTextState = null },
                        launchAlertId = launchAlertIdState,
                        onConsumeLaunchAlertId = { launchAlertIdState = null },
                        incomingUrl = incomingUrlState,
                        onConsumeIncomingUrl = { incomingUrlState = null }
                    )
                }
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        handleIncomingIntent(intent)
    }

    private fun handleIncomingIntent(intent: Intent?) {
        if (intent == null) return
        if (intent.action == Intent.ACTION_VIEW) {
            val data = intent.data
            val scheme = data?.scheme?.lowercase()
            if (data != null && (scheme == "http" || scheme == "https")) {
                incomingUrlState = data.toString()
            }
        }
        if (intent.action == Intent.ACTION_SEND && intent.type == "text/plain") {
            val shared = intent.getStringExtra(Intent.EXTRA_TEXT)
            if (!shared.isNullOrBlank()) {
                sharedTextState = shared
                val trimmed = shared.trim()
                val urls = OfficialSourceVerifier.extractUrls(trimmed)
                if (urls.size == 1 && !trimmed.contains(' ') && !trimmed.contains('\n')) {
                    incomingUrlState = urls.first().raw
                }
            }
        }
        val alertId = intent.getStringExtra("alert_id")
        if (!alertId.isNullOrBlank()) {
            launchAlertIdState = alertId
        }
    }
}

private enum class MainTab(
    val titleEn: String,
    val titleKo: String,
    val icon: ImageVector
) {
    HOME("Home", "홈", BgIcons.Home),
    PROTECT("Protect", "보호", BgIcons.ShieldPulse),
    SCAN("Scan", "스캔", BgIcons.HexScan),
    TOOLS("Tools", "도구", BgIcons.Tools),
    SETTINGS("Settings", "설정", BgIcons.Settings)
}

private data class NavState(
    val tab: MainTab,
    val scanSubTab: Int = 0,
    val toolSubView: ToolSubView = ToolSubView.GRID
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BridgeGuardApp(
    engine: ScamDetectionEngine,
    sharedIncomingText: String?,
    onConsumeSharedText: () -> Unit,
    launchAlertId: String?,
    onConsumeLaunchAlertId: () -> Unit,
    incomingUrl: String? = null,
    onConsumeIncomingUrl: () -> Unit = {}
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val coroutineScope = rememberCoroutineScope()

    var isKorean by remember { mutableStateOf(VisaProfileManager.isKoreanLanguage(context)) }
    var settingsRefreshKey by remember { mutableStateOf(0) }
    var currentTab by remember { mutableStateOf(MainTab.HOME) }
    var scanSubTab by remember { mutableStateOf(0) }
    var toolSubView by remember { mutableStateOf(ToolSubView.GRID) }
    val backStack = remember { mutableStateListOf<NavState>() }

    fun navigateTo(
        tab: MainTab = currentTab,
        newScanSubTab: Int = scanSubTab,
        newToolSubView: ToolSubView = toolSubView
    ) {
        val current = NavState(currentTab, scanSubTab, toolSubView)
        val target = NavState(tab, newScanSubTab, newToolSubView)
        if (current != target) {
            if (backStack.size >= 30) {
                backStack.removeAt(0)
            }
            backStack.add(current)
            currentTab = tab
            scanSubTab = newScanSubTab
            toolSubView = newToolSubView
        }
    }

    fun navigateBack() {
        if (backStack.isNotEmpty()) {
            val prev = backStack.removeAt(backStack.lastIndex)
            currentTab = prev.tab
            scanSubTab = prev.scanSubTab
            toolSubView = prev.toolSubView
        } else {
            when {
                currentTab == MainTab.TOOLS && toolSubView != ToolSubView.GRID -> {
                    toolSubView = ToolSubView.GRID
                }
                currentTab == MainTab.SCAN && scanSubTab != 0 -> {
                    scanSubTab = 0
                }
                currentTab != MainTab.HOME -> {
                    currentTab = MainTab.HOME
                }
            }
        }
    }

    BackHandler(
        enabled = backStack.isNotEmpty() ||
            currentTab != MainTab.HOME ||
            toolSubView != ToolSubView.GRID ||
            scanSubTab != 0
    ) {
        navigateBack()
    }

    var activeVisa by remember { mutableStateOf(VisaProfileManager.getVisaCategory(context)) }
    var showVisaDialog by remember { mutableStateOf(false) }

    var isShieldActive by remember {
        mutableStateOf(BridgeGuardNotificationListenerService.isPermissionGranted(context))
    }
    var hasPostNotificationPermission by remember {
        mutableStateOf(
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED
            } else true
        )
    }

    val postNotificationLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        hasPostNotificationPermission = granted
    }

    var inputText by remember {
        mutableStateOf(ScamEngineVerifier.testSuite.first().sampleMessage)
    }
    var analysisResult by remember {
        mutableStateOf<AnalysisResult?>(
            engine.analyze(
                ScamEngineVerifier.testSuite.first().sampleMessage,
                activeVisa,
                VisaProfileManager.isVisaBoostEnabled(context)
            )
        )
    }
    var verificationSummary by remember {
        mutableStateOf<VerificationSummary?>(ScamEngineVerifier.runAllTests(engine))
    }

    // AI analysis state (API-free built-in AI + optional embedded keys)
    var isAiAnalyzing by remember { mutableStateOf(false) }

    // Selected alert modal for Recent Activity / Scan History
    var selectedAlert by remember { mutableStateOf<InterceptedAlert?>(null) }

    // Real-time URL security gate modal before opening any incoming or tapped link
    var pendingUrlGuard by remember { mutableStateOf<String?>(null) }
    var urlGuardSource by remember { mutableStateOf("Link Guard") }

    // Refresh permissions whenever user returns from system settings
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                isShieldActive = BridgeGuardNotificationListenerService.isPermissionGranted(context)
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                    hasPostNotificationPermission = ContextCompat.checkSelfPermission(
                        context,
                        Manifest.permission.POST_NOTIFICATIONS
                    ) == PackageManager.PERMISSION_GRANTED
                }
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    // Request POST_NOTIFICATIONS on first launch for Android 13+ and load cloud backup state
    LaunchedEffect(Unit) {
        GoogleCloudBackupManager.refreshState(context)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU && !hasPostNotificationPermission) {
            postNotificationLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        }
    }

    // Handle Scan via Share incoming text
    LaunchedEffect(sharedIncomingText) {
        if (!sharedIncomingText.isNullOrBlank()) {
            inputText = sharedIncomingText
            val visaBoost = VisaProfileManager.isVisaBoostEnabled(context)
            analysisResult = engine.analyze(sharedIncomingText, activeVisa, visaBoost)
            navigateTo(MainTab.SCAN, newScanSubTab = 0)
            onConsumeSharedText()
        }
    }

    // Handle tapping a warning notification
    LaunchedEffect(launchAlertId) {
        if (!launchAlertId.isNullOrBlank()) {
            val found = AlertRepository.allScans.firstOrNull { it.id == launchAlertId }
                ?: AlertRepository.alerts.firstOrNull()
            if (found != null) {
                selectedAlert = found
            }
            onConsumeLaunchAlertId()
        }
    }

    // Intercept incoming external http/https links before allowing them to open
    LaunchedEffect(incomingUrl) {
        if (!incomingUrl.isNullOrBlank()) {
            urlGuardSource = "Intercepted Link"
            pendingUrlGuard = incomingUrl
            onConsumeIncomingUrl()
        }
    }

    val openDialer: (String) -> Unit = { phone ->
        val intent = Intent(Intent.ACTION_DIAL).apply {
            data = Uri.parse("tel:$phone")
        }
        context.startActivity(intent)
    }

    val openUrl: (String) -> Unit = { url ->
        urlGuardSource = "In-App Link"
        pendingUrlGuard = url
    }

    val updateActiveVisa: (StudentVisaCategory) -> Unit = { newVisa ->
        activeVisa = newVisa
        VisaProfileManager.setVisaCategory(context, newVisa)
        if (inputText.isNotBlank()) {
            analysisResult = engine.analyze(
                inputText,
                newVisa,
                VisaProfileManager.isVisaBoostEnabled(context)
            )
        }
    }

    val refreshRestoredSettings: () -> Unit = {
        isKorean = VisaProfileManager.isKoreanLanguage(context)
        activeVisa = VisaProfileManager.getVisaCategory(context)
        settingsRefreshKey++
        if (inputText.isNotBlank()) {
            analysisResult = engine.analyze(
                inputText,
                activeVisa,
                VisaProfileManager.isVisaBoostEnabled(context)
            )
        }
    }

    val runAiAnalysis: () -> Unit = {
        isAiAnalyzing = true
        val visaBoost = VisaProfileManager.isVisaBoostEnabled(context)
        val textSnapshot = inputText
        coroutineScope.launch {
            val aiResult = withContext(Dispatchers.IO) {
                AiScamAnalysisService.analyzeMessage(textSnapshot, activeVisa, visaBoost)
            }
            analysisResult = aiResult
            isAiAnalyzing = false
        }
    }

    val openAiScan: () -> Unit = {
        navigateTo(MainTab.SCAN, newScanSubTab = 0)
        if (inputText.isNotBlank()) {
            runAiAnalysis()
        }
    }

    if (showVisaDialog) {
        VisaSelectorDialog(
            isKorean = isKorean,
            selectedVisa = activeVisa,
            onSelect = {
                updateActiveVisa(it)
                showVisaDialog = false
            },
            onDismiss = { showVisaDialog = false }
        )
    }

    pendingUrlGuard?.let { guardedUrl ->
        UrlGuardDialog(
            url = guardedUrl,
            isKorean = isKorean,
            sourceLabel = urlGuardSource,
            onDismiss = { pendingUrlGuard = null }
        )
    }

    selectedAlert?.let { alert ->
        AlertDialog(
            onDismissRequest = { selectedAlert = null },
            containerColor = BgColors.DeepBg,
            title = {
                Text(
                    text = "${alert.appName} • ${alert.sender}",
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Bold,
                    color = BgColors.TextPrimary
                )
            },
            text = {
                Column(
                    modifier = Modifier.verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(BgColors.CardBg, RoundedCornerShape(10.dp))
                            .border(1.dp, BgColors.CardBorder, RoundedCornerShape(10.dp))
                            .padding(10.dp)
                    ) {
                        Text(
                            text = alert.originalMessage,
                            fontSize = 12.sp,
                            color = BgColors.TextSecondary
                        )
                    }
                    AnalysisResultCardDark(
                        result = alert.analysisResult,
                        isKorean = isKorean,
                        onDialNumber = openDialer,
                        onOpenUrl = openUrl
                    )
                }
            },
            confirmButton = {
                TextButton(onClick = { selectedAlert = null }) {
                    Text(text = if (isKorean) "닫기" else "Close", color = BgColors.Purple)
                }
            },
            dismissButton = {
                TextButton(
                    onClick = {
                        AlertRepository.deleteScan(alert.id)
                        selectedAlert = null
                    }
                ) {
                    Text(text = if (isKorean) "이 기록 삭제" else "Delete", color = BgColors.Red)
                }
            }
        )
    }

    Scaffold(
        containerColor = BgColors.DeepBg,
        bottomBar = {
            BridgeGuardBottomBar(
                isKorean = isKorean,
                currentTab = currentTab,
                onSelectTab = { tab ->
                    if (tab == MainTab.TOOLS && currentTab == MainTab.TOOLS) {
                        navigateTo(MainTab.TOOLS, newToolSubView = ToolSubView.GRID)
                    } else {
                        navigateTo(tab)
                    }
                }
            )
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(BgColors.DeepBg)
                .padding(innerPadding)
        ) {
            when (currentTab) {
                MainTab.HOME -> HomeScreen(
                    isKorean = isKorean,
                    isShieldActive = isShieldActive,
                    hasPostNotificationPermission = hasPostNotificationPermission,
                    activeVisa = activeVisa,
                    onOpenVisaSelector = { showVisaDialog = true },
                    onNavigateToProtect = { navigateTo(MainTab.PROTECT) },
                    onNavigateToScan = { subIdx ->
                        navigateTo(MainTab.SCAN, newScanSubTab = subIdx)
                    },
                    onNavigateToLessons = {
                        navigateTo(MainTab.TOOLS, newToolSubView = ToolSubView.LESSONS)
                    },
                    onNavigateToHistory = {
                        navigateTo(MainTab.TOOLS, newToolSubView = ToolSubView.SCAN_HISTORY)
                    },
                    onOpenAiScan = openAiScan,
                    onOpenSettings = { navigateTo(MainTab.SETTINGS) },
                    onSelectAlert = { selectedAlert = it }
                )

                MainTab.PROTECT -> key(settingsRefreshKey) {
                    ProtectScreen(
                        isKorean = isKorean,
                        isShieldActive = isShieldActive,
                        hasPostNotificationPermission = hasPostNotificationPermission,
                        activeVisa = activeVisa,
                        onRequestPostNotification = {
                            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                                postNotificationLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                            }
                        },
                        onOpenVisaSelector = { showVisaDialog = true },
                        onOpenSosGuide = {
                            navigateTo(MainTab.TOOLS, newToolSubView = ToolSubView.SOS_GUIDE)
                        },
                        onRefreshShieldStatus = {
                            isShieldActive = BridgeGuardNotificationListenerService.isPermissionGranted(context)
                        }
                    )
                }

                MainTab.SCAN -> ScanScreen(
                    isKorean = isKorean,
                    activeVisa = activeVisa,
                    selectedSubTab = scanSubTab,
                    onSubTabChange = { navigateTo(MainTab.SCAN, newScanSubTab = it) },
                    inputText = inputText,
                    onInputTextChange = { inputText = it },
                    analysisResult = analysisResult,
                    onAnalyzeOffline = {
                        val visaBoost = VisaProfileManager.isVisaBoostEnabled(context)
                        val textSnapshot = inputText
                        val immediate = engine.analyze(textSnapshot, activeVisa, visaBoost)
                        analysisResult = immediate
                        if (engine.needsCloudBackup(immediate, textSnapshot)) {
                            isAiAnalyzing = true
                            coroutineScope.launch {
                                val backedUp = withContext(Dispatchers.IO) {
                                    engine.analyzeWithCloudFallback(textSnapshot, activeVisa, visaBoost)
                                }
                                if (inputText == textSnapshot) {
                                    analysisResult = backedUp
                                }
                                isAiAnalyzing = false
                            }
                        }
                    },
                    onAnalyzeAi = runAiAnalysis,
                    isAiAnalyzing = isAiAnalyzing,
                    onClear = {
                        inputText = ""
                        analysisResult = null
                    },
                    onOpenVisaSelector = { showVisaDialog = true },
                    onSelectVisa = updateActiveVisa,
                    onDialNumber = openDialer,
                    onOpenUrl = openUrl,
                    engine = engine
                )

                MainTab.TOOLS -> ToolsScreen(
                    isKorean = isKorean,
                    activeVisa = activeVisa,
                    currentSubView = toolSubView,
                    onSubViewChange = { newSub ->
                        if (newSub == ToolSubView.GRID) {
                            if (backStack.lastOrNull()?.let { it.tab == MainTab.TOOLS && it.toolSubView == ToolSubView.GRID } == true) {
                                navigateBack()
                            } else {
                                navigateTo(MainTab.TOOLS, newToolSubView = ToolSubView.GRID)
                            }
                        } else {
                            navigateTo(MainTab.TOOLS, newToolSubView = newSub)
                        }
                    },
                    verificationSummary = verificationSummary,
                    onRerunVerification = {
                        verificationSummary = ScamEngineVerifier.runAllTests(engine)
                    },
                    onNavigateToScan = { subIdx, sample ->
                        if (!sample.isNullOrBlank()) {
                            inputText = sample
                            analysisResult = engine.analyze(
                                sample,
                                activeVisa,
                                VisaProfileManager.isVisaBoostEnabled(context)
                            )
                        }
                        navigateTo(MainTab.SCAN, newScanSubTab = subIdx)
                    },
                    onOpenAiScan = openAiScan,
                    onOpenVisaSelector = { showVisaDialog = true },
                    onSelectAlert = { selectedAlert = it },
                    onDialNumber = openDialer
                )

                MainTab.SETTINGS -> SettingsScreen(
                    isKorean = isKorean,
                    onToggleLanguage = {
                        val next = !isKorean
                        isKorean = next
                        VisaProfileManager.setKoreanLanguage(context, next)
                    },
                    activeVisa = activeVisa,
                    onOpenVisaSelector = { showVisaDialog = true },
                    isShieldActive = isShieldActive,
                    hasPostNotificationPermission = hasPostNotificationPermission,
                    onOpenAiScan = openAiScan,
                    onRequestPostNotification = {
                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                            postNotificationLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                        }
                    },
                    onOpenSosGuide = {
                        navigateTo(MainTab.TOOLS, newToolSubView = ToolSubView.SOS_GUIDE)
                    },
                    onOpenScanHistory = {
                        navigateTo(MainTab.TOOLS, newToolSubView = ToolSubView.SCAN_HISTORY)
                    },
                    settingsVersion = settingsRefreshKey,
                    onSettingsRestored = refreshRestoredSettings
                )
            }
        }
    }
}

@Composable
private fun BridgeGuardBottomBar(
    isKorean: Boolean,
    currentTab: MainTab,
    onSelectTab: (MainTab) -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(BgColors.NavBg)
    ) {
        Divider(color = Color.White.copy(alpha = 0.06f))
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 6.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.SpaceAround,
            verticalAlignment = Alignment.CenterVertically
        ) {
            MainTab.values().forEach { tab ->
                val selected = tab == currentTab
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(14.dp))
                        .clickable { onSelectTab(tab) }
                        .padding(vertical = 4.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(16.dp))
                            .background(if (selected) BgColors.Purple.copy(alpha = 0.22f) else Color.Transparent)
                            .padding(horizontal = 14.dp, vertical = 4.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = tab.icon,
                            contentDescription = tab.titleEn,
                            tint = if (selected) Color(0xFFA78BFA) else BgColors.TextMuted,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                    Spacer(modifier = Modifier.height(3.dp))
                    Text(
                        text = if (isKorean) tab.titleKo else tab.titleEn,
                        fontSize = 11.sp,
                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                        color = if (selected) Color(0xFFA78BFA) else BgColors.TextMuted,
                        maxLines = 1
                    )
                }
            }
        }
    }
}
