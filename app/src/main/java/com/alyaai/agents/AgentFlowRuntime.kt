package com.alyaai.agents

import android.content.Context
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withTimeout
import org.json.JSONArray
import org.json.JSONObject

data class AgentRunResult(val success: Boolean, val output: String, val steps: Int, val error: String? = null)

/** Executes only built-in, explicitly registered actions. No arbitrary code or reflection. */
class AgentFlowRuntime {
    private val actions: Map<String, suspend (String) -> String> = mapOf(
        "alya_reply" to { input -> "Alya recibió tu mensaje: $input" },
        "uppercase" to { input -> input.uppercase() },
        "trim" to { input -> input.trim() }
    )

    suspend fun run(flow: AgentFlow, input: String): AgentRunResult {
        val validation = AgentFlowValidator.validate(flow)
        if (!validation.valid) return AgentRunResult(false, "", 0, validation.errors.joinToString(" "))
        return try {
            withTimeout(AgentFlowValidator.MAX_RUNTIME_SECONDS * 1000L) {
                val byId = flow.nodes.associateBy { it.id }
                var current = flow.nodes.single { it.type == NodeType.TRIGGER }
                var value = input.take(2000)
                var steps = 0
                while (true) {
                    currentCoroutineContext().ensureActive()
                    if (++steps > AgentFlowValidator.MAX_STEPS) {
                        return@withTimeout AgentRunResult(false, value, steps, "Se alcanzó el límite de pasos.")
                    }
                    when (current.type) {
                        NodeType.TRIGGER -> Unit
                        NodeType.INPUT -> Unit
                        NodeType.CONDITION -> {
                            val condition = current.title.removePrefix("Contiene:").trim()
                            val matches = condition.isNotEmpty() && value.contains(condition, ignoreCase = true)
                            val destination = current.next.getOrNull(if (matches) 0 else 1)
                                ?: current.next.firstOrNull()
                            if (destination == null) return@withTimeout AgentRunResult(true, value, steps)
                            current = byId[destination] ?: return@withTimeout AgentRunResult(false, value, steps, "Destino no encontrado.")
                            continue
                        }
                        NodeType.TRANSFORM -> value = when (current.title.lowercase()) {
                            "mayúsculas" -> value.uppercase()
                            "minúsculas" -> value.lowercase()
                            "recortar" -> value.trim()
                            else -> value
                        }
                        NodeType.ACTION -> {
                            val actionId = current.title.substringAfter(":", current.title).trim()
                            val action = actions[actionId]
                                ?: return@withTimeout AgentRunResult(false, value, steps, "Acción no permitida: $actionId")
                            value = action(value).take(4000)
                        }
                        NodeType.CONFIRMATION -> return@withTimeout AgentRunResult(false, value, steps, "Este flujo requiere confirmación manual y se detuvo de forma segura.")
                        NodeType.RESULT -> return@withTimeout AgentRunResult(true, value, steps)
                    }
                    val next = current.next.firstOrNull()
                        ?: return@withTimeout AgentRunResult(true, value, steps)
                    current = byId[next] ?: return@withTimeout AgentRunResult(false, value, steps, "Destino no encontrado.")
                }
                @Suppress("UNREACHABLE_CODE")
                AgentRunResult(true, value, steps)
            }
        } catch (_: kotlinx.coroutines.TimeoutCancellationException) {
            AgentRunResult(false, "", AgentFlowValidator.MAX_STEPS, "Tiempo máximo de 60 segundos alcanzado.")
        } catch (cancelled: kotlinx.coroutines.CancellationException) {
            throw cancelled
        } catch (e: Exception) {
            AgentRunResult(false, "", 0, e.message ?: "Error de ejecución.")
        }
    }
}

/** Persists the flow as JSON in app-private preferences. */
class AgentFlowStore(context: Context) {
    private val prefs = context.getSharedPreferences("alya_agent_flows", Context.MODE_PRIVATE)

    fun save(flow: AgentFlow) {
        val nodes = JSONArray()
        flow.nodes.forEach { node ->
            nodes.put(JSONObject().put("id", node.id).put("type", node.type.name)
                .put("title", node.title).put("next", JSONArray(node.next)))
        }
        val json = JSONObject().put("id", flow.id).put("name", flow.name)
            .put("enabled", flow.enabled).put("nodes", nodes)
        prefs.edit().putString("flow_${flow.id}", json.toString()).apply()
    }

    fun load(id: String): AgentFlow? = runCatching {
        val json = JSONObject(prefs.getString("flow_$id", null) ?: return null)
        val nodesJson = json.getJSONArray("nodes")
        val nodes = (0 until nodesJson.length()).map { index ->
            val item = nodesJson.getJSONObject(index)
            val nextJson = item.getJSONArray("next")
            AgentNode(
                item.getString("id"),
                NodeType.valueOf(item.getString("type")),
                item.getString("title"),
                (0 until nextJson.length()).map(nextJson::getString)
            )
        }
        AgentFlow(json.getString("id"), json.getString("name"), nodes, json.optBoolean("enabled"))
    }.getOrNull()
}
