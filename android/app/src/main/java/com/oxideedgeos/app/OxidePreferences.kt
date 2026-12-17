package com.oxideedgeos.app

import android.content.Context

class OxidePreferences(context: Context) {
    private val preferences = context.getSharedPreferences("oxide_edge_os", Context.MODE_PRIVATE)

    var themeIndex: Int
        get() = preferences.getInt("theme", 0)
        set(value) { preferences.edit().putInt("theme", value.coerceAtLeast(0)).apply() }

    var notificationsEnabled: Boolean
        get() = preferences.getBoolean("notifications_enabled", true)
        set(value) { preferences.edit().putBoolean("notifications_enabled", value).apply() }

    var launchOnStartup: Boolean
        get() = preferences.getBoolean("launch_on_startup", false)
        set(value) { preferences.edit().putBoolean("launch_on_startup", value).apply() }

    fun readString(key: String, fallback: String = ""): String =
        preferences.getString(key, fallback) ?: fallback

    fun writeString(key: String, value: String) {
        preferences.edit().putString(key, value).apply()
    }
}
