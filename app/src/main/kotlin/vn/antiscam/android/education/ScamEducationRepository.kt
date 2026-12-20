package vn.antiscam.android.education

import android.content.Context

/**
 * Loads the bundled 20 offline Vietnamese scam simulation scenarios from app assets.
 */
class ScamEducationRepository(private val context: Context) {

    private val cachedScenarios: List<ScamQuizScenario> by lazy {
        val rawJson = context.assets.open(SCENARIOS_ASSET)
            .bufferedReader(Charsets.UTF_8)
            .use { it.readText() }
        ScamScenarioParser.parseList(rawJson)
    }

    fun getScenarios(): List<ScamQuizScenario> = cachedScenarios

    private companion object {
        const val SCENARIOS_ASSET = "scam_education_scenarios.json"
    }
}
