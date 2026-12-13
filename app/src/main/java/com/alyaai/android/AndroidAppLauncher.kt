package com.alyaai.android

import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager

data class LaunchResult(val launched: Boolean, val message: String)

/** Opens only an app explicitly selected by the user. No background control or hidden actions. */
class AndroidAppLauncher(private val context: Context) {
    fun launch(packageName: String): LaunchResult {
        if (packageName.isBlank() || packageName.length > 200) {
            return LaunchResult(false, "Identificador de aplicación no válido.")
        }
        return try {
            val intent = context.packageManager.getLaunchIntentForPackage(packageName)
                ?: return LaunchResult(false, "No se encontró una pantalla de inicio para esa aplicación.")
            intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            context.startActivity(intent)
            LaunchResult(true, "Aplicación abierta.")
        } catch (_: PackageManager.NameNotFoundException) {
            LaunchResult(false, "La aplicación no está instalada.")
        } catch (_: SecurityException) {
            LaunchResult(false, "Android no permitió abrir la aplicación.")
        } catch (_: Exception) {
            LaunchResult(false, "No se pudo abrir la aplicación.")
        }
    }
}
