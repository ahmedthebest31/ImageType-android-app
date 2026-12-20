package com.ahmedsamy.imagetype.util

/**
 * Numbers render attempts so only the newest one is allowed to publish its result.
 *
 * Rendering a bitmap cannot be interrupted halfway, so cancelling the previous
 * coroutine is not enough on its own: a superseded render still finishes and
 * would otherwise overwrite the newer image, or clear the "rendering" flag while
 * the newer render is still running.
 */
class RenderSequence {
    private var latest = 0

    /** Starts a render attempt and returns its token, invalidating every earlier one. */
    fun begin(): Int {
        latest += 1
        return latest
    }

    /** True only for the token of the most recent attempt. */
    fun isCurrent(token: Int): Boolean = token == latest
}
