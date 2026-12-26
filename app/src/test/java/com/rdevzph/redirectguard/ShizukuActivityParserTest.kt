package com.rdevzph.redirectguard

import com.rdevzph.redirectguard.shizuku.ShizukuHelper
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ShizukuActivityParserTest {

    private val isLauncherOrSystem: (String) -> Boolean = { pkg ->
        pkg == "com.google.android.apps.nexuslauncher" ||
            pkg == "com.android.systemui" ||
            pkg == "android"
    }

    @Test
    fun deepLinkLandingInExistingLauncherTask_isNotTreatedAsNormalLauncherIntent() {
        val dumpsysActivities = """
            * Task{a1b2c3 #42 type=standard A=10200:com.shopee.ph}
              intent={act=android.intent.action.MAIN cat=[android.intent.category.LAUNCHER] flg=0x10200000 cmp=com.shopee.ph/.MainActivity}
              * Hist  #1: ActivityRecord{99aa11 u0 com.shopee.ph/.DeepLinkActivity t42}
                packageName=com.shopee.ph processName=com.shopee.ph
                launchedFromUid=10250 launchedFromPackage=com.rdevzph.redirectguard.tester
                Intent { act=android.intent.action.VIEW dat=https://shopee.ph/sample-deal flg=0x10000000 pkg=com.shopee.ph cmp=com.shopee.ph/.DeepLinkActivity }
              * Hist  #0: ActivityRecord{112233 u0 com.shopee.ph/.MainActivity t42}
                packageName=com.shopee.ph processName=com.shopee.ph
                launchedFromUid=10100 launchedFromPackage=com.google.android.apps.nexuslauncher
                Intent { act=android.intent.action.MAIN cat=[android.intent.category.LAUNCHER] flg=0x10200000 cmp=com.shopee.ph/.MainActivity }
        """.trimIndent()

        val isNormal = ShizukuHelper.parseIsNormalLauncherFromActivities(
            dumpsysOutput = dumpsysActivities,
            packageName = "com.shopee.ph",
            isLauncherOrSystemPackage = isLauncherOrSystem
        )
        assertEquals(false, isNormal)

        val uri = ShizukuHelper.parseDeepLinkUriFromActivities(dumpsysActivities, "com.shopee.ph")
        assertEquals("https://shopee.ph/sample-deal", uri)
    }

    @Test
    fun normalLaunchFromHomeScreen_isRecognizedAsNormalLauncherIntent() {
        val dumpsysActivities = """
            * Task{a1b2c3 #42 type=standard A=10200:com.shopee.ph}
              intent={act=android.intent.action.MAIN cat=[android.intent.category.LAUNCHER] flg=0x10200000 cmp=com.shopee.ph/.MainActivity}
              * Hist  #0: ActivityRecord{112233 u0 com.shopee.ph/.MainActivity t42}
                packageName=com.shopee.ph processName=com.shopee.ph
                launchedFromUid=10100 launchedFromPackage=com.google.android.apps.nexuslauncher
                Intent { act=android.intent.action.MAIN cat=[android.intent.category.LAUNCHER] flg=0x10200000 cmp=com.shopee.ph/.MainActivity }
        """.trimIndent()

        val isNormal = ShizukuHelper.parseIsNormalLauncherFromActivities(
            dumpsysOutput = dumpsysActivities,
            packageName = "com.shopee.ph",
            isLauncherOrSystemPackage = isLauncherOrSystem
        )
        assertEquals(true, isNormal)
        assertNull(ShizukuHelper.parseDeepLinkUriFromActivities(dumpsysActivities, "com.shopee.ph"))
    }

    @Test
    fun launcherIntentTriggeredByThirdPartyApp_isNotTreatedAsNormalLauncherIntent() {
        val dumpsysActivities = """
            * Task{a1b2c3 #42 type=standard A=10200:com.shopee.ph}
              * Hist  #0: ActivityRecord{112233 u0 com.shopee.ph/.MainActivity t42}
                packageName=com.shopee.ph processName=com.shopee.ph
                launchedFromUid=10250 launchedFromPackage=com.rdevzph.redirectguard.tester
                Intent { act=android.intent.action.MAIN cat=[android.intent.category.LAUNCHER] flg=0x10000000 cmp=com.shopee.ph/.MainActivity }
        """.trimIndent()

        val isNormal = ShizukuHelper.parseIsNormalLauncherFromActivities(
            dumpsysOutput = dumpsysActivities,
            packageName = "com.shopee.ph",
            isLauncherOrSystemPackage = isLauncherOrSystem
        )
        assertEquals(false, isNormal)
    }

    @Test
    fun missingPackageInActivities_returnsNullForFallback() {
        val dumpsysActivities = """
            * Task{a1b2c3 #10 type=standard A=10100:com.other.app}
              * Hist  #0: ActivityRecord{112233 u0 com.other.app/.MainActivity t10}
                packageName=com.other.app processName=com.other.app
                Intent { act=android.intent.action.MAIN cat=[android.intent.category.LAUNCHER] }
        """.trimIndent()

        assertNull(
            ShizukuHelper.parseIsNormalLauncherFromActivities(
                dumpsysOutput = dumpsysActivities,
                packageName = "com.shopee.ph",
                isLauncherOrSystemPackage = isLauncherOrSystem
            )
        )
    }

    @Test
    fun shareIntent_isDetectedSoSharedTextIsNotDiscarded() {
        val shareDumpsys = """
            * Task{a1b2c3 #42 type=standard A=10200:com.shopee.ph}
              * Hist  #0: ActivityRecord{112233 u0 com.shopee.ph/.ShareActivity t42}
                packageName=com.shopee.ph processName=com.shopee.ph
                Intent { act=android.intent.action.SEND typ=text/plain flg=0x10000000 cmp=com.shopee.ph/.ShareActivity (has extras) }
        """.trimIndent()

        val viewDumpsys = """
            * Task{a1b2c3 #42 type=standard A=10200:com.shopee.ph}
              * Hist  #0: ActivityRecord{112233 u0 com.shopee.ph/.DeepLinkActivity t42}
                packageName=com.shopee.ph processName=com.shopee.ph
                Intent { act=android.intent.action.VIEW dat=https://shopee.ph/item flg=0x10000000 cmp=com.shopee.ph/.DeepLinkActivity }
        """.trimIndent()

        assertTrue(ShizukuHelper.parseIsShareIntentFromActivities(shareDumpsys, "com.shopee.ph"))
        assertFalse(ShizukuHelper.parseIsShareIntentFromActivities(viewDumpsys, "com.shopee.ph"))
    }
}
