package com.ahmedsamy.imagetype.util

import android.content.Context
import android.content.pm.PackageManager
import android.os.Build

/**
 * The version a person is asked for when they report a problem, in the form
 * "1.2.1 (4)": the version name they see on the store page and the version code
 * that tells two builds of the same name apart.
 */
object AppVersion {

    const val UNKNOWN = "?"

    fun label(context: Context): String {
        val info = try {
            context.packageManager.getPackageInfo(context.packageName, 0)
        } catch (e: PackageManager.NameNotFoundException) {
            return UNKNOWN
        }
        val name = info.versionName?.takeIf { it.isNotBlank() } ?: UNKNOWN
        val code = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            info.longVersionCode
        } else {
            @Suppress("DEPRECATION")
            info.versionCode.toLong()
        }
        return if (code > 0L) "$name ($code)" else name
    }
}
