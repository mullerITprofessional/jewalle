package com.jewale.feature.activity

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.jewale.core.components.JewaleCard
import com.jewale.core.components.SectionHeader
import com.jewale.core.model.AppUsageInfo
import com.jewale.core.model.CallMetricSummary
import com.jewale.core.model.DailyUsageSummary
import com.jewale.core.model.DeviceSecurityStatus
import com.jewale.core.theme.*

@Composable
fun ActivityScreen(
    usageSummary: DailyUsageSummary,
    hasUsagePermission: Boolean,
    onGrantUsagePermission: () -> Unit,
    callSummary: CallMetricSummary,
    uploadBytes: Long,
    downloadBytes: Long,
    activeConnectionsCount: Int,
    isVpnActive: Boolean,
    status: DeviceSecurityStatus,
    onBackClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    var selectedSection by remember { mutableStateOf(0) } // 0: Screen Time, 1: Calls, 2: Network & RAM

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
                        .size(40.dp)
                        .clip(CircleShape)
                        .background(JewaleCardBackground)
                ) {
                    Icon(
                        imageVector = Icons.Default.ArrowBack,
                        contentDescription = "Back",
                        tint = JewaleTextPrimary
                    )
                }
                Spacer(modifier = Modifier.width(12.dp))
                Column {
                    Text(
                        text = "Phone Activity",
                        color = JewaleTextPrimary,
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "Screen time, calls & bandwidth telemetry",
                        color = JewaleTextSecondary,
                        fontSize = 12.sp
                    )
                }
            }
        },
        containerColor = JewaleNavyBackground
    ) { paddingValues ->
        LazyColumn(
            modifier = modifier
                .fillMaxSize()
                .padding(paddingValues)
                .padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Segmented Filter Tabs
            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(JewaleNavySecondary)
                        .padding(4.dp),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    val tabs = listOf("Screen Time", "Calls", "Network & RAM")
                    tabs.forEachIndexed { index, title ->
                        val isSelected = selectedSection == index
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(8.dp))
                                .background(if (isSelected) JewaleCyan.copy(alpha = 0.2f) else Color.Transparent)
                                .clickable { selectedSection = index }
                                .padding(vertical = 8.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = title,
                                color = if (isSelected) JewaleCyan else JewaleTextSecondary,
                                fontSize = 12.sp,
                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal
                            )
                        }
                    }
                }
            }

            // Usage Permission Notice if missing
            if (!hasUsagePermission && selectedSection == 0) {
                item {
                    JewaleCard(modifier = Modifier.fillMaxWidth()) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Default.Info,
                                contentDescription = null,
                                tint = JewaleWarning,
                                modifier = Modifier.size(28.dp)
                            )
                            Spacer(modifier = Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Usage Access Required",
                                    color = JewaleTextPrimary,
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.SemiBold
                                )
                                Text(
                                    text = "Android requires explicit permission to measure daily screen time and per-app usage.",
                                    color = JewaleTextSecondary,
                                    fontSize = 12.sp
                                )
                            }
                        }
                        Spacer(modifier = Modifier.height(10.dp))
                        Button(
                            onClick = onGrantUsagePermission,
                            colors = ButtonDefaults.buttonColors(containerColor = JewaleCyan),
                            shape = RoundedCornerShape(8.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text("Grant Usage Access", color = JewaleNavyBackground, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }

            when (selectedSection) {
                0 -> {
                    // SCREEN TIME & USAGE
                    item {
                        val hours = usageSummary.totalDurationSec / 3600
                        val mins = (usageSummary.totalDurationSec % 3600) / 60
                        val targetMins = usageSummary.dailyTargetMinutes
                        val progress = if (targetMins > 0) {
                            ((usageSummary.totalDurationSec / 60).toFloat() / targetMins).coerceIn(0f, 1f)
                        } else 0f
                        val isOver = (usageSummary.totalDurationSec / 60) > targetMins

                        JewaleCard(modifier = Modifier.fillMaxWidth()) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column {
                                    Text(
                                        text = "Today's Screen Time",
                                        color = JewaleTextSecondary,
                                        fontSize = 13.sp
                                    )
                                    Spacer(modifier = Modifier.height(4.dp))
                                    Text(
                                        text = "${hours}h ${mins}m",
                                        color = if (isOver) JewaleWarning else JewaleCyan,
                                        fontSize = 28.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(if (isOver) JewaleWarning.copy(alpha = 0.15f) else JewaleSuccess.copy(alpha = 0.15f))
                                        .padding(horizontal = 10.dp, vertical = 6.dp)
                                ) {
                                    Text(
                                        text = if (isOver) "Above Target" else "Within Target",
                                        color = if (isOver) JewaleWarning else JewaleSuccess,
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                }
                            }
                            Spacer(modifier = Modifier.height(14.dp))
                            LinearProgressIndicator(
                                progress = { progress },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(8.dp)
                                    .clip(RoundedCornerShape(4.dp)),
                                color = if (isOver) JewaleWarning else JewaleCyan,
                                trackColor = JewaleCardBorder
                            )
                            Spacer(modifier = Modifier.height(6.dp))
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = "0h",
                                    color = JewaleTextSecondary,
                                    fontSize = 11.sp
                                )
                                Text(
                                    text = "Target: ${targetMins / 60}h 00m",
                                    color = JewaleTextSecondary,
                                    fontSize = 11.sp
                                )
                            }
                        }
                    }

                    item {
                        SectionHeader(title = "App Breakdown (${usageSummary.topApps.size} apps active)")
                    }

                    if (usageSummary.topApps.isEmpty()) {
                        item {
                            JewaleCard(modifier = Modifier.fillMaxWidth()) {
                                Text(
                                    text = if (hasUsagePermission) "No foreground app activity recorded yet today." else "Enable usage access above to view app stats.",
                                    color = JewaleTextSecondary,
                                    fontSize = 13.sp
                                )
                            }
                        }
                    } else {
                        items(usageSummary.topApps) { app ->
                            AppUsageRow(app = app, totalDurationSec = usageSummary.totalDurationSec)
                        }
                    }
                }
                1 -> {
                    // CALLS ACTIVITY
                    item {
                        val callMins = callSummary.totalDurationSec / 60
                        JewaleCard(modifier = Modifier.fillMaxWidth()) {
                            Text(
                                text = "Today's Call Duration",
                                color = JewaleTextSecondary,
                                fontSize = 13.sp
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = "$callMins mins total talk time",
                                color = JewaleCyan,
                                fontSize = 24.sp,
                                fontWeight = FontWeight.Bold
                            )
                            Spacer(modifier = Modifier.height(16.dp))

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceAround
                            ) {
                                CallStatPill(
                                    label = "Incoming",
                                    count = callSummary.incomingCalls,
                                    durationMin = (callSummary.totalIncomingDurationSec / 60).toInt(),
                                    color = JewaleSuccess
                                )
                                CallStatPill(
                                    label = "Outgoing",
                                    count = callSummary.outgoingCalls,
                                    durationMin = (callSummary.totalOutgoingDurationSec / 60).toInt(),
                                    color = JewaleCyan
                                )
                                CallStatPill(
                                    label = "Missed",
                                    count = callSummary.missedCalls,
                                    durationMin = 0,
                                    color = JewaleDanger
                                )
                            }
                        }
                    }

                    if (callSummary.mostCalledContact != null || callSummary.mostTalkedContact != null) {
                        item {
                            SectionHeader(title = "Frequent Contacts")
                            JewaleCard(modifier = Modifier.fillMaxWidth()) {
                                if (callSummary.mostCalledContact != null) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Column {
                                            Text(
                                                text = "Most Frequently Called",
                                                color = JewaleTextSecondary,
                                                fontSize = 12.sp
                                            )
                                            Text(
                                                text = callSummary.mostCalledContact,
                                                color = JewaleTextPrimary,
                                                fontSize = 15.sp,
                                                fontWeight = FontWeight.SemiBold
                                            )
                                        }
                                        Text(
                                            text = "${callSummary.mostCalledCount} calls",
                                            color = JewaleCyan,
                                            fontSize = 14.sp,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                }

                                if (callSummary.mostCalledContact != null && callSummary.mostTalkedContact != null) {
                                    Divider(color = JewaleCardBorder, modifier = Modifier.padding(vertical = 12.dp))
                                }

                                if (callSummary.mostTalkedContact != null) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Column {
                                            Text(
                                                text = "Longest Conversations",
                                                color = JewaleTextSecondary,
                                                fontSize = 12.sp
                                            )
                                            Text(
                                                text = callSummary.mostTalkedContact,
                                                color = JewaleTextPrimary,
                                                fontSize = 15.sp,
                                                fontWeight = FontWeight.SemiBold
                                            )
                                        }
                                        Text(
                                            text = "${callSummary.mostTalkedDurationSec / 60} mins",
                                            color = JewaleCyan,
                                            fontSize = 14.sp,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
                2 -> {
                    // NETWORK & RAM
                    item {
                        JewaleCard(modifier = Modifier.fillMaxWidth()) {
                            Text(
                                text = "Network Data Consumption",
                                color = JewaleTextSecondary,
                                fontSize = 13.sp
                            )
                            Spacer(modifier = Modifier.height(12.dp))
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceAround
                            ) {
                                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                    Text("Downloaded", color = JewaleTextSecondary, fontSize = 12.sp)
                                    Text(
                                        text = formatDataSize(downloadBytes),
                                        color = JewaleSuccess,
                                        fontSize = 18.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                    Text("Uploaded", color = JewaleTextSecondary, fontSize = 12.sp)
                                    Text(
                                        text = formatDataSize(uploadBytes),
                                        color = JewaleCyan,
                                        fontSize = 18.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                    Text("Active Flows", color = JewaleTextSecondary, fontSize = 12.sp)
                                    Text(
                                        text = "$activeConnectionsCount",
                                        color = if (isVpnActive) JewaleCyan else JewaleTextSecondary,
                                        fontSize = 18.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }
                        }
                    }

                    item {
                        JewaleCard(modifier = Modifier.fillMaxWidth()) {
                            Text(
                                text = "Memory & RAM Utilization",
                                color = JewaleTextSecondary,
                                fontSize = 13.sp
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                            val ramUsedMb = status.totalRamMb - status.availableRamMb
                            val ramUsedGb = String.format("%.1f", ramUsedMb.toDouble() / 1024.0)
                            val ramTotalGb = String.format("%.1f", status.totalRamMb.toDouble() / 1024.0)
                            val ramPercent = status.ramUsagePercent

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "$ramUsedGb GB / $ramTotalGb GB",
                                    color = JewaleTextPrimary,
                                    fontSize = 20.sp,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = "$ramPercent% In Use",
                                    color = if (ramPercent > 80) JewaleWarning else JewaleCyan,
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                            Spacer(modifier = Modifier.height(10.dp))
                            LinearProgressIndicator(
                                progress = { (ramPercent / 100f).coerceIn(0f, 1f) },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(6.dp)
                                    .clip(RoundedCornerShape(3.dp)),
                                color = if (ramPercent > 80) JewaleWarning else JewaleCyan,
                                trackColor = JewaleCardBorder
                            )
                        }
                    }
                }
            }

            item {
                Spacer(modifier = Modifier.height(16.dp))
            }
        }
    }
}

@Composable
fun AppUsageRow(
    app: AppUsageInfo,
    totalDurationSec: Long
) {
    val mins = app.totalTimeInForegroundSec / 60
    val hours = mins / 60
    val remMins = mins % 60
    val share = if (totalDurationSec > 0) {
        ((app.totalTimeInForegroundSec.toFloat() / totalDurationSec) * 100).toInt()
    } else 0

    JewaleCard(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(JewaleNavySecondary),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Default.Apps,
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
                    text = if (hours > 0) "${hours}h ${remMins}m" else "${remMins}m",
                    color = JewaleTextSecondary,
                    fontSize = 12.sp
                )
            }
            Text(
                text = "$share%",
                color = JewaleCyan,
                fontSize = 14.sp,
                fontWeight = FontWeight.Bold
            )
        }
    }
}

@Composable
fun CallStatPill(
    label: String,
    count: Int,
    durationMin: Int,
    color: Color
) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(text = label, color = JewaleTextSecondary, fontSize = 12.sp)
        Spacer(modifier = Modifier.height(2.dp))
        Text(
            text = "$count calls",
            color = color,
            fontSize = 16.sp,
            fontWeight = FontWeight.Bold
        )
        if (durationMin > 0) {
            Text(
                text = "${durationMin}m",
                color = JewaleTextSecondary,
                fontSize = 11.sp
            )
        }
    }
}

private fun formatDataSize(bytes: Long): String {
    return when {
        bytes >= 1024 * 1024 * 1024 -> String.format("%.2f GB", bytes.toDouble() / (1024 * 1024 * 1024))
        bytes >= 1024 * 1024 -> String.format("%.1f MB", bytes.toDouble() / (1024 * 1024))
        bytes >= 1024 -> String.format("%.0f KB", bytes.toDouble() / 1024)
        else -> "$bytes B"
    }
}
