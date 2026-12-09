package com.jewale

import android.Manifest
import android.app.Activity
import android.content.Intent
import android.net.Uri
import android.net.VpnService
import android.os.Bundle
import android.provider.OpenableColumns
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.jewale.core.components.JewaleBottomNavigation
import com.jewale.core.components.NavigationTab
import com.jewale.core.model.*
import com.jewale.core.theme.*
import com.jewale.data.repository.*
import com.jewale.detection.engine.JewaleInsightsEngine
import com.jewale.feature.activity.ActivityScreen
import com.jewale.feature.apps.ApplicationsScreen
import com.jewale.feature.device.DeviceIntelligenceScreen
import com.jewale.feature.home.DashboardScreen
import com.jewale.feature.insights.InsightsScreen
import com.jewale.feature.location.LocationScreen
import com.jewale.feature.manage.ManageScreen
import com.jewale.feature.network.NetworkScreen
import com.jewale.feature.phone.PhoneIntelligenceScreen
import com.jewale.feature.scanner.ScannerScreen
import com.jewale.feature.settings.SettingsScreen
import com.jewale.feature.threats.ThreatsScreen
import com.jewale.monitoring.vpn.JewaleVpnService
import com.jewale.scanner.FileScanner
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {

    private lateinit var appRepo: AppRepository
    private lateinit var networkRepo: NetworkRepository
    private lateinit var threatRepo: ThreatRepository
    private lateinit var callerRepo: CallerRepository
    private lateinit var locationRepo: LocationRepository
    private lateinit var settingsRepo: SettingsRepository
    private lateinit var usageRepo: UsageStatsRepository
    private lateinit var storageRepo: StorageAndFileManagerRepository
    private lateinit var insightsEngine: JewaleInsightsEngine
    private lateinit var fileScanner: FileScanner

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        appRepo = AppRepository(this)
        networkRepo = NetworkRepository(this)
        threatRepo = ThreatRepository(this)
        callerRepo = CallerRepository(this)
        locationRepo = LocationRepository(this)
        settingsRepo = SettingsRepository(this)
        usageRepo = UsageStatsRepository(this)
        storageRepo = StorageAndFileManagerRepository(this)
        insightsEngine = JewaleInsightsEngine(this, appRepo, usageRepo, callerRepo, storageRepo)
        fileScanner = FileScanner(this)

        setContent {
            val darkTheme by settingsRepo.darkThemeFlow.collectAsState(initial = true)
            val language by settingsRepo.languageFlow.collectAsState(initial = "English")
            val vpnSetting by settingsRepo.vpnMonitoringFlow.collectAsState(initial = true)
            val threatSetting by settingsRepo.threatIntelFlow.collectAsState(initial = true)
            val callSetting by settingsRepo.callProtectionFlow.collectAsState(initial = true)

            JewaleTheme(darkTheme = darkTheme) {
                MainContent(
                    appRepo = appRepo,
                    networkRepo = networkRepo,
                    threatRepo = threatRepo,
                    callerRepo = callerRepo,
                    locationRepo = locationRepo,
                    settingsRepo = settingsRepo,
                    usageRepo = usageRepo,
                    storageRepo = storageRepo,
                    insightsEngine = insightsEngine,
                    fileScanner = fileScanner,
                    darkTheme = darkTheme,
                    language = language,
                    vpnSetting = vpnSetting,
                    threatSetting = threatSetting,
                    callSetting = callSetting
                )
            }
        }
    }
}

@Composable
fun MainContent(
    appRepo: AppRepository,
    networkRepo: NetworkRepository,
    threatRepo: ThreatRepository,
    callerRepo: CallerRepository,
    locationRepo: LocationRepository,
    settingsRepo: SettingsRepository,
    usageRepo: UsageStatsRepository,
    storageRepo: StorageAndFileManagerRepository,
    insightsEngine: JewaleInsightsEngine,
    fileScanner: FileScanner,
    darkTheme: Boolean,
    language: String,
    vpnSetting: Boolean,
    threatSetting: Boolean,
    callSetting: Boolean
) {
    val coroutineScope = rememberCoroutineScope()
    val drawerState = rememberDrawerState(initialValue = DrawerValue.Closed)

    var currentScreen by remember { mutableStateOf("HOME") }
    var bottomTab by remember { mutableStateOf(NavigationTab.HOME) }

    // Real Repositories state (no mock data)
    val status by appRepo.getDeviceSecurityStatusFlow().collectAsState(initial = DeviceSecurityStatus())
    val isVpnActive by JewaleVpnService.isMonitoring.collectAsState()
    val connections by networkRepo.getRecentConnectionsFlow(50).collectAsState(initial = emptyList())
    val uploadBytes by networkRepo.getTotalUploadFlow().collectAsState(initial = 0L)
    val downloadBytes by networkRepo.getTotalDownloadFlow().collectAsState(initial = 0L)
    val threats by threatRepo.getAllThreatsFlow().collectAsState(initial = emptyList())
    val callers by callerRepo.getCallersFlow().collectAsState(initial = emptyList())
    val locationSessions by locationRepo.sharingSessions.collectAsState()

    var installedApps by remember { mutableStateOf<List<AppSecurityInfo>>(emptyList()) }
    var usageSummary by remember { mutableStateOf(DailyUsageSummary()) }
    var hasUsagePermission by remember { mutableStateOf(false) }
    var callSummary by remember { mutableStateOf(CallMetricSummary()) }
    var storageOverview by remember { mutableStateOf(StorageOverview()) }
    var duplicateFiles by remember { mutableStateOf<List<DuplicateFileGroup>>(emptyList()) }
    var largeFiles by remember { mutableStateOf<List<FileItem>>(emptyList()) }
    var duplicateContacts by remember { mutableStateOf<List<DuplicateContactGroup>>(emptyList()) }
    var insights by remember { mutableStateOf<List<PhoneInsight>>(emptyList()) }

    val refreshMetrics: () -> Unit = {
        coroutineScope.launch(kotlinx.coroutines.Dispatchers.IO) {
            val hasPerm = usageRepo.hasUsagePermission()
            val uSum = usageRepo.getDailyUsageSummary()
            val cSum = callerRepo.getCallMetricSummary()
            val sOver = storageRepo.getStorageOverview()
            val dFiles = storageRepo.findDuplicateFiles()
            val lFiles = storageRepo.getLargeFiles()
            val dContacts = callerRepo.getDuplicateContacts()
            val genInsights = insightsEngine.generateInsights()

            hasUsagePermission = hasPerm
            usageSummary = uSum
            callSummary = cSum
            storageOverview = sOver
            duplicateFiles = dFiles
            largeFiles = lFiles
            duplicateContacts = dContacts
            insights = genInsights
        }
    }

    LaunchedEffect(Unit) {
        kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
            val apps = appRepo.getInstalledApplications()
            threatRepo.scanInstalledAppsForThreats(apps)
            installedApps = apps
        }
        refreshMetrics()
    }

    // Scanner state
    var isScanning by remember { mutableStateOf(false) }
    var scanProgress by remember { mutableFloatStateOf(0f) }
    var scanStatusText by remember { mutableStateOf("Scanner ready. Select an APK or deep scan installed apps.") }
    var scanResults by remember { mutableStateOf<List<ScanResult>>(emptyList()) }

    val context = androidx.compose.ui.platform.LocalContext.current

    // VPN launcher
    val vpnLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult()
    ) { result ->
        if (result.resultCode == Activity.RESULT_OK) {
            JewaleVpnService.start(context)
        } else {
            Toast.makeText(context, "VPN Permission was denied", Toast.LENGTH_SHORT).show()
        }
    }

    val toggleVpn = {
        if (isVpnActive) {
            JewaleVpnService.stop(context)
        } else {
            val vpnIntent = VpnService.prepare(context)
            if (vpnIntent != null) {
                vpnLauncher.launch(vpnIntent)
            } else {
                JewaleVpnService.start(context)
            }
        }
    }

    // Call log permission launcher
    val callLogPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) { perms ->
        if (perms[Manifest.permission.READ_CALL_LOG] == true) {
            coroutineScope.launch {
                val synced = callerRepo.syncDeviceCallLogs()
                Toast.makeText(context, "Synchronized $synced call records from device", Toast.LENGTH_SHORT).show()
                refreshMetrics()
            }
        } else {
            Toast.makeText(context, "Call Log permission is required to analyze incoming calls", Toast.LENGTH_SHORT).show()
        }
    }

    // Location permission launcher
    val locationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) { perms ->
        if (perms[Manifest.permission.ACCESS_FINE_LOCATION] == true || perms[Manifest.permission.ACCESS_COARSE_LOCATION] == true) {
            Toast.makeText(context, "Location permission granted", Toast.LENGTH_SHORT).show()
        }
    }

    ModalNavigationDrawer(
        drawerState = drawerState,
        drawerContent = {
            ModalDrawerSheet(
                drawerContainerColor = JewaleNavySecondary,
                drawerContentColor = JewaleTextPrimary,
                modifier = Modifier.width(300.dp)
            ) {
                Spacer(modifier = Modifier.height(20.dp))
                // Drawer Header
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(46.dp)
                            .clip(CircleShape)
                            .background(JewaleCardBackground)
                            .border(1.5.dp, JewaleCyan, CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.Shield,
                            contentDescription = null,
                            tint = JewaleCyan,
                            modifier = Modifier.size(24.dp)
                        )
                    }
                    Spacer(modifier = Modifier.width(12.dp))
                    Column {
                        Text(
                            text = "ጀዋሌ Jewale",
                            color = JewaleTextPrimary,
                            fontSize = 17.sp,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "የስልክዎ ደህንነት በጀዋሌ!",
                            color = JewaleSuccess,
                            fontSize = 12.sp
                        )
                    }
                }

                HorizontalDivider(color = JewaleCardBorder, modifier = Modifier.padding(vertical = 12.dp))

                DrawerMenuItem(Icons.Default.Home, "Dashboard", currentScreen == "HOME") {
                    currentScreen = "HOME"
                    bottomTab = NavigationTab.HOME
                    coroutineScope.launch { drawerState.close() }
                }
                DrawerMenuItem(Icons.Default.GridView, "Applications", currentScreen == "APPS") {
                    currentScreen = "APPS"
                    bottomTab = NavigationTab.APPS
                    coroutineScope.launch { drawerState.close() }
                }
                DrawerMenuItem(Icons.Default.Timeline, "Phone Activity", currentScreen == "ACTIVITY") {
                    currentScreen = "ACTIVITY"
                    bottomTab = NavigationTab.ACTIVITY
                    coroutineScope.launch { drawerState.close() }
                }
                DrawerMenuItem(Icons.Default.Build, "Phone Management", currentScreen == "MANAGE") {
                    currentScreen = "MANAGE"
                    bottomTab = NavigationTab.MANAGE
                    coroutineScope.launch { drawerState.close() }
                }
                DrawerMenuItem(Icons.Default.Lightbulb, "Smart Insights", currentScreen == "INSIGHTS") {
                    currentScreen = "INSIGHTS"
                    bottomTab = NavigationTab.INSIGHTS
                    coroutineScope.launch { drawerState.close() }
                }
                DrawerMenuItem(Icons.Default.Language, "Network & VPN", currentScreen == "NETWORK") {
                    currentScreen = "NETWORK"
                    coroutineScope.launch { drawerState.close() }
                }
                DrawerMenuItem(Icons.Default.Phone, "Caller Intelligence", currentScreen == "PHONE") {
                    currentScreen = "PHONE"
                    coroutineScope.launch { drawerState.close() }
                }
                DrawerMenuItem(Icons.Default.Shield, "Threats & Alerts", currentScreen == "THREATS") {
                    currentScreen = "THREATS"
                    coroutineScope.launch { drawerState.close() }
                }
                DrawerMenuItem(Icons.Default.Search, "Security Scanner", currentScreen == "SCANNER") {
                    currentScreen = "SCANNER"
                    coroutineScope.launch { drawerState.close() }
                }
                DrawerMenuItem(Icons.Default.ShareLocation, "Location Sharing", currentScreen == "LOCATION") {
                    currentScreen = "LOCATION"
                    coroutineScope.launch { drawerState.close() }
                }
                DrawerMenuItem(Icons.Default.PhoneAndroid, "Device Intelligence", currentScreen == "DEVICE") {
                    currentScreen = "DEVICE"
                    coroutineScope.launch { drawerState.close() }
                }
                DrawerMenuItem(Icons.Default.Settings, "Settings", currentScreen == "SETTINGS") {
                    currentScreen = "SETTINGS"
                    coroutineScope.launch { drawerState.close() }
                }
            }
        }
    ) {
        Scaffold(
            bottomBar = {
                JewaleBottomNavigation(
                    selectedTab = bottomTab,
                    onTabSelected = { tab ->
                        bottomTab = tab
                        currentScreen = when (tab) {
                            NavigationTab.HOME -> "HOME"
                            NavigationTab.APPS -> "APPS"
                            NavigationTab.ACTIVITY -> "ACTIVITY"
                            NavigationTab.MANAGE -> "MANAGE"
                            NavigationTab.INSIGHTS -> "INSIGHTS"
                        }
                    }
                )
            },
            containerColor = JewaleNavyBackground
        ) { paddingValues ->
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(paddingValues)
            ) {
                when (currentScreen) {
                    "HOME" -> {
                        DashboardScreen(
                            status = status.copy(totalApps = installedApps.size),
                            recentThreats = threats.take(5),
                            isVpnMonitoring = isVpnActive,
                            topInsight = insights.firstOrNull(),
                            todayScreenTimeSec = usageSummary.totalDurationSec,
                            storageOverview = storageOverview,
                            onToggleVpn = toggleVpn,
                            onMenuClick = { coroutineScope.launch { drawerState.open() } },
                            onNavigateToApps = { currentScreen = "APPS"; bottomTab = NavigationTab.APPS },
                            onNavigateToActivity = { currentScreen = "ACTIVITY"; bottomTab = NavigationTab.ACTIVITY },
                            onNavigateToManage = { currentScreen = "MANAGE"; bottomTab = NavigationTab.MANAGE },
                            onNavigateToInsights = { currentScreen = "INSIGHTS"; bottomTab = NavigationTab.INSIGHTS },
                            onNavigateToNetwork = { currentScreen = "NETWORK" },
                            onNavigateToThreats = { currentScreen = "THREATS" },
                            onNavigateToPhone = { currentScreen = "PHONE" },
                            onNavigateToDevice = { currentScreen = "DEVICE" },
                            onNavigateToSettings = { currentScreen = "SETTINGS" }
                        )
                    }
                    "APPS" -> {
                        ApplicationsScreen(
                            apps = installedApps,
                            onAppClick = {},
                            onBackClick = { currentScreen = "HOME"; bottomTab = NavigationTab.HOME }
                        )
                    }
                    "ACTIVITY" -> {
                        ActivityScreen(
                            usageSummary = usageSummary,
                            hasUsagePermission = hasUsagePermission,
                            onGrantUsagePermission = {
                                usageRepo.openUsageAccessSettings()
                            },
                            callSummary = callSummary,
                            uploadBytes = uploadBytes,
                            downloadBytes = downloadBytes,
                            activeConnectionsCount = connections.size,
                            isVpnActive = isVpnActive,
                            status = status,
                            onBackClick = { currentScreen = "HOME"; bottomTab = NavigationTab.HOME }
                        )
                    }
                    "MANAGE" -> {
                        ManageScreen(
                            storageOverview = storageOverview,
                            duplicateFiles = duplicateFiles,
                            largeFiles = largeFiles,
                            duplicateContacts = duplicateContacts,
                            callSummary = callSummary,
                            onDeleteFile = { file ->
                                coroutineScope.launch {
                                    val deleted = storageRepo.deleteFileItem(file)
                                    if (deleted) {
                                        Toast.makeText(context, "Deleted ${file.name}", Toast.LENGTH_SHORT).show()
                                        refreshMetrics()
                                    } else {
                                        Toast.makeText(context, "Could not delete file", Toast.LENGTH_SHORT).show()
                                    }
                                }
                            },
                            onDeleteDuplicateContact = { contact ->
                                coroutineScope.launch {
                                    val deleted = callerRepo.deleteContact(contact.id)
                                    if (deleted) {
                                        Toast.makeText(context, "Removed duplicate for ${contact.name}", Toast.LENGTH_SHORT).show()
                                        refreshMetrics()
                                    } else {
                                        Toast.makeText(context, "Failed to delete contact (Write permission required)", Toast.LENGTH_SHORT).show()
                                    }
                                }
                            },
                            onBackClick = { currentScreen = "HOME"; bottomTab = NavigationTab.HOME }
                        )
                    }
                    "INSIGHTS" -> {
                        InsightsScreen(
                            insights = insights,
                            onInsightAction = { insight ->
                                when (insight.category) {
                                    InsightCategory.USAGE -> {
                                        currentScreen = "ACTIVITY"
                                        bottomTab = NavigationTab.ACTIVITY
                                    }
                                    InsightCategory.STORAGE -> {
                                        currentScreen = "MANAGE"
                                        bottomTab = NavigationTab.MANAGE
                                    }
                                    InsightCategory.PRIVACY -> {
                                        if (insight.id == "duplicate_contacts_detected") {
                                            currentScreen = "MANAGE"
                                            bottomTab = NavigationTab.MANAGE
                                        } else {
                                            currentScreen = "APPS"
                                            bottomTab = NavigationTab.APPS
                                        }
                                    }
                                    InsightCategory.CALLS -> {
                                        currentScreen = "ACTIVITY"
                                        bottomTab = NavigationTab.ACTIVITY
                                    }
                                    InsightCategory.SECURITY -> {
                                        currentScreen = "APPS"
                                        bottomTab = NavigationTab.APPS
                                    }
                                    InsightCategory.BATTERY -> {
                                        currentScreen = "DEVICE"
                                    }
                                }
                            },
                            onBackClick = { currentScreen = "HOME"; bottomTab = NavigationTab.HOME }
                        )
                    }
                    "NETWORK" -> {
                        NetworkScreen(
                            connections = connections,
                            uploadBytes = uploadBytes,
                            downloadBytes = downloadBytes,
                            onBackClick = { currentScreen = "HOME"; bottomTab = NavigationTab.HOME }
                        )
                    }
                    "PHONE" -> {
                        PhoneIntelligenceScreen(
                            callers = callers,
                            onBlockCaller = { id -> coroutineScope.launch { callerRepo.updateCallerStatus(id, CallerStatus.BLOCKED) } },
                            onReportCaller = { id -> coroutineScope.launch { callerRepo.updateCallerStatus(id, CallerStatus.REPORTED) } },
                            onAllowCaller = { id -> coroutineScope.launch { callerRepo.updateCallerStatus(id, CallerStatus.ALLOWED) } },
                            onSyncCallLogs = {
                                callLogPermissionLauncher.launch(
                                    arrayOf(Manifest.permission.READ_CALL_LOG, Manifest.permission.READ_CONTACTS)
                                )
                            },
                            onSearchNumber = { num ->
                                coroutineScope.launch {
                                    callerRepo.lookupNumber(num)
                                }
                            },
                            onBackClick = { currentScreen = "HOME"; bottomTab = NavigationTab.HOME }
                        )
                    }
                    "THREATS" -> {
                        ThreatsScreen(
                            threats = threats,
                            onUpdateStatus = { id, s -> coroutineScope.launch { threatRepo.updateThreatStatus(id, s) } },
                            onBackClick = { currentScreen = "HOME"; bottomTab = NavigationTab.HOME }
                        )
                    }
                    "SCANNER" -> {
                        ScannerScreen(
                            scanResults = scanResults,
                            isScanning = isScanning,
                            progress = scanProgress,
                            statusText = scanStatusText,
                            onStartScan = { uri ->
                                coroutineScope.launch {
                                    isScanning = true
                                    scanProgress = 0.25f
                                    scanStatusText = "Computing SHA-256 digest..."
                                    var fileName = "file.apk"
                                    context.contentResolver.query(uri, null, null, null, null)?.use { cursor ->
                                        val nameIndex = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                                        if (cursor.moveToFirst() && nameIndex >= 0) {
                                            fileName = cursor.getString(nameIndex)
                                        }
                                    }
                                    scanProgress = 0.65f
                                    scanStatusText = "Analyzing APK manifest & permissions..."
                                    val result = fileScanner.scanUri(uri, fileName)
                                    scanResults = listOf(result) + scanResults
                                    scanProgress = 1.0f
                                    scanStatusText = "Scan Complete: ${result.status.name} (${result.indicators.size} findings)"
                                    isScanning = false
                                }
                            },
                            onScanInstalledApps = {
                                coroutineScope.launch {
                                    isScanning = true
                                    scanProgress = 0.15f
                                    scanStatusText = "Auditing ${installedApps.size} installed apps..."
                                    val newThreats = threatRepo.scanInstalledAppsForThreats(installedApps)
                                    scanProgress = 0.75f
                                    scanStatusText = "Checking offline threat signatures..."
                                    delay(400)
                                    scanProgress = 1.0f
                                    scanStatusText = if (newThreats > 0) {
                                        "Audit complete: $newThreats high-risk apps identified."
                                    } else {
                                        "Audit complete: All ${installedApps.size} applications verified clean."
                                    }
                                    isScanning = false
                                }
                            },
                            onCancelScan = {
                                isScanning = false
                                scanStatusText = "Scan Cancelled"
                            },
                            onBackClick = { currentScreen = "HOME"; bottomTab = NavigationTab.HOME }
                        )
                    }
                    "LOCATION" -> {
                        val loc = locationRepo.getDeviceLocation()
                        LocationScreen(
                            deviceLat = loc?.latitude ?: 0.0,
                            deviceLng = loc?.longitude ?: 0.0,
                            accuracy = loc?.accuracy ?: 0f,
                            sessions = locationSessions,
                            onStartSharing = { name, hours ->
                                if (locationRepo.hasLocationPermission()) {
                                    locationRepo.startSharing(name, hours)
                                } else {
                                    locationPermissionLauncher.launch(
                                        arrayOf(
                                            Manifest.permission.ACCESS_FINE_LOCATION,
                                            Manifest.permission.ACCESS_COARSE_LOCATION
                                        )
                                    )
                                }
                            },
                            onStopSharing = { id -> locationRepo.stopSharing(id) },
                            onBackClick = { currentScreen = "HOME"; bottomTab = NavigationTab.HOME }
                        )
                    }
                    "DEVICE" -> {
                        DeviceIntelligenceScreen(
                            status = status,
                            onBackClick = { currentScreen = "HOME"; bottomTab = NavigationTab.HOME }
                        )
                    }
                    "SETTINGS" -> {
                        SettingsScreen(
                            vpnMonitoring = vpnSetting,
                            onToggleVpnMonitoring = { coroutineScope.launch { settingsRepo.setVpnMonitoring(it) } },
                            threatIntelligence = threatSetting,
                            onToggleThreatIntel = { coroutineScope.launch { settingsRepo.setThreatIntel(it) } },
                            callProtection = callSetting,
                            onToggleCallProtection = { coroutineScope.launch { settingsRepo.setCallProtection(it) } },
                            darkTheme = darkTheme,
                            onToggleDarkTheme = { coroutineScope.launch { settingsRepo.setDarkTheme(it) } },
                            language = language,
                            onSelectLanguage = { coroutineScope.launch { settingsRepo.setLanguage(it) } },
                            onBackClick = { currentScreen = "HOME"; bottomTab = NavigationTab.HOME }
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun DrawerMenuItem(
    icon: ImageVector,
    label: String,
    isSelected: Boolean,
    onClick: () -> Unit
) {
    val bgColor = if (isSelected) JewalePrimaryBlue.copy(alpha = 0.2f) else Color.Transparent
    val contentColor = if (isSelected) JewaleCyan else JewaleTextPrimary

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp, vertical = 4.dp)
            .clip(RoundedCornerShape(12.dp))
            .background(bgColor)
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = icon,
            contentDescription = label,
            tint = contentColor,
            modifier = Modifier.size(20.dp)
        )
        Spacer(modifier = Modifier.width(14.dp))
        Text(
            text = label,
            color = contentColor,
            fontSize = 14.sp,
            fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Normal
        )
    }
}
