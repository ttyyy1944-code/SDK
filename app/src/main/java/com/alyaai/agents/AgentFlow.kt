package com.alyaai.agents

enum class NodeType { TRIGGER, INPUT, CONDITION, ACTION, TRANSFORM, CONFIRMATION, RESULT }
data class AgentNode(val id: String, val type: NodeType, val title: String, val next: List<String> = emptyList())
data class AgentFlow(val id: String, val name: String, val nodes: List<AgentNode>, val enabled: Boolean = false)
data class FlowValidation(val valid: Boolean, val errors: List<String>)

/** Validates a directed workflow before it can be executed by a future runner. */
object AgentFlowValidator {
    const val MAX_NODES = 20
    const val MAX_STEPS = 30
    const val MAX_RUNTIME_SECONDS = 60

    fun validate(flow: AgentFlow): FlowValidation {
        val errors = mutableListOf<String>()
        if (flow.nodes.isEmpty()) errors += "Añade al menos un nodo."
        if (flow.nodes.size > MAX_NODES) errors += "Máximo $MAX_NODES nodos."
        if (flow.nodes.map { it.id }.distinct().size != flow.nodes.size) errors += "Los identificadores deben ser únicos."
        val ids = flow.nodes.map { it.id }.toSet()
        if (flow.nodes.count { it.type == NodeType.TRIGGER } != 1) errors += "Debe existir exactamente un disparador."
        flow.nodes.forEach { node ->
            node.next.filter { it !in ids }.forEach { errors += "El nodo ${node.id} apunta a un destino inexistente: $it." }
            if (node.next.size > 1 && node.type != NodeType.CONDITION) errors += "Solo una condición puede tener varias salidas."
        }
        val byId = flow.nodes.associateBy { it.id }
        val start = flow.nodes.firstOrNull { it.type == NodeType.TRIGGER }
        if (start != null) {
            val visiting = mutableSetOf<String>()
            val visited = mutableSetOf<String>()
            fun walk(id: String) {
                if (id in visiting) { errors += "Se detectó un ciclo en el flujo."; return }
                if (id in visited) return
                visiting += id
                byId[id]?.next?.forEach(::walk)
                visiting -= id
                visited += id
            }
            walk(start.id)
            if (visited.size > MAX_STEPS) errors += "El flujo supera el límite de $MAX_STEPS pasos."
        }
        return FlowValidation(errors.isEmpty(), errors.distinct())
    }
}
