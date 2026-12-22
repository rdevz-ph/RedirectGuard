package com.rdevzph.redirectguard.ui.components

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.DeleteForever
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Leaderboard
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.rdevzph.redirectguard.data.PreferencesManager
import com.rdevzph.redirectguard.model.RedirectAction
import com.rdevzph.redirectguard.model.RedirectRecord
import com.rdevzph.redirectguard.ui.InstalledAppItem
import com.rdevzph.redirectguard.ui.theme.StatusActive
import com.rdevzph.redirectguard.ui.theme.StatusActiveContainer
import com.rdevzph.redirectguard.ui.theme.StatusInactive
import com.rdevzph.redirectguard.ui.theme.StatusInactiveContainer
import com.rdevzph.redirectguard.ui.theme.StatusWarning
import com.rdevzph.redirectguard.ui.theme.StatusWarningContainer
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

data class AppRedirectReport(
    val packageName: String,
    val appName: String,
    val isInstalled: Boolean,
    val isSystemApp: Boolean,
    val canUninstall: Boolean,
    val records: List<RedirectRecord>,
    val totalRedirects: Int,
    val blockedCount: Int,
    val promptedCount: Int,
    val allowedCount: Int,
    val lastRedirectTimestamp: Long,
    val topTargets: List<Pair<String, Int>>
)

fun buildRedirectLeaderboard(
    redirectRecords: List<RedirectRecord>,
    installedApps: List<InstalledAppItem>,
    ownPackageName: String
): List<AppRedirectReport> {
    if (redirectRecords.isEmpty()) return emptyList()

    val installedByPackage = installedApps.associateBy { it.packageName }

    return redirectRecords
        .filter { it.sourcePackage.isNotBlank() }
        .groupBy { it.sourcePackage }
        .map { (pkg, groupRecords) ->
            val sortedRecords = groupRecords.sortedByDescending { it.timestamp }
            val installedItem = installedByPackage[pkg]
            val appName = installedItem?.appName
                ?: sortedRecords.firstOrNull { it.sourceAppName.isNotBlank() }?.sourceAppName
                ?: pkg
            val isInstalled = installedItem != null
            val isSystemApp = installedItem?.isSystemApp ?: false
            val canUninstall = isInstalled &&
                !isSystemApp &&
                pkg != ownPackageName &&
                pkg != PreferencesManager.PERMANENT_WHITELISTED_PACKAGE

            val topTargets = sortedRecords
                .groupBy { it.targetAppName.ifBlank { it.targetPackage.ifBlank { "Unknown App" } } }
                .map { (targetName, list) -> targetName to list.size }
                .sortedByDescending { it.second }

            AppRedirectReport(
                packageName = pkg,
                appName = appName,
                isInstalled = isInstalled,
                isSystemApp = isSystemApp,
                canUninstall = canUninstall,
                records = sortedRecords,
                totalRedirects = sortedRecords.size,
                blockedCount = sortedRecords.count { it.actionTaken == RedirectAction.BLOCKED },
                promptedCount = sortedRecords.count { it.actionTaken == RedirectAction.PROMPTED },
                allowedCount = sortedRecords.count { it.actionTaken == RedirectAction.ALLOWED },
                lastRedirectTimestamp = sortedRecords.firstOrNull()?.timestamp ?: 0L,
                topTargets = topTargets
            )
        }
        .sortedWith(
            compareByDescending<AppRedirectReport> { it.totalRedirects }
                .thenByDescending { it.lastRedirectTimestamp }
        )
}

@Composable
fun ReportView(
    redirectRecords: List<RedirectRecord>,
    installedApps: List<InstalledAppItem>,
    onUninstallApp: (packageName: String, appName: String) -> Unit,
    onOpenAppInfo: (packageName: String) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val leaderboard = remember(redirectRecords, installedApps) {
        buildRedirectLeaderboard(
            redirectRecords = redirectRecords,
            installedApps = installedApps,
            ownPackageName = context.packageName
        )
    }

    var selectedPackage by remember { mutableStateOf<String?>(null) }
    var pendingUninstallReport by remember { mutableStateOf<AppRedirectReport?>(null) }

    val selectedIndex = remember(leaderboard, selectedPackage) {
        if (selectedPackage == null) -1 else leaderboard.indexOfFirst { it.packageName == selectedPackage }
    }
    val selectedReport = if (selectedIndex >= 0) leaderboard[selectedIndex] else null

    BackHandler(enabled = selectedReport != null) {
        selectedPackage = null
    }

    if (selectedReport != null) {
        AppRedirectHistoryDetail(
            report = selectedReport,
            rank = selectedIndex + 1,
            onBack = { selectedPackage = null },
            onRequestUninstall = { pendingUninstallReport = selectedReport },
            onOpenAppInfo = { onOpenAppInfo(selectedReport.packageName) },
            onCopyReport = { copyAppReportToClipboard(context, selectedReport, selectedIndex + 1) },
            modifier = modifier
        )
    } else {
        LeaderboardList(
            leaderboard = leaderboard,
            totalRedirects = leaderboard.sumOf { it.totalRedirects },
            totalBlocked = leaderboard.sumOf { it.blockedCount },
            onSelectApp = { report -> selectedPackage = report.packageName },
            modifier = modifier
        )
    }

    val confirmTarget = pendingUninstallReport
    if (confirmTarget != null) {
        AlertDialog(
            onDismissRequest = { pendingUninstallReport = null },
            icon = {
                Icon(
                    imageVector = Icons.Default.DeleteForever,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.error,
                    modifier = Modifier.size(28.dp)
                )
            },
            title = {
                Text(
                    text = "Uninstall ${confirmTarget.appName}?",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "${confirmTarget.appName} (${confirmTarget.packageName}) triggered ${confirmTarget.totalRedirects} " +
                            (if (confirmTarget.totalRedirects == 1) "ad redirect" else "ad redirects") + ".",
                        style = MaterialTheme.typography.bodyMedium
                    )
                    Text(
                        text = "Confirming will remove this app and its data from your device.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        pendingUninstallReport = null
                        onUninstallApp(confirmTarget.packageName, confirmTarget.appName)
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.error,
                        contentColor = MaterialTheme.colorScheme.onError
                    )
                ) {
                    Text("Uninstall")
                }
            },
            dismissButton = {
                TextButton(onClick = { pendingUninstallReport = null }) {
                    Text("Cancel")
                }
            }
        )
    }
}

@Composable
private fun LeaderboardList(
    leaderboard: List<AppRedirectReport>,
    totalRedirects: Int,
    totalBlocked: Int,
    onSelectApp: (AppRedirectReport) -> Unit,
    modifier: Modifier = Modifier
) {
    val maxRedirects = leaderboard.firstOrNull()?.totalRedirects?.coerceAtLeast(1) ?: 1

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 100.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(24.dp),
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.surfaceContainer
                ),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f))
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp)
                ) {
                    Text(
                        text = "Ad Redirect Leaderboard",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "Apps ranked by the most ad redirects triggered. Tap an app to inspect its redirect history or uninstall it.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    Spacer(modifier = Modifier.height(14.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        SummaryStatTile(
                            label = "Flagged Apps",
                            value = leaderboard.size.toString(),
                            modifier = Modifier.weight(1f)
                        )
                        SummaryStatTile(
                            label = "Total Redirects",
                            value = totalRedirects.toString(),
                            modifier = Modifier.weight(1f)
                        )
                        SummaryStatTile(
                            label = "Blocked",
                            value = totalBlocked.toString(),
                            valueColor = StatusInactive,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }
        }

        if (leaderboard.isEmpty()) {
            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.surfaceContainerLow
                    ),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(28.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Icon(
                            imageVector = Icons.Default.Leaderboard,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.outline,
                            modifier = Modifier.size(40.dp)
                        )
                        Spacer(modifier = Modifier.height(10.dp))
                        Text(
                            text = "No ad redirects recorded yet",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.SemiBold
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "Apps that trigger unwanted ad redirects will be ranked here so you can review and remove suspicious apps.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        } else {
            itemsIndexed(
                items = leaderboard,
                key = { _, item -> item.packageName }
            ) { index, report ->
                LeaderboardItemCard(
                    rank = index + 1,
                    report = report,
                    maxRedirects = maxRedirects,
                    onClick = { onSelectApp(report) }
                )
            }
        }
    }
}

@Composable
private fun SummaryStatTile(
    label: String,
    value: String,
    modifier: Modifier = Modifier,
    valueColor: Color = MaterialTheme.colorScheme.onSurface
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f))
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 10.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = value,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = valueColor
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun LeaderboardItemCard(
    rank: Int,
    report: AppRedirectReport,
    maxRedirects: Int,
    onClick: () -> Unit
) {
    val (rankBg, rankFg) = when (rank) {
        1 -> StatusInactiveContainer to StatusInactive
        2, 3 -> StatusWarningContainer to StatusWarning
        else -> MaterialTheme.colorScheme.surfaceContainerHighest to MaterialTheme.colorScheme.onSurfaceVariant
    }

    val lastTimeString = remember(report.lastRedirectTimestamp) {
        if (report.lastRedirectTimestamp > 0L) {
            SimpleDateFormat("MMM d, HH:mm", Locale.getDefault()).format(Date(report.lastRedirectTimestamp))
        } else {
            "Unknown time"
        }
    }

    val topTargetsText = remember(report.topTargets) {
        report.topTargets.take(2).joinToString(", ") { (name, count) -> "$name ($count)" }
    }

    val progress = (report.totalRedirects.toFloat() / maxRedirects.toFloat()).coerceIn(0.05f, 1f)

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainerLow
        ),
        border = BorderStroke(
            1.dp,
            if (rank == 1) {
                StatusInactive.copy(alpha = 0.45f)
            } else {
                MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f)
            }
        )
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = rankBg
                ) {
                    Text(
                        text = "#$rank",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        color = rankFg,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                    )
                }

                Spacer(modifier = Modifier.width(10.dp))

                AppIconImage(
                    packageName = report.packageName,
                    modifier = Modifier
                        .size(42.dp)
                        .clip(RoundedCornerShape(10.dp))
                )

                Spacer(modifier = Modifier.width(12.dp))

                Column(modifier = Modifier.weight(1f)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = report.appName,
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f, fill = false)
                        )

                        if (!report.isInstalled) {
                            Surface(
                                shape = RoundedCornerShape(6.dp),
                                color = MaterialTheme.colorScheme.surfaceVariant
                            ) {
                                Text(
                                    text = "Uninstalled",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                )
                            }
                        } else if (report.isSystemApp) {
                            Surface(
                                shape = RoundedCornerShape(6.dp),
                                color = MaterialTheme.colorScheme.surfaceVariant
                            ) {
                                Text(
                                    text = "System",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.outline,
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                )
                            }
                        }
                    }

                    Text(
                        text = report.packageName,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                Spacer(modifier = Modifier.width(8.dp))

                Column(horizontalAlignment = Alignment.End) {
                    Text(
                        text = report.totalRedirects.toString(),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = if (rank == 1) StatusInactive else MaterialTheme.colorScheme.primary
                    )
                    Text(
                        text = if (report.totalRedirects == 1) "redirect" else "redirects",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                Spacer(modifier = Modifier.width(4.dp))

                Icon(
                    imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                    contentDescription = "Open redirect history",
                    tint = MaterialTheme.colorScheme.outline,
                    modifier = Modifier.size(20.dp)
                )
            }

            Spacer(modifier = Modifier.height(10.dp))

            LinearProgressIndicator(
                progress = { progress },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(6.dp)
                    .clip(RoundedCornerShape(3.dp)),
                color = if (rank == 1) StatusInactive else MaterialTheme.colorScheme.primary,
                trackColor = MaterialTheme.colorScheme.surfaceContainerHighest
            )

            Spacer(modifier = Modifier.height(8.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = if (topTargetsText.isNotBlank()) "Targets: $topTargetsText" else "Tap to view history",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = lastTimeString,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.outline
                )
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun AppRedirectHistoryDetail(
    report: AppRedirectReport,
    rank: Int,
    onBack: () -> Unit,
    onRequestUninstall: () -> Unit,
    onOpenAppInfo: () -> Unit,
    onCopyReport: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 100.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                TextButton(
                    onClick = onBack,
                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp)
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = "Back",
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "Back to Leaderboard",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }
        }

        // App Overview & Uninstall Card
        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(24.dp),
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.surfaceContainer
                ),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f))
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        AppIconImage(
                            packageName = report.packageName,
                            modifier = Modifier
                                .size(52.dp)
                                .clip(RoundedCornerShape(14.dp))
                        )

                        Spacer(modifier = Modifier.width(14.dp))

                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = report.appName,
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = report.packageName,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )

                            Spacer(modifier = Modifier.height(6.dp))

                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                Surface(
                                    shape = RoundedCornerShape(8.dp),
                                    color = if (rank == 1) StatusInactiveContainer else MaterialTheme.colorScheme.secondaryContainer
                                ) {
                                    Text(
                                        text = "Rank #$rank",
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = if (rank == 1) StatusInactive else MaterialTheme.colorScheme.onSecondaryContainer,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                                    )
                                }

                                Surface(
                                    shape = RoundedCornerShape(8.dp),
                                    color = if (report.isInstalled) StatusWarningContainer else StatusActiveContainer
                                ) {
                                    Text(
                                        text = when {
                                            !report.isInstalled -> "Uninstalled"
                                            report.isSystemApp -> "System App"
                                            else -> "Installed"
                                        },
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = if (report.isInstalled) StatusWarning else StatusActive,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                                    )
                                }
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(14.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        SummaryStatTile(
                            label = "Total",
                            value = report.totalRedirects.toString(),
                            modifier = Modifier.weight(1f)
                        )
                        SummaryStatTile(
                            label = "Blocked",
                            value = report.blockedCount.toString(),
                            valueColor = StatusInactive,
                            modifier = Modifier.weight(1f)
                        )
                        SummaryStatTile(
                            label = "Prompted",
                            value = report.promptedCount.toString(),
                            valueColor = StatusWarning,
                            modifier = Modifier.weight(1f)
                        )
                        SummaryStatTile(
                            label = "Allowed",
                            value = report.allowedCount.toString(),
                            valueColor = StatusActive,
                            modifier = Modifier.weight(1f)
                        )
                    }

                    if (report.topTargets.isNotEmpty()) {
                        Spacer(modifier = Modifier.height(12.dp))
                        Text(
                            text = "Redirected To",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            report.topTargets.take(6).forEach { (targetName, count) ->
                                Surface(
                                    shape = RoundedCornerShape(8.dp),
                                    color = MaterialTheme.colorScheme.surfaceContainerHigh
                                ) {
                                    Text(
                                        text = "$targetName ($count)",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurface,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                    )
                                }
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(14.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        if (report.canUninstall) {
                            Button(
                                onClick = onRequestUninstall,
                                shape = RoundedCornerShape(12.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = MaterialTheme.colorScheme.error,
                                    contentColor = MaterialTheme.colorScheme.onError
                                ),
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.DeleteForever,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Uninstall App")
                            }
                        } else if (report.isInstalled) {
                            OutlinedButton(
                                onClick = onOpenAppInfo,
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Info,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("App Info")
                            }
                        }

                        OutlinedButton(
                            onClick = onCopyReport,
                            shape = RoundedCornerShape(12.dp),
                            modifier = if (report.isInstalled) Modifier else Modifier.fillMaxWidth()
                        ) {
                            Icon(
                                imageVector = Icons.Default.ContentCopy,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Copy Report")
                        }
                    }
                }
            }
        }

        item {
            Text(
                text = "Redirect Ads History (${report.records.size})",
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.primary
            )
        }

        itemsIndexed(
            items = report.records,
            key = { index, record -> "${record.id}_${record.timestamp}_$index" }
        ) { _, record ->
            AppHistoryRecordCard(
                record = record,
                onCopy = {
                    val timeString = if (record.timestamp > 0L) {
                        SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.getDefault())
                            .format(Date(record.timestamp))
                    } else {
                        "Unknown time"
                    }
                    val text = buildString {
                        append("[$timeString] ${record.sourceAppName.ifBlank { record.sourcePackage }} (${record.sourcePackage}) -> ${record.targetAppName.ifBlank { record.targetPackage.ifBlank { "Unknown App" } }} (${record.targetPackage})\n")
                        append("Action: ${record.actionTaken}\n")
                        append("Reason: ${record.triggerReason.ifBlank { "N/A" }}")
                        if (!record.deepLinkUri.isNullOrBlank()) {
                            append("\nLink: ${record.deepLinkUri}")
                        }
                    }
                    val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
                    if (clipboard != null) {
                        clipboard.setPrimaryClip(ClipData.newPlainText("Redirect History", text))
                        Toast.makeText(context, "Copied redirect details", Toast.LENGTH_SHORT).show()
                    }
                }
            )
        }
    }
}

@Composable
private fun AppHistoryRecordCard(
    record: RedirectRecord,
    onCopy: () -> Unit
) {
    val timeString = remember(record.timestamp) {
        if (record.timestamp > 0L) {
            SimpleDateFormat("MMM d, HH:mm:ss", Locale.getDefault()).format(Date(record.timestamp))
        } else {
            "Unknown time"
        }
    }

    val (badgeBg, badgeFg, label) = when (record.actionTaken) {
        RedirectAction.BLOCKED -> Triple(StatusInactiveContainer, StatusInactive, "Blocked")
        RedirectAction.ALLOWED -> Triple(StatusActiveContainer, StatusActive, "Allowed")
        RedirectAction.PROMPTED -> Triple(StatusWarningContainer, StatusWarning, "Prompted")
    }

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onCopy),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainerLow
        ),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = badgeBg
                ) {
                    Text(
                        text = label,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = badgeFg,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                    )
                }

                Spacer(modifier = Modifier.weight(1f))

                Text(
                    text = timeString,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.outline
                )
            }

            Spacer(modifier = Modifier.height(8.dp))

            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                    contentDescription = "Redirected to",
                    tint = MaterialTheme.colorScheme.outline,
                    modifier = Modifier.size(14.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = record.targetAppName.ifBlank { record.targetPackage.ifBlank { "Unknown App" } },
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.primary
                )
            }

            if (record.targetPackage.isNotBlank() && record.targetPackage != record.targetAppName) {
                Text(
                    text = record.targetPackage,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            if (record.triggerReason.isNotBlank()) {
                Spacer(modifier = Modifier.height(4.dp))

                Text(
                    text = record.triggerReason,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            if (!record.deepLinkUri.isNullOrBlank()) {
                Spacer(modifier = Modifier.height(6.dp))
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerHigh,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = record.deepLinkUri,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.primary,
                        maxLines = 3,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.padding(8.dp)
                    )
                }
            }
        }
    }
}

private fun copyAppReportToClipboard(
    context: Context,
    report: AppRedirectReport,
    rank: Int
) {
    val timeFormat = SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.getDefault())
    val sb = StringBuilder()
    sb.append("=== Redirect Guard Suspicious App Report ===\n")
    sb.append("App: ${report.appName}\n")
    sb.append("Package: ${report.packageName}\n")
    sb.append("Leaderboard Rank: #$rank\n")
    sb.append("Total Ad Redirects: ${report.totalRedirects} (Blocked: ${report.blockedCount}, Prompted: ${report.promptedCount}, Allowed: ${report.allowedCount})\n")
    if (report.topTargets.isNotEmpty()) {
        sb.append("Target Apps: ${report.topTargets.joinToString(", ") { "${it.first} (${it.second})" }}\n")
    }
    sb.append("\nRedirect History:\n")
    report.records.forEach { record ->
        sb.append("- [${timeFormat.format(Date(record.timestamp))}] -> ${record.targetAppName} (${record.targetPackage}) | ${record.actionTaken} | ${record.triggerReason}\n")
        if (!record.deepLinkUri.isNullOrBlank()) {
            sb.append("  Link: ${record.deepLinkUri}\n")
        }
    }

    val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
    if (clipboard != null) {
        clipboard.setPrimaryClip(ClipData.newPlainText("Redirect Guard App Report", sb.toString()))
        Toast.makeText(context, "Copied report for ${report.appName}", Toast.LENGTH_SHORT).show()
    }
}
