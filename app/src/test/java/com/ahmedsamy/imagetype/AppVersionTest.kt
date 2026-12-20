package com.ahmedsamy.imagetype

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.ahmedsamy.imagetype.util.AppVersion
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class AppVersionTest {

    @Test
    fun theLabelCarriesTheVersionNameAndTheVersionCode() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val label = AppVersion.label(context)
        // Shape only: the version itself comes from the build, so a release bump must not
        // need this test edited.
        assertTrue("unexpected label: $label", Regex("""^\S+ \([1-9][0-9]*\)$""").matches(label))
    }

    @Test
    fun theVersionNameInTheLabelIsTheOneTheBuildCarries() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val info = context.packageManager.getPackageInfo(context.packageName, 0)
        assertTrue(
            "label did not contain the package versionName",
            AppVersion.label(context).startsWith(info.versionName ?: "")
        )
    }
}
