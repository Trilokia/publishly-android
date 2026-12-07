package inc.trilokia.publishly.kit.feedback

import android.Manifest
import android.annotation.SuppressLint
import android.app.ActivityManager
import android.app.UiModeManager
import android.content.Context
import android.content.pm.ApplicationInfo
import android.content.pm.PackageManager
import android.content.res.Configuration
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.os.BatteryManager
import android.os.Build
import android.os.PowerManager
import android.os.Process
import android.os.StatFs
import android.os.SystemClock
import android.webkit.WebView
import androidx.core.content.ContextCompat
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.TimeZone

/**
 * The app and device facts that answer "which version, on what?" before you have to ask. Nothing
 * personal: no account, no phone number, no list of other apps, no location. Everything here is
 * readable without a permission (the network type only when the app already holds
 * `ACCESS_NETWORK_STATE`).
 */
internal object DeviceReport {
    fun app(context: Context, feedback: Feedback): FeedbackReport.Section {
        val pm = context.packageManager
        val info = runCatching { pm.getPackageInfo(context.packageName, 0) }.getOrNull()
        val debuggable = (context.applicationInfo.flags and ApplicationInfo.FLAG_DEBUGGABLE) != 0
        val running = SystemClock.elapsedRealtime() - Process.getStartElapsedRealtime()
        val rows = mutableListOf(
            "Name" to feedback.appName,
            "Package" to context.packageName,
            "Version" to "${feedback.versionName} (${feedback.versionCode})${if (debuggable) ", debug build" else ""}",
            "Installed from" to installer(context),
            "Target SDK" to context.applicationInfo.targetSdkVersion.toString(),
        )
        if (info != null) {
            rows += "First installed" to date(info.firstInstallTime)
            rows += "Last updated" to date(info.lastUpdateTime)
        }
        rows += "Running for" to duration(running)
        rows += "Language" to Locale.getDefault().toLanguageTag()
        rows += "Dark mode" to if ((context.resources.configuration.uiMode and Configuration.UI_MODE_NIGHT_MASK) == Configuration.UI_MODE_NIGHT_YES) "on" else "off"
        return FeedbackReport.Section("App", rows)
    }

    fun device(context: Context): FeedbackReport.Section {
        val res = context.resources
        val metrics = res.displayMetrics
        val config = res.configuration
        val rows = mutableListOf(
            "Model" to "${Build.MANUFACTURER} ${Build.MODEL} (${Build.DEVICE})",
            "Type" to type(context),
            "Android" to "${Build.VERSION.RELEASE} (API ${Build.VERSION.SDK_INT}), security patch ${Build.VERSION.SECURITY_PATCH}",
            "CPU" to Build.SUPPORTED_ABIS.joinToString(", "),
        )
        context.getSystemService(ActivityManager::class.java)?.let { am ->
            val mem = ActivityManager.MemoryInfo().also { am.getMemoryInfo(it) }
            rows += "Memory" to "${gb(mem.availMem)} free of ${gb(mem.totalMem)}${if (mem.lowMemory) ", low" else ""}${if (am.isLowRamDevice) ", low-RAM device" else ""}"
        }
        runCatching { StatFs(context.filesDir.path) }.getOrNull()?.let { rows += "Storage" to "${gb(it.availableBytes)} free of ${gb(it.totalBytes)}" }
        rows += "Screen" to "${metrics.widthPixels} × ${metrics.heightPixels} px, ${metrics.densityDpi} dpi, ${config.smallestScreenWidthDp} dp wide"
        rows += "Font scale" to config.fontScale.toString()
        context.getSystemService(BatteryManager::class.java)?.let { b ->
            val level = b.getIntProperty(BatteryManager.BATTERY_PROPERTY_CAPACITY)
            val saver = context.getSystemService(PowerManager::class.java)?.isPowerSaveMode == true
            if (level in 0..100) rows += "Battery" to "$level%${if (saver) ", battery saver on" else ""}"
        }
        network(context)?.let { rows += "Network" to it }
        webView()?.let { rows += "WebView" to it }
        rows += "Time zone" to TimeZone.getDefault().id
        return FeedbackReport.Section("Device", rows)
    }

    /** Phone, tablet, TV (Fire TV named), Chromebook or watch: the layout and input the bug happened with. */
    private fun type(context: Context): String {
        val pm = context.packageManager
        val ui = context.getSystemService(UiModeManager::class.java)?.currentModeType
        return when {
            pm.hasSystemFeature("amazon.hardware.fire_tv") -> "Fire TV"
            ui == Configuration.UI_MODE_TYPE_TELEVISION || pm.hasSystemFeature(PackageManager.FEATURE_LEANBACK) -> "TV"
            ui == Configuration.UI_MODE_TYPE_WATCH -> "Watch"
            pm.hasSystemFeature("org.chromium.arc") || pm.hasSystemFeature("org.chromium.arc.device_management") -> "Chromebook"
            context.resources.configuration.smallestScreenWidthDp >= 600 -> "Tablet"
            else -> "Phone"
        }
    }

    /** Google Play, another store, or "not from a store" (sideloaded, or installed from Android Studio). */
    private fun installer(context: Context): String {
        val pm = context.packageManager
        val name = runCatching {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) pm.getInstallSourceInfo(context.packageName).installingPackageName
            else @Suppress("DEPRECATION") pm.getInstallerPackageName(context.packageName)
        }.getOrNull()
        return when (name) {
            null -> "not from a store"
            "com.android.vending" -> "Google Play"
            "com.amazon.venezia" -> "Amazon Appstore"
            "com.sec.android.app.samsungapps" -> "Galaxy Store"
            "com.huawei.appmarket" -> "Huawei AppGallery"
            else -> name
        }
    }

    /** The WebView the phone uses, by package and version: old ones explain many page bugs. */
    private fun webView(): String? {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return null
        val p = runCatching { WebView.getCurrentWebViewPackage() }.getOrNull() ?: return null
        return "${p.packageName} ${p.versionName}"
    }

    // Lint can't see the permission check through the early return
    @SuppressLint("MissingPermission")
    private fun network(context: Context): String? {
        if (ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_NETWORK_STATE) != PackageManager.PERMISSION_GRANTED) return null
        val cm = context.getSystemService(ConnectivityManager::class.java) ?: return null
        val caps = runCatching { cm.getNetworkCapabilities(cm.activeNetwork) }.getOrNull() ?: return "offline"
        val kind = when {
            caps.hasTransport(NetworkCapabilities.TRANSPORT_WIFI) -> "Wi-Fi"
            caps.hasTransport(NetworkCapabilities.TRANSPORT_CELLULAR) -> "mobile data"
            caps.hasTransport(NetworkCapabilities.TRANSPORT_ETHERNET) -> "Ethernet"
            caps.hasTransport(NetworkCapabilities.TRANSPORT_VPN) -> "VPN"
            else -> "other"
        }
        val vpn = if (kind != "VPN" && caps.hasTransport(NetworkCapabilities.TRANSPORT_VPN)) ", VPN" else ""
        val metered = if (!caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_NOT_METERED)) ", metered" else ""
        return kind + vpn + metered
    }

    fun date(time: Long): String = SimpleDateFormat("yyyy-MM-dd HH:mm Z", Locale.US).format(Date(time))

    private fun gb(bytes: Long): String = String.format(Locale.US, "%.1f GB", bytes / 1_073_741_824.0)

    private fun duration(ms: Long): String {
        val min = ms / 60_000
        return when {
            min < 1 -> "under a minute"
            min < 60 -> "$min min"
            else -> "${min / 60} h ${min % 60} min"
        }
    }
}
