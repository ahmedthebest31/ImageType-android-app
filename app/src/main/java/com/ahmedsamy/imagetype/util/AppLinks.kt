package com.ahmedsamy.imagetype.util

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.net.Uri

/**
 * Single source of truth for external links and share intents.
 * Settings and the growth prompts must both use these values.
 */
object AppLinks {
    const val PACKAGE_NAME = "com.ahmedsamy.imagetype"

    const val PLAY_STORE_URL = "https://play.google.com/store/apps/details?id=$PACKAGE_NAME"
    const val MARKET_URL = "market://details?id=$PACKAGE_NAME"
    const val DOWNLOADS_URL = "https://ahmedthebest31.github.io/ImageType/#downloads"

    const val PAYPAL_URL = "https://www.paypal.com/paypalme/ahmedthebest31"
    const val INSTAPAY_URL = "https://ipn.eg/S/ahmedsamyelkhouly/instapay/1KWwcR"

    fun isPlayStoreInstalled(context: Context): Boolean =
        context.packageManager.getLaunchIntentForPackage("com.android.vending") != null ||
            context.packageManager.getPackageInfoSafe("com.android.vending") != null

    fun open(context: Context, url: String): Boolean {
        val intent = Intent(Intent.ACTION_VIEW, Uri.parse(url)).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        return runCatching { context.startActivity(intent) }
            .recoverCatching { error ->
                if (error is ActivityNotFoundException && url == MARKET_URL) {
                    context.startActivity(
                        Intent(Intent.ACTION_VIEW, Uri.parse(PLAY_STORE_URL)).apply {
                            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                        }
                    )
                } else {
                    throw error
                }
            }
            .isSuccess
    }

    /** Opens the Play listing when possible, falling back to the HTTPS listing. */
    fun openStore(context: Context): Boolean =
        open(context, MARKET_URL) || open(context, PLAY_STORE_URL)

    fun shareApp(context: Context, chooserTitle: String): Boolean {
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_TEXT, PLAY_STORE_URL)
        }
        val chooser = Intent.createChooser(intent, chooserTitle).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        return runCatching { context.startActivity(chooser) }.isSuccess
    }

    private fun android.content.pm.PackageManager.getPackageInfoSafe(packageName: String): android.content.pm.PackageInfo? =
        runCatching { getPackageInfo(packageName, 0) }.getOrNull()
}
