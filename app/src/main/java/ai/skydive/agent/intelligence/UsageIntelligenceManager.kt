package ai.skydive.agent.intelligence

import android.app.AppOpsManager
import android.app.usage.UsageStatsManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.Process
import android.provider.Settings
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.util.Calendar
import java.util.concurrent.TimeUnit

enum class UsagePeriod(val label: String, val days: Int) {
    TODAY("Today", 0),
    LAST_7_DAYS("Last 7 days", 7),
    LAST_30_DAYS("Last 30 days", 30)
}

data class AppUsageEntry(
    val packageName: String,
    val label: String,
    val foregroundTimeMs: Long,
    val lastTimeUsedMs: Long
)

sealed class UsageSummaryResult {
    data object PermissionRequired : UsageSummaryResult()
    data class Empty(val period: UsagePeriod, val checkedAtMs: Long) : UsageSummaryResult()
    data class Available(
        val period: UsagePeriod,
        val topApps: List<AppUsageEntry>,
        val checkedAtMs: Long,
        val scopeNote: String
    ) : UsageSummaryResult()
}

/**
 * Real UsageStatsManager wrapper. Never fabricates usage data when Usage Access is not granted,
 * and never uploads usage statistics off-device.
 */
object UsageIntelligenceManager {

    const val USAGE_SCOPE_NOTE =
        "Data read locally from Android Usage Statistics API for the selected window only."

    fun hasUsageAccess(context: Context): Boolean = runCatching {
        val appOps = context.getSystemService(Context.APP_OPS_SERVICE) as? AppOpsManager ?: return false
        val mode = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            appOps.unsafeCheckOpNoThrow(
                AppOpsManager.OPSTR_GET_USAGE_STATS,
                Process.myUid(),
                context.packageName
            )
        } else {
            @Suppress("DEPRECATION")
            appOps.checkOpNoThrow(
                AppOpsManager.OPSTR_GET_USAGE_STATS,
                Process.myUid(),
                context.packageName
            )
        }
        mode == AppOpsManager.MODE_ALLOWED
    }.getOrDefault(false)

    fun openUsageAccessSettings(context: Context) {
        val pkgIntent = Intent(
            Settings.ACTION_USAGE_ACCESS_SETTINGS,
            Uri.parse("package:${context.packageName}")
        ).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        val ok = runCatching {
            context.startActivity(pkgIntent)
            true
        }.getOrDefault(false)
        if (!ok) {
            runCatching {
                context.startActivity(
                    Intent(Settings.ACTION_USAGE_ACCESS_SETTINGS)
                        .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                )
            }
        }
    }

    suspend fun queryTopApps(
        context: Context,
        period: UsagePeriod = UsagePeriod.LAST_7_DAYS,
        limit: Int = 10
    ): UsageSummaryResult = withContext(Dispatchers.IO) {
        if (!hasUsageAccess(context)) {
            return@withContext UsageSummaryResult.PermissionRequired
        }
        val now = System.currentTimeMillis()
        val startMs = if (period == UsagePeriod.TODAY) {
            Calendar.getInstance().apply {
                set(Calendar.HOUR_OF_DAY, 0)
                set(Calendar.MINUTE, 0)
                set(Calendar.SECOND, 0)
                set(Calendar.MILLISECOND, 0)
            }.timeInMillis
        } else {
            now - TimeUnit.DAYS.toMillis(period.days.toLong())
        }

        val usm = context.getSystemService(Context.USAGE_STATS_SERVICE) as? UsageStatsManager
            ?: return@withContext UsageSummaryResult.Empty(period, now)

        val interval = when (period) {
            UsagePeriod.TODAY -> UsageStatsManager.INTERVAL_DAILY
            UsagePeriod.LAST_7_DAYS -> UsageStatsManager.INTERVAL_WEEKLY
            UsagePeriod.LAST_30_DAYS -> UsageStatsManager.INTERVAL_MONTHLY
        }
        val stats = runCatching { usm.queryUsageStats(interval, startMs, now) }.getOrNull().orEmpty()
        if (stats.isEmpty()) {
            return@withContext UsageSummaryResult.Empty(period, now)
        }

        val pm = context.packageManager
        val aggregated = stats
            .filter { it.totalTimeInForeground >= 60_000L && it.packageName != context.packageName }
            .groupBy { it.packageName }
            .map { (pkg, rows) ->
                val totalFg = rows.sumOf { it.totalTimeInForeground }
                val lastUsed = rows.maxOfOrNull { it.lastTimeUsed } ?: 0L
                val label = runCatching {
                    val info = pm.getApplicationInfo(pkg, 0)
                    pm.getApplicationLabel(info).toString().trim()
                }.getOrDefault(pkg).ifBlank { pkg }
                AppUsageEntry(
                    packageName = pkg,
                    label = label,
                    foregroundTimeMs = totalFg,
                    lastTimeUsedMs = lastUsed
                )
            }
            .sortedByDescending { it.foregroundTimeMs }
            .take(limit.coerceIn(1, 20))

        if (aggregated.isEmpty()) {
            UsageSummaryResult.Empty(period, now)
        } else {
            UsageSummaryResult.Available(
                period = period,
                topApps = aggregated,
                checkedAtMs = now,
                scopeNote = USAGE_SCOPE_NOTE
            )
        }
    }

    fun formatDuration(ms: Long, bengali: Boolean): String {
        val totalMin = (ms / 60_000L).coerceAtLeast(1L)
        val hours = totalMin / 60L
        val mins = totalMin % 60L
        return if (bengali) {
            when {
                hours > 0 && mins > 0 -> "$hours ঘণ্টা $mins মিনিট"
                hours > 0 -> "$hours ঘণ্টা"
                else -> "$mins মিনিট"
            }
        } else {
            when {
                hours > 0 && mins > 0 -> "${hours}h ${mins}m"
                hours > 0 -> "${hours}h"
                else -> "${mins}m"
            }
        }
    }

    fun formatSummary(result: UsageSummaryResult, bengali: Boolean): String = when (result) {
        UsageSummaryResult.PermissionRequired -> if (bengali) {
            "Usage Access চালু নেই, তাই সবচেয়ে বেশি ব্যবহৃত অ্যাপের সময় এখন দেখানো যাচ্ছে না।"
        } else {
            "Usage Access is off, so app screen-time statistics are not available yet."
        }
        is UsageSummaryResult.Empty -> if (bengali) {
            "এই সময়সীমার ব্যবহার-তথ্য পাওয়া যায়নি।"
        } else {
            "No app usage records are available for this period."
        }
        is UsageSummaryResult.Available -> {
            val top = result.topApps.take(3).joinToString(", ") { entry ->
                "${entry.label} (${formatDuration(entry.foregroundTimeMs, bengali)})"
            }
            if (bengali) {
                "গত ${result.period.days.takeIf { it > 0 } ?: 1} দিনের উপলব্ধ Usage Access তথ্য অনুযায়ী সবচেয়ে বেশি ব্যবহৃত অ্যাপ: $top।"
            } else {
                "Based on Android Usage Statistics (${result.period.label}), top apps are: $top."
            }
        }
    }
}
