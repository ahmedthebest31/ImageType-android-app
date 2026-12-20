package com.ahmedsamy.imagetype.util

import android.os.Build

/**
 * Saving to the public Pictures folder needs WRITE_EXTERNAL_STORAGE up to
 * Android 9. From Android 10 the app writes through MediaStore, which needs no
 * permission at all, so the permission must never be requested there - and on
 * those versions the manifest does not even declare it.
 */
object GallerySavePermission {

    /** The last Android version that needs the storage permission (9, API 28). */
    val lastLegacySdk: Int = Build.VERSION_CODES.P

    fun isLegacySdk(sdkInt: Int): Boolean = sdkInt <= lastLegacySdk

    /** True only when the permission is actually needed and not already held. */
    fun needsRequest(sdkInt: Int, alreadyGranted: Boolean): Boolean =
        isLegacySdk(sdkInt) && !alreadyGranted
}
