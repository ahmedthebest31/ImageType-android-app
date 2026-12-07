package com.ahmedsamy.imagetype.util

import com.ahmedsamy.imagetype.data.local.SmartPromptStore
import com.ahmedsamy.imagetype.data.local.SmartPromptType

/**
 * Pure-JVM policy for polite growth prompts.
 *
 * Rules:
 * - At most one prompt per app launch.
 * - 48-hour global cooldown between any two prompts.
 * - Three dismissals permanently stop a prompt.
 * - A primary action or "Don't show again" retires a prompt forever.
 * - Never evaluate while onboarding or the welcome guide is visible.
 */
class SmartPromptManager(
    private val store: SmartPromptStore,
    private val clock: () -> Long = { System.currentTimeMillis() }
) {

    companion object {
        const val GLOBAL_COOLDOWN_MS = 48L * 60L * 60L * 1000L
        const val DAY_MS = 24L * 60L * 60L * 1000L

        const val MAX_ATTEMPTS = 3

        const val RATING_MIN_DAYS = 2
        const val RATING_MIN_USAGE = 3

        const val SHARE_MIN_USAGE = 10
        const val SHARE_MIN_STREAK_DAYS = 3
        const val SHARE_RETRY_MS = 3L * DAY_MS

        const val SUPPORT_MIN_DAYS = 7
        const val SUPPORT_RETRY_MS = 4L * DAY_MS

        /**
         * Prompts may only be evaluated after onboarding is finished and while the
         * guide screen is not visible.
         */
        fun canEvaluatePrompts(hasSeenWelcome: Boolean, guideVisible: Boolean): Boolean =
            hasSeenWelcome && !guideVisible
    }

    /**
     * Returns at most one eligible prompt type and records it as shown.
     * Evaluation priority is Rating, then Share, then Support.
     */
    suspend fun evaluate(totalUsage: Int, streakDays: Int, now: Long = clock()): SmartPromptType? {
        val firstOpen = store.firstOpenAtMillis(now)
        val lastGlobal = store.lastGlobalPromptAtMillis()
        if (lastGlobal > 0L && elapsed(lastGlobal, now) < GLOBAL_COOLDOWN_MS) {
            return null
        }

        val candidates = listOf(SmartPromptType.RATING, SmartPromptType.SHARE, SmartPromptType.SUPPORT)
        for (type in candidates) {
            if (!isEligible(type, firstOpen, totalUsage, streakDays, now)) continue
            store.markShown(type, now)
            return type
        }
        return null
    }

    suspend fun recordDismissal(type: SmartPromptType, now: Long = clock()) {
        store.markDismissed(type, now)
    }

    suspend fun retire(type: SmartPromptType, now: Long = clock()) {
        store.retire(type, now)
    }

    private suspend fun isEligible(
        type: SmartPromptType,
        firstOpenAtMillis: Long,
        totalUsage: Int,
        streakDays: Int,
        now: Long
    ): Boolean {
        val record = store.record(type)
        if (record.retired) return false
        if (record.dismissCount >= MAX_ATTEMPTS) return false

        val retryDelay = when (type) {
            SmartPromptType.RATING -> 0L
            SmartPromptType.SHARE -> SHARE_RETRY_MS
            SmartPromptType.SUPPORT -> SUPPORT_RETRY_MS
        }
        if (retryDelay > 0L && record.lastShownAtMillis > 0L &&
            elapsed(record.lastShownAtMillis, now) < retryDelay
        ) {
            return false
        }

        val daysSinceFirstOpen = elapsed(firstOpenAtMillis, now) / DAY_MS
        return when (type) {
            SmartPromptType.RATING ->
                daysSinceFirstOpen >= RATING_MIN_DAYS || totalUsage >= RATING_MIN_USAGE

            SmartPromptType.SHARE ->
                totalUsage >= SHARE_MIN_USAGE || streakDays >= SHARE_MIN_STREAK_DAYS

            SmartPromptType.SUPPORT ->
                daysSinceFirstOpen >= SUPPORT_MIN_DAYS
        }
    }

    /** Negative elapsed time (clock rollback) is clamped to zero so nothing unlocks early. */
    private fun elapsed(from: Long, now: Long): Long = (now - from).coerceAtLeast(0L)
}
