package com.alyaai

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

private val Night = Color(0xFF101321)
private val Panel = Color(0xFF1B2033)
private val Violet = Color(0xFF9B8CFF)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent { AlyaApp() }
    }
}

@Composable
private fun AlyaApp() {
    var message by remember { mutableStateOf("") }
    var mode by remember { mutableStateOf("Tsundere") }
    var reply by remember { mutableStateOf("Tu asistente está lista. El cerebro híbrido y las herramientas se conectarán en las siguientes etapas.") }

    MaterialTheme(colorScheme = darkColorScheme(
        background = Night, surface = Panel, primary = Violet,
        onBackground = Color.White, onSurface = Color.White
    )) {
        Column(
            Modifier.fillMaxSize().background(Night).padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Column {
                Text("ALYA AI", color = Color.White, fontSize = 28.sp, fontWeight = FontWeight.Bold)
                Text("Asistente híbrida • SDK 0.1.0", color = Violet, fontSize = 13.sp)
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf("Tsundere", "Yandere").forEach { item ->
                    FilterChip(
                        selected = mode == item,
                        onClick = { mode = item },
                        label = { Text(item) }
                    )
                }
            }
            Card(
                modifier = Modifier.fillMaxWidth().weight(1f),
                colors = CardDefaults.cardColors(containerColor = Panel),
                shape = RoundedCornerShape(20.dp)
            ) {
                LazyColumn(Modifier.fillMaxSize().padding(16.dp)) {
                    item {
                        Text("Alya", color = Violet, fontWeight = FontWeight.Bold)
                        Spacer(Modifier.height(8.dp))
                        Text(reply, color = Color.White)
                        Spacer(Modifier.height(12.dp))
                        Text("Modo activo: $mode", color = Color.LightGray, fontSize = 12.sp)
                    }
                }
            }
            OutlinedTextField(
                value = message,
                onValueChange = { message = it },
                modifier = Modifier.fillMaxWidth(),
                placeholder = { Text("Escribe a Alya...") },
                maxLines = 3
            )
            Button(
                onClick = {
                    if (message.isNotBlank()) {
                        reply = when (mode) {
                            "Yandere" -> "¿Eh? ¡Claro que te escucho! No creas que no estaba pendiente...\n\nHas dicho: $message"
                            else -> "N-no es que estuviera esperando tu mensaje...\n\nHas dicho: $message"
                        }
                        message = ""
                    }
                },
                modifier = Modifier.fillMaxWidth()
            ) { Text("Enviar") }
            Text(
                "Prototipo inicial: respuestas locales de demostración. La conexión a modelos IA llegará después.",
                color = Color.Gray, fontSize = 11.sp
            )
        }
    }
}
