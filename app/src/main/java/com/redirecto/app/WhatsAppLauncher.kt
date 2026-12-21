package com.redirecto.app

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build

enum class WhatsAppApp(
    val packageName: String,
    val label: String,
) {
    PERSONAL(packageName = "com.whatsapp", label = "WhatsApp"),
    BUSINESS(packageName = "com.whatsapp.w4b", label = "WhatsApp Business"),
}

object WhatsAppLauncher {
    private val digitsOnlyRegex = Regex("^[0-9]{7,15}$")

    fun getInstalledApps(context: Context): List<WhatsAppApp> {
        return WhatsAppApp.entries.filter { isPackageInstalled(context.packageManager, it.packageName) }
    }

    fun openChat(
        context: Context,
        app: WhatsAppApp,
        internationalDigits: String,
    ): Boolean {
        if (!digitsOnlyRegex.matches(internationalDigits)) return false

        val candidateUris = listOf(
            "https://api.whatsapp.com/send?phone=$internationalDigits",
            "whatsapp://send?phone=$internationalDigits",
        )

        for (uriString in candidateUris) {
            val intent = Intent(Intent.ACTION_VIEW, Uri.parse(uriString)).apply {
                setPackage(app.packageName)
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            try {
                context.startActivity(intent)
                return true
            } catch (_: ActivityNotFoundException) {
                // Try next URI scheme for the same package.
            } catch (_: SecurityException) {
                // Fall through if target activity cannot be started.
            }
        }
        return false
    }

    private fun isPackageInstalled(packageManager: PackageManager, packageName: String): Boolean {
        return try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                packageManager.getPackageInfo(
                    packageName,
                    PackageManager.PackageInfoFlags.of(0),
                )
            } else {
                @Suppress("DEPRECATION")
                packageManager.getPackageInfo(packageName, 0)
            }
            true
        } catch (_: PackageManager.NameNotFoundException) {
            false
        }
    }
}
