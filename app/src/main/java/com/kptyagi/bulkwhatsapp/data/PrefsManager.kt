package com.kptyagi.bulkwhatsapp.data

import android.content.Context

class PrefsManager(context: Context) {

    private val prefs = context.getSharedPreferences("pingbulk_prefs", Context.MODE_PRIVATE)

    var messageDraft: String
        get() = prefs.getString(KEY_MESSAGE, "Hello {name}, ") ?: "Hello {name}, "
        set(value) = prefs.edit().putString(KEY_MESSAGE, value).apply()

    var defaultCountryCode: String
        get() = prefs.getString(KEY_COUNTRY_CODE, "91") ?: "91"
        set(value) = prefs.edit().putString(KEY_COUNTRY_CODE, value).apply()

    var minDelaySec: Int
        get() = prefs.getInt(KEY_MIN_DELAY, 8)
        set(value) = prefs.edit().putInt(KEY_MIN_DELAY, value).apply()

    var maxDelaySec: Int
        get() = prefs.getInt(KEY_MAX_DELAY, 15)
        set(value) = prefs.edit().putInt(KEY_MAX_DELAY, value).apply()

    var targetPackage: String
        get() = prefs.getString(KEY_TARGET_PACKAGE, "com.whatsapp") ?: "com.whatsapp"
        set(value) = prefs.edit().putString(KEY_TARGET_PACKAGE, value).apply()

    companion object {
        private const val KEY_MESSAGE = "message_draft"
        private const val KEY_COUNTRY_CODE = "country_code"
        private const val KEY_MIN_DELAY = "min_delay_sec"
        private const val KEY_MAX_DELAY = "max_delay_sec"
        private const val KEY_TARGET_PACKAGE = "target_package"
    }
}
