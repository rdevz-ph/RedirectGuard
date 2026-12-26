package com.rdevzph.redirectguard.shizuku

import android.content.Context
import android.content.pm.PackageManager
import com.rdevzph.redirectguard.util.AppLogger as Log
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import rikka.shizuku.Shizuku
import java.io.BufferedReader
import java.io.InputStreamReader

class ShizukuHelper(private val context: Context) {

    private val _isShizukuInstalled = MutableStateFlow(false)
    val isShizukuInstalled: StateFlow<Boolean> = _isShizukuInstalled.asStateFlow()

    private val _isShizukuRunning = MutableStateFlow(false)
    val isShizukuRunning: StateFlow<Boolean> = _isShizukuRunning.asStateFlow()

    private val _isPermissionGranted = MutableStateFlow(false)
    val isPermissionGranted: StateFlow<Boolean> = _isPermissionGranted.asStateFlow()

    private val binderReceivedListener = Shizuku.OnBinderReceivedListener {
        Log.d(TAG, "Shizuku binder received")
        refreshStatus()
    }

    private val binderDeadListener = Shizuku.OnBinderDeadListener {
        Log.d(TAG, "Shizuku binder died")
        _isShizukuRunning.value = false
        _isPermissionGranted.value = false
    }

    private val requestPermissionResultListener =
        Shizuku.OnRequestPermissionResultListener { requestCode, grantResult ->
            if (requestCode == REQUEST_CODE_SHIZUKU) {
                val granted = grantResult == PackageManager.PERMISSION_GRANTED
                Log.d(TAG, "Shizuku permission response: granted=$granted")
                _isPermissionGranted.value = granted
            }
        }

    init {
        try {
            Shizuku.addBinderReceivedListener(binderReceivedListener)
            Shizuku.addBinderDeadListener(binderDeadListener)
            Shizuku.addRequestPermissionResultListener(requestPermissionResultListener)
            refreshStatus()
        } catch (e: Exception) {
            Log.e(TAG, "Failed to register Shizuku listeners", e)
        }
    }

    fun refreshStatus() {
        val installed = checkShizukuInstalled()
        _isShizukuInstalled.value = installed

        val running = try {
            Shizuku.pingBinder()
        } catch (e: Exception) {
            false
        }
        _isShizukuRunning.value = running

        if (running) {
            val granted = try {
                Shizuku.checkSelfPermission() == PackageManager.PERMISSION_GRANTED
            } catch (e: Exception) {
                false
            }
            _isPermissionGranted.value = granted
        } else {
            _isPermissionGranted.value = false
        }
    }

    fun requestPermission() {
        try {
            if (_isShizukuRunning.value) {
                Shizuku.requestPermission(REQUEST_CODE_SHIZUKU)
            }
        } catch (e: Exception) {
            Log.e(TAG, "Error requesting Shizuku permission", e)
        }
    }

    /**
     * Executes a shell command via Shizuku binder reflection.
     */
    fun executeCommand(cmd: Array<String>): Pair<Int, String> {
        val method = Shizuku::class.java.getDeclaredMethod(
            "newProcess",
            Array<String>::class.java,
            Array<String>::class.java,
            String::class.java
        )
        method.isAccessible = true
        val process = method.invoke(null, cmd, null, null) as java.lang.Process
        val output = process.inputStream.bufferedReader().use { it.readText() }
        val exitCode = process.waitFor()
        return Pair(exitCode, output)
    }

    /**
     * Attempts to grant SYSTEM_ALERT_WINDOW via Shizuku shell.
     * Uses appops set which is the standard shell method across Android versions.
     */
    fun grantOverlayPermission(): Boolean {
        if (!_isPermissionGranted.value) return false
        return try {
            val pkg = context.packageName
            val (exitCode, _) = executeCommand(arrayOf("appops", "set", pkg, "SYSTEM_ALERT_WINDOW", "allow"))
            try {
                executeCommand(arrayOf("pm", "grant", pkg, "android.permission.SYSTEM_ALERT_WINDOW"))
            } catch (ignored: Exception) {}
            Log.d(TAG, "Grant overlay exit code: $exitCode")
            exitCode == 0
        } catch (e: Exception) {
            Log.e(TAG, "Error granting overlay via Shizuku", e)
            false
        }
    }

    /**
     * Attempts to grant POST_NOTIFICATIONS runtime permission via Shizuku shell.
     */
    fun grantNotificationPermission(): Boolean {
        if (!_isPermissionGranted.value) return false
        return try {
            val pkg = context.packageName
            val (exitCode, _) = executeCommand(arrayOf("pm", "grant", pkg, "android.permission.POST_NOTIFICATIONS"))
            try {
                executeCommand(arrayOf("appops", "set", pkg, "POST_NOTIFICATIONS", "allow"))
            } catch (ignored: Exception) {}
            Log.d(TAG, "Grant notification exit code: $exitCode")
            exitCode == 0
        } catch (e: Exception) {
            Log.e(TAG, "Error granting notification via Shizuku", e)
            false
        }
    }

    /**
     * Attempts to whitelist Redirect Guard from battery optimization via Shizuku shell.
     * Returns true if command executed without error.
     */
    fun whitelistBatteryOptimization(): Boolean {
        if (!_isPermissionGranted.value) return false
        return try {
            val pkg = context.packageName
            val (exitCode, _) = executeCommand(arrayOf("cmd", "deviceidle", "whitelist", "+$pkg"))
            if (exitCode != 0) {
                executeCommand(arrayOf("dumpsys", "deviceidle", "whitelist", "+$pkg"))
            }
            Log.d(TAG, "Whitelist battery optimization exit code: $exitCode")
            exitCode == 0
        } catch (e: Exception) {
            Log.e(TAG, "Error whitelisting battery optimization via Shizuku", e)
            false
        }
    }

    /**
     * Enables the accessibility service via Shizuku cleanly.
     */
    fun enableAccessibilityService(componentName: String): Boolean {
        if (!_isPermissionGranted.value) return false
        return try {
            val (_, currentServices) = executeCommand(
                arrayOf("settings", "get", "secure", "enabled_accessibility_services")
            )
            val trimmed = currentServices.trim()
            val list = trimmed.split(":").filter { it.isNotBlank() && it != "null" }
            val cleaned = list.filter { !it.contains(context.packageName) }
            if (list.any { it.contains(context.packageName) }) {
                if (cleaned.isNotEmpty()) {
                    executeCommand(
                        arrayOf("settings", "put", "secure", "enabled_accessibility_services", cleaned.joinToString(":"))
                    )
                } else {
                    executeCommand(
                        arrayOf("settings", "delete", "secure", "enabled_accessibility_services")
                    )
                }
            }
            val newServices = (cleaned + componentName).joinToString(":")
            val (exitCode, _) = executeCommand(
                arrayOf("settings", "put", "secure", "enabled_accessibility_services", newServices)
            )
            executeCommand(arrayOf("settings", "put", "secure", "accessibility_enabled", "1"))
            exitCode == 0
        } catch (e: Exception) {
            Log.e(TAG, "Error enabling accessibility service via Shizuku", e)
            false
        }
    }

    /**
     * Clears our accessibility service entry from secure settings.
     */
    fun disableAccessibilityService(): Boolean {
        if (!_isPermissionGranted.value) return false
        return try {
            val (_, currentServices) = executeCommand(
                arrayOf("settings", "get", "secure", "enabled_accessibility_services")
            )
            val list = currentServices.trim().split(":").filter { it.isNotBlank() && it != "null" }
            val cleaned = list.filter { !it.contains(context.packageName) }
            val exitCode = if (cleaned.isNotEmpty()) {
                val (code, _) = executeCommand(
                    arrayOf("settings", "put", "secure", "enabled_accessibility_services", cleaned.joinToString(":"))
                )
                code
            } else {
                val (code, _) = executeCommand(
                    arrayOf("settings", "delete", "secure", "enabled_accessibility_services")
                )
                if (code != 0) {
                    executeCommand(arrayOf("settings", "put", "secure", "enabled_accessibility_services", "null"))
                }
                executeCommand(arrayOf("settings", "put", "secure", "accessibility_enabled", "0"))
                code
            }
            exitCode == 0
        } catch (e: Exception) {
            Log.e(TAG, "Error clearing accessibility service via Shizuku", e)
            false
        }
    }

    /**
     * Force stops the specified application package using Shizuku shell.
     */
    fun forceStopPackage(packageName: String): Boolean {
        if (!_isPermissionGranted.value) return false
        if (packageName == "com.rdevzph.fpsmeter") {
            Log.w(TAG, "Prevented force-stop of whitelisted app: $packageName")
            return false
        }
        return try {
            val (exitCode, _) = executeCommand(arrayOf("am", "force-stop", packageName))
            exitCode == 0
        } catch (e: Exception) {
            Log.e(TAG, "Error force stopping $packageName via Shizuku", e)
            false
        }
    }

    /**
     * Force stops this application using Shizuku shell to clear stuck accessibility states.
     */
    fun forceStopApp(): Boolean {
        return forceStopPackage(context.packageName)
    }

    /**
     * Uninstalls the specified user application package via Shizuku shell.
     */
    fun uninstallPackage(packageName: String): Boolean {
        if (!_isPermissionGranted.value) return false
        if (packageName.isBlank() ||
            packageName == context.packageName ||
            packageName == com.rdevzph.redirectguard.data.PreferencesManager.PERMANENT_WHITELISTED_PACKAGE
        ) {
            Log.w(TAG, "Prevented uninstall of protected package: $packageName")
            return false
        }
        return try {
            val (exitCode, output) = executeCommand(arrayOf("pm", "uninstall", packageName))
            val succeeded = exitCode == 0 && output.contains("Success", ignoreCase = true)
            Log.d(TAG, "Shizuku uninstall $packageName: exitCode=$exitCode, output=${output.trim()}")
            succeeded
        } catch (e: Exception) {
            Log.e(TAG, "Error uninstalling $packageName via Shizuku", e)
            false
        }
    }

    /**
     * Inspects the active activity stack first, then recent tasks, to extract the deep link URI (dat=...)
     * associated with the newly launched target package.
     */
    fun extractRecentDeepLinkUri(packageName: String): String? {
        if (!_isPermissionGranted.value) return null
        return try {
            val (actExitCode, actOutput) = executeCommand(arrayOf("dumpsys", "activity", "activities"))
            if (actExitCode == 0 && actOutput.isNotBlank()) {
                val topUri = parseDeepLinkUriFromActivities(actOutput, packageName)
                if (!topUri.isNullOrBlank()) {
                    return topUri
                }
            }
            val (exitCode, output) = executeCommand(arrayOf("dumpsys", "activity", "recents"))
            if (exitCode != 0 || output.isBlank()) return null
            parseDeepLinkUriFromRecents(output, packageName)
        } catch (e: Exception) {
            Log.e(TAG, "Error extracting deep link URI for $packageName via Shizuku", e)
            null
        }
    }

    /**
     * Parses dumpsys activity activities output to locate the topmost non-finishing ActivityRecord
     * for the given package and extract its data URI (dat=...).
     */
    fun parseDeepLinkUriFromActivities(dumpsysOutput: String, packageName: String): String? =
        Companion.parseDeepLinkUriFromActivities(dumpsysOutput, packageName)

    /**
     * Parses recent tasks dump to locate the intent for the given package and extract its data URI.
     */
    fun parseDeepLinkUriFromRecents(dumpsysOutput: String, packageName: String): String? {
        val intentLineRegex = Regex("""intent=\{[^\n]*\bdat=([^\s}]+)""")
        val generalDatRegex = Regex("""\bdat=([^\s}]+)""")

        // 1. Check Recent tasks section, dropping the initial header block before the first task
        val recentSection = dumpsysOutput.split("Visible recent tasks")[0]
        val tasks = recentSection.split(Regex("""\*\s+Recent\s+#\d+:""")).drop(1)

        for (task in tasks) {
            val firstLine = task.trimStart().lines().firstOrNull() ?: ""
            if (task.contains("pkg=$packageName") ||
                task.contains("cmp=$packageName/") ||
                task.contains(":$packageName") ||
                firstLine.contains(packageName)
            ) {
                val intentMatch = intentLineRegex.find(task) ?: generalDatRegex.find(task)
                if (intentMatch != null) {
                    val uri = intentMatch.groupValues[1]
                    if (uri.isNotBlank()) {
                        return uri
                    }
                }
                return null
            }
        }

        // 2. Fallback to Visible recent tasks section
        if (dumpsysOutput.contains("Visible recent tasks")) {
            val visibleSection = dumpsysOutput.split("Visible recent tasks")[1]
            val vTasks = visibleSection.split(Regex("""\*\s+RecentTaskInfo\s+#\d+:""")).drop(1)
            for (vTask in vTasks) {
                if (vTask.contains("pkg=$packageName") || vTask.contains("cmp=$packageName/")) {
                    val m = generalDatRegex.find(vTask)
                    if (m != null) {
                        val uri = m.groupValues[1]
                        if (uri.isNotBlank()) {
                            return uri
                        }
                    }
                    return null
                }
            }
        }

        return null
    }

    /**
     * Checks whether the topmost non-finishing ActivityRecord for the specified package
     * was launched via an explicit user Share intent (ACTION_SEND / ACTION_SEND_MULTIPLE).
     */
    fun isShareIntent(packageName: String): Boolean {
        if (!_isPermissionGranted.value) return false
        return try {
            val (actExitCode, actOutput) = executeCommand(arrayOf("dumpsys", "activity", "activities"))
            if (actExitCode != 0 || actOutput.isBlank()) return false
            Companion.parseIsShareIntentFromActivities(actOutput, packageName)
        } catch (e: Exception) {
            false
        }
    }

    /**
     * Checks the topmost ActivityRecord for the specified package (falling back to recent tasks)
     * to determine if it was launched as a standard launcher task without any deep link URI.
     * Checking the top activity avoids false positives when a deep link lands in an existing
     * task whose base intent is still MAIN/LAUNCHER.
     */
    fun isNormalLauncherIntent(packageName: String): Boolean {
        if (!_isPermissionGranted.value) return false
        return try {
            val (actExitCode, actOutput) = executeCommand(arrayOf("dumpsys", "activity", "activities"))
            if (actExitCode == 0 && actOutput.isNotBlank()) {
                val topActivityResult = parseIsNormalLauncherFromActivities(actOutput, packageName) { pkg ->
                    pkg == "android" ||
                        pkg == "com.android.systemui" ||
                        pkg == "com.google.android.systemui" ||
                        com.rdevzph.redirectguard.service.RedirectGuardAccessibilityService.isLauncherPackage(context, pkg)
                }
                if (topActivityResult != null) {
                    return topActivityResult
                }
            }

            val (exitCode, output) = executeCommand(arrayOf("dumpsys", "activity", "recents"))
            if (exitCode != 0 || output.isBlank()) return false

            val recentSection = output.split("Visible recent tasks")[0]
            val tasks = recentSection.split(Regex("""\*\s+Recent\s+#\d+:""")).drop(1)

            for (task in tasks) {
                val firstLine = task.trimStart().lines().firstOrNull() ?: ""
                if (task.contains("pkg=$packageName") ||
                    task.contains("cmp=$packageName/") ||
                    task.contains(":$packageName") ||
                    firstLine.contains(packageName)
                ) {
                    val hasLauncherCategory = task.contains("cat=[android.intent.category.LAUNCHER]")
                    val hasHomeCategory = task.contains("cat=[android.intent.category.HOME]")
                    val hasDataUri = task.contains("dat=")
                    return (hasLauncherCategory || hasHomeCategory) && !hasDataUri
                }
            }

            if (output.contains("Visible recent tasks")) {
                val visibleSection = output.split("Visible recent tasks")[1]
                val vTasks = visibleSection.split(Regex("""\*\s+RecentTaskInfo\s+#\d+:""")).drop(1)
                for (vTask in vTasks) {
                    if (vTask.contains("pkg=$packageName") || vTask.contains("cmp=$packageName/")) {
                        val hasLauncherCategory = vTask.contains("cat=[android.intent.category.LAUNCHER]")
                        val hasHomeCategory = vTask.contains("cat=[android.intent.category.HOME]")
                        val hasDataUri = vTask.contains("dat=")
                        return (hasLauncherCategory || hasHomeCategory) && !hasDataUri
                    }
                }
            }

            false
        } catch (e: Exception) {
            false
        }
    }

    /**
     * Parses dumpsys activity activities output to determine whether the topmost non-finishing
     * ActivityRecord for packageName represents a normal launcher launch without a deep link.
     * Returns null if no matching ActivityRecord is found so callers can fall back to recents.
     */
    fun parseIsNormalLauncherFromActivities(
        dumpsysOutput: String,
        packageName: String,
        isLauncherOrSystemPackage: (String) -> Boolean
    ): Boolean? = Companion.parseIsNormalLauncherFromActivities(
        dumpsysOutput,
        packageName,
        isLauncherOrSystemPackage
    )

    /**
     * Inspects the activity stack via Shizuku dumpsys to identify the previous foreground app.
     */
    fun getPreviousForegroundPackage(currentPackage: String): String? {
        if (!_isPermissionGranted.value) return null
        return try {
            val (exitCode, output) = executeCommand(arrayOf("dumpsys", "activity", "activities"))
            if (exitCode != 0 || output.isBlank()) return null
            val pattern = Regex("""mLastPausedActivity:\s*ActivityRecord\{[0-9a-fA-F]+\s+u\d+\s+([a-zA-Z0-9._]+)/""")
            val matches = pattern.findAll(output)
            for (match in matches) {
                val pkg = match.groupValues[1]
                if (pkg != currentPackage &&
                    pkg != context.packageName &&
                    !pkg.contains("systemui") &&
                    !com.rdevzph.redirectguard.service.RedirectGuardAccessibilityService.isLauncherPackage(context, pkg)
                ) {
                    Log.d(TAG, "Resolved previous foreground package via dumpsys: $pkg")
                    return pkg
                }
            }
            null
        } catch (e: Exception) {
            Log.e(TAG, "Error resolving previous foreground package", e)
            null
        }
    }

    /**
     * Resolves the taskId associated with the specified package from dumpsys activity recents.
     */
    fun getTaskIdForPackage(packageName: String): Int? {
        if (!_isPermissionGranted.value || packageName.isBlank()) return null
        return try {
            val (exitCode, output) = executeCommand(arrayOf("dumpsys", "activity", "recents"))
            if (exitCode != 0 || output.isBlank()) return null
            parseTaskIdFromRecents(output, packageName)
        } catch (e: Exception) {
            Log.e(TAG, "Error getting taskId for $packageName via Shizuku", e)
            null
        }
    }

    /**
     * Parses the taskId for the target package from dumpsys activity recents output.
     */
    fun parseTaskIdFromRecents(dumpsysOutput: String, packageName: String): Int? {
        val taskIdRegex = Regex("""Task(?:Record)?\{[0-9a-fA-F]+\s+#(\d+)""")
        val idRegex = Regex("""\b(?:id|taskId)=(\d+)""")

        // 1. Check Recent tasks section
        val recentSection = dumpsysOutput.split("Visible recent tasks")[0]
        val tasks = recentSection.split(Regex("""\*\s+Recent\s+#\d+:""")).drop(1)

        for (task in tasks) {
            val firstLine = task.trimStart().lines().firstOrNull() ?: ""
            if (task.contains("pkg=$packageName") ||
                task.contains("cmp=$packageName/") ||
                task.contains(":$packageName") ||
                task.contains("A=$packageName") ||
                task.contains("A=u0:$packageName") ||
                firstLine.contains(packageName)
            ) {
                val match = taskIdRegex.find(task) ?: idRegex.find(task)
                if (match != null) {
                    val id = match.groupValues[1].toIntOrNull()
                    if (id != null && id > 0) return id
                }
            }
        }

        // 2. Fallback to Visible recent tasks section
        if (dumpsysOutput.contains("Visible recent tasks")) {
            val visibleSection = dumpsysOutput.split("Visible recent tasks")[1]
            val vTasks = visibleSection.split(Regex("""\*\s+RecentTaskInfo\s+#\d+:""")).drop(1)
            for (vTask in vTasks) {
                if (vTask.contains("pkg=$packageName") || vTask.contains("cmp=$packageName/") || vTask.contains("=$packageName")) {
                    val match = idRegex.find(vTask) ?: taskIdRegex.find(vTask)
                    if (match != null) {
                        val id = match.groupValues[1].toIntOrNull()
                        if (id != null && id > 0) return id
                    }
                }
            }
        }

        return null
    }

    /**
     * Brings the task with the specified taskId to the front via Shizuku shell.
     */
    fun focusTask(taskId: Int): Boolean {
        if (!_isPermissionGranted.value || taskId <= 0) return false
        return try {
            val (exitCode1, _) = executeCommand(arrayOf("am", "task", "focus", taskId.toString()))
            if (exitCode1 == 0) return true
            val (exitCode2, _) = executeCommand(arrayOf("cmd", "activity", "task", "to-top", taskId.toString()))
            if (exitCode2 == 0) return true
            val (exitCode3, _) = executeCommand(arrayOf("am", "stack", "to-top", taskId.toString()))
            exitCode3 == 0
        } catch (e: Exception) {
            Log.e(TAG, "Error focusing task $taskId via Shizuku", e)
            false
        }
    }

    /**
     * Brings the existing task for the specified package to the front using Shizuku task focus.
     * This preserves active child activity state (such as full-screen video players).
     */
    fun bringPackageToFront(packageName: String): Boolean {
        if (!_isPermissionGranted.value || packageName.isBlank()) return false
        val taskId = getTaskIdForPackage(packageName)
        if (taskId != null && focusTask(taskId)) {
            Log.d(TAG, "Successfully focused task $taskId for $packageName via Shizuku")
            return true
        }
        return false
    }

    private fun checkShizukuInstalled(): Boolean {
        return try {
            context.packageManager.getPackageInfo(SHIZUKU_PACKAGE, 0)
            true
        } catch (e: PackageManager.NameNotFoundException) {
            false
        }
    }

    fun onDestroy() {
        try {
            Shizuku.removeBinderReceivedListener(binderReceivedListener)
            Shizuku.removeBinderDeadListener(binderDeadListener)
            Shizuku.removeRequestPermissionResultListener(requestPermissionResultListener)
        } catch (e: Exception) {
            Log.e(TAG, "Error cleaning up Shizuku listeners", e)
        }
    }

    companion object {
        private const val TAG = "ShizukuHelper"
        private const val REQUEST_CODE_SHIZUKU = 2001
        const val SHIZUKU_PACKAGE = "moe.shizuku.privileged.api"

        fun parseDeepLinkUriFromActivities(dumpsysOutput: String, packageName: String): String? {
            val topBlock = findTopActivityRecordBlock(dumpsysOutput, packageName) ?: return null
            val intentLine = extractIntentFromActivityRecord(topBlock) ?: return null
            val datMatch = Regex("""\bdat=([^\s}]+)""").find(intentLine)
            return datMatch?.groupValues?.get(1)?.takeIf { it.isNotBlank() }
        }

        fun parseIsShareIntentFromActivities(dumpsysOutput: String, packageName: String): Boolean {
            val topBlock = findTopActivityRecordBlock(dumpsysOutput, packageName) ?: return false
            val intentLine = extractIntentFromActivityRecord(topBlock) ?: return false
            return intentLine.contains("act=android.intent.action.SEND ") ||
                intentLine.contains("act=android.intent.action.SEND}") ||
                intentLine.contains("act=android.intent.action.SEND_MULTIPLE")
        }

        fun parseIsNormalLauncherFromActivities(
            dumpsysOutput: String,
            packageName: String,
            isLauncherOrSystemPackage: (String) -> Boolean
        ): Boolean? {
            val topBlock = findTopActivityRecordBlock(dumpsysOutput, packageName) ?: return null
            val intentLine = extractIntentFromActivityRecord(topBlock) ?: return false

            val hasDataUri = Regex("""\bdat=[^\s}]+""").containsMatchIn(intentLine)
            if (hasDataUri) return false

            val hasLauncherCategory = intentLine.contains("android.intent.category.LAUNCHER")
            val hasHomeCategory = intentLine.contains("android.intent.category.HOME")
            if (!hasLauncherCategory && !hasHomeCategory) return false

            val launchedFromPkg = Regex("""\blaunchedFromPackage=([^\s]+)""")
                .find(topBlock)
                ?.groupValues
                ?.get(1)
                ?.takeIf { it.isNotBlank() && it != "null" }

            if (launchedFromPkg != null &&
                launchedFromPkg != packageName &&
                !isLauncherOrSystemPackage(launchedFromPkg)
            ) {
                return false
            }

            return true
        }

        private fun findTopActivityRecordBlock(dumpsysOutput: String, packageName: String): String? {
            val recordStarts = Regex("""\*\s+Hist\s+#\d+:\s*ActivityRecord\{""")
                .findAll(dumpsysOutput)
                .toList()
            if (recordStarts.isEmpty()) return null

            val nextSectionRegex = Regex("""(?m)^\s*\*\s+(?:Task|RootTask|Display|Hist)\b""")
            for (i in recordStarts.indices) {
                val startIdx = recordStarts[i].range.first
                val endSearchStart = recordStarts[i].range.last + 1
                val nextBoundary = nextSectionRegex.find(dumpsysOutput, endSearchStart)?.range?.first
                    ?: dumpsysOutput.length
                val block = dumpsysOutput.substring(startIdx, nextBoundary)
                val headerLine = block.lineSequence().firstOrNull() ?: ""
                val matchesPackage = headerLine.contains(" $packageName/") ||
                    block.contains("packageName=$packageName")
                if (!matchesPackage) continue

                val isFinishing = Regex("""\bfinishing=true\b""").containsMatchIn(block)
                if (isFinishing) continue

                return block
            }
            return null
        }

        private fun extractIntentFromActivityRecord(recordBlock: String): String? {
            val intentRegex = Regex("""(?:Intent\s*\{[^\n}]*\}|intent=\{[^\n}]*\})""")
            return intentRegex.find(recordBlock)?.value
        }
    }
}
