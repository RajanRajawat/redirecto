package com.redirecto.app

import android.content.Context

/**
 * Stores user preferences for which installed WhatsApp apps should be enabled
 * as launch targets from the home screen.
 */
object WhatsAppPreferences {
    private const val PREFS_NAME = "redirecto_prefs"
    private const val KEY_ENABLE_PERSONAL = "enable_whatsapp_personal"
    private const val KEY_ENABLE_BUSINESS = "enable_whatsapp_business"

    private fun keyFor(app: WhatsAppApp): String {
        return when (app) {
            WhatsAppApp.PERSONAL -> KEY_ENABLE_PERSONAL
            WhatsAppApp.BUSINESS -> KEY_ENABLE_BUSINESS
        }
    }

    fun isEnabled(context: Context, app: WhatsAppApp): Boolean {
        return context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .getBoolean(keyFor(app), true)
    }

    fun setEnabled(context: Context, app: WhatsAppApp, enabled: Boolean) {
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putBoolean(keyFor(app), enabled)
            .apply()
    }
}
