package com.alyaai

import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.unit.dp
import org.json.JSONTokener

@Composable
fun DeveloperToolsScreen() {
    var source by remember { mutableStateOf("{\n  \"name\": \"Alya\",\n  \"enabled\": true\n}") }
    var result by remember { mutableStateOf("Escribe JSON y pulsa Validar.") }
    var valid by remember { mutableStateOf<Boolean?>(null) }
    val clipboard = LocalClipboardManager.current
    Column(Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Text("Herramientas de desarrollo", color = Color.White, style = MaterialTheme.typography.titleMedium)
        Text("Editor JSON local. No ejecuta scripts ni código del sistema.", color = Color(0xFFB7BCD0))
        OutlinedTextField(value = source, onValueChange = { source = it.take(20000); valid = null },
            modifier = Modifier.fillMaxWidth().weight(1f), label = { Text("Documento JSON") }, minLines = 10)
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Button(onClick = {
                try {
                    JSONTokener(source).nextValue()
                    val trailing = JSONTokener(source).apply { nextValue() }.nextClean()
                    if (trailing != 0.toChar()) throw IllegalArgumentException("Contenido adicional.")
                    result = "JSON válido."
                    valid = true
                } catch (e: Exception) {
                    result = "JSON no válido: ${e.message ?: "sintaxis incorrecta"}"
                    valid = false
                }
            }, modifier = Modifier.weight(1f)) { Text("Validar JSON") }
            OutlinedButton(onClick = { clipboard.setText(AnnotatedString(source)) }, modifier = Modifier.weight(1f)) { Text("Copiar") }
        }
        Text(result, color = when(valid) { true -> Color(0xFF7CE0B1); false -> Color(0xFFFF8585); else -> Color(0xFFB7BCD0) })
        Text("Límite: 20 KB. Validación local, sin enviar contenido a Internet.", color = Color(0xFFB7BCD0), style = MaterialTheme.typography.bodySmall)
    }
}