package com.iappyx.launcher.ravenos

import android.Manifest
import android.app.Activity
import android.app.role.RoleManager
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat

/** Explicit/revocable Android special-access entry points for high-awareness RavenOS modes. */
object RavenPermissionDeck {
    const val REQUEST_POST_NOTIFICATIONS = 0x5241
    const val REQUEST_GOBLIN_VOICE_MIC = 0x5242

    /** Called only from an explicit Goblin Voice tap; never auto-start on grant. */
    fun ensureGoblinVoiceMicrophone(activity: Activity): Boolean {
        if (ContextCompat.checkSelfPermission(activity, Manifest.permission.RECORD_AUDIO) ==
            android.content.pm.PackageManager.PERMISSION_GRANTED) return true
        ActivityCompat.requestPermissions(activity, arrayOf(Manifest.permission.RECORD_AUDIO), REQUEST_GOBLIN_VOICE_MIC)
        return false
    }

    fun ensureOfficeBarNotifications(activity: Activity): Boolean {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) return true
        if (ContextCompat.checkSelfPermission(activity, Manifest.permission.POST_NOTIFICATIONS) ==
            android.content.pm.PackageManager.PERMISSION_GRANTED) return true
        ActivityCompat.requestPermissions(
            activity,
            arrayOf(Manifest.permission.POST_NOTIFICATIONS),
            REQUEST_POST_NOTIFICATIONS,
        )
        return false
    }

    fun requestDefaultHome(activity: Activity) {
        try {
            val roles = activity.getSystemService(RoleManager::class.java)
            if (roles != null && roles.isRoleAvailable(RoleManager.ROLE_HOME)) {
                if (!roles.isRoleHeld(RoleManager.ROLE_HOME)) {
                    activity.startActivity(roles.createRequestRoleIntent(RoleManager.ROLE_HOME))
                }
                return
            }
        } catch (_: Throwable) {}
        safeStart(activity, Intent(Settings.ACTION_HOME_SETTINGS))
    }

    fun openForegroundAwareness(activity: Activity) {
        safeStart(activity, Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS))
    }

    /** Optional app-level foreground fallback. Android owns and can revoke this grant. */
    fun openUsageAwareness(activity: Activity) {
        safeStart(
            activity,
            Intent(Settings.ACTION_USAGE_ACCESS_SETTINGS).apply {
                data = Uri.parse("package:${activity.packageName}")
            },
        )
    }

    fun openNotificationAwareness(activity: Activity) {
        safeStart(activity, Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS))
    }

    fun openOverlayAccess(activity: Activity) {
        safeStart(
            activity,
            Intent(
                Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
                Uri.parse("package:${activity.packageName}"),
            ),
        )
    }

    /** Opens Android's owner-controlled MediaProjection consent surface. Each session requires consent. */
    fun armGoblinEye(activity: Activity) {
        safeStart(activity, Intent(activity, RavenScreenWatchActivity::class.java))
    }

    fun stopGoblinEye(activity: Activity) {
        RavenScreenWatchService.stop(activity)
    }

    /** Opens the system battery-optimization surface; RavenOS never bypasses it silently. */
    fun openBatteryOptimization(activity: Activity) {
        safeStart(activity, Intent(Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS))
    }

    /** Best-effort standard battery settings entry; Samsung's Never Sleeping list remains owner-managed. */
    fun openBatterySettings(activity: Activity) {
        safeStart(activity, Intent(Settings.ACTION_BATTERY_SAVER_SETTINGS))
    }

    fun openAppDetails(activity: Activity) {
        safeStart(
            activity,
            Intent(
                Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                Uri.parse("package:${activity.packageName}"),
            ),
        )
    }

    /** Inspect current readiness without requesting or escalating any permission. */
    fun showOmniAwareness(activity: Activity) {
        val snapshot = RavenAwarenessStatus.snapshot(activity)
        android.app.AlertDialog.Builder(activity)
            .setTitle("OMNI AWARENESS")
            .setMessage("Readiness is not observation. Optional permissions are not required for basic offline chat.\n\n" +
                snapshot.omniAwarenessText())
            .setPositiveButton("Close", null)
            .setNeutralButton("App permissions") { _, _ -> openAppDetails(activity) }
            .show()
    }

    private fun safeStart(activity: Activity, intent: Intent) {
        try { activity.startActivity(intent) }
        catch (_: Throwable) {
            try { activity.startActivity(Intent(Settings.ACTION_SETTINGS)) }
            catch (_: Throwable) {}
        }
    }
}
