package com.jewale.feature.location

import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import com.jewale.core.components.JewalePrimaryButton
import com.jewale.core.components.JewaleSecondaryButton
import com.jewale.core.components.SectionHeader
import com.jewale.core.model.LocationShareSession
import com.jewale.core.theme.*

@Composable
fun LocationScreen(
    deviceLat: Double,
    deviceLng: Double,
    accuracy: Float,
    sessions: List<LocationShareSession>,
    onStartSharing: (String, Int) -> Unit,
    onStopSharing: (String) -> Unit,
    onBackClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    var shareContactName by remember { mutableStateOf("") }
    var showDialog by remember { mutableStateOf(false) }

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
                    text = "Location Intelligence",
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
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // My Device Location Card
            item {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(16.dp))
                        .background(JewaleCardBackground)
                        .border(1.dp, JewaleCardBorder, RoundedCornerShape(16.dp))
                        .padding(16.dp)
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Default.MyLocation,
                                contentDescription = null,
                                tint = JewaleCyan,
                                modifier = Modifier.size(22.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "My Device Coordinates",
                                color = JewaleTextPrimary,
                                fontSize = 15.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                        }

                        if (deviceLat != 0.0 || deviceLng != 0.0) {
                            Text(
                                text = "Latitude: ${String.format("%.4f", deviceLat)}° N, Longitude: ${String.format("%.4f", deviceLng)}° E",
                                color = JewaleTextPrimary,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Medium
                            )
                            Text(
                                text = "GPS Accuracy: ±${accuracy.toInt()} meters • Local Coordinates",
                                color = JewaleTextSecondary,
                                fontSize = 11.sp
                            )
                        } else {
                            Text(
                                text = "Location permission needed or GPS acquiring.",
                                color = JewaleWarning,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Medium
                            )
                            Text(
                                text = "Tap 'Create Trusted Location Share' below to request permission and initiate voluntary sharing.",
                                color = JewaleTextSecondary,
                                fontSize = 11.sp
                            )
                        }

                        Text(
                            text = "Technical Honesty: Location is only accessed on-device with runtime permission. No remote tracking occurs without voluntary invitation.",
                            color = JewaleTextMuted,
                            fontSize = 10.sp
                        )
                    }
                }
            }

            // Share Invitation Action
            item {
                JewalePrimaryButton(
                    text = "Create Trusted Location Share",
                    icon = Icons.Default.ShareLocation,
                    onClick = { showDialog = true }
                )
            }

            // Active Sharing Sessions
            item {
                SectionHeader(title = "Consensual Sharing Sessions")
            }

            if (sessions.isEmpty()) {
                item {
                    Text(
                        text = "No active location sharing sessions.",
                        color = JewaleTextSecondary,
                        fontSize = 13.sp
                    )
                }
            } else {
                items(sessions) { session ->
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .background(JewaleCardBackground)
                            .border(1.dp, JewaleCardBorder, RoundedCornerShape(14.dp))
                            .padding(14.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = session.sharerName,
                                    color = JewaleTextPrimary,
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.SemiBold
                                )
                                Text(
                                    text = "Coordinates: ${String.format("%.4f", session.latitude)}, ${String.format("%.4f", session.longitude)}",
                                    color = JewaleTextSecondary,
                                    fontSize = 11.sp
                                )
                                Text(
                                    text = "Accuracy: ±${session.accuracyMeters.toInt()}m",
                                    color = JewaleCyan,
                                    fontSize = 11.sp
                                )
                            }

                            TextButton(onClick = { onStopSharing(session.sessionId) }) {
                                Text("Stop", color = JewaleDanger)
                            }
                        }
                    }
                }
            }

            item {
                Spacer(modifier = Modifier.height(20.dp))
            }
        }
    }

    if (showDialog) {
        AlertDialog(
            onDismissRequest = { showDialog = false },
            containerColor = JewaleCardBackground,
            title = { Text("Invite Trusted Contact", color = JewaleTextPrimary) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = "Enter the name of the trusted contact to share temporary live location with:",
                        color = JewaleTextSecondary,
                        fontSize = 13.sp
                    )
                    OutlinedTextField(
                        value = shareContactName,
                        onValueChange = { shareContactName = it },
                        placeholder = { Text("Contact Name (e.g. Abebe Kebede)") },
                        singleLine = true,
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedTextColor = JewaleTextPrimary,
                            unfocusedTextColor = JewaleTextPrimary
                        )
                    )
                }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        if (shareContactName.isNotBlank()) {
                            onStartSharing(shareContactName, 2)
                            shareContactName = ""
                            showDialog = false
                        }
                    }
                ) {
                    Text("Share (2 Hours)", color = JewaleCyan)
                }
            },
            dismissButton = {
                TextButton(onClick = { showDialog = false }) {
                    Text("Cancel", color = JewaleTextSecondary)
                }
            }
        )
    }
}
