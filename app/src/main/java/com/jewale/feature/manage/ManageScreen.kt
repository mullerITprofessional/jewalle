package com.jewale.feature.manage

import androidx.compose.foundation.background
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
import com.jewale.core.model.*
import com.jewale.core.theme.*

@Composable
fun ManageScreen(
    storageOverview: StorageOverview,
    duplicateFiles: List<DuplicateFileGroup>,
    largeFiles: List<FileItem>,
    duplicateContacts: List<DuplicateContactGroup>,
    callSummary: CallMetricSummary,
    onDeleteFile: (FileItem) -> Unit,
    onDeleteDuplicateContact: (ContactItem) -> Unit,
    onBackClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    var selectedTab by remember { mutableStateOf(0) } // 0: Storage & Files, 1: Contacts, 2: Calls

    // Delete confirmation dialog state
    var fileToDelete by remember { mutableStateOf<FileItem?>(null) }
    var contactToDelete by remember { mutableStateOf<ContactItem?>(null) }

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
                        text = "Phone Management",
                        color = JewaleTextPrimary,
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "Storage, duplicates, contacts & communication",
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
            // Segmented Tabs
            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(JewaleNavySecondary)
                        .padding(4.dp),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    val tabs = listOf("Storage & Files", "Contacts", "Calls")
                    tabs.forEachIndexed { index, title ->
                        val isSelected = selectedTab == index
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(8.dp))
                                .background(if (isSelected) JewaleCyan.copy(alpha = 0.2f) else Color.Transparent)
                                .clickable { selectedTab = index }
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

            when (selectedTab) {
                0 -> {
                    // STORAGE & FILES SUB-TAB
                    item {
                        val usedGb = String.format("%.1f", storageOverview.usedBytes.toDouble() / (1024 * 1024 * 1024))
                        val totalGb = String.format("%.1f", storageOverview.totalBytes.toDouble() / (1024 * 1024 * 1024))
                        val freeGb = String.format("%.1f", storageOverview.freeBytes.toDouble() / (1024 * 1024 * 1024))

                        JewaleCard(modifier = Modifier.fillMaxWidth()) {
                            Text(
                                text = "Internal Storage Utilization",
                                color = JewaleTextSecondary,
                                fontSize = 13.sp
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "$usedGb GB / $totalGb GB",
                                    color = JewaleTextPrimary,
                                    fontSize = 22.sp,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = "${storageOverview.usedPercent}% Used",
                                    color = if (storageOverview.usedPercent > 85) JewaleWarning else JewaleCyan,
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                            Spacer(modifier = Modifier.height(10.dp))
                            LinearProgressIndicator(
                                progress = { (storageOverview.usedPercent / 100f).coerceIn(0f, 1f) },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(8.dp)
                                    .clip(RoundedCornerShape(4.dp)),
                                color = if (storageOverview.usedPercent > 85) JewaleWarning else JewaleCyan,
                                trackColor = JewaleCardBorder
                            )
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = "$freeGb GB free space remaining",
                                color = JewaleTextSecondary,
                                fontSize = 12.sp
                            )
                        }
                    }

                    // Duplicate Files Section
                    item {
                        val reclaimableMb = duplicateFiles.sumOf { it.reclaimableBytes } / (1024 * 1024)
                        SectionHeader(
                            title = "Duplicate Files (SHA-256 match)",
                            badge = if (duplicateFiles.isNotEmpty()) "~$reclaimableMb MB Reclaimable" else null,
                            badgeColor = JewaleWarning
                        )
                    }

                    if (duplicateFiles.isEmpty()) {
                        item {
                            JewaleCard(modifier = Modifier.fillMaxWidth()) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(
                                        imageVector = Icons.Default.CheckCircle,
                                        contentDescription = null,
                                        tint = JewaleSuccess,
                                        modifier = Modifier.size(24.dp)
                                    )
                                    Spacer(modifier = Modifier.width(10.dp))
                                    Text(
                                        text = "No duplicate files detected. Storage is clean!",
                                        color = JewaleTextPrimary,
                                        fontSize = 13.sp
                                    )
                                }
                            }
                        }
                    } else {
                        items(duplicateFiles) { group ->
                            JewaleCard(modifier = Modifier.fillMaxWidth()) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = group.original.name,
                                            color = JewaleTextPrimary,
                                            fontSize = 14.sp,
                                            fontWeight = FontWeight.SemiBold
                                        )
                                        Text(
                                            text = "${group.duplicates.size} duplicate copies • ${group.reclaimableBytes / (1024 * 1024)} MB reclaimable",
                                            color = JewaleTextSecondary,
                                            fontSize = 12.sp
                                        )
                                        Text(
                                            text = "SHA: ${group.original.sha256?.take(16)}...",
                                            color = JewaleTextSecondary.copy(alpha = 0.7f),
                                            fontSize = 11.sp
                                        )
                                    }
                                    Button(
                                        onClick = {
                                            fileToDelete = group.duplicates.firstOrNull()
                                        },
                                        colors = ButtonDefaults.buttonColors(containerColor = JewaleWarning.copy(alpha = 0.2f)),
                                        shape = RoundedCornerShape(8.dp)
                                    ) {
                                        Text("Delete Copy", color = JewaleWarning, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                                    }
                                }
                            }
                        }
                    }

                    // Large Files Section
                    item {
                        SectionHeader(
                            title = "Large Files (>100 MB)",
                            badge = "${largeFiles.size} files",
                            badgeColor = JewaleCyan
                        )
                    }

                    if (largeFiles.isEmpty()) {
                        item {
                            JewaleCard(modifier = Modifier.fillMaxWidth()) {
                                Text(
                                    text = "No files exceeding 100 MB found in indexed media.",
                                    color = JewaleTextSecondary,
                                    fontSize = 13.sp
                                )
                            }
                        }
                    } else {
                        items(largeFiles.take(15)) { file ->
                            JewaleCard(modifier = Modifier.fillMaxWidth()) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = file.name,
                                            color = JewaleTextPrimary,
                                            fontSize = 13.sp,
                                            fontWeight = FontWeight.SemiBold
                                        )
                                        Text(
                                            text = "${file.sizeBytes / (1024 * 1024)} MB • ${file.category.name}",
                                            color = JewaleCyan,
                                            fontSize = 12.sp
                                        )
                                    }
                                    IconButton(
                                        onClick = { fileToDelete = file },
                                        modifier = Modifier.size(36.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.Delete,
                                            contentDescription = "Delete",
                                            tint = JewaleDanger,
                                            modifier = Modifier.size(20.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                1 -> {
                    // CONTACTS SUB-TAB
                    item {
                        SectionHeader(
                            title = "Duplicate Contacts Cleaner",
                            badge = "${duplicateContacts.size} groups",
                            badgeColor = if (duplicateContacts.isNotEmpty()) JewaleWarning else JewaleSuccess
                        )
                    }

                    if (duplicateContacts.isEmpty()) {
                        item {
                            JewaleCard(modifier = Modifier.fillMaxWidth()) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(
                                        imageVector = Icons.Default.CheckCircle,
                                        contentDescription = null,
                                        tint = JewaleSuccess,
                                        modifier = Modifier.size(24.dp)
                                    )
                                    Spacer(modifier = Modifier.width(10.dp))
                                    Text(
                                        text = "No duplicate contacts detected. Your phonebook is organized!",
                                        color = JewaleTextPrimary,
                                        fontSize = 13.sp
                                    )
                                }
                            }
                        }
                    } else {
                        items(duplicateContacts) { group ->
                            JewaleCard(modifier = Modifier.fillMaxWidth()) {
                                Column {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = group.primaryIdentifier,
                                            color = JewaleCyan,
                                            fontSize = 14.sp,
                                            fontWeight = FontWeight.Bold
                                        )
                                        Text(
                                            text = "${group.contacts.size} records",
                                            color = JewaleTextSecondary,
                                            fontSize = 12.sp
                                        )
                                    }
                                    Spacer(modifier = Modifier.height(8.dp))

                                    group.contacts.forEachIndexed { idx, contact ->
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(vertical = 4.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.SpaceBetween
                                        ) {
                                            Column(modifier = Modifier.weight(1f)) {
                                                Text(
                                                    text = contact.name,
                                                    color = JewaleTextPrimary,
                                                    fontSize = 13.sp,
                                                    fontWeight = FontWeight.Medium
                                                )
                                                Text(
                                                    text = contact.phoneNumbers.joinToString(", "),
                                                    color = JewaleTextSecondary,
                                                    fontSize = 11.sp
                                                )
                                            }

                                            if (idx > 0) {
                                                // Secondary duplicate candidate
                                                Button(
                                                    onClick = { contactToDelete = contact },
                                                    colors = ButtonDefaults.buttonColors(containerColor = JewaleDanger.copy(alpha = 0.2f)),
                                                    shape = RoundedCornerShape(6.dp),
                                                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp)
                                                ) {
                                                    Text("Remove", color = JewaleDanger, fontSize = 11.sp)
                                                }
                                            } else {
                                                Text("Keep", color = JewaleSuccess, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                                            }
                                        }
                                        if (idx < group.contacts.size - 1) {
                                            Divider(color = JewaleCardBorder.copy(alpha = 0.5f), modifier = Modifier.padding(vertical = 4.dp))
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                2 -> {
                    // CALLS & BOUNDARIES SUB-TAB
                    item {
                        JewaleCard(modifier = Modifier.fillMaxWidth()) {
                            Text(
                                text = "Call Duration Limits & Habits",
                                color = JewaleTextPrimary,
                                fontSize = 15.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = "Set daily voice conversation thresholds. ጀዋሌ alerts you when speaking duration exceeds healthy boundaries to prevent device heating and ear fatigue.",
                                color = JewaleTextSecondary,
                                fontSize = 12.sp
                            )
                            Spacer(modifier = Modifier.height(14.dp))

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "Daily Threshold:",
                                    color = JewaleTextPrimary,
                                    fontSize = 13.sp
                                )
                                Text(
                                    text = "${callSummary.dailyDurationThresholdSec / 60} minutes",
                                    color = JewaleCyan,
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                            Spacer(modifier = Modifier.height(10.dp))
                            val usedCallMins = callSummary.totalDurationSec / 60
                            val thresholdMins = callSummary.dailyDurationThresholdSec / 60
                            val callProgress = if (thresholdMins > 0) (usedCallMins.toFloat() / thresholdMins).coerceIn(0f, 1f) else 0f

                            LinearProgressIndicator(
                                progress = { callProgress },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(6.dp)
                                    .clip(RoundedCornerShape(3.dp)),
                                color = if (usedCallMins > thresholdMins) JewaleWarning else JewaleCyan,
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

    // Explicit confirmation dialog for file deletion
    if (fileToDelete != null) {
        val target = fileToDelete!!
        AlertDialog(
            onDismissRequest = { fileToDelete = null },
            title = {
                Text(text = "Confirm File Deletion", color = JewaleTextPrimary)
            },
            text = {
                Text(
                    text = "Are you sure you want to delete '${target.name}' (${target.sizeBytes / (1024 * 1024)} MB)? This will free up storage space and cannot be undone.",
                    color = JewaleTextSecondary
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        onDeleteFile(target)
                        fileToDelete = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = JewaleDanger)
                ) {
                    Text("Delete Permanently", color = Color.White)
                }
            },
            dismissButton = {
                TextButton(onClick = { fileToDelete = null }) {
                    Text("Cancel", color = JewaleTextSecondary)
                }
            },
            containerColor = JewaleNavySecondary
        )
    }

    // Explicit confirmation dialog for contact duplicate removal
    if (contactToDelete != null) {
        val target = contactToDelete!!
        AlertDialog(
            onDismissRequest = { contactToDelete = null },
            title = {
                Text(text = "Remove Duplicate Contact", color = JewaleTextPrimary)
            },
            text = {
                Text(
                    text = "Are you sure you want to remove duplicate record for '${target.name}' (${target.phoneNumbers.firstOrNull()})? The primary contact entry will remain intact.",
                    color = JewaleTextSecondary
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        onDeleteDuplicateContact(target)
                        contactToDelete = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = JewaleDanger)
                ) {
                    Text("Remove Record", color = Color.White)
                }
            },
            dismissButton = {
                TextButton(onClick = { contactToDelete = null }) {
                    Text("Cancel", color = JewaleTextSecondary)
                }
            },
            containerColor = JewaleNavySecondary
        )
    }
}
