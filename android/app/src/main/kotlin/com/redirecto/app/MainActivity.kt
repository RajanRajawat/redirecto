package com.redirecto.app

import android.Manifest
import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat
import io.flutter.embedding.android.FlutterActivity
import io.flutter.embedding.engine.FlutterEngine
import io.flutter.plugin.common.MethodChannel

class MainActivity : FlutterActivity() {
    private val whatsAppChannelName = "com.redirecto.app/whatsapp"
    private val permissionChannelName = "com.redirecto.app/permissions"

    private val callLogPermissionRequestCode = 1001
    private val prefsName = "redirecto_prefs"
    private val keyRequestedCallLog = "requested_call_log"

    private val supportedPackages = listOf(
        "com.whatsapp",
        "com.whatsapp.w4b",
    )

    private val digitsOnlyRegex = Regex("^[0-9]{7,15}$")

    private var pendingPermissionResult: MethodChannel.Result? = null

    override fun configureFlutterEngine(flutterEngine: FlutterEngine) {
        super.configureFlutterEngine(flutterEngine)

        MethodChannel(
            flutterEngine.dartExecutor.binaryMessenger,
            whatsAppChannelName,
        ).setMethodCallHandler { call, result ->
            when (call.method) {
                "getInstalledWhatsAppApps" -> {
                    val installed = supportedPackages.filter { isPackageInstalled(it) }
                    result.success(installed)
                }

                "openWhatsAppChat" -> {
                    val packageName = call.argument<String>("packageName")
                    val phone = call.argument<String>("phone")

                    if (packageName == null ||
                        packageName !in supportedPackages ||
                        phone == null ||
                        !digitsOnlyRegex.matches(phone)
                    ) {
                        result.error(
                            "INVALID_ARGUMENT",
                            "Invalid WhatsApp package name or phone number.",
                            null,
                        )
                        return@setMethodCallHandler
                    }

                    val launched = launchWhatsAppChat(packageName, phone)
                    result.success(launched)
                }

                else -> result.notImplemented()
            }
        }

        MethodChannel(
            flutterEngine.dartExecutor.binaryMessenger,
            permissionChannelName,
        ).setMethodCallHandler { call, result ->
            when (call.method) {
                "getCallLogPermissionStatus" -> {
                    result.success(currentCallLogPermissionState())
                }

                "requestCallLogPermission" -> {
                    if (hasCallLogPermission()) {
                        result.success("granted")
                        return@setMethodCallHandler
                    }

                    if (pendingPermissionResult != null) {
                        result.error(
                            "ALREADY_REQUESTING",
                            "A permission request is already in progress.",
                            null,
                        )
                        return@setMethodCallHandler
                    }

                    markCallLogRequested()
                    pendingPermissionResult = result
                    ActivityCompat.requestPermissions(
                        this,
                        arrayOf(Manifest.permission.READ_CALL_LOG),
                        callLogPermissionRequestCode,
                    )
                }

                "openAppSettings" -> {
                    val intent = Intent(
                        Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                        Uri.fromParts("package", packageName, null),
                    ).apply {
                        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                    }
                    try {
                        startActivity(intent)
                        result.success(true)
                    } catch (_: ActivityNotFoundException) {
                        result.success(false)
                    }
                }

                else -> result.notImplemented()
            }
        }
    }

    override fun onRequestPermissionsResult(
        requestCode: Int,
        permissions: Array<out String>,
        grantResults: IntArray,
    ) {
        if (requestCode == callLogPermissionRequestCode) {
            val pending = pendingPermissionResult
            pendingPermissionResult = null

            if (pending != null) {
                if (grantResults.isEmpty()) {
                    // System cancelled or interrupted the dialog; allow retrying cleanly.
                    pending.success("denied")
                } else if (grantResults[0] == PackageManager.PERMISSION_GRANTED) {
                    pending.success("granted")
                } else {
                    pending.success(currentCallLogPermissionState())
                }
            }
            return
        }

        super.onRequestPermissionsResult(requestCode, permissions, grantResults)
    }

    private fun hasCallLogPermission(): Boolean {
        return ContextCompat.checkSelfPermission(
            this,
            Manifest.permission.READ_CALL_LOG,
        ) == PackageManager.PERMISSION_GRANTED
    }

    private fun wasCallLogRequestedBefore(): Boolean {
        return getSharedPreferences(prefsName, Context.MODE_PRIVATE)
            .getBoolean(keyRequestedCallLog, false)
    }

    private fun markCallLogRequested() {
        getSharedPreferences(prefsName, Context.MODE_PRIVATE)
            .edit()
            .putBoolean(keyRequestedCallLog, true)
            .apply()
    }

    private fun currentCallLogPermissionState(): String {
        if (hasCallLogPermission()) return "granted"

        if (!wasCallLogRequestedBefore()) {
            return "notRequested"
        }

        val canShowRationale = ActivityCompat.shouldShowRequestPermissionRationale(
            this,
            Manifest.permission.READ_CALL_LOG,
        )
        return if (canShowRationale) "denied" else "permanentlyDenied"
    }

    private fun isPackageInstalled(packageName: String): Boolean {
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

    private fun launchWhatsAppChat(packageName: String, phone: String): Boolean {
        val candidateUris = listOf(
            "https://api.whatsapp.com/send?phone=$phone",
            "whatsapp://send?phone=$phone",
        )

        for (uriString in candidateUris) {
            val intent = Intent(Intent.ACTION_VIEW, Uri.parse(uriString)).apply {
                setPackage(packageName)
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            try {
                startActivity(intent)
                return true
            } catch (_: ActivityNotFoundException) {
                // Try the next URI scheme for the same package.
            } catch (_: SecurityException) {
                // Fall through if the target activity cannot be started.
            }
        }

        return false
    }
}
