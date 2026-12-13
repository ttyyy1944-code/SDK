package com.alyaai.plugins

import android.content.Context

data class AlyaPlugin(
    val id: String,
    val name: String,
    val description: String,
    val permissions: List<String>,
    val enabled: Boolean = false
)

/** Registry metadata only: no third-party code is loaded or executed by this class. */
class PluginRegistry(context: Context) {
    private val prefs = context.getSharedPreferences("alya_plugins_v1", Context.MODE_PRIVATE)
    private val catalog = listOf(
        AlyaPlugin("notes", "Notas locales", "Crear y consultar notas dentro de Alya.", listOf("notes.read", "notes.write")),
        AlyaPlugin("developer", "Herramientas de desarrollo", "Validar JSON y consultar diagnósticos.", listOf("developer.json", "developer.diagnostics")),
        AlyaPlugin("android-launcher", "Abrir aplicaciones", "Abrir una aplicación elegida por el usuario.", listOf("android.launch_app"))
    )

    fun all(): List<AlyaPlugin> {
        val enabled = prefs.getStringSet("enabled", emptySet()) ?: emptySet()
        return catalog.map { it.copy(enabled = it.id in enabled) }
    }

    fun setEnabled(id: String, value: Boolean) {
        require(catalog.any { it.id == id }) { "Complemento desconocido" }
        val enabled = (prefs.getStringSet("enabled", emptySet()) ?: emptySet()).toMutableSet()
        if (value) enabled += id else enabled -= id
        prefs.edit().putStringSet("enabled", enabled).apply()
    }
}
