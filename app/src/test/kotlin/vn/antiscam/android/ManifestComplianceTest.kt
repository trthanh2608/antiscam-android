package vn.antiscam.android

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

class ManifestComplianceTest {

    @Test
    fun `v1 manifest must not declare INTERNET or BIND_ACCESSIBILITY_SERVICE`() {
        val manifestFile = listOf(
            File("src/main/AndroidManifest.xml"),
            File("app/src/main/AndroidManifest.xml"),
        ).firstOrNull { it.exists() }
            ?: error("Could not locate app/src/main/AndroidManifest.xml")

        val content = manifestFile.readText()

        assertFalse(
            "v1.0 MUST NOT declare android.permission.INTERNET",
            content.contains("android.permission.INTERNET"),
        )
        assertFalse(
            "v1.0 MUST NOT declare BIND_ACCESSIBILITY_SERVICE",
            content.contains("BIND_ACCESSIBILITY_SERVICE"),
        )
        assertFalse(
            "v1.0 MUST NOT declare CALL_PHONE",
            content.contains("android.permission.CALL_PHONE"),
        )
        assertTrue(
            "Manifest must disable allowBackup",
            content.contains("""android:allowBackup="false""""),
        )
    }
}
