package vn.antiscam.core.security.rulepack

/**
 * Signed offline overlay extending the built-in scam detection registries without
 * requiring an app store update.
 */
data class RulepackPayload(
    val version: Int,
    val releasedAt: String,
    val extraBlacklistedDomains: Set<String> = emptySet(),
    val extraOfficialDomains: Set<String> = emptySet(),
    val extraHighRiskTlds: Set<String> = emptySet()
)

/**
 * Raw JSON payload paired with its detached Base64 Ed25519 signature.
 */
data class SignedRulepackEnvelope(
    val payloadJson: String,
    val signatureBase64: String
)

/**
 * Result of authenticating and validating an incoming signed rulepack.
 */
sealed interface RulepackVerificationResult {
    data class Valid(val payload: RulepackPayload, val rawJson: String) : RulepackVerificationResult
    data class InvalidSignature(val reason: String) : RulepackVerificationResult
    data class DowngradeRejected(
        val currentVersion: Int,
        val incomingVersion: Int
    ) : RulepackVerificationResult
    data class MalformedPayload(val reason: String) : RulepackVerificationResult
}
