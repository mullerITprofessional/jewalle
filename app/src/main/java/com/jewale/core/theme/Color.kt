package com.jewale.core.theme

import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color

// Primary Jewale Palette
val JewaleNavyBackground = Color(0xFF050B1A)
val JewaleNavySecondary = Color(0xFF09152B)
val JewaleCardBackground = Color(0xFF0D1B36)
val JewaleCardBorder = Color(0xFF1A2F5A)
val JewaleCardBorderLight = Color(0xFF24417A)

// Primary Accent & Neon/Glow
val JewalePrimaryBlue = Color(0xFF1769FF)
val JewaleElectricBlue = Color(0xFF168BFF)
val JewaleCyan = Color(0xFF00D9F5)
val JewaleCyanGlow = Color(0x3300D9F5)
val JewaleBlueGlow = Color(0x331769FF)

// Text Colors
val JewaleTextPrimary = Color(0xFFF5F8FF)
val JewaleTextSecondary = Color(0xFF91A5C4)
val JewaleTextMuted = Color(0xFF5B7398)

// Status Colors
val JewaleSuccess = Color(0xFF24D18B)
val JewaleSuccessContainer = Color(0x2224D18B)
val JewaleWarning = Color(0xFFFFB020)
val JewaleWarningContainer = Color(0x22FFB020)
val JewaleDanger = Color(0xFFFF4559)
val JewaleDangerContainer = Color(0x22FF4559)
val JewaleInfo = Color(0xFF168BFF)
val JewaleInfoContainer = Color(0x22168BFF)

// Gradients
val JewalePrimaryGradient = Brush.horizontalGradient(
    colors = listOf(JewalePrimaryBlue, JewaleCyan)
)

val JewaleCardGradient = Brush.verticalGradient(
    colors = listOf(JewaleCardBackground, JewaleNavySecondary)
)

val JewaleDangerGradient = Brush.horizontalGradient(
    colors = listOf(Color(0xFFFF334B), Color(0xFFFF6B7D))
)
