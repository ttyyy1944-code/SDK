package com.alyaai.core

import android.content.Context

class AlyaPreferences(context: Context) {
    private val prefs = context.getSharedPreferences("alya_settings_v1", Context.MODE_PRIVATE)

    fun load() = AlyaSettings(
        mode = runCatching { AlyaMode.valueOf(prefs.getString("mode", AlyaMode.TSUNDERE.name)!!) }.getOrDefault(AlyaMode.TSUNDERE),
        jealousy = prefs.getInt("jealousy", 3).coerceIn(0, 4),
        drama = prefs.getInt("drama", 4).coerceIn(0, 4),
        route = runCatching { AiRoute.valueOf(prefs.getString("route", AiRoute.AUTO.name)!!) }.getOrDefault(AiRoute.AUTO)
    )

    fun save(settings: AlyaSettings) {
        prefs.edit()
            .putString("mode", settings.mode.name)
            .putInt("jealousy", settings.jealousy.coerceIn(0, 4))
            .putInt("drama", settings.drama.coerceIn(0, 4))
            .putString("route", settings.route.name)
            .apply()
    }
}
