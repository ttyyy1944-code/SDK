package com.alyaai

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.alyaai.core.AlyaMemory
import com.alyaai.core.AlyaMode
import com.alyaai.core.AlyaSettings
import com.alyaai.core.ChatMessage
import com.alyaai.core.LocalAlyaEngine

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
    val context = androidx.compose.ui.platform.LocalContext.current
    val memory = remember { AlyaMemory(context) }
    val engine = remember { LocalAlyaEngine() }
    val messages = remember { mutableStateListOf<ChatMessage>().apply { addAll(memory.load()) } }
    var message by remember { mutableStateOf("") }
    var mode by remember { mutableStateOf(AlyaMode.TSUNDERE) }
    var jealousy by remember { mutableIntStateOf(3) }
    var drama by remember { mutableIntStateOf(4) }

    MaterialTheme(colorScheme = darkColorScheme(
        background = Night, surface = Panel, primary = Violet,
        onBackground = Color.White, onSurface = Color.White
    )) {
        Column(
            Modifier.fillMaxSize().background(Night).padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Column {
                Text("ALYA AI", color = Color.White, fontSize = 28.sp, fontWeight = FontWeight.Bold)
                Text("SDK 0.2.0 • núcleo local inicial", color = Violet, fontSize = 13.sp)
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf(AlyaMode.TSUNDERE, AlyaMode.YANDERE, AlyaMode.NEUTRAL).forEach { item ->
                    FilterChip(
                        selected = mode == item,
                        onClick = { mode = item },
                        label = { Text(item.name.lowercase().replaceFirstChar { it.uppercase() }) }
                    )
                }
            }
            if (mode == AlyaMode.YANDERE) {
                Text("Intensidad teatral: celos $jealousy/4 • drama $drama/4", color = Color.LightGray, fontSize = 12.sp)
                Text("Celos", color = Color.White, fontSize = 12.sp)
                Slider(value = jealousy.toFloat(), onValueChange = { jealousy = it.toInt() }, valueRange = 0f..4f, steps = 3)
                Text("Dramatismo", color = Color.White, fontSize = 12.sp)
                Slider(value = drama.toFloat(), onValueChange = { drama = it.toInt() }, valueRange = 0f..4f, steps = 3)
            }
            Card(
                modifier = Modifier.fillMaxWidth().weight(1f),
                colors = CardDefaults.cardColors(containerColor = Panel),
                shape = RoundedCornerShape(20.dp)
            ) {
                LazyColumn(
                    Modifier.fillMaxSize().padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    if (messages.isEmpty()) {
                        item {
                            Text("Alya", color = Violet, fontWeight = FontWeight.Bold)
                            Text("Ya estoy aquí. Elige mi personalidad y empieza a hablar conmigo.", color = Color.White)
                        }
                    }
                    items(messages) { item ->
                        Text(if (item.fromAlya) "ALYA" else "TÚ", color = Violet, fontWeight = FontWeight.Bold, fontSize = 11.sp)
                        Text(item.text, color = Color.White)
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
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(onClick = {
                    messages.clear()
                    memory.clear()
                }, modifier = Modifier.weight(1f)) { Text("Borrar historial") }
                Button(onClick = {
                    val input = message.trim()
                    if (input.isNotEmpty()) {
                        val userMessage = ChatMessage(input, false)
                        val reply = engine.reply(input, AlyaSettings(mode, jealousy, drama))
                        val alyaMessage = ChatMessage(reply, true)
                        messages.add(userMessage)
                        messages.add(alyaMessage)
                        memory.append(userMessage)
                        memory.append(alyaMessage)
                        message = ""
                    }
                }, modifier = Modifier.weight(1f)) { Text("Enviar") }
            }
            Text(
                "Modo sin conexión de demostración. Los proveedores IA local y nube se conectarán cuando se configuren.",
                color = Color.Gray, fontSize = 10.sp
            )
        }
    }
}
