package vn.antiscam.core.security.engine

import vn.antiscam.core.security.analyzer.TextPsychologyAnalyzer
import vn.antiscam.core.security.analyzer.UrlAnalyzer
import vn.antiscam.core.security.analyzer.VnScenarioMatcher
import vn.antiscam.core.security.model.RiskReport
import vn.antiscam.core.security.model.ScanTextRequest
import vn.antiscam.core.security.registry.OfficialDomainRegistry
import vn.antiscam.core.security.rulepack.RulepackPayload

/**
 * Pure Kotlin facade orchestrating URL analysis, psychological manipulation detection,
 * Vietnamese scam scenario matching, scoring aggregation, and plain-Vietnamese explainability.
 */
class ScamDetectionEngine(
    private val urlAnalyzer: UrlAnalyzer = UrlAnalyzer(),
    private val psychologyAnalyzer: TextPsychologyAnalyzer = TextPsychologyAnalyzer(),
    private val scenarioMatcher: VnScenarioMatcher = VnScenarioMatcher(),
    private val riskScoreAggregator: RiskScoreAggregator = RiskScoreAggregator(),
    private val explainabilityFormatter: ExplainabilityFormatter = ExplainabilityFormatter(),
    private val rulepackProvider: () -> RulepackPayload? = { null }
) {

    fun analyzeText(request: ScanTextRequest): RiskReport {
        val activeRulepack = rulepackProvider()
        val effectiveRequest = if (activeRulepack != null) {
            request.copy(
                userBlacklistedEntries = request.userBlacklistedEntries +
                    activeRulepack.extraBlacklistedDomains,
                userWhitelistedDomains = request.userWhitelistedDomains +
                    activeRulepack.extraOfficialDomains
            )
        } else {
            request
        }

        val initialUrlResult = urlAnalyzer.analyze(
            effectiveRequest,
            hasThreatOrOfferContext = false
        )
        val psySignals = psychologyAnalyzer.analyze(effectiveRequest.text, initialUrlResult)
        val scnSignals = scenarioMatcher.analyze(
            effectiveRequest.text,
            initialUrlResult,
            psySignals
        )

        val hasContext = psySignals.isNotEmpty() || scnSignals.isNotEmpty()
        val finalUrlResult = if (hasContext &&
            initialUrlResult.extractedUrls.any {
                OfficialDomainRegistry.isRedirectMessagingDomain(it.normalizedHost)
            }
        ) {
            urlAnalyzer.analyze(effectiveRequest, hasThreatOrOfferContext = true)
        } else {
            initialUrlResult
        }

        val allSignals = (finalUrlResult.signals + psySignals + scnSignals).distinctBy { it.id }
        val isFullyWhitelisted = finalUrlResult.isAllUrlsWhitelisted &&
            psySignals.isEmpty() &&
            scnSignals.isEmpty()

        val aggregated = riskScoreAggregator.aggregate(
            signals = allSignals,
            isFullyWhitelisted = isFullyWhitelisted
        )

        return explainabilityFormatter.format(aggregated, allSignals)
    }
}
