package com.jewale.feature.threats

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
import com.jewale.core.components.SeverityBadge
import com.jewale.core.model.FindingStatus
import com.jewale.core.model.SecurityFinding
import com.jewale.core.model.Severity
import com.jewale.core.theme.*

@Composable
fun ThreatsScreen(
    threats: List<SecurityFinding>,
    onUpdateStatus: (String, FindingStatus) -> Unit,
    onBackClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    var selectedFilter by remember { mutableStateOf("All") }
    var selectedFinding by remember { mutableStateOf<SecurityFinding?>(null) }

    val filteredThreats = remember(threats, selectedFilter) {
        when (selectedFilter) {
            "Critical" -> threats.filter { it.severity == Severity.CRITICAL }
            "High" -> threats.filter { it.severity == Severity.HIGH }
            "Medium" -> threats.filter { it.severity == Severity.MEDIUM }
            else -> threats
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
                    text = "Threats & Alerts",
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
            // Filter Chips: All, Critical, High, Medium
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    listOf("All", "Critical", "High", "Medium").forEach { filter ->
                        JewaleFilterChip(
                            text = filter,
                            isSelected = (selectedFilter == filter),
                            onClick = { selectedFilter = filter }
                        )
                    }
                }
            }

            // Threat Items
            if (filteredThreats.isEmpty()) {
                item {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(16.dp))
                            .background(JewaleCardBackground)
                            .border(1.dp, JewaleCardBorder, RoundedCornerShape(16.dp))
                            .padding(24.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(54.dp)
                                    .clip(CircleShape)
                                    .background(JewaleSuccess.copy(alpha = 0.12f)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Default.CheckCircle,
                                    contentDescription = null,
                                    tint = JewaleSuccess,
                                    modifier = Modifier.size(30.dp)
                                )
                            }
                            Text(
                                text = "No Threats Detected",
                                color = JewaleTextPrimary,
                                fontWeight = FontWeight.Bold,
                                fontSize = 16.sp
                            )
                            Text(
                                text = "Your device security audit shows no active ${if (selectedFilter != "All") selectedFilter.lowercase() + " " else ""}threats. Start network monitoring or run a deep scanner audit anytime.",
                                color = JewaleTextSecondary,
                                fontSize = 13.sp,
                                textAlign = androidx.compose.ui.text.style.TextAlign.Center
                            )
                        }
                    }
                }
            } else {
                items(filteredThreats) { threat ->
                    ThreatCard(
                        threat = threat,
                        onClick = { selectedFinding = threat }
                    )
                }
            }

            item {
                Spacer(modifier = Modifier.height(20.dp))
            }
        }
    }

    // Threat Investigation Detail Bottom Sheet / Dialog
    if (selectedFinding != null) {
        val f = selectedFinding!!
        AlertDialog(
            onDismissRequest = { selectedFinding = null },
            containerColor = JewaleCardBackground,
            title = {
                Text(
                    text = f.title,
                    color = JewaleTextPrimary,
                    fontWeight = FontWeight.Bold,
                    fontSize = 17.sp
                )
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    SeverityBadge(severity = f.severity)
                    Text(
                        text = "Target: ${f.affectedTarget}",
                        color = JewaleTextSecondary,
                        fontSize = 13.sp
                    )
                    Text(
                        text = "Source: ${f.detectionSource}",
                        color = JewaleCyan,
                        fontSize = 12.sp
                    )
                    Divider(color = JewaleCardBorder)
                    Text(
                        text = f.description,
                        color = JewaleTextPrimary,
                        fontSize = 13.sp
                    )
                    Text(
                        text = "Evidence: ${f.evidence}",
                        color = JewaleTextSecondary,
                        fontSize = 12.sp
                    )
                    Text(
                        text = "Recommendation: ${f.recommendation}",
                        color = JewaleWarning,
                        fontSize = 12.sp
                    )
                }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        onUpdateStatus(f.id, FindingStatus.RESOLVED)
                        selectedFinding = null
                    }
                ) {
                    Text("Resolve Alert", color = JewaleSuccess)
                }
            },
            dismissButton = {
                TextButton(onClick = { selectedFinding = null }) {
                    Text("Close", color = JewaleTextSecondary)
                }
            }
        )
    }
}

@Composable
fun ThreatCard(
    threat: SecurityFinding,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val (iconColor, icon) = when (threat.severity) {
        Severity.CRITICAL -> Pair(JewaleDanger, Icons.Default.Error)
        Severity.HIGH -> Pair(JewaleWarning, Icons.Default.Warning)
        Severity.MEDIUM -> Pair(JewaleElectricBlue, Icons.Default.Info)
        else -> Pair(JewaleCyan, Icons.Default.Shield)
    }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(JewaleCardBackground)
            .border(1.dp, JewaleCardBorder, RoundedCornerShape(14.dp))
            .clickable(onClick = onClick)
            .padding(14.dp)
    ) {
        Row(
            verticalAlignment = Alignment.Top,
            modifier = Modifier.fillMaxWidth()
        ) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(CircleShape)
                    .background(iconColor.copy(alpha = 0.15f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = iconColor,
                    modifier = Modifier.size(20.dp)
                )
            }

            Spacer(modifier = Modifier.width(12.dp))

            Column(modifier = Modifier.weight(1f)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = threat.severity.name,
                        color = iconColor,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "Status: ${threat.status.name}",
                        color = JewaleTextMuted,
                        fontSize = 10.sp
                    )
                }

                Spacer(modifier = Modifier.height(2.dp))

                Text(
                    text = threat.title,
                    color = JewaleTextPrimary,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.SemiBold
                )

                Text(
                    text = threat.destination ?: threat.affectedTarget,
                    color = JewaleTextSecondary,
                    fontSize = 12.sp
                )

                Spacer(modifier = Modifier.height(4.dp))

                Text(
                    text = threat.evidence,
                    color = JewaleTextMuted,
                    fontSize = 11.sp,
                    maxLines = 2
                )
            }
        }
    }
}
