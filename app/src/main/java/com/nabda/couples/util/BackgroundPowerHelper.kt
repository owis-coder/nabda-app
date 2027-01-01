package com.nabda.couples.util

import android.annotation.SuppressLint
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.PowerManager
import android.provider.Settings

/**
 * Universal Background & Battery Optimization Manager across all Android phones,
 * with first-class support for Huawei EMUI (including Huawei Nova 3i / EMUI 8 & 9),
 * Xiaomi MIUI/HyperOS, Samsung OneUI, Oppo/Realme ColorOS, and Vivo OriginOS.
 */
object BackgroundPowerHelper {

    fun isIgnoringBatteryOptimizations(context: Context): Boolean {
        val pm = context.getSystemService(Context.POWER_SERVICE) as? PowerManager ?: return true
        return pm.isIgnoringBatteryOptimizations(context.packageName)
    }

    fun isHuaweiDevice(): Boolean {
        val m = "${Build.MANUFACTURER} ${Build.BRAND}".lowercase()
        return m.contains("huawei") || m.contains("honor")
    }

    /**
     * Opens Android's direct "Allow Nabda to run in background without battery restrictions" dialog,
     * falling back to the Battery Optimization settings list if blocked by OEM ROM.
     */
    @SuppressLint("BatteryLife")
    fun requestUnrestrictedBattery(context: Context) {
        try {
            val direct = Intent(Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS).apply {
                data = Uri.parse("package:${context.packageName}")
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(direct)
        } catch (_: Exception) {
            try {
                val list = Intent(Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS).apply {
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                }
                context.startActivity(list)
            } catch (_: Exception) {
                openAppDetails(context)
            }
        }
    }

    /**
     * Opens OEM-specific Background App Launch / Auto-Start manager:
     * - Huawei Nova 3i (EMUI 8/9+): StartupNormalAppListActivity / StartupAppControlActivity / ProtectActivity
     * - Xiaomi, Oppo, Vivo, Samsung fallbacks
     * - Universal fallback: App Info Settings (where Battery -> Unrestricted lives on all phones)
     */
    fun openOemBackgroundSettings(context: Context) {
        val candidates = listOf(
            // Huawei EMUI 8 / 9 / 10+ (Huawei Nova 3i "App launch" / "تشغيل التطبيقات")
            ComponentName(
                "com.huawei.systemmanager",
                "com.huawei.systemmanager.startupmgr.ui.StartupNormalAppListActivity"
            ),
            ComponentName(
                "com.huawei.systemmanager",
                "com.huawei.systemmanager.appcontrol.activity.StartupAppControlActivity"
            ),
            ComponentName(
                "com.huawei.systemmanager",
                "com.huawei.systemmanager.optimize.process.ProtectActivity"
            ),
            // Xiaomi MIUI / HyperOS
            ComponentName(
                "com.miui.securitycenter",
                "com.miui.permcenter.autostart.AutoStartManagementActivity"
            ),
            // Oppo / Realme ColorOS
            ComponentName(
                "com.coloros.safecenter",
                "com.coloros.safecenter.permission.startup.StartupAppListActivity"
            ),
            ComponentName(
                "com.oppo.safe",
                "com.oppo.safe.permission.startup.StartupAppListActivity"
            ),
            // Vivo
            ComponentName(
                "com.vivo.permissionmanager",
                "com.vivo.permissionmanager.activity.BgStartUpManagerActivity"
            ),
            // Samsung Device Care Battery
            ComponentName(
                "com.samsung.android.lool",
                "com.samsung.android.sm.battery.ui.BatteryActivity"
            )
        )

        for (comp in candidates) {
            try {
                val intent = Intent().apply {
                    component = comp
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                }
                if (context.packageManager.resolveActivity(intent, 0) != null) {
                    context.startActivity(intent)
                    return
                }
            } catch (_: Exception) {
                // Try next candidate
            }
        }

        // Universal fallback for Pixel, Motorola, Nokia, and other Android devices
        try {
            val list = Intent(Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(list)
        } catch (_: Exception) {
            openAppDetails(context)
        }
    }

    fun openAppDetails(context: Context) {
        runCatching {
            val intent = Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
                data = Uri.parse("package:${context.packageName}")
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
        }
    }
}
