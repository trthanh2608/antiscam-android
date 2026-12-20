package vn.antiscam.core.data.preferences

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.securityDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "antiscam_security_prefs"
)

data class SecuritySettings(
    val isOnboardingCompleted: Boolean = false,
    val emergencyPhoneNumber: String = "",
    val pinHash: String = "",
    val pinSalt: String = "",
    val quizCompletedIds: Set<String> = emptySet(),
    val quizCorrectIds: Set<String> = emptySet(),
    val quizBestScore: Int = 0
)

class SecurityPreferencesDataStore(private val context: Context) {

    val settingsFlow: Flow<SecuritySettings> = context.securityDataStore.data.map { prefs ->
        SecuritySettings(
            isOnboardingCompleted = prefs[KEY_ONBOARDING_COMPLETED] ?: false,
            emergencyPhoneNumber = prefs[KEY_EMERGENCY_PHONE] ?: "",
            pinHash = prefs[KEY_PIN_HASH] ?: "",
            pinSalt = prefs[KEY_PIN_SALT] ?: "",
            quizCompletedIds = prefs[KEY_QUIZ_COMPLETED_IDS] ?: emptySet(),
            quizCorrectIds = prefs[KEY_QUIZ_CORRECT_IDS] ?: emptySet(),
            quizBestScore = prefs[KEY_QUIZ_BEST_SCORE] ?: 0
        )
    }

    suspend fun saveOnboardingConfig(
        emergencyPhoneNumber: String,
        pinHash: String,
        pinSalt: String
    ) {
        context.securityDataStore.edit { prefs ->
            prefs[KEY_ONBOARDING_COMPLETED] = true
            prefs[KEY_EMERGENCY_PHONE] = emergencyPhoneNumber
            prefs[KEY_PIN_HASH] = pinHash
            prefs[KEY_PIN_SALT] = pinSalt
        }
    }

    suspend fun recordQuizAnswer(scenarioId: String, isCorrect: Boolean) {
        context.securityDataStore.edit { prefs ->
            val updatedCompleted = (prefs[KEY_QUIZ_COMPLETED_IDS] ?: emptySet()) + scenarioId
            val currentCorrect = prefs[KEY_QUIZ_CORRECT_IDS] ?: emptySet()
            val updatedCorrect = if (isCorrect) {
                currentCorrect + scenarioId
            } else {
                currentCorrect - scenarioId
            }
            val currentBest = prefs[KEY_QUIZ_BEST_SCORE] ?: 0
            prefs[KEY_QUIZ_COMPLETED_IDS] = updatedCompleted
            prefs[KEY_QUIZ_CORRECT_IDS] = updatedCorrect
            prefs[KEY_QUIZ_BEST_SCORE] = maxOf(currentBest, updatedCorrect.size)
        }
    }

    suspend fun resetQuizProgress() {
        context.securityDataStore.edit { prefs ->
            prefs[KEY_QUIZ_COMPLETED_IDS] = emptySet()
            prefs[KEY_QUIZ_CORRECT_IDS] = emptySet()
        }
    }

    suspend fun clearAll() {
        context.securityDataStore.edit { prefs ->
            prefs.clear()
        }
    }

    private companion object {
        val KEY_ONBOARDING_COMPLETED = booleanPreferencesKey("onboarding_completed")
        val KEY_EMERGENCY_PHONE = stringPreferencesKey("emergency_phone")
        val KEY_PIN_HASH = stringPreferencesKey("pin_hash")
        val KEY_PIN_SALT = stringPreferencesKey("pin_salt")
        val KEY_QUIZ_COMPLETED_IDS = stringSetPreferencesKey("quiz_completed_ids")
        val KEY_QUIZ_CORRECT_IDS = stringSetPreferencesKey("quiz_correct_ids")
        val KEY_QUIZ_BEST_SCORE = intPreferencesKey("quiz_best_score")
    }
}
