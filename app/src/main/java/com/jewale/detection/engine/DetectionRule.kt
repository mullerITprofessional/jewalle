package com.jewale.detection.engine

import com.jewale.core.model.NetworkConnection
import com.jewale.core.model.SecurityFinding
import com.jewale.core.model.Severity

interface DetectionRule {
    val ruleId: String
    val name: String
    val description: String
    val defaultSeverity: Severity

    fun evaluate(connection: NetworkConnection): SecurityFinding?
}
