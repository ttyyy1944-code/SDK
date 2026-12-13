package com.alyaai

import android.os.Bundle
import android.content.Intent
import android.net.Uri
import android.provider.Settings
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
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.alyaai.android.AndroidAppLauncher
import com.alyaai.agents.*
import com.alyaai.core.*
import com.alyaai.plugins.PluginRegistry
import kotlinx.coroutines.launch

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
    val configStore = remember { AiProviderConfigStore(context) }
    val secretStore = remember { AlyaSecretStore(context) }
    val cloudProvider = remember { OpenAiCompatibleProvider(configStore, secretStore) }
    val core = remember { AlyaCore(cloud = cloudProvider) }
    val engine = remember { LocalAlyaEngine() }
    val messages = remember { mutableStateListOf<ChatMessage>().apply { addAll(memory.load()) } }
    val scope = rememberCoroutineScope()
    var settings by remember { mutableStateOf(preferences.load()) }
    var message by remember { mutableStateOf("") }
    var tab by remember { mutableStateOf("Chat") }
    var pluginRefresh by remember { mutableIntStateOf(0) }
    var sending by remember { mutableStateOf(false) }
    var chatStatus by remember { mutableStateOf("Motor local disponible.") }
    val initialConfig = remember { configStore.load() }
    var endpoint by remember { mutableStateOf(initialConfig.endpoint) }
    var model by remember { mutableStateOf(initialConfig.model) }
    var apiKeyDraft by remember { mutableStateOf("") }
    var providerStatus by remember { mutableStateOf(if (secretStore.readApiKey() != null) "Clave cifrada guardada en este dispositivo." else "Proveedor sin configurar.") }
    LaunchedEffect(settings) { preferences.save(settings) }

    MaterialTheme(colorScheme = darkColorScheme(
        background = Night, surface = Panel, primary = Violet,
        onBackground = Color.White, onSurface = Color.White
    )) {
        Column(
            Modifier.fillMaxSize().background(Night).padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Column {
                    Text("ALYA AI", color = Color.White, fontSize = 27.sp, fontWeight = FontWeight.Bold)
                    Text("Asistente modular • SDK 0.4.0", color = Violet, fontSize = 12.sp)
                }
                Text(if (sending) "● PENSANDO" else "● LISTA", color = Color(0xFF7CE0B1), fontSize = 11.sp)
            }
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                listOf("Chat", "Agentes", "Plugins", "Teléfono", "Panel", "Dev", "Ajustes").forEach { name ->
                    FilterChip(selected = tab == name, onClick = { tab = name }, label = { Text(name, fontSize = 10.sp) })
                }
            }
            when (tab) {
                "Chat" -> {
                    Row(horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                        AlyaMode.values().forEach { item ->
                            FilterChip(
                                selected = settings.mode == item,
                                onClick = { settings = settings.copy(mode = item) },
                                label = { Text(item.name.lowercase().replaceFirstChar { it.uppercase() }, fontSize = 10.sp) }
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
                            if (messages.isEmpty()) item { Text("Alya: Ya estoy aquí. Configura un proveedor de IA en Ajustes para usar respuestas generativas.", color = Color.White) }
                            items(messages) { item ->
                                Text(if (item.fromAlya) "ALYA" else "TÚ", color = Violet, fontWeight = FontWeight.Bold, fontSize = 10.sp)
                                Text(item.text, color = Color.White, fontSize = 14.sp)
                            }
                        }
                    }
                    OutlinedTextField(value = message, onValueChange = { message = it.take(2000) }, modifier = Modifier.fillMaxWidth(), placeholder = { Text("Escribe a Alya...") }, maxLines = 3)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(onClick = { messages.clear(); memory.clear() }, modifier = Modifier.weight(1f), enabled = !sending) { Text("Borrar historial") }
                        Button(
                            onClick = {
                                val input = message.trim()
                                if (input.isNotEmpty() && !sending) {
                                    message = ""
                                    sending = true
                                    scope.launch {
                                        val user = ChatMessage(input, false)
                                        try {
                                            val configured = cloudProvider.isAvailable()
                                            if (settings.route == AiRoute.CLOUD && !configured) {
                                                throw IllegalStateException("Configura endpoint, modelo y clave en Ajustes.")
                                            }
                                            val answer = if (settings.route == AiRoute.LOCAL || !configured) {
                                                engine.reply(input, settings)
                                            } else {
                                                core.reply(input, messages.toList(), settings)
                                            }
                                            val response = ChatMessage(answer, true)
                                            messages.add(user); messages.add(response)
                                            memory.append(user); memory.append(response)
                                            chatStatus = if (configured && settings.route != AiRoute.LOCAL) "Respuesta del proveedor IA." else "Respuesta del motor local básico."
                                        } catch (error: Exception) {
                                            val response = ChatMessage("No pude completar la solicitud: ${error.message ?: "error desconocido"}", true)
                                            messages.add(user); messages.add(response)
                                            memory.append(user); memory.append(response)
                                            chatStatus = "Error de conexión o configuración."
                                        } finally {
                                            sending = false
                                        }
                                    }
                                }
                            },
                            modifier = Modifier.weight(1f),
                            enabled = !sending && message.isNotBlank()
                        ) { Text(if (sending) "Enviando..." else "Enviar") }
                    }
                    Text(chatStatus, color = Muted, fontSize = 10.sp)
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
                "Panel" -> FloatingPanelScreen()
                "Dev" -> DeveloperToolsScreen()
                "Plugins" -> {
                    key(pluginRefresh) {
                        val catalog = plugins.all()
                        Text("Complementos disponibles", color = Color.White, fontWeight = FontWeight.Bold)
                        Text("Registro funcional de catálogo y activación; todavía no carga código externo.", color = Muted, fontSize = 11.sp)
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
                    Text("Motor de respuesta", color = Muted, fontSize = 12.sp)
                    AiRoute.values().forEach { route ->
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Column(Modifier.weight(1f)) {
                                Text(route.name, color = Color.White)
                                Text(when(route) {
                                    AiRoute.AUTO -> "Proveedor configurado; si no, motor local."
                                    AiRoute.LOCAL -> "No enviar el chat a servicios remotos."
                                    AiRoute.CLOUD -> "Usa el proveedor configurado y requiere una clave."
                                }, color = Muted, fontSize = 10.sp)
                            }
                            RadioButton(selected = settings.route == route, onClick = { settings = settings.copy(route = route) })
                        }
                    }
                    Divider(color = Muted.copy(alpha = 0.25f))
                    Text("Proveedor compatible con OpenAI Chat Completions", color = Violet, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                    OutlinedTextField(value = endpoint, onValueChange = { endpoint = it.take(500) }, modifier = Modifier.fillMaxWidth(), label = { Text("Endpoint HTTPS") }, singleLine = true)
                    OutlinedTextField(value = model, onValueChange = { model = it.take(100) }, modifier = Modifier.fillMaxWidth(), label = { Text("Modelo") }, singleLine = true)
                    OutlinedTextField(
                        value = apiKeyDraft,
                        onValueChange = { apiKeyDraft = it.take(4096) },
                        modifier = Modifier.fillMaxWidth(),
                        label = { Text("Clave API (no la compartas en el chat)") },
                        visualTransformation = PasswordVisualTransformation(),
                        singleLine = true
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(onClick = {
                            try {
                                configStore.save(AiProviderConfig(endpoint.trim(), model.trim()))
                                if (apiKeyDraft.isNotBlank()) secretStore.saveApiKey(apiKeyDraft)
                                apiKeyDraft = ""
                                providerStatus = if (secretStore.readApiKey() != null) "Configuración guardada; clave cifrada con Android Keystore." else "Endpoint y modelo guardados; falta una clave API."
                            } catch (e: Exception) {
                                providerStatus = "No se pudo guardar: ${e.message}"
                            }
                        }, modifier = Modifier.weight(1f)) { Text("Guardar") }
                        OutlinedButton(onClick = {
                            secretStore.clearApiKey()
                            apiKeyDraft = ""
                            providerStatus = "Clave eliminada del almacenamiento local."
                        }, modifier = Modifier.weight(1f)) { Text("Eliminar clave") }
                    }
                    Text(providerStatus, color = Muted, fontSize = 11.sp)
                    Text("La clave se cifra en Android Keystore. El proveedor puede cobrar por uso; consulta sus condiciones antes de usarlo. No pegues tu clave aquí en el chat.", color = Muted, fontSize = 10.sp)
                    Text("Historial local: máximo 100 mensajes. Puedes borrarlo desde Chat.", color = Muted, fontSize = 11.sp)
                }
            }
        }
    }
}

@Composable
private fun AgentBuilderScreen() {
    val context = androidx.compose.ui.platform.LocalContext.current
    val store = remember { AgentFlowStore(context) }
    val runtime = remember { AgentFlowRuntime() }
    val scope = rememberCoroutineScope()
    fun makeFlow(uppercase: Boolean): AgentFlow {
        val nodes = mutableListOf(
            AgentNode("start", NodeType.TRIGGER, "Inicio", listOf("input")),
            AgentNode("input", NodeType.INPUT, "Recibir mensaje", listOf(if (uppercase) "transform" else "reply"))
        )
        if (uppercase) nodes += AgentNode("transform", NodeType.TRANSFORM, "Mayúsculas", listOf("reply"))
        nodes += AgentNode("reply", NodeType.ACTION, "alya_reply", listOf("result"))
        nodes += AgentNode("result", NodeType.RESULT, "Mostrar resultado")
        return AgentFlow("starter", "Mi primer agente", nodes)
    }
    var flow by remember { mutableStateOf(store.load("starter") ?: makeFlow(true)) }
    var input by remember { mutableStateOf("Hola Alya") }
    var output by remember { mutableStateOf("Guarda el flujo y pulsa Ejecutar para probarlo.") }
    var running by remember { mutableStateOf(false) }
    val validation = remember(flow) { AgentFlowValidator.validate(flow) }

    Text("Agent Builder", color = Color.White, fontWeight = FontWeight.Bold)
    Text("Crea, guarda y ejecuta un flujo local con acciones registradas.", color = Muted, fontSize = 11.sp)
    Card(colors = CardDefaults.cardColors(containerColor = Panel)) {
        Column(Modifier.fillMaxWidth().padding(14.dp), verticalArrangement = Arrangement.spacedBy(9.dp)) {
            Text(flow.name, color = Color.White, fontWeight = FontWeight.Bold)
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text("Transformación: mayúsculas", color = Color.White, fontSize = 12.sp)
                Switch(checked = flow.nodes.any { it.type == NodeType.TRANSFORM }, onCheckedChange = { enabled ->
                    flow = makeFlow(enabled)
                })
            }
            flow.nodes.forEachIndexed { index, node ->
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("${index + 1}.", color = Violet)
                    Column {
                        Text(node.title, color = Color.White)
                        Text(node.type.name, color = Muted, fontSize = 10.sp)
                    }
                }
            }
            Text(if (validation.valid) "✓ Flujo válido" else validation.errors.joinToString(), color = if (validation.valid) Color(0xFF7CE0B1) else Color(0xFFFF8585), fontSize = 11.sp)
            OutlinedTextField(value = input, onValueChange = { input = it.take(2000) }, modifier = Modifier.fillMaxWidth(), label = { Text("Entrada de prueba") }, maxLines = 2)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(onClick = {
                    store.save(flow)
                    output = "Flujo guardado en este dispositivo."
                }, modifier = Modifier.weight(1f), enabled = validation.valid) { Text("Guardar") }
                Button(onClick = {
                    if (!running && validation.valid) {
                        running = true
                        scope.launch {
                            val result = runtime.run(flow, input)
                            output = if (result.success) "Resultado (${result.steps} pasos): ${result.output}"
                            else "Flujo detenido: ${result.error ?: "error"}"
                            running = false
                        }
                    }
                }, modifier = Modifier.weight(1f), enabled = !running && validation.valid) {
                    Text(if (running) "Ejecutando..." else "Ejecutar")
                }
            }
            Text(output, color = Violet, fontSize = 12.sp)
        }
    }
    Text("Límites: 20 nodos, 30 pasos y 60 segundos. Solo se ejecutan acciones integradas permitidas; no se ejecuta código arbitrario.", color = Muted, fontSize = 11.sp)
}
