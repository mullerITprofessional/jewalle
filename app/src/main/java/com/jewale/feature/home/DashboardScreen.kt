package com.jewale.feature.home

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
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.jewale.core.components.*
import com.jewale.core.model.DeviceSecurityStatus
import com.jewale.core.model.PhoneInsight
import com.jewale.core.model.SecurityFinding
import com.jewale.core.model.Severity
import com.jewale.core.model.StorageOverview
import com.jewale.core.theme.*

@Composable
fun DashboardScreen(
    status: DeviceSecurityStatus,
    recentThreats: List<SecurityFinding>,
    isVpnMonitoring: Boolean,
    topInsight: PhoneInsight? = null,
    todayScreenTimeSec: Long = 0L,
    storageOverview: StorageOverview? = null,
    onToggleVpn: () -> Unit,
    onMenuClick: () -> Unit,
    onNavigateToApps: () -> Unit,
    onNavigateToActivity: () -> Unit,
    onNavigateToManage: () -> Unit,
    onNavigateToInsights: () -> Unit,
    onNavigateToNetwork: () -> Unit,
    onNavigateToThreats: () -> Unit,
    onNavigateToPhone: () -> Unit,
    onNavigateToDevice: () -> Unit,
    onNavigateToSettings: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    Scaffold(
        topBar = {
            JewaleTopBar(
                onMenuClick = onMenuClick,
                onSettingsClick = onNavigateToSettings,
                isProtected = isVpnMonitoring && status.totalThreats == 0
            )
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
            // 1. Semi-circular Security & Health Score Arc
            item {
                SecurityScoreArc(
                    score = status.securityScore,
                    rating = status.rating
                )
            }

            // 2. Top Smart Insight Hero Card
            if (topInsight != null) {
                item {
                    JewaleCard(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onNavigateToInsights() }
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(42.dp)
                                    .clip(CircleShape)
                                    .background(if (topInsight.isCritical) JewaleWarning.copy(alpha = 0.2f) else JewaleCyan.copy(alpha = 0.2f)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = if (topInsight.isCritical) Icons.Default.Warning else Icons.Default.Lightbulb,
                                    contentDescription = null,
                                    tint = if (topInsight.isCritical) JewaleWarning else JewaleCyan,
                                    modifier = Modifier.size(22.dp)
                                )
                            }
                            Spacer(modifier = Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(
                                        text = "Top Recommendation",
                                        color = JewaleCyan,
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Text(
                                        text = topInsight.category.name,
                                        color = JewaleTextSecondary,
                                        fontSize = 11.sp
                                    )
                                }
                                Text(
                                    text = topInsight.title,
                                    color = JewaleTextPrimary,
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.SemiBold
                                )
                                Text(
                                    text = topInsight.measurement,
                                    color = JewaleTextSecondary,
                                    fontSize = 12.sp
                                )
                            }
                            Icon(
                                imageVector = Icons.Default.ChevronRight,
                                contentDescription = null,
                                tint = JewaleTextSecondary
                            )
                        }
                    }
                }
            }

            // 3. 2x2 Telemetry Metric Cards
            item {
                val screenHours = todayScreenTimeSec / 3600
                val screenMins = (todayScreenTimeSec % 3600) / 60
                val screenTimeDisplay = if (screenHours > 0) "${screenHours}h ${screenMins}m" else "${screenMins}m"

                val storagePercent = storageOverview?.usedPercent ?: 0

                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        MetricCard(
                            value = "${status.totalApps}",
                            label = "Apps Installed",
                            icon = Icons.Default.GridView,
                            iconTint = JewaleCyan,
                            modifier = Modifier.weight(1f),
                            onClick = onNavigateToApps
                        )
                        MetricCard(
                            value = screenTimeDisplay,
                            label = "Screen Time",
                            icon = Icons.Default.Timeline,
                            iconTint = JewaleElectricBlue,
                            modifier = Modifier.weight(1f),
                            onClick = onNavigateToActivity
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        MetricCard(
                            value = "$storagePercent%",
                            label = "Storage Used",
                            icon = Icons.Default.Folder,
                            iconTint = if (storagePercent > 85) JewaleWarning else JewaleSuccess,
                            modifier = Modifier.weight(1f),
                            onClick = onNavigateToManage
                        )
                        MetricCard(
                            value = "${status.ramUsagePercent}%",
                            label = "RAM Usage",
                            icon = Icons.Default.Storage,
                            iconTint = JewaleCyan,
                            modifier = Modifier.weight(1f),
                            onClick = onNavigateToDevice
                        )
                    }
                }
            }

            // 4. VPN Traffic Monitoring Control
            item {
                JewalePrimaryButton(
                    text = if (isVpnMonitoring) "Stop Traffic Monitor" else "Start Traffic Monitor",
                    icon = if (isVpnMonitoring) Icons.Default.Stop else Icons.Default.PlayArrow,
                    onClick = onToggleVpn
                )
            }

            // 5. Recent Alerts Section
            item {
                SectionHeader(
                    title = "Recent Security Findings",
                    actionText = if (recentThreats.isNotEmpty()) "View All >" else null,
                    onActionClick = onNavigateToThreats
                )
            }

            if (recentThreats.isEmpty()) {
                item {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .background(JewaleCardBackground)
                            .border(1.dp, JewaleCardBorder, RoundedCornerShape(14.dp))
                            .padding(16.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(38.dp)
                                    .clip(CircleShape)
                                    .background(JewaleSuccess.copy(alpha = 0.15f)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Default.CheckCircle,
                                    contentDescription = null,
                                    tint = JewaleSuccess,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                            Spacer(modifier = Modifier.width(12.dp))
                            Column {
                                Text(
                                    text = "No Threats Detected",
                                    color = JewaleTextPrimary,
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.SemiBold
                                )
                                Text(
                                    text = if (isVpnMonitoring) "Local traffic monitoring active. Zero suspicious flows." else "Start monitor to inspect network connections in real time.",
                                    color = JewaleTextSecondary,
                                    fontSize = 12.sp
                                )
                            }
                        }
                    }
                }
            } else {
                items(recentThreats) { threat ->
                    AlertSummaryItem(
                        title = threat.title,
                        subtitle = "${threat.detectionSource} • ${threat.affectedTarget}",
                        icon = if (threat.severity == Severity.CRITICAL) Icons.Default.Error else Icons.Default.Warning,
                        iconTint = if (threat.severity == Severity.CRITICAL) JewaleDanger else JewaleWarning,
                        onClick = onNavigateToThreats
                    )
                }
            }

            item {
                Spacer(modifier = Modifier.height(16.dp))
            }
        }
    }
}
