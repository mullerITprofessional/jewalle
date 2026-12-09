package com.jewale.core.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Error
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.jewale.core.model.RiskLevel
import com.jewale.core.model.Severity
import com.jewale.core.theme.*

@Composable
fun ProtectedStatusBadge(
    isProtected: Boolean = true,
    modifier: Modifier = Modifier
) {
    val bgColor = if (isProtected) Color(0x1F24D18B) else Color(0x1FFF4559)
    val borderColor = if (isProtected) JewaleSuccess else JewaleDanger
    val text = if (isProtected) "Protected" else "At Risk"

    Row(
        modifier = modifier
            .background(bgColor, RoundedCornerShape(20.dp))
            .border(1.dp, borderColor.copy(alpha = 0.5f), RoundedCornerShape(20.dp))
            .padding(horizontal = 10.dp, vertical = 5.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Icon(
            imageVector = if (isProtected) Icons.Default.Shield else Icons.Default.Warning,
            contentDescription = null,
            tint = borderColor,
            modifier = Modifier.size(13.dp)
        )
        Text(
            text = text,
            color = borderColor,
            fontSize = 12.sp,
            fontWeight = FontWeight.SemiBold
        )
    }
}

@Composable
fun SeverityBadge(
    severity: Severity,
    modifier: Modifier = Modifier
) {
    val (bgColor, textColor, icon) = when (severity) {
        Severity.CRITICAL -> Triple(Color(0x33FF4559), JewaleDanger, Icons.Default.Error)
        Severity.HIGH -> Triple(Color(0x33FFB020), JewaleWarning, Icons.Default.Warning)
        Severity.MEDIUM -> Triple(Color(0x33168BFF), JewaleElectricBlue, Icons.Default.Warning)
        Severity.LOW -> Triple(Color(0x2200D9F5), JewaleCyan, Icons.Default.CheckCircle)
        Severity.INFO -> Triple(Color(0x2291A5C4), JewaleTextSecondary, Icons.Default.Shield)
    }

    Row(
        modifier = modifier
            .background(bgColor, RoundedCornerShape(12.dp))
            .padding(horizontal = 8.dp, vertical = 3.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = textColor,
            modifier = Modifier.size(11.dp)
        )
        Text(
            text = severity.name,
            color = textColor,
            fontSize = 10.sp,
            fontWeight = FontWeight.Bold
        )
    }
}

@Composable
fun RiskBadge(
    level: RiskLevel,
    modifier: Modifier = Modifier
) {
    val (color, label) = when (level) {
        RiskLevel.SAFE -> Pair(JewaleSuccess, "Safe")
        RiskLevel.LOW -> Pair(JewaleCyan, "Low")
        RiskLevel.MEDIUM -> Pair(JewaleWarning, "Warning")
        RiskLevel.HIGH, RiskLevel.CRITICAL -> Pair(JewaleDanger, "Threat")
    }

    Box(
        modifier = modifier
            .background(color.copy(alpha = 0.15f), RoundedCornerShape(10.dp))
            .border(1.dp, color.copy(alpha = 0.4f), RoundedCornerShape(10.dp))
            .padding(horizontal = 7.dp, vertical = 3.dp)
    ) {
        Text(
            text = label,
            color = color,
            fontSize = 11.sp,
            fontWeight = FontWeight.SemiBold
        )
    }
}
