package com.jewale.detection.rules

import com.jewale.core.model.AppSecurityInfo
import com.jewale.core.model.RiskLevel

object PermissionRiskAnalyzer {

    data class AppRiskEvaluation(
        val riskScore: Int,
        val riskLevel: RiskLevel,
        val explanations: List<String>
    )

    fun evaluate(app: AppSecurityInfo): AppRiskEvaluation {
        val perms = (app.requestedPermissions + app.grantedPermissions).map { it.lowercase() }.toSet()
        val explanations = mutableListOf<String>()
        var score = 0

        val hasAccessibility = perms.any { it.contains("bind_accessibility_service") || it.contains("accessibility") }
        val hasOverlay = perms.any { it.contains("system_alert_window") }
        val hasSms = perms.any { it.contains("sms") }
        val hasInternet = perms.any { it.contains("internet") }
        val hasInstall = perms.any { it.contains("request_install_packages") || it.contains("install_packages") }
        val hasLocation = perms.any { it.contains("location") }
        val hasAudio = perms.any { it.contains("record_audio") }
        val hasCamera = perms.any { it.contains("camera") }
        val hasContacts = perms.any { it.contains("contacts") }

        if (hasAccessibility && hasOverlay) {
            score += 45
            explanations.add("Declares both Accessibility and Screen Overlay: high risk combination for UI overlays or clickjacking.")
        }

        if (hasSms && hasInternet) {
            score += 30
            explanations.add("Declares SMS access and Internet connectivity: sensitive to OTP interception or SMS exfiltration.")
        }

        if (hasInstall) {
            score += 20
            explanations.add("Can request installation of unknown application packages.")
        }

        if (hasCamera && hasAudio && hasLocation) {
            score += 25
            explanations.add("Combines Camera, Microphone, and Location capabilities.")
        }

        if (hasContacts && hasInternet) {
            score += 15
            explanations.add("Has access to personal Contacts along with Internet permission.")
        }

        // System apps receive baseline trust discount unless critical
        if (app.isSystemApp) {
            score = (score * 0.4).toInt()
        }

        val finalScore = score.coerceIn(0, 100)
        val level = when {
            finalScore >= 70 -> RiskLevel.CRITICAL
            finalScore >= 50 -> RiskLevel.HIGH
            finalScore >= 25 -> RiskLevel.MEDIUM
            finalScore >= 10 -> RiskLevel.LOW
            else -> RiskLevel.SAFE
        }

        return AppRiskEvaluation(
            riskScore = finalScore,
            riskLevel = level,
            explanations = explanations
        )
    }
}
