package com.ahmedsamy.imagetype.data.local

enum class SmartPromptType {
    RATING,
    SHARE,
    SUPPORT
}

data class SmartPromptRecord(
    val dismissCount: Int = 0,
    val retired: Boolean = false,
    val lastShownAtMillis: Long = 0L
)

/**
 * Persistence contract for the polite growth prompt state machine.
 * Kept Android-free so the policy can be tested on the JVM with a fake implementation.
 */
interface SmartPromptStore {
    suspend fun firstOpenAtMillis(now: Long): Long
    suspend fun lastGlobalPromptAtMillis(): Long
    suspend fun record(type: SmartPromptType): SmartPromptRecord
    suspend fun markShown(type: SmartPromptType, now: Long)
    suspend fun markDismissed(type: SmartPromptType, now: Long)
    suspend fun retire(type: SmartPromptType, now: Long)
}
