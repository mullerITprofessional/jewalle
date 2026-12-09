package com.jewale.feature.scanner

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.core.*
import androidx.compose.foundation.Canvas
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
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.jewale.core.components.JewaleFilterChip
import com.jewale.core.components.JewalePrimaryButton
import com.jewale.core.components.JewaleSecondaryButton
import com.jewale.core.model.ScanResult
import com.jewale.core.model.ScanStatus
import com.jewale.core.theme.*

@Composable
fun ScannerScreen(
    scanResults: List<ScanResult>,
    isScanning: Boolean,
    progress: Float,
    statusText: String,
    onStartScan: (Uri) -> Unit,
    onScanInstalledApps: () -> Unit,
    onCancelScan: () -> Unit,
    onBackClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    var selectedCategory by remember { mutableStateOf("APK") }

    val filePicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent()
    ) { uri: Uri? ->
        if (uri != null) {
            onStartScan(uri)
        }
    }

    // Radar pulsation animation
    val infiniteTransition = rememberInfiniteTransition(label = "RadarPulse")
    val pulseRadius by infiniteTransition.animateFloat(
        initialValue = 40f,
        targetValue = 90f,
        animationSpec = infiniteRepeatable(
            animation = tween(1800, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "Pulse"
    )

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
                    text = "Security Scanner",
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
            // Category Chips: APK, Files, Apps
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    listOf("APK", "Files", "Apps").forEach { cat ->
                        JewaleFilterChip(
                            text = cat,
                            isSelected = (selectedCategory == cat),
                            onClick = { selectedCategory = cat }
                        )
                    }
                }
            }

            // Radar Scanner Graphic
            item {
                Spacer(modifier = Modifier.height(6.dp))
                Box(
                    modifier = Modifier
                        .size(180.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        drawCircle(
                            color = JewaleElectricBlue.copy(alpha = 0.2f),
                            radius = size.minDimension / 2f,
                            style = Stroke(width = 2.dp.toPx())
                        )
                        drawCircle(
                            color = JewaleCyan.copy(alpha = 0.35f),
                            radius = size.minDimension / 2.6f,
                            style = Stroke(width = 2.dp.toPx())
                        )

                        if (isScanning) {
                            drawCircle(
                                color = JewaleCyan.copy(alpha = (1f - (pulseRadius / 90f)).coerceIn(0f, 0.8f)),
                                radius = pulseRadius.dp.toPx(),
                                style = Stroke(width = 3.dp.toPx())
                            )
                        }
                    }

                    Box(
                        modifier = Modifier
                            .size(76.dp)
                            .clip(CircleShape)
                            .background(JewaleCardBackground)
                            .border(2.dp, JewaleCyan, CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.Search,
                            contentDescription = null,
                            tint = JewaleCyan,
                            modifier = Modifier.size(36.dp)
                        )
                    }
                }
            }

            // Status Text and Progress
            item {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = if (isScanning) "Scanning..." else "Scanner Ready",
                        color = JewaleTextPrimary,
                        fontSize = 17.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Spacer(modifier = Modifier.height(3.dp))
                    Text(
                        text = statusText,
                        color = JewaleTextSecondary,
                        fontSize = 12.sp
                    )
                }
            }

            // Progress Bar
            item {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    LinearProgressIndicator(
                        progress = { progress },
                        modifier = Modifier
                            .fillMaxWidth(0.85f)
                            .height(6.dp)
                            .clip(RoundedCornerShape(3.dp)),
                        color = JewaleCyan,
                        trackColor = JewaleCardBackground
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "${(progress * 100).toInt()}%",
                        color = JewaleCyan,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }

            // Action Buttons
            item {
                Column(
                    modifier = Modifier.fillMaxWidth(0.88f),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    if (isScanning) {
                        JewaleSecondaryButton(
                            text = "Cancel Scan",
                            onClick = onCancelScan
                        )
                    } else {
                        JewalePrimaryButton(
                            text = "Select APK / File to Scan",
                            icon = Icons.Default.FileOpen,
                            onClick = { filePicker.launch("*/*") }
                        )

                        JewaleSecondaryButton(
                            text = "Deep Scan All Installed Apps",
                            icon = Icons.Default.Security,
                            onClick = onScanInstalledApps
                        )
                    }
                }
            }

            // Scan Results History Section
            if (scanResults.isNotEmpty()) {
                item {
                    Spacer(modifier = Modifier.height(10.dp))
                    Text(
                        text = "Scan History (${scanResults.size})",
                        color = JewaleTextPrimary,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.fillMaxWidth()
                    )
                }

                items(scanResults) { result ->
                    ScanResultRow(result = result)
                }
            }

            item {
                Spacer(modifier = Modifier.height(20.dp))
            }
        }
    }
}

@Composable
fun ScanResultRow(result: ScanResult, modifier: Modifier = Modifier) {
    val (statusColor, statusIcon) = when (result.status) {
        ScanStatus.SAFE -> Pair(JewaleSuccess, Icons.Default.CheckCircle)
        ScanStatus.SUSPICIOUS -> Pair(JewaleWarning, Icons.Default.Warning)
        ScanStatus.MALICIOUS -> Pair(JewaleDanger, Icons.Default.Error)
        else -> Pair(JewaleTextSecondary, Icons.Default.Info)
    }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(JewaleCardBackground)
            .border(1.dp, JewaleCardBorder, RoundedCornerShape(12.dp))
            .padding(12.dp)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.fillMaxWidth()
        ) {
            Icon(
                imageVector = statusIcon,
                contentDescription = null,
                tint = statusColor,
                modifier = Modifier.size(24.dp)
            )

            Spacer(modifier = Modifier.width(12.dp))

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = result.fileName,
                    color = JewaleTextPrimary,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.SemiBold
                )
                Text(
                    text = "SHA-256: ${result.sha256.take(16)}...",
                    color = JewaleTextSecondary,
                    fontSize = 11.sp
                )
                if (result.extractedPackageName != null) {
                    Text(
                        text = "Package: ${result.extractedPackageName}",
                        color = JewaleCyan,
                        fontSize = 11.sp
                    )
                }
            }

            Text(
                text = result.status.name,
                color = statusColor,
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold
            )
        }
    }
}
