package com.redirecto.app

import android.os.Bundle
import android.view.View
import android.widget.LinearLayout
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import androidx.appcompat.app.AppCompatDelegate
import androidx.appcompat.widget.SwitchCompat
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat

class SettingsActivity : AppCompatActivity() {

    private lateinit var switchWhatsApp: SwitchCompat
    private lateinit var switchWhatsAppBusiness: SwitchCompat
    private lateinit var whatsAppSubtitle: TextView
    private lateinit var whatsAppBusinessSubtitle: TextView
    private lateinit var notInstalledWhatsApp: View
    private lateinit var notInstalledBusiness: View

    override fun onCreate(savedInstanceState: Bundle?) {
        AppCompatDelegate.setDefaultNightMode(AppCompatDelegate.MODE_NIGHT_NO)
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_settings)

        val topBar = findViewById<LinearLayout>(R.id.settingsTopBar)
        val root = findViewById<LinearLayout>(R.id.settingsRoot)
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

        findViewById<View>(R.id.settingsBackButton).setOnClickListener {
            finish()
        }

        switchWhatsApp = findViewById(R.id.switchWhatsApp)
        switchWhatsAppBusiness = findViewById(R.id.switchWhatsAppBusiness)
        whatsAppSubtitle = findViewById(R.id.whatsAppSubtitle)
        whatsAppBusinessSubtitle = findViewById(R.id.whatsAppBusinessSubtitle)
        notInstalledWhatsApp = findViewById(R.id.statusNotInstalledWhatsApp)
        notInstalledBusiness = findViewById(R.id.statusNotInstalledBusiness)
    }

    override fun onResume() {
        super.onResume()
        refreshApps()
    }

    private fun refreshApps() {
        val installed = WhatsAppLauncher.getInstalledApps(this).toSet()

        bindAppRow(
            app = WhatsAppApp.PERSONAL,
            isInstalled = WhatsAppApp.PERSONAL in installed,
            toggle = switchWhatsApp,
            subtitle = whatsAppSubtitle,
            notInstalledBadge = notInstalledWhatsApp,
        )

        bindAppRow(
            app = WhatsAppApp.BUSINESS,
            isInstalled = WhatsAppApp.BUSINESS in installed,
            toggle = switchWhatsAppBusiness,
            subtitle = whatsAppBusinessSubtitle,
            notInstalledBadge = notInstalledBusiness,
        )
    }

    private fun bindAppRow(
        app: WhatsAppApp,
        isInstalled: Boolean,
        toggle: SwitchCompat,
        subtitle: TextView,
        notInstalledBadge: View,
    ) {
        toggle.setOnCheckedChangeListener(null)

        if (!isInstalled) {
            toggle.visibility = View.GONE
            notInstalledBadge.visibility = View.VISIBLE
            subtitle.setText(R.string.settings_not_installed)
            return
        }

        val enabled = WhatsAppPreferences.isEnabled(this, app)
        notInstalledBadge.visibility = View.GONE
        toggle.visibility = View.VISIBLE
        toggle.isChecked = enabled
        subtitle.setText(
            if (enabled) R.string.settings_enabled_subtitle else R.string.settings_disabled_subtitle,
        )

        toggle.setOnCheckedChangeListener { _, isChecked ->
            WhatsAppPreferences.setEnabled(this, app, isChecked)
            subtitle.setText(
                if (isChecked) R.string.settings_enabled_subtitle else R.string.settings_disabled_subtitle,
            )
        }
    }
}
