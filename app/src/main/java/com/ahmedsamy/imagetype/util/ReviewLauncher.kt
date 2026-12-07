package com.ahmedsamy.imagetype.util

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.util.Log
import com.google.android.play.core.review.ReviewManagerFactory

/**
 * Launches the Play In-App Review flow when the Play Store is available.
 * Any failure (missing Play Store, quota, FOSS build) falls back to the store listing.
 */
interface ReviewLauncher {
    fun launch(activity: Activity?, onUnavailable: () -> Unit)
}

class PlayReviewLauncher(private val context: Context) : ReviewLauncher {

    override fun launch(activity: Activity?, onUnavailable: () -> Unit) {
        val reviewActivity = activity ?: context.findActivity()
        if (reviewActivity == null ||
            reviewActivity.isFinishing ||
            reviewActivity.isDestroyed ||
            !AppLinks.isPlayStoreInstalled(context)
        ) {
            onUnavailable()
            return
        }

        runCatching {
            val manager = ReviewManagerFactory.create(reviewActivity)
            manager.requestReviewFlow()
                .addOnCompleteListener { request ->
                    if (request.isSuccessful) {
                        manager.launchReviewFlow(reviewActivity, request.result)
                            .addOnCompleteListener { /* Play owns the outcome; no success claim. */ }
                    } else {
                        Log.w("PlayReviewLauncher", "Review flow unavailable", request.exception)
                        onUnavailable()
                    }
                }
        }.onFailure { error ->
            Log.w("PlayReviewLauncher", "Review flow could not start", error)
            onUnavailable()
        }
    }
}

fun Context.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}
