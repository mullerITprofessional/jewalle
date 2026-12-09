package com.jewale.feature.settings

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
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
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.jewale.core.theme.*

@Composable
fun SettingsScreen(
    vpnMonitoring: Boolean,
    onToggleVpnMonitoring: (Boolean) -> Unit,
    threatIntelligence: Boolean,
    onToggleThreatIntel: (Boolean) -> Unit,
    callProtection: Boolean,
    onToggleCallProtection: (Boolean) -> Unit,
    darkTheme: Boolean,
    onToggleDarkTheme: (Boolean) -> Unit,
    language: String,
    onSelectLanguage: (String) -> Unit,
    onBackClick: () -> Unit,
    modifier: Modifier = Modifier
) {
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
                    text = "Settings",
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
            // Security Section
            item {
                Text(
                    text = "Security",
                    color = JewaleTextSecondary,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.SemiBold
                )
            }

            item {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(16.dp))
                        .background(JewaleCardBackground)
                        .border(1.dp, JewaleCardBorder, RoundedCornerShape(16.dp))
                        .padding(14.dp)
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                        SettingToggleItem(
                            icon = Icons.Default.VpnLock,
                            title = "VPN Monitoring",
                            subtitle = "Inspect on-device packets locally",
                            checked = vpnMonitoring,
                            onCheckedChange = onToggleVpnMonitoring
                        )
                        Divider(color = JewaleCardBorder)
                        SettingToggleItem(
                            icon = Icons.Default.Security,
                            title = "Threat Intelligence",
                            subtitle = "Offline IOCs & heuristic analysis",
                            checked = threatIntelligence,
                            onCheckedChange = onToggleThreatIntel
                        )
                        Divider(color = JewaleCardBorder)
                        SettingToggleItem(
                            icon = Icons.Default.PhoneCallback,
                            title = "Call Protection",
                            subtitle = "Identify potential spam and fraud",
                            checked = callProtection,
                            onCheckedChange = onToggleCallProtection
                        )
                    }
                }
            }

            // Appearance Section
            item {
                Text(
                    text = "Appearance",
                    color = JewaleTextSecondary,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.SemiBold
                )
            }

            item {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(16.dp))
                        .background(JewaleCardBackground)
                        .border(1.dp, JewaleCardBorder, RoundedCornerShape(16.dp))
                        .padding(14.dp)
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                        SettingToggleItem(
                            icon = Icons.Default.DarkMode,
                            title = "Dark Theme",
                            subtitle = "Signature Jewale deep navy palette",
                            checked = darkTheme,
                            onCheckedChange = onToggleDarkTheme
                        )
                        Divider(color = JewaleCardBorder)
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    imageVector = Icons.Default.Language,
                                    contentDescription = null,
                                    tint = JewaleCyan,
                                    modifier = Modifier.size(20.dp)
                                )
                                Spacer(modifier = Modifier.width(10.dp))
                                Text(
                                    text = "Language",
                                    color = JewaleTextPrimary,
                                    fontSize = 14.sp
                                )
                            }
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                Text(
                                    text = "English",
                                    color = if (language == "English") JewaleCyan else JewaleTextSecondary,
                                    fontWeight = if (language == "English") FontWeight.Bold else FontWeight.Normal,
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(6.dp))
                                        .clickable { onSelectLanguage("English") }
                                        .padding(4.dp)
                                )
                                Text(text = "•", color = JewaleTextMuted)
                                Text(
                                    text = "አማርኛ",
                                    color = if (language == "Amharic") JewaleCyan else JewaleTextSecondary,
                                    fontWeight = if (language == "Amharic") FontWeight.Bold else FontWeight.Normal,
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(6.dp))
                                        .clickable { onSelectLanguage("Amharic") }
                                        .padding(4.dp)
                                )
                            }
                        }
                    }
                }
            }

            // About Jewale Section
            item {
                Text(
                    text = "About ጀዋሌ (Jewale)",
                    color = JewaleTextSecondary,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.SemiBold
                )
            }

            item {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(16.dp))
                        .background(JewaleCardBackground)
                        .border(1.dp, JewaleCardBorder, RoundedCornerShape(16.dp))
                        .padding(16.dp)
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = "ጀዋሌ Jewale",
                                color = JewaleCyan,
                                fontSize = 16.sp,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "Version 1.0.0",
                                color = JewaleTextSecondary,
                                fontSize = 12.sp
                            )
                        }
                        Text(
                            text = "Monitor • Detect • Protect",
                            color = JewaleTextPrimary,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Medium
                        )
                        Text(
                            text = "የስልክዎ ደህንነት በጀዋሌ!",
                            color = JewaleSuccess,
                            fontSize = 13.sp
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "A personal mobile SOC for local on-device threat detection and privacy protection without root access.",
                            color = JewaleTextSecondary,
                            fontSize = 11.sp
                        )
                    }
                }
            }

            item {
                Spacer(modifier = Modifier.height(20.dp))
            }
        }
    }
}

@Composable
fun SettingToggleItem(
    icon: ImageVector,
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.weight(1f)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = JewaleCyan,
                modifier = Modifier.size(20.dp)
            )
            Spacer(modifier = Modifier.width(10.dp))
            Column {
                Text(
                    text = title,
                    color = JewaleTextPrimary,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Medium
                )
                Text(
                    text = subtitle,
                    color = JewaleTextSecondary,
                    fontSize = 11.sp
                )
            }
        }

        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(
                checkedThumbColor = Color.White,
                checkedTrackColor = JewalePrimaryBlue,
                uncheckedThumbColor = JewaleTextSecondary,
                uncheckedTrackColor = JewaleNavySecondary
            )
        )
    }
}
