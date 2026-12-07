package com.ahmedsamy.imagetype

import com.ahmedsamy.imagetype.data.local.SmartPromptRecord
import com.ahmedsamy.imagetype.data.local.SmartPromptStore
import com.ahmedsamy.imagetype.data.local.SmartPromptType
import com.ahmedsamy.imagetype.util.SmartPromptManager
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class SmartPromptManagerTest {

    private val day = SmartPromptManager.DAY_MS
    private val hour = 60L * 60L * 1000L

    @Test
    fun firstOpen_isStampedOnceAndNeverMoves() = runBlocking {
        val store = FakeSmartPromptStore(firstOpenAt = 0L)
        val manager = SmartPromptManager(store) { 1_000L }

        assertEquals(1_000L, manager.evaluate(totalUsage = 0, streakDays = 0, now = 1_000L).let { store.storedFirstOpenAt })
        assertEquals(1_000L, store.storedFirstOpenAt)
    }

    @Test
    fun onboardingSuppression_neverEvaluatesDuringWelcomeOrGuide() {
        assertFalse(SmartPromptManager.canEvaluatePrompts(hasSeenWelcome = false, guideVisible = false))
        assertFalse(SmartPromptManager.canEvaluatePrompts(hasSeenWelcome = true, guideVisible = true))
        assertTrue(SmartPromptManager.canEvaluatePrompts(hasSeenWelcome = true, guideVisible = false))
    }

    @Test
    fun rating_triggersAtExactlyTwoDays() = runBlocking {
        val now = 10 * day
        val store = FakeSmartPromptStore(firstOpenAt = now - 2 * day)
        val manager = SmartPromptManager(store) { now }

        assertEquals(SmartPromptType.RATING, manager.evaluate(totalUsage = 0, streakDays = 0, now = now))
    }

    @Test
    fun rating_doesNotTriggerBeforeTwoDaysOrUsageMilestone() = runBlocking {
        val now = 10 * day
        val store = FakeSmartPromptStore(firstOpenAt = now - 2 * day + 1)
        val manager = SmartPromptManager(store) { now }

        assertNull(manager.evaluate(totalUsage = 2, streakDays = 0, now = now))
        assertEquals(SmartPromptType.RATING, manager.evaluate(totalUsage = 3, streakDays = 0, now = now))
    }

    @Test
    fun rating_triggersAtUsageMilestoneBeforeTwoDays() = runBlocking {
        val now = 10 * day
        val store = FakeSmartPromptStore(firstOpenAt = now - 1 * day)
        val manager = SmartPromptManager(store) { now }

        assertEquals(SmartPromptType.RATING, manager.evaluate(totalUsage = 3, streakDays = 0, now = now))
    }

    @Test
    fun sharing_triggersAtTenSavedSharedImages() = runBlocking {
        val now = 10 * day
        val store = FakeSmartPromptStore(firstOpenAt = now - day)
        val manager = SmartPromptManager(store) { now }
        store.retire(SmartPromptType.RATING, now)

        assertNull(manager.evaluate(totalUsage = 9, streakDays = 0, now = now))
        assertEquals(SmartPromptType.SHARE, manager.evaluate(totalUsage = 10, streakDays = 0, now = now))
    }

    @Test
    fun sharing_triggersOnThreeDayStreak() = runBlocking {
        val now = 10 * day
        val store = FakeSmartPromptStore(firstOpenAt = now - day)
        val manager = SmartPromptManager(store) { now }
        store.retire(SmartPromptType.RATING, now)

        assertEquals(SmartPromptType.SHARE, manager.evaluate(totalUsage = 0, streakDays = 3, now = now))
    }

    @Test
    fun support_triggersAtExactlySevenDays() = runBlocking {
        val now = 20 * day
        val store = FakeSmartPromptStore(firstOpenAt = now - 7 * day)
        val manager = SmartPromptManager(store) { now }
        store.retire(SmartPromptType.RATING, now)

        assertEquals(SmartPromptType.SUPPORT, manager.evaluate(totalUsage = 0, streakDays = 0, now = now))
    }

    @Test
    fun globalCooldown_blocksEveryTypeForFortyEightHours() = runBlocking {
        val now = 30 * day
        val store = FakeSmartPromptStore(firstOpenAt = now - 10 * day)
        val manager = SmartPromptManager(store) { now }

        assertEquals(SmartPromptType.RATING, manager.evaluate(totalUsage = 20, streakDays = 5, now = now))
        assertNull(manager.evaluate(totalUsage = 20, streakDays = 5, now = now + 47 * hour))
        // A different type must also stay quiet during the global cooldown.
        store.retire(SmartPromptType.RATING, now)
        assertNull(manager.evaluate(totalUsage = 20, streakDays = 5, now = now + 47 * hour))
    }

    @Test
    fun threeDismissalsExhaustThePromptPermanently() = runBlocking {
        val now = 40 * day
        val store = FakeSmartPromptStore(firstOpenAt = now)
        val manager = SmartPromptManager(store) { now }

        val first = manager.evaluate(totalUsage = 3, streakDays = 0, now = now)
        assertEquals(SmartPromptType.RATING, first)
        manager.recordDismissal(SmartPromptType.RATING, now)

        val second = manager.evaluate(totalUsage = 3, streakDays = 0, now = now + 49 * hour)
        assertEquals(SmartPromptType.RATING, second)
        manager.recordDismissal(SmartPromptType.RATING, now + 49 * hour)

        val third = manager.evaluate(totalUsage = 3, streakDays = 0, now = now + 98 * hour)
        assertEquals(SmartPromptType.RATING, third)
        manager.recordDismissal(SmartPromptType.RATING, now + 98 * hour)

        assertNull(manager.evaluate(totalUsage = 3, streakDays = 0, now = now + 150 * hour))
    }

    @Test
    fun primaryActionRetiresPermanently() = runBlocking {
        val now = 20 * day
        val store = FakeSmartPromptStore(firstOpenAt = now - 2 * day)
        val manager = SmartPromptManager(store) { now }

        manager.retire(SmartPromptType.RATING, now)

        assertNull(manager.evaluate(totalUsage = 0, streakDays = 0, now = now + 2 * day))
    }

    @Test
    fun dontShowAgainRetiresPermanently() = runBlocking {
        val now = 20 * day
        val store = FakeSmartPromptStore(firstOpenAt = now)
        val manager = SmartPromptManager(store) { now }

        manager.retire(SmartPromptType.RATING, now)

        assertNull(manager.evaluate(totalUsage = 3, streakDays = 0, now = now))
    }

    @Test
    fun sharing_retriesAfterExactlyThreeDays() = runBlocking {
        val now = 50 * day
        val store = FakeSmartPromptStore(firstOpenAt = now - day)
        val manager = SmartPromptManager(store) { now }
        store.retire(SmartPromptType.RATING, now)

        assertEquals(SmartPromptType.SHARE, manager.evaluate(totalUsage = 10, streakDays = 0, now = now))
        manager.recordDismissal(SmartPromptType.SHARE, now)

        assertNull(manager.evaluate(totalUsage = 10, streakDays = 0, now = now + 3 * day - 1))
        assertEquals(SmartPromptType.SHARE, manager.evaluate(totalUsage = 10, streakDays = 0, now = now + 3 * day))
    }

    @Test
    fun support_retriesAfterExactlyFourDays() = runBlocking {
        val now = 60 * day
        val store = FakeSmartPromptStore(firstOpenAt = now - 7 * day)
        val manager = SmartPromptManager(store) { now }
        store.retire(SmartPromptType.RATING, now)

        assertEquals(SmartPromptType.SUPPORT, manager.evaluate(totalUsage = 0, streakDays = 0, now = now))
        manager.recordDismissal(SmartPromptType.SUPPORT, now)

        assertNull(manager.evaluate(totalUsage = 0, streakDays = 0, now = now + 4 * day - 1))
        assertEquals(SmartPromptType.SUPPORT, manager.evaluate(totalUsage = 0, streakDays = 0, now = now + 4 * day))
    }

    @Test
    fun clockRollback_doesNotUnlockDayBasedPrompts() = runBlocking {
        val now = 30 * day
        val store = FakeSmartPromptStore(firstOpenAt = now - day)
        val manager = SmartPromptManager(store) { now }

        // firstOpen appears in the future after a rollback, so zero days have elapsed.
        assertNull(manager.evaluate(totalUsage = 0, streakDays = 0, now = now - 5 * day))
    }

    @Test
    fun priority_ratingWinsOverShareAndSupport() = runBlocking {
        val now = 30 * day
        val store = FakeSmartPromptStore(firstOpenAt = now - 10 * day)
        val manager = SmartPromptManager(store) { now }

        assertEquals(SmartPromptType.RATING, manager.evaluate(totalUsage = 20, streakDays = 5, now = now))
    }

    @Test
    fun shownButNotDismissed_stillStartsGlobalCooldown() = runBlocking {
        val now = 30 * day
        val store = FakeSmartPromptStore(firstOpenAt = now - 10 * day)
        val manager = SmartPromptManager(store) { now }

        assertEquals(SmartPromptType.RATING, manager.evaluate(totalUsage = 20, streakDays = 5, now = now))
        assertNull(manager.evaluate(totalUsage = 20, streakDays = 5, now = now + hour))
    }

    private class FakeSmartPromptStore(firstOpenAt: Long = 0L) : SmartPromptStore {
        var storedFirstOpenAt: Long = firstOpenAt
            private set
        private var lastGlobalPromptAtMillis: Long = 0L
        private val records = mutableMapOf<SmartPromptType, SmartPromptRecord>()

        override suspend fun firstOpenAtMillis(now: Long): Long {
            if (storedFirstOpenAt <= 0L) storedFirstOpenAt = now
            return storedFirstOpenAt
        }

        override suspend fun lastGlobalPromptAtMillis(): Long = lastGlobalPromptAtMillis

        override suspend fun record(type: SmartPromptType): SmartPromptRecord =
            records[type] ?: SmartPromptRecord()

        override suspend fun markShown(type: SmartPromptType, now: Long) {
            val current = records[type] ?: SmartPromptRecord()
            records[type] = current.copy(lastShownAtMillis = now)
            lastGlobalPromptAtMillis = now
        }

        override suspend fun markDismissed(type: SmartPromptType, now: Long) {
            val current = records[type] ?: SmartPromptRecord()
            records[type] = current.copy(dismissCount = current.dismissCount + 1)
        }

        override suspend fun retire(type: SmartPromptType, now: Long) {
            val current = records[type] ?: SmartPromptRecord()
            records[type] = current.copy(retired = true)
        }
    }
}
