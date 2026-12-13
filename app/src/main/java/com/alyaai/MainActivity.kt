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
import com.alyaai.android.AndroidAppLauncher
import com.alyaai.agents.*
import com.alyaai.core.*
import com.alyaai.plugins.PluginRegistry

private val Night = Color(0xFF101321)
private val Panel = Color(0xFF1B2033)
private val Violet = Color(0xFF9B8CFF)
private val Muted = Color(0xFFB7BCD0)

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
    val preferences = remember { AlyaPreferences(context) }
    val plugins = remember { PluginRegistry(context) }
    val appLauncher = remember { AndroidAppLauncher(context) }
    val installedApps = remember { appLauncher.installedLaunchers() }
    val engine = remember { LocalAlyaEngine() }
    val messages = remember { mutableStateListOf<ChatMessage>().apply { addAll(memory.load()) } }
    var settings by remember { mutableStateOf(preferences.load()) }
    var message by remember { mutableStateOf("") }
    var tab by remember { mutableStateOf("Chat") }
    var pluginRefresh by remember { mutableIntStateOf(0) }
    LaunchedEffect(settings) { preferences.save(settings) }

    MaterialTheme(colorScheme = darkColorScheme(
        background = Night, surface = Panel, primary = Violet,
        onBackground = Color.White, onSurface = Color.White
    )) {
        Column(
            Modifier.fillMaxSize().background(Night).padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Column {
                    Text("ALYA AI", color = Color.White, fontSize = 27.sp, fontWeight = FontWeight.Bold)
                    Text("Asistente modular • SDK 0.3.0", color = Violet, fontSize = 12.sp)
                }
                Text("● LOCAL", color = Color(0xFF7CE0B1), fontSize = 11.sp)
            }
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                listOf("Chat", "Agentes", "Plugins", "Teléfono", "Ajustes").forEach { name ->
                    FilterChip(selected = tab == name, onClick = { tab = name }, label = { Text(name, fontSize = 11.sp) })
                }
            }
            when (tab) {
                "Chat" -> {
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        AlyaMode.values().forEach { item ->
                            FilterChip(
                                selected = settings.mode == item,
                                onClick = { settings = settings.copy(mode = item) },
                                label = { Text(item.name.lowercase().replaceFirstChar { it.uppercase() }, fontSize = 11.sp) }
                            )
                        }
                    }
                    if (settings.mode == AlyaMode.YANDERE) {
                        Text("Celos teatrales: ${settings.jealousy}/4", color = Muted, fontSize = 12.sp)
                        Slider(value = settings.jealousy.toFloat(), onValueChange = { settings = settings.copy(jealousy = it.toInt()) }, valueRange = 0f..4f, steps = 3)
                        Text("Dramatismo: ${settings.drama}/4", color = Muted, fontSize = 12.sp)
                        Slider(value = settings.drama.toFloat(), onValueChange = { settings = settings.copy(drama = it.toInt()) }, valueRange = 0f..4f, steps = 3)
                    }
                    Card(Modifier.fillMaxWidth().weight(1f), colors = CardDefaults.cardColors(containerColor = Panel), shape = RoundedCornerShape(18.dp)) {
                        LazyColumn(Modifier.fillMaxSize().padding(12.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            if (messages.isEmpty()) item { Text("Alya: Ya estoy aquí. Elige mi personalidad y empieza a hablar conmigo.", color = Color.White) }
                            items(messages) { item ->
                                Text(if (item.fromAlya) "ALYA" else "TÚ", color = Violet, fontWeight = FontWeight.Bold, fontSize = 10.sp)
                                Text(item.text, color = Color.White, fontSize = 14.sp)
                            }
                        }
                    }
                    OutlinedTextField(value = message, onValueChange = { message = it.take(2000) }, modifier = Modifier.fillMaxWidth(), placeholder = { Text("Escribe a Alya...") }, maxLines = 3)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(onClick = { messages.clear(); memory.clear() }, modifier = Modifier.weight(1f)) { Text("Borrar historial") }
                        Button(onClick = {
                            val input = message.trim()
                            if (input.isNotEmpty()) {
                                val user = ChatMessage(input, false)
                                val reply = ChatMessage(engine.reply(input, settings), true)
                                messages.add(user); messages.add(reply)
                                memory.append(user); memory.append(reply); message = ""
                            }
                        }, modifier = Modifier.weight(1f)) { Text("Enviar") }
                    }
                    Text("Motor de demostración sin conexión; no es todavía un LLM.", color = Muted, fontSize = 10.sp)
                }
                "Agentes" -> AgentBuilderScreen()
                "Teléfono" -> {
                    Text("Aplicaciones del teléfono", color = Color.White, fontWeight = FontWeight.Bold)
                    Text("Alya solo abre la aplicación que pulses. No controla otras apps en segundo plano.", color = Muted, fontSize = 11.sp)
                    LazyColumn(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        items(installedApps, key = { it.packageName }) { app ->
                            Card(colors = CardDefaults.cardColors(containerColor = Panel)) {
                                Row(Modifier.fillMaxWidth().padding(12.dp), horizontalArrangement = Arrangement.SpaceBetween) {
                                    Column(Modifier.weight(1f)) {
                                        Text(app.label, color = Color.White, fontWeight = FontWeight.Medium)
                                        Text(app.packageName, color = Muted, fontSize = 10.sp)
                                    }
                                    TextButton(onClick = { appLauncher.launch(app.packageName) }) { Text("Abrir") }
                                }
                            }
                        }
                    }
                }
                "Plugins" -> {
                    key(pluginRefresh) {
                        val catalog = plugins.all()
                        Text("Complementos disponibles", color = Color.White, fontWeight = FontWeight.Bold)
                        Text("El registro gestiona permisos y activación. Aún no ejecuta código externo.", color = Muted, fontSize = 11.sp)
                        LazyColumn(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            items(catalog) { plugin ->
                                Card(colors = CardDefaults.cardColors(containerColor = Panel)) {
                                    Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                            Text(plugin.name, color = Color.White, fontWeight = FontWeight.Bold)
                                            Switch(checked = plugin.enabled, onCheckedChange = { plugins.setEnabled(plugin.id, it); pluginRefresh++ })
                                        }
                                        Text(plugin.description, color = Muted, fontSize = 12.sp)
                                        Text("Permisos: " + plugin.permissions.joinToString(), color = Violet, fontSize = 10.sp)
                                    }
                                }
                            }
                        }
                    }
                }
                else -> {
                    Text("Preferencias", color = Color.White, fontWeight = FontWeight.Bold)
                    Text("Motor de respuesta preferido", color = Muted, fontSize = 12.sp)
                    AiRoute.values().forEach { route ->
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Column(Modifier.weight(1f)) {
                                Text(route.name, color = Color.White)
                                Text(when(route) {
                                    AiRoute.AUTO -> "Local primero; nube cuando se configure."
                                    AiRoute.LOCAL -> "No enviar el chat a servicios remotos."
                                    AiRoute.CLOUD -> "Requiere configurar un proveedor remoto."
                                }, color = Muted, fontSize = 10.sp)
                            }
                            RadioButton(selected = settings.route == route, onClick = { settings = settings.copy(route = route) })
                        }
                    }
                    Divider(color = Muted.copy(alpha = 0.25f))
                    Text("Personalidad guardada automáticamente: ${settings.mode.name}", color = Violet)
                    Text("Historial local: máximo 100 mensajes. Puedes borrarlo desde Chat.", color = Muted, fontSize = 12.sp)
                    Text("Los permisos Android se pedirán al activar cada función, nunca en secreto.", color = Muted, fontSize = 12.sp)
                }
            }
        }
    }
}

@Composable
private fun AgentBuilderScreen() {
    val sample = remember {
        AgentFlow(
            id = "starter",
            name = "Mi primer agente",
            nodes = listOf(
                AgentNode("start", NodeType.TRIGGER, "Inicio", listOf("input")),
                AgentNode("input", NodeType.INPUT, "Recibir mensaje", listOf("result")),
                AgentNode("result", NodeType.RESULT, "Mostrar resultado")
            )
        )
    }
    val validation = remember { AgentFlowValidator.validate(sample) }
    Text("Agent Builder", color = Color.White, fontWeight = FontWeight.Bold)
    Text("Constructor visual: prototipo inicial de estructura y validación.", color = Muted, fontSize = 11.sp)
    Card(colors = CardDefaults.cardColors(containerColor = Panel)) {
        Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text(sample.name, color = Color.White, fontWeight = FontWeight.Bold)
            sample.nodes.forEachIndexed { index, node ->
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("${index + 1}.", color = Violet)
                    Column {
                        Text(node.title, color = Color.White)
                        Text(node.type.name, color = Muted, fontSize = 10.sp)
                    }
                }
            }
            Text(if (validation.valid) "✓ Flujo válido" else validation.errors.joinToString(), color = if (validation.valid) Color(0xFF7CE0B1) else Color(0xFFFF8585))
        }
    }
    Text("Límites definidos: 20 nodos, 30 pasos y 60 segundos por ejecución. Los flujos aún no se ejecutan.", color = Muted, fontSize = 12.sp)
    Text("Tipos disponibles: disparador, entrada, condición, acción, transformación, confirmación y resultado.", color = Muted, fontSize = 12.sp)
}
