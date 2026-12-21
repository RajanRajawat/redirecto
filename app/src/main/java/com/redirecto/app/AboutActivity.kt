package com.redirecto.app

import android.os.Build
import android.os.Bundle
import android.view.View
import android.widget.LinearLayout
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import androidx.appcompat.app.AppCompatDelegate
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat

class AboutActivity : AppCompatActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        AppCompatDelegate.setDefaultNightMode(AppCompatDelegate.MODE_NIGHT_NO)
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_about)

        val topBar = findViewById<LinearLayout>(R.id.aboutTopBar)
        val root = findViewById<LinearLayout>(R.id.aboutRoot)
        val density = resources.displayMetrics.density
        val baseSidePad = (16f * density).toInt()
        val baseTopPad = (14f * density).toInt()
        val baseBottomPad = (14f * density).toInt()

        ViewCompat.setOnApplyWindowInsetsListener(root) { _, insets ->
            val systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            topBar.setPadding(
                baseSidePad + systemBars.left,
                baseTopPad + systemBars.top,
                baseSidePad + systemBars.right,
                baseBottomPad,
            )
            root.setPadding(0, 0, 0, systemBars.bottom)
            insets
        }

        findViewById<View>(R.id.aboutBackButton).setOnClickListener {
            finish()
        }

        val versionText = findViewById<TextView>(R.id.aboutVersionValue)
        versionText.text = readVersionName()
    }

    private fun readVersionName(): String {
        return try {
            val packageInfo = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                packageManager.getPackageInfo(
                    packageName,
                    android.content.pm.PackageManager.PackageInfoFlags.of(0),
                )
            } else {
                @Suppress("DEPRECATION")
                packageManager.getPackageInfo(packageName, 0)
            }
            packageInfo.versionName ?: "1.0.0"
        } catch (_: Exception) {
            "1.0.0"
        }
    }
}
