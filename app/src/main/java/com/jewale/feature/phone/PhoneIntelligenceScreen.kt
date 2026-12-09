package com.jewale.feature.phone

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
import com.jewale.core.components.CallerActionButton
import com.jewale.core.components.JewalePrimaryButton
import com.jewale.core.components.JewaleSearchBar
import com.jewale.core.components.SectionHeader
import com.jewale.core.model.CallerInfo
import com.jewale.core.model.CallerStatus
import com.jewale.core.theme.*

@Composable
fun PhoneIntelligenceScreen(
    callers: List<CallerInfo>,
    onBlockCaller: (Long) -> Unit,
    onReportCaller: (Long) -> Unit,
    onAllowCaller: (Long) -> Unit,
    onSyncCallLogs: () -> Unit,
    onSearchNumber: (String) -> Unit,
    onBackClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    var searchQuery by remember { mutableStateOf("") }

    // If searching, find in callers list or display dynamic lookup
    val activeCaller = remember(callers, searchQuery) {
        if (searchQuery.isNotBlank()) {
            callers.firstOrNull { it.phoneNumber.contains(searchQuery.trim()) }
        } else {
            callers.firstOrNull()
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
                    text = "Caller Intelligence",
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
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Search / Lookup Bar
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    JewaleSearchBar(
                        query = searchQuery,
                        onQueryChange = {
                            searchQuery = it
                            if (it.length >= 3) onSearchNumber(it)
                        },
                        placeholder = "Lookup number (+251, 09, 07...)",
                        modifier = Modifier.weight(1f)
                    )
                    IconButton(
                        onClick = onSyncCallLogs,
                        modifier = Modifier
                            .size(46.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .background(JewaleCardBackground)
                            .border(1.dp, JewaleCardBorder, RoundedCornerShape(14.dp))
                    ) {
                        Icon(
                            imageVector = Icons.Default.Sync,
                            contentDescription = "Sync Call Logs",
                            tint = JewaleCyan,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                }
            }

            if (activeCaller != null) {
                // Profile Avatar
                item {
                    Spacer(modifier = Modifier.height(4.dp))
                    Box(
                        modifier = Modifier
                            .size(86.dp)
                            .clip(CircleShape)
                            .background(JewaleCardBackground)
                            .border(2.dp, if (activeCaller.isSpam) JewaleDanger else JewaleCyan, CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.Person,
                            contentDescription = null,
                            tint = JewaleTextSecondary,
                            modifier = Modifier.size(50.dp)
                        )
                    }
                }

                // Phone Number & Country
                item {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            text = activeCaller.contactName ?: activeCaller.phoneNumber,
                            color = JewaleTextPrimary,
                            fontSize = 22.sp,
                            fontWeight = FontWeight.Bold
                        )
                        if (activeCaller.contactName != null) {
                            Text(
                                text = activeCaller.phoneNumber,
                                color = JewaleCyan,
                                fontSize = 14.sp
                            )
                        }
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = activeCaller.country,
                            color = JewaleTextSecondary,
                            fontSize = 13.sp
                        )
                    }
                }

                // Status Badge
                item {
                    val statusText = when {
                        activeCaller.status == CallerStatus.BLOCKED -> "Blocked Number"
                        activeCaller.status == CallerStatus.REPORTED -> "Reported to Community"
                        activeCaller.status == CallerStatus.ALLOWED -> "Allowed / Trusted"
                        activeCaller.isSpam -> "Potential Spam • Reported ${activeCaller.reportsCount} times"
                        else -> "Verified Telecom Route"
                    }
                    val badgeColor = when {
                        activeCaller.status == CallerStatus.BLOCKED || activeCaller.isSpam -> JewaleDanger
                        activeCaller.status == CallerStatus.ALLOWED -> JewaleSuccess
                        else -> JewaleCyan
                    }

                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(20.dp))
                            .background(badgeColor.copy(alpha = 0.15f))
                            .border(1.dp, badgeColor.copy(alpha = 0.4f), RoundedCornerShape(20.dp))
                            .padding(horizontal = 16.dp, vertical = 7.dp)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = if (activeCaller.isSpam) Icons.Default.Warning else Icons.Default.Shield,
                                contentDescription = null,
                                tint = badgeColor,
                                modifier = Modifier.size(15.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = statusText,
                                color = badgeColor,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }
                }

                // Geo & Carrier Details Card
                item {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(16.dp))
                            .background(JewaleCardBackground)
                            .border(1.dp, JewaleCardBorder, RoundedCornerShape(16.dp))
                            .padding(16.dp)
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                            // Region row with Ethiopian flag emblem
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(24.dp)
                                        .clip(CircleShape)
                                        .background(JewaleSuccess),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(text = if (activeCaller.country.contains("Ethiopia")) "🇪🇹" else "🌐", fontSize = 13.sp)
                                }
                                Spacer(modifier = Modifier.width(10.dp))
                                Column {
                                    Text(
                                        text = "${activeCaller.region}, ${activeCaller.country}",
                                        color = JewaleTextPrimary,
                                        fontSize = 14.sp,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                    Text(
                                        text = "Number Origin Region",
                                        color = JewaleTextSecondary,
                                        fontSize = 11.sp
                                    )
                                }
                            }

                            HorizontalDivider(color = JewaleCardBorder, thickness = 1.dp)

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column {
                                    Text(
                                        text = "Carrier Network",
                                        color = JewaleTextSecondary,
                                        fontSize = 11.sp
                                    )
                                    Text(
                                        text = activeCaller.carrier,
                                        color = JewaleTextPrimary,
                                        fontSize = 14.sp,
                                        fontWeight = FontWeight.Medium
                                    )
                                }

                                Column(horizontalAlignment = Alignment.End) {
                                    Text(
                                        text = "Line Type",
                                        color = JewaleTextSecondary,
                                        fontSize = 11.sp
                                    )
                                    Text(
                                        text = activeCaller.numberType,
                                        color = JewaleTextPrimary,
                                        fontSize = 14.sp,
                                        fontWeight = FontWeight.Medium
                                    )
                                }
                            }
                        }
                    }
                }

                // Action Buttons: Block, Report, Allow
                item {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 4.dp),
                        horizontalArrangement = Arrangement.SpaceEvenly
                    ) {
                        CallerActionButton(
                            icon = Icons.Default.Block,
                            label = "Block",
                            backgroundColor = JewaleDanger,
                            onClick = { onBlockCaller(activeCaller.id) }
                        )
                        CallerActionButton(
                            icon = Icons.Default.Flag,
                            label = "Report",
                            backgroundColor = JewalePrimaryBlue,
                            onClick = { onReportCaller(activeCaller.id) }
                        )
                        CallerActionButton(
                            icon = Icons.Default.Check,
                            label = "Allow",
                            backgroundColor = JewaleSuccess,
                            onClick = { onAllowCaller(activeCaller.id) }
                        )
                    }
                }
            } else {
                // Honest Empty State
                item {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(16.dp))
                            .background(JewaleCardBackground)
                            .border(1.dp, JewaleCardBorder, RoundedCornerShape(16.dp))
                            .padding(20.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Icon(
                                imageVector = Icons.Default.PhoneCallback,
                                contentDescription = null,
                                tint = JewaleCyan,
                                modifier = Modifier.size(40.dp)
                            )
                            Spacer(modifier = Modifier.height(10.dp))
                            Text(
                                text = "Device Call Intelligence",
                                color = JewaleTextPrimary,
                                fontSize = 15.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = "Search any telephone number above for real telecom analysis, or sync with device call history.",
                                color = JewaleTextSecondary,
                                fontSize = 12.sp,
                                textAlign = androidx.compose.ui.text.style.TextAlign.Center
                            )
                            Spacer(modifier = Modifier.height(14.dp))
                            JewalePrimaryButton(
                                text = "Sync Device Call History",
                                icon = Icons.Default.Sync,
                                onClick = onSyncCallLogs
                            )
                        }
                    }
                }
            }

            // Recent Call History Section
            if (callers.isNotEmpty()) {
                item {
                    SectionHeader(title = "Recorded Call Log (${callers.size})")
                }

                items(callers) { caller ->
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(JewaleCardBackground)
                            .border(1.dp, JewaleCardBorder, RoundedCornerShape(12.dp))
                            .clickable {
                                searchQuery = caller.phoneNumber
                            }
                            .padding(horizontal = 14.dp, vertical = 10.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column {
                                Text(
                                    text = caller.contactName ?: caller.phoneNumber,
                                    color = JewaleTextPrimary,
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.SemiBold
                                )
                                Text(
                                    text = "${caller.carrier} • ${caller.region}",
                                    color = JewaleTextSecondary,
                                    fontSize = 11.sp
                                )
                            }

                            if (caller.isSpam) {
                                Text(
                                    text = "Spam",
                                    color = JewaleDanger,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            } else {
                                Text(
                                    text = caller.status.name,
                                    color = if (caller.status == CallerStatus.BLOCKED) JewaleDanger else JewaleSuccess,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Medium
                                )
                            }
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
