package com.alyaai

import android.content.Intent
import android.net.Uri
import android.provider.Settings
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.alyaai.android.AlyaOverlayService

@Composable
fun FloatingPanelScreen() {
    val context = LocalContext.current
    var granted by remember { mutableStateOf(Settings.canDrawOverlays(context)) }
    Column(Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text("Panel flotante", color = Color.White, style = MaterialTheme.typography.titleMedium)
        Text("Alya puede mostrar un panel sobre otras aplicaciones únicamente después de que autorices el permiso de superposición de Android.", color = Color(0xFFB7BCD0))
        Text(if (granted) "Permiso concedido" else "Permiso pendiente", color = if (granted) Color(0xFF7CE0B1) else Color(0xFFFFC078))
        Button(onClick = {
            if (!Settings.canDrawOverlays(context)) {
                context.startActivity(Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION, Uri.parse("package:${context.packageName}")))
            }
            granted = Settings.canDrawOverlays(context)
        }, modifier = Modifier.fillMaxWidth()) { Text("Abrir permiso de Android") }
        Button(onClick = {
            granted = Settings.canDrawOverlays(context)
            if (granted) context.startService(Intent(context, AlyaOverlayService::class.java))
        }, enabled = granted, modifier = Modifier.fillMaxWidth()) { Text("Activar panel") }
        OutlinedButton(onClick = {
            context.stopService(Intent(context, AlyaOverlayService::class.java))
        }, modifier = Modifier.fillMaxWidth()) { Text("Cerrar panel") }
        Text("Puedes moverlo arrastrando el encabezado. El panel tiene un botón interno para cerrarlo. No lee ni controla otras aplicaciones.", color = Color(0xFFB7BCD0), style = MaterialTheme.typography.bodySmall)
    }
}