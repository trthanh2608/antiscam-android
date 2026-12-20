package vn.antiscam.android.guardian

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ApkScanDebouncerTest {

    @Test
    fun `suppresses duplicate apk path scans within 10 seconds and allows after expiry`() {
        var now = 100_000L
        val debouncer = ApkScanDebouncer(nowMs = { now }, debounceMs = 10_000L)

        assertTrue(debouncer.shouldScan("/storage/emulated/0/Download/vneid.apk"))
        now += 4_000L
        assertFalse(debouncer.shouldScan("/storage/emulated/0/Download/vneid.apk"))

        now += 6_000L
        assertTrue(debouncer.shouldScan("/storage/emulated/0/Download/vneid.apk"))
    }

    @Test
    fun `tracks distinct apk paths independently`() {
        val debouncer = ApkScanDebouncer(nowMs = { 50_000L })

        assertTrue(debouncer.shouldScan("/Download/a.apk"))
        assertTrue(debouncer.shouldScan("/Download/b.apk"))
        assertFalse(debouncer.shouldScan("/Download/a.apk"))
    }
}
