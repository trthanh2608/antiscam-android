package vn.antiscam.android

import java.io.File
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ManifestComplianceTest {

    @Test
    fun `v1_1 manifest forbids high-risk permissions and configures modules 1, 2, and 6`() {
        val manifestFile = listOf(
            File("src/main/AndroidManifest.xml"),
            File("app/src/main/AndroidManifest.xml")
        ).firstOrNull { it.exists() }
            ?: error("Could not locate app/src/main/AndroidManifest.xml")

        val content = manifestFile.readText()

        assertTrue(
            "v1.1 declares INTERNET exclusively for opt-in one-way signed rulepack sync",
            content.contains("android.permission.INTERNET")
        )
        assertFalse(
            "MUST NOT declare BIND_ACCESSIBILITY_SERVICE",
            content.contains("BIND_ACCESSIBILITY_SERVICE")
        )
        assertFalse(
            "MUST NOT declare CALL_PHONE",
            content.contains("android.permission.CALL_PHONE")
        )
        assertFalse(
            "MUST NOT declare READ_SMS",
            content.contains("android.permission.READ_SMS")
        )
        assertTrue(
            "Manifest must disable allowBackup",
            content.contains("""android:allowBackup="false"""")
        )
        assertTrue(
            "Manifest must declare Share Sheet ACTION_SEND filter",
            content.contains("android.intent.action.SEND")
        )
        assertTrue(
            "Manifest must declare ScamNotificationListener service",
            content.contains("ScamNotificationListener")
        )
        assertTrue(
            "ScamNotificationListener must be protected by BIND_NOTIFICATION_LISTENER_SERVICE",
            content.contains("android.permission.BIND_NOTIFICATION_LISTENER_SERVICE")
        )
        val listenerRegex = Regex(
            """android:name="\.service\.ScamNotificationListener"[\s\S]*?android:exported="true""""
        )
        assertTrue(
            "ScamNotificationListener must have android:exported=\"true\" for system binding",
            listenerRegex.containsMatchIn(content)
        )
        assertTrue(
            "Manifest must declare ProtectionForegroundService",
            content.contains("ProtectionForegroundService")
        )
        assertTrue(
            "ProtectionForegroundService must declare specialUse type and subtype property",
            content.contains("""android:foregroundServiceType="specialUse"""") &&
                content.contains("PROPERTY_SPECIAL_USE_FGS_SUBTYPE")
        )
        assertTrue(
            "Manifest must declare BootReceiver and PackageAddedReceiver",
            content.contains("BootReceiver") && content.contains("PackageAddedReceiver")
        )
        assertTrue(
            "Manifest must declare USE_FULL_SCREEN_INTENT and FullScreenAlertActivity",
            content.contains("android.permission.USE_FULL_SCREEN_INTENT") &&
                content.contains("FullScreenAlertActivity")
        )
    }
}
