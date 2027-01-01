package ai.skydive.agent.intelligence

import android.content.Context
import android.content.Intent
import android.content.pm.ApplicationInfo
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.drawable.BitmapDrawable
import android.graphics.drawable.Drawable
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.util.Locale

data class AppInventoryEntry(
    val label: String,
    val packageName: String,
    val isSystemApp: Boolean,
    val icon: ImageBitmap? = null
)

data class AppInventorySnapshot(
    val apps: List<AppInventoryEntry>,
    val visibleCount: Int,
    val userAppCount: Int,
    val systemAppCount: Int,
    val scannedAtMs: Long,
    val scopeNote: String,
    val errorMessage: String? = null
)

/**
 * Real PackageManager app inventory respecting Android 12+ package visibility rules.
 * Never requests QUERY_ALL_PACKAGES and never claims completeness beyond visible launcher apps.
 */
object AppInventoryManager {

    const val VISIBLE_SCOPE_NOTE =
        "Visible launchable apps permitted by Android package visibility rules (not all hidden system packages)."

    suspend fun scanVisibleApps(
        context: Context,
        includeIcons: Boolean = true,
        iconSizePx: Int = 96
    ): AppInventorySnapshot = withContext(Dispatchers.IO) {
        val now = System.currentTimeMillis()
        runCatching {
            val pm = context.packageManager
            val mainIntent = Intent(Intent.ACTION_MAIN, null).apply {
                addCategory(Intent.CATEGORY_LAUNCHER)
            }
            val resolveInfos = pm.queryIntentActivities(mainIntent, 0)
            val entries = resolveInfos
                .distinctBy { it.activityInfo.packageName }
                .filter { it.activityInfo.packageName != context.packageName }
                .map { ri ->
                    val pkg = ri.activityInfo.packageName
                    val appInfo = ri.activityInfo.applicationInfo
                    val isSys = (appInfo.flags and ApplicationInfo.FLAG_SYSTEM) != 0 &&
                        (appInfo.flags and ApplicationInfo.FLAG_UPDATED_SYSTEM_APP) == 0
                    val label = runCatching { ri.loadLabel(pm).toString().trim() }
                        .getOrDefault(pkg)
                        .ifBlank { pkg }
                    val bmp = if (includeIcons) {
                        runCatching { drawableToImageBitmap(ri.loadIcon(pm), iconSizePx) }.getOrNull()
                    } else {
                        null
                    }
                    AppInventoryEntry(
                        label = label,
                        packageName = pkg,
                        isSystemApp = isSys,
                        icon = bmp
                    )
                }
                .sortedBy { it.label.lowercase(Locale.US) }

            val sysCount = entries.count { it.isSystemApp }
            val userCount = entries.size - sysCount
            AppInventorySnapshot(
                apps = entries,
                visibleCount = entries.size,
                userAppCount = userCount,
                systemAppCount = sysCount,
                scannedAtMs = now,
                scopeNote = VISIBLE_SCOPE_NOTE
            )
        }.getOrElse { err ->
            AppInventorySnapshot(
                apps = emptyList(),
                visibleCount = 0,
                userAppCount = 0,
                systemAppCount = 0,
                scannedAtMs = now,
                scopeNote = VISIBLE_SCOPE_NOTE,
                errorMessage = err.message ?: "Unable to query visible apps"
            )
        }
    }

    /** Pure formatter for honest Bengali/English voice summary (never invents counts). */
    fun formatSummary(snapshot: AppInventorySnapshot, bengali: Boolean): String {
        if (snapshot.errorMessage != null) {
            return if (bengali) {
                "এই মুহূর্তে দৃশ্যমান অ্যাপের তালিকা পড়া যায়নি।"
            } else {
                "Could not read the visible app list right now."
            }
        }
        return if (bengali) {
            "আপনার ফোনে এই অ্যাপের জন্য দৃশ্যমান ${snapshot.visibleCount}টি অ্যাপ পাওয়া গেছে — এর মধ্যে ${snapshot.userAppCount}টি ইউজার অ্যাপ এবং ${snapshot.systemAppCount}টি সিস্টেম অ্যাপ।"
        } else {
            "Android makes ${snapshot.visibleCount} launchable apps visible here: ${snapshot.userAppCount} user apps and ${snapshot.systemAppCount} system apps."
        }
    }

    private fun drawableToImageBitmap(drawable: Drawable, sizePx: Int): ImageBitmap {
        if (drawable is BitmapDrawable && drawable.bitmap != null) {
            return Bitmap.createScaledBitmap(drawable.bitmap, sizePx, sizePx, true).asImageBitmap()
        }
        val bmp = Bitmap.createBitmap(sizePx, sizePx, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bmp)
        drawable.setBounds(0, 0, canvas.width, canvas.height)
        drawable.draw(canvas)
        return bmp.asImageBitmap()
    }
}
