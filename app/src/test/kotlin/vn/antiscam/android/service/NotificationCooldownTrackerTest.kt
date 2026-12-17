package vn.antiscam.android.service

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class NotificationCooldownTrackerTest {

    @Test
    fun `suppresses identical notification within 5 minute cooldown and allows after expiry`() {
        var now = 1_000_000L
        val tracker = NotificationCooldownTracker(
            nowMs = { now },
            cooldownMs = 300_000L
        )

        assertTrue(tracker.shouldProcess("com.zing.zalo", "Bam link vneid-gov.vn ngay"))
        now += 60_000L
        assertFalse(tracker.shouldProcess("com.zing.zalo", "Bam link vneid-gov.vn ngay"))

        now += 240_000L
        assertTrue(tracker.shouldProcess("com.zing.zalo", "Bam link vneid-gov.vn ngay"))
    }

    @Test
    fun `tracks different packages and contents independently`() {
        val tracker = NotificationCooldownTracker(nowMs = { 5_000L })

        assertTrue(tracker.shouldProcess("com.zing.zalo", "Tin nhan 1"))
        assertTrue(tracker.shouldProcess("com.google.android.apps.messaging", "Tin nhan 1"))
        assertTrue(tracker.shouldProcess("com.zing.zalo", "Tin nhan 2"))
        assertFalse(tracker.shouldProcess("com.zing.zalo", "Tin nhan 1"))
    }

    @Test
    fun `evicts oldest entry when exceeding maxEntries`() {
        var now = 10_000L
        val tracker = NotificationCooldownTracker(
            nowMs = { now },
            maxEntries = 2
        )

        assertTrue(tracker.shouldProcess("pkg", "msg1"))
        now += 100
        assertTrue(tracker.shouldProcess("pkg", "msg2"))
        now += 100
        assertTrue(tracker.shouldProcess("pkg", "msg3"))

        // msg1 was evicted when msg3 entered, so it is processed again
        assertTrue(tracker.shouldProcess("pkg", "msg1"))
    }
}
