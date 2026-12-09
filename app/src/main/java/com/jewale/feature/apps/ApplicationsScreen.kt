package com.jewale.feature.apps

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.jewale.core.components.JewaleFilterChip
import com.jewale.core.components.JewaleSearchBar
import com.jewale.core.components.RiskBadge
import com.jewale.core.model.AppSecurityInfo
import com.jewale.core.model.RiskLevel
import com.jewale.core.theme.*

@Composable
fun ApplicationsScreen(
    apps: List<AppSecurityInfo>,
    onAppClick: (AppSecurityInfo) -> Unit,
    onBackClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    var searchQuery by remember { mutableStateOf("") }
    var selectedFilter by remember { mutableStateOf("All") }
    var selectedApp by remember { mutableStateOf<AppSecurityInfo?>(null) }
    val context = androidx.compose.ui.platform.LocalContext.current

    val filteredApps = remember(apps, searchQuery, selectedFilter) {
        apps.filter { app ->
            val matchesQuery = app.appName.contains(searchQuery, ignoreCase = true) ||
                    app.packageName.contains(searchQuery, ignoreCase = true)
            val matchesFilter = when (selectedFilter) {
                "System" -> app.isSystemApp
                "User" -> !app.isSystemApp
                "Risky" -> app.riskLevel == RiskLevel.HIGH || app.riskLevel == RiskLevel.CRITICAL || app.riskLevel == RiskLevel.MEDIUM
                else -> true
            }
            matchesQuery && matchesFilter
        }
    }

    Scaffold(
        topBar = {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(
                    onClick = onBackClick,
                    modifier = Modifier
                        .size(38.dp)
                        .clip(CircleShape)
                        .background(JewaleCardBackground)
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = "Back",
                        tint = JewaleTextPrimary,
                        modifier = Modifier.size(20.dp)
                    )
                }
                Spacer(modifier = Modifier.width(12.dp))
                Text(
                    text = "Applications (${filteredApps.size})",
                    color = JewaleTextPrimary,
                    fontSize = 18.sp,
                    fontWeight = FontWeight.SemiBold
                )
            }
        },
        containerColor = JewaleNavyBackground
    ) { paddingValues ->
        LazyColumn(
            modifier = modifier
                .fillMaxSize()
                .padding(paddingValues)
                .padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Search Bar
            item {
                JewaleSearchBar(
                    query = searchQuery,
                    onQueryChange = { searchQuery = it },
                    placeholder = "Search installed apps..."
                )
            }

            // Filter Chips: All, System, User, Risky
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    listOf("All", "System", "User", "Risky").forEach { filter ->
                        JewaleFilterChip(
                            text = filter,
                            isSelected = (selectedFilter == filter),
                            onClick = { selectedFilter = filter }
                        )
                    }
                }
            }

            // Apps List or Empty State
            if (filteredApps.isEmpty()) {
                item {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 40.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "No applications match your criteria",
                            color = JewaleTextSecondary,
                            fontSize = 14.sp
                        )
                    }
                }
            } else {
                items(filteredApps) { app ->
                    AppRowItem(
                        app = app,
                        onClick = {
                            selectedApp = app
                            onAppClick(app)
                        }
                    )
                }
            }

            item {
                Spacer(modifier = Modifier.height(16.dp))
            }
        }
    }

    // App Detail Dialog
    if (selectedApp != null) {
        val app = selectedApp!!
        AlertDialog(
            onDismissRequest = { selectedApp = null },
            containerColor = JewaleCardBackground,
            title = {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Default.Security,
                        contentDescription = null,
                        tint = JewaleCyan,
                        modifier = Modifier.size(24.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = app.appName,
                        color = JewaleTextPrimary,
                        fontWeight = FontWeight.Bold,
                        fontSize = 17.sp
                    )
                }
            },
            text = {
                Column(
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = app.packageName,
                        color = JewaleTextSecondary,
                        fontSize = 12.sp
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = "Version: ${app.versionName} (${app.versionCode})",
                            color = JewaleTextSecondary,
                            fontSize = 12.sp
                        )
                        Text(
                            text = "Target SDK: ${app.targetSdk}",
                            color = JewaleCyan,
                            fontSize = 12.sp
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = if (app.isSystemApp) "System App" else "User Installed",
                            color = if (app.isSystemApp) JewaleTextSecondary else JewaleSuccess,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Medium
                        )
                        RiskBadge(level = app.riskLevel)
                    }

                    HorizontalDivider(color = JewaleCardBorder)

                    Text(
                        text = "Permissions: ${app.grantedPermissions.size} granted / ${app.requestedPermissions.size} requested",
                        color = JewaleTextPrimary,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold
                    )

                    if (app.sensitivePermissions.isNotEmpty()) {
                        Text(
                            text = "Sensitive Permissions (${app.sensitivePermissions.size}):",
                            color = JewaleWarning,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = app.sensitivePermissions.joinToString(", ") { it.substringAfterLast(".") },
                            color = JewaleTextSecondary,
                            fontSize = 11.sp,
                            lineHeight = 15.sp
                        )
                    }

                    if (app.riskExplanations.isNotEmpty()) {
                        Text(
                            text = "Risk Analysis:",
                            color = JewaleTextPrimary,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold
                        )
                        app.riskExplanations.forEach { exp ->
                            Text(
                                text = "• $exp",
                                color = JewaleTextSecondary,
                                fontSize = 11.sp
                            )
                        }
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        val intent = android.content.Intent(android.provider.Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
                            data = android.net.Uri.fromParts("package", app.packageName, null)
                        }
                        context.startActivity(intent)
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = JewaleCyan)
                ) {
                    Text("App Info Settings", color = JewaleNavyBackground, fontSize = 12.sp)
                }
            },
            dismissButton = {
                TextButton(onClick = { selectedApp = null }) {
                    Text("Close", color = JewaleTextSecondary, fontSize = 12.sp)
                }
            }
        )
    }
}

@Composable
fun AppRowItem(
    app: AppSecurityInfo,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(JewaleCardBackground)
            .border(1.dp, JewaleCardBorder, RoundedCornerShape(14.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 12.dp)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.fillMaxWidth()
        ) {
            // Colored App Avatar
            Box(
                modifier = Modifier
                    .size(42.dp)
                    .clip(CircleShape)
                    .background(JewaleNavySecondary),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = when {
                        app.appName.contains("Chrome", ignoreCase = true) -> Icons.Default.Public
                        app.appName.contains("Telegram", ignoreCase = true) -> Icons.Default.Send
                        app.appName.contains("YouTube", ignoreCase = true) -> Icons.Default.PlayCircle
                        app.appName.contains("Maps", ignoreCase = true) -> Icons.Default.Map
                        else -> Icons.Default.Android
                    },
                    contentDescription = null,
                    tint = JewaleCyan,
                    modifier = Modifier.size(22.dp)
                )
            }

            Spacer(modifier = Modifier.width(12.dp))

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = app.appName,
                    color = JewaleTextPrimary,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.SemiBold
                )
                Text(
                    text = app.packageName,
                    color = JewaleTextSecondary,
                    fontSize = 11.sp
                )
            }

            // Status Indicator (Safe, Warning, Threat)
            val (icon, tint) = when (app.riskLevel) {
                RiskLevel.SAFE -> Pair(Icons.Default.CheckCircle, JewaleSuccess)
                RiskLevel.LOW -> Pair(Icons.Default.CheckCircle, JewaleCyan)
                RiskLevel.MEDIUM -> Pair(Icons.Default.Warning, JewaleWarning)
                RiskLevel.HIGH, RiskLevel.CRITICAL -> Pair(Icons.Default.Error, JewaleDanger)
            }

            Icon(
                imageVector = icon,
                contentDescription = app.riskLevel.name,
                tint = tint,
                modifier = Modifier.size(20.dp)
            )
        }
    }
}
