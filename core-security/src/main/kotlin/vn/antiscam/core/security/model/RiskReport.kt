package vn.antiscam.core.security.model

/**
 * Overall risk classification derived from the 0..100 risk score.
 */
enum class RiskLevel {
    SAFE,
    CAUTION,
    HIGH,
    CRITICAL,
}

/**
 * Signal groups defined in docs/04_DETECTION_SPEC.md.
 */
enum class SignalCategory {
    URL,
    PSYCHOLOGY,
    SCENARIO,
    APK,
    IMPERSONATION,
}

/**
 * Individual detection rule hit with plain-Vietnamese explanation for elderly users.
 */
data class TriggeredSignal(
    val id: String,
    val category: SignalCategory,
    val weight: Int,
    val reasonVi: String,
)

/**
 * Explainable output contract answering the 4 core user questions.
 */
data class RiskReport(
    val score: Int,
    val level: RiskLevel,
    val triggeredSignalIds: List<String>,
    val reasons: List<String>,
    val potentialImpact: String,
    val recommendedActions: List<String>,
    val supportGuidance: String,
)
