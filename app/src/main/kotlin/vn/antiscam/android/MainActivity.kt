package vn.antiscam.android

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import vn.antiscam.android.alert.FullScreenAlertPayload
import vn.antiscam.android.rulepack.RulepackSyncManager
import vn.antiscam.android.service.ProtectionForegroundService
import vn.antiscam.android.ui.alert.FullScreenAlertActivity
import vn.antiscam.android.ui.education.SafetyGuideScreen
import vn.antiscam.android.ui.education.ScamQuizScreen
import vn.antiscam.android.ui.family.FamilyGuardianScreen
import vn.antiscam.android.ui.guardian.AppGuardianScreen
import vn.antiscam.android.ui.home.HomeScreen
import vn.antiscam.android.ui.navigation.AppRoutes
import vn.antiscam.android.ui.onboarding.OnboardingScreen
import vn.antiscam.android.ui.privacy.AlertHistoryScreen
import vn.antiscam.android.ui.privacy.PrivacyCenterScreen
import vn.antiscam.android.ui.privacy.TrustRulesScreen
import vn.antiscam.android.ui.rescue.RescueScreen
import vn.antiscam.android.ui.scanner.ScannerScreen
import vn.antiscam.android.ui.settings.PinLockScreen
import vn.antiscam.android.ui.settings.SettingsScreen
import vn.antiscam.android.ui.theme.AntiScamTheme
import vn.antiscam.android.util.ShareIntentExtractor

class MainActivity : ComponentActivity() {

    private var pendingSharedText by mutableStateOf<String?>(null)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        pendingSharedText = extractSharedTextFromIntent(intent)

        val app = application as AntiScamApplication
        setContent {
            AntiScamTheme {
                AntiScamAppRoot(
                    app = app,
                    pendingSharedText = pendingSharedText,
                    onConsumeSharedText = { pendingSharedText = null }
                )
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        val extracted = extractSharedTextFromIntent(intent)
        if (!extracted.isNullOrBlank()) {
            pendingSharedText = extracted
        }
    }

    private fun extractSharedTextFromIntent(intent: Intent?): String? {
        if (intent == null) return null
        return ShareIntentExtractor.extractSharedText(
            action = intent.action,
            mimeType = intent.type,
            extraText = intent.getStringExtra(Intent.EXTRA_TEXT)
        )
    }
}

@Composable
private fun AntiScamAppRoot(
    app: AntiScamApplication,
    pendingSharedText: String?,
    onConsumeSharedText: () -> Unit
) {
    val container = app.container
    val settingsState by container.preferencesDataStore.settingsFlow
        .collectAsState(initial = null)

    val settings = settingsState
    if (settings == null) {
        Box(
            modifier = Modifier.fillMaxSize(),
            contentAlignment = Alignment.Center
        ) {
            CircularProgressIndicator()
        }
        return
    }

    val navController = rememberNavController()
    val startRoute = if (settings.isOnboardingCompleted) AppRoutes.HOME else AppRoutes.ONBOARDING

    LaunchedEffect(settings.isOnboardingCompleted) {
        if (settings.isOnboardingCompleted) {
            ProtectionForegroundService.startSafely(app)
        }
    }

    LaunchedEffect(pendingSharedText) {
        if (!pendingSharedText.isNullOrBlank()) {
            navController.navigate(AppRoutes.SCANNER) {
                launchSingleTop = true
            }
        }
    }

    NavHost(
        navController = navController,
        startDestination = startRoute
    ) {
        composable(AppRoutes.ONBOARDING) {
            OnboardingScreen(
                preferencesDataStore = container.preferencesDataStore,
                onCompleted = {
                    navController.navigate(AppRoutes.HOME) {
                        popUpTo(AppRoutes.ONBOARDING) { inclusive = true }
                    }
                }
            )
        }

        composable(AppRoutes.HOME) {
            HomeScreen(
                emergencyPhone = settings.emergencyPhoneNumber,
                onOpenScanner = { navController.navigate(AppRoutes.SCANNER) },
                onOpenAppGuardian = { navController.navigate(AppRoutes.APP_GUARDIAN) },
                onOpenRescue = { navController.navigate(AppRoutes.RESCUE) },
                onOpenScamQuiz = { navController.navigate(AppRoutes.SCAM_QUIZ) },
                onOpenSafetyGuide = { navController.navigate(AppRoutes.SAFETY_GUIDE) },
                onOpenFamilyGuardian = { navController.navigate(AppRoutes.FAMILY_GUARDIAN) },
                onPracticeAlert = {
                    val sampleIntent = Intent(app, FullScreenAlertActivity::class.java).apply {
                        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                        FullScreenAlertPayload(
                            title = "TẬP DƯỢT CẢNH BÁO (MẪU THỬ)",
                            score = 92,
                            reasons = listOf(
                                "Đây là màn hình tập dượt để bố mẹ làm quen.",
                                "Khi gặp cảnh báo thật, hãy bình tĩnh bấm Gọi người thân."
                            ),
                            potentialImpact = "Kẻ gian thật sẽ cố dọa nạt để bạn vội bấm cài đặt " +
                                "hoặc đọc mã OTP.",
                            sourceType = "PRACTICE"
                        ).putIntoIntent(this)
                    }
                    app.startActivity(sampleIntent)
                },
                onOpenSettings = {
                    if (settings.pinHash.isNotBlank()) {
                        navController.navigate(AppRoutes.SETTINGS_PIN)
                    } else {
                        navController.navigate(AppRoutes.SETTINGS)
                    }
                }
            )
        }

        composable(AppRoutes.RESCUE) {
            RescueScreen(
                emergencyPhone = settings.emergencyPhoneNumber,
                onOpenAppGuardian = { navController.navigate(AppRoutes.APP_GUARDIAN) },
                onBack = { navController.popBackStack() }
            )
        }

        composable(AppRoutes.SCAM_QUIZ) {
            ScamQuizScreen(
                repository = container.scamEducationRepository,
                preferencesDataStore = container.preferencesDataStore,
                settings = settings,
                onOpenSafetyGuide = { navController.navigate(AppRoutes.SAFETY_GUIDE) },
                onBack = { navController.popBackStack() }
            )
        }

        composable(AppRoutes.SAFETY_GUIDE) {
            SafetyGuideScreen(
                onBack = { navController.popBackStack() }
            )
        }

        composable(AppRoutes.FAMILY_GUARDIAN) {
            FamilyGuardianScreen(
                settings = settings,
                familyGuardianDao = container.familyGuardianDao,
                alertHistoryDao = container.alertHistoryDao,
                preferencesDataStore = container.preferencesDataStore,
                onBack = { navController.popBackStack() }
            )
        }

        composable(AppRoutes.APP_GUARDIAN) {
            AppGuardianScreen(
                auditor = container.packageSecurityAuditor,
                trustedAppDao = container.trustedAppDao,
                onBack = { navController.popBackStack() }
            )
        }

        composable(AppRoutes.SCANNER) {
            ScannerScreen(
                detectionEngine = container.scamDetectionEngine,
                alertHistoryDao = container.alertHistoryDao,
                privacyVaultRepository = container.privacyVaultRepository,
                emergencyPhone = settings.emergencyPhoneNumber,
                initialSharedText = pendingSharedText,
                onConsumeSharedText = onConsumeSharedText,
                onBack = {
                    if (!navController.popBackStack()) {
                        navController.navigate(AppRoutes.HOME)
                    }
                }
            )
        }

        composable(AppRoutes.SETTINGS_PIN) {
            PinLockScreen(
                expectedHashBase64 = settings.pinHash,
                expectedSaltBase64 = settings.pinSalt,
                onUnlocked = {
                    navController.navigate(AppRoutes.SETTINGS) {
                        popUpTo(AppRoutes.SETTINGS_PIN) { inclusive = true }
                    }
                },
                onBack = { navController.popBackStack() }
            )
        }

        composable(AppRoutes.SETTINGS) {
            SettingsScreen(
                settings = settings,
                alertHistoryDao = container.alertHistoryDao,
                preferencesDataStore = container.preferencesDataStore,
                rulepackSyncManager = container.rulepackSyncManager,
                onOpenAlertHistory = { navController.navigate(AppRoutes.ALERT_HISTORY) },
                onOpenTrustRules = { navController.navigate(AppRoutes.TRUST_RULES) },
                onOpenFamilyGuardian = { navController.navigate(AppRoutes.FAMILY_GUARDIAN) },
                onOpenPrivacyCenter = { navController.navigate(AppRoutes.PRIVACY_CENTER) },
                onReopenOnboarding = {
                    navController.navigate(AppRoutes.ONBOARDING) {
                        popUpTo(AppRoutes.HOME) { inclusive = false }
                    }
                },
                onBack = { navController.popBackStack() }
            )
        }

        composable(AppRoutes.ALERT_HISTORY) {
            AlertHistoryScreen(
                repository = container.privacyVaultRepository,
                onBack = { navController.popBackStack() }
            )
        }

        composable(AppRoutes.TRUST_RULES) {
            TrustRulesScreen(
                repository = container.privacyVaultRepository,
                onBack = { navController.popBackStack() }
            )
        }

        composable(AppRoutes.PRIVACY_CENTER) {
            PrivacyCenterScreen(
                settings = settings,
                repository = container.privacyVaultRepository,
                onDataWiped = {
                    RulepackSyncManager.cancelPeriodicSync(app)
                    container.rulepackSyncManager.clearDownloadedRulepack()
                    navController.navigate(AppRoutes.ONBOARDING) {
                        popUpTo(0) { inclusive = true }
                    }
                },
                onBack = { navController.popBackStack() }
            )
        }
    }
}
