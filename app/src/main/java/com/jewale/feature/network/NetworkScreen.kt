package com.jewale.feature.network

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
import androidx.compose.material.icons.automirrored.filled.Send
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
import com.jewale.core.components.NetworkTrafficWave
import com.jewale.core.components.SectionHeader
import com.jewale.core.model.NetworkConnection
import com.jewale.core.theme.*

@Composable
fun NetworkScreen(
    connections: List<NetworkConnection>,
    uploadBytes: Long,
    downloadBytes: Long,
    onBackClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    var selectedTab by remember { mutableStateOf("Live") }

    val filteredConnections = remember(connections, selectedTab) {
        when (selectedTab) {
            "Stats" -> connections.sortedByDescending { it.uploadBytes + it.downloadBytes }
            "Domains" -> connections.filter { !it.domain.isNullOrBlank() }
            else -> connections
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
                    text = "Network Activity",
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
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Tabs: Live, Stats, Domains
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    listOf("Live", "Stats", "Domains").forEach { tab ->
                        JewaleFilterChip(
                            text = tab,
                            isSelected = (selectedTab == tab),
                            onClick = { selectedTab = tab }
                        )
                    }
                }
            }

            // Real-time Traffic Wave Chart with ACTUAL device traffic bytes
            item {
                val upMb = (uploadBytes / (1024.0 * 1024.0))
                val downMb = (downloadBytes / (1024.0 * 1024.0))
                NetworkTrafficWave(uploadMb = upMb, downloadMb = downMb)
            }

            // Section: Active Connections
            item {
                SectionHeader(
                    title = "Active Connections",
                    actionText = if (connections.isNotEmpty()) "${connections.size} >" else null,
                    onActionClick = {}
                )
            }

            // Connection Items or Real Empty State
            if (filteredConnections.isEmpty()) {
                item {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .background(JewaleCardBackground)
                            .border(1.dp, JewaleCardBorder, RoundedCornerShape(14.dp))
                            .padding(20.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Icon(
                                imageVector = Icons.Default.Language,
                                contentDescription = null,
                                tint = JewaleTextSecondary,
                                modifier = Modifier.size(36.dp)
                            )
                            Spacer(modifier = Modifier.height(10.dp))
                            Text(
                                text = "No Network Connections Logged Yet",
                                color = JewaleTextPrimary,
                                fontSize = 14.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = "Start monitoring from the Dashboard to capture real device network flows locally.",
                                color = JewaleTextSecondary,
                                fontSize = 12.sp,
                                textAlign = androidx.compose.ui.text.style.TextAlign.Center
                            )
                        }
                    }
                }
            } else {
                items(filteredConnections) { conn ->
                    ConnectionRowItem(conn = conn)
                }
            }

            item {
                Spacer(modifier = Modifier.height(20.dp))
            }
        }
    }
}

@Composable
fun ConnectionRowItem(
    conn: NetworkConnection,
    modifier: Modifier = Modifier
) {
    val isAlert = conn.isSuspicious
    val statusColor = if (isAlert) JewaleDanger else JewaleSuccess

    Box(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(JewaleCardBackground)
            .border(1.dp, JewaleCardBorder, RoundedCornerShape(14.dp))
            .padding(horizontal = 14.dp, vertical = 12.dp)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.fillMaxWidth()
        ) {
            // App / Protocol Icon
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(CircleShape)
                    .background(JewaleNavySecondary),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = when {
                        conn.appName?.contains("Chrome", ignoreCase = true) == true -> Icons.Default.Public
                        conn.appName?.contains("Telegram", ignoreCase = true) == true -> Icons.AutoMirrored.Filled.Send
                        else -> Icons.Default.Security
                    },
                    contentDescription = null,
                    tint = if (isAlert) JewaleWarning else JewaleCyan,
                    modifier = Modifier.size(20.dp)
                )
            }

            Spacer(modifier = Modifier.width(12.dp))

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = conn.domain ?: conn.appName ?: "Network Packet",
                    color = JewaleTextPrimary,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.SemiBold
                )
                Text(
                    text = "${conn.destinationIp}:${conn.destinationPort}",
                    color = JewaleTextSecondary,
                    fontSize = 11.sp
                )
                Text(
                    text = "${conn.protocol} • ${conn.uploadBytes} B",
                    color = JewaleTextMuted,
                    fontSize = 10.sp
                )
            }

            // Status Indicator Dot or Warning
            if (isAlert) {
                Icon(
                    imageVector = Icons.Default.Warning,
                    contentDescription = "Alert",
                    tint = JewaleDanger,
                    modifier = Modifier.size(18.dp)
                )
            } else {
                Box(
                    modifier = Modifier
                        .size(10.dp)
                        .clip(CircleShape)
                        .background(statusColor)
                )
            }
        }
    }
}
