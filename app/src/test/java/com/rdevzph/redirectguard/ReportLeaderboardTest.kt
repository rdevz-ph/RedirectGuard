package com.rdevzph.redirectguard

import com.rdevzph.redirectguard.model.RedirectAction
import com.rdevzph.redirectguard.model.RedirectRecord
import com.rdevzph.redirectguard.ui.InstalledAppItem
import com.rdevzph.redirectguard.ui.components.buildRedirectLeaderboard
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ReportLeaderboardTest {

    @Test
    fun buildRedirectLeaderboard_ranksAppsByRedirectCountAndChecksUninstallability() {
        val records = listOf(
            RedirectRecord(
                id = "1",
                sourcePackage = "com.shady.game",
                targetPackage = "com.shopee.ph",
                sourceAppName = "Shady Game",
                targetAppName = "Shopee",
                timestamp = 1000L,
                actionTaken = RedirectAction.BLOCKED,
                triggerReason = "Auto-Kill"
            ),
            RedirectRecord(
                id = "2",
                sourcePackage = "com.shady.game",
                targetPackage = "com.lazada.android",
                sourceAppName = "Shady Game",
                targetAppName = "Lazada",
                timestamp = 3000L,
                actionTaken = RedirectAction.PROMPTED,
                triggerReason = "Prompt"
            ),
            RedirectRecord(
                id = "3",
                sourcePackage = "com.shady.game",
                targetPackage = "com.shopee.ph",
                sourceAppName = "Shady Game",
                targetAppName = "Shopee",
                timestamp = 2000L,
                actionTaken = RedirectAction.BLOCKED,
                triggerReason = "Auto-Kill"
            ),
            RedirectRecord(
                id = "4",
                sourcePackage = "com.system.browser",
                targetPackage = "com.shopee.ph",
                sourceAppName = "System Browser",
                targetAppName = "Shopee",
                timestamp = 4000L,
                actionTaken = RedirectAction.ALLOWED,
                triggerReason = "Allowed"
            ),
            RedirectRecord(
                id = "5",
                sourcePackage = "com.removed.app",
                targetPackage = "com.shopee.ph",
                sourceAppName = "Removed App",
                targetAppName = "Shopee",
                timestamp = 5000L,
                actionTaken = RedirectAction.BLOCKED,
                triggerReason = "Auto-Kill"
            )
        )

        val installed = listOf(
            InstalledAppItem("com.shady.game", "Shady Game Live", isSystemApp = false),
            InstalledAppItem("com.system.browser", "System Browser", isSystemApp = true)
        )

        val leaderboard = buildRedirectLeaderboard(
            redirectRecords = records,
            installedApps = installed,
            ownPackageName = "com.rdevzph.redirectguard"
        )

        assertEquals(3, leaderboard.size)

        // #1: com.shady.game with 3 redirects
        assertEquals("com.shady.game", leaderboard[0].packageName)
        assertEquals("Shady Game Live", leaderboard[0].appName)
        assertEquals(3, leaderboard[0].totalRedirects)
        assertEquals(2, leaderboard[0].blockedCount)
        assertEquals(1, leaderboard[0].promptedCount)
        assertEquals(0, leaderboard[0].allowedCount)
        assertTrue(leaderboard[0].isInstalled)
        assertTrue(leaderboard[0].canUninstall)
        assertEquals("Shopee" to 2, leaderboard[0].topTargets.first())
        assertEquals(3000L, leaderboard[0].records.first().timestamp)

        // #2: com.removed.app (1 redirect, more recent than com.system.browser)
        assertEquals("com.removed.app", leaderboard[1].packageName)
        assertFalse(leaderboard[1].isInstalled)
        assertFalse(leaderboard[1].canUninstall)

        // #3: com.system.browser (1 redirect, system app cannot be uninstalled)
        assertEquals("com.system.browser", leaderboard[2].packageName)
        assertTrue(leaderboard[2].isInstalled)
        assertTrue(leaderboard[2].isSystemApp)
        assertFalse(leaderboard[2].canUninstall)
    }

    @Test
    fun buildRedirectLeaderboard_handlesEmptyAndBlankRecordsSafely() {
        val emptyResult = buildRedirectLeaderboard(
            redirectRecords = emptyList(),
            installedApps = emptyList(),
            ownPackageName = "com.rdevzph.redirectguard"
        )
        assertTrue(emptyResult.isEmpty())

        val blankRecords = listOf(
            RedirectRecord(
                id = "",
                sourcePackage = "   ",
                targetPackage = "",
                sourceAppName = "",
                targetAppName = "",
                timestamp = 0L,
                actionTaken = RedirectAction.BLOCKED,
                triggerReason = "",
                deepLinkUri = null
            ),
            RedirectRecord(
                id = "",
                sourcePackage = "com.weird.app",
                targetPackage = "",
                sourceAppName = "",
                targetAppName = "",
                timestamp = 0L,
                actionTaken = RedirectAction.BLOCKED,
                triggerReason = "",
                deepLinkUri = null
            )
        )

        val result = buildRedirectLeaderboard(
            redirectRecords = blankRecords,
            installedApps = emptyList(),
            ownPackageName = "com.rdevzph.redirectguard"
        )

        assertEquals(1, result.size)
        assertEquals("com.weird.app", result[0].packageName)
        assertEquals("com.weird.app", result[0].appName)
        assertEquals("Unknown App" to 1, result[0].topTargets.first())
        assertFalse(result[0].isInstalled)
        assertFalse(result[0].canUninstall)
    }
}
