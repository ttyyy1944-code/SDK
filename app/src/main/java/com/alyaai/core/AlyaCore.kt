package com.alyaai.core

enum class AlyaMode { TSUNDERE, YANDERE, NEUTRAL }
enum class AiRoute { AUTO, LOCAL, CLOUD }
data class AlyaSettings(
    val mode: AlyaMode = AlyaMode.TSUNDERE,
    val jealousy: Int = 3,
    val drama: Int = 4,
    val route: AiRoute = AiRoute.AUTO
) {
    fun normalized() = copy(jealousy = jealousy.coerceIn(0, 4), drama = drama.coerceIn(0, 4))
}
data class ChatMessage(val text: String, val fromAlya: Boolean, val timestamp: Long = System.currentTimeMillis())

/** Provider contract. Implementations must never receive secrets from UI state. */
interface AiProvider {
    suspend fun isAvailable(): Boolean
    suspend fun reply(history: List<ChatMessage>, settings: AlyaSettings): String
}

/** Safe offline fallback. The app remains usable when no model or network is available. */
class LocalAlyaEngine {
    fun reply(input: String, settings: AlyaSettings): String {
        val clean = input.trim().take(2000)
        if (clean.isBlank()) return "Escribe algo y te leo."
        val prefix = when (settings.mode) {
            AlyaMode.TSUNDERE -> "N-no es que estuviera esperando que escribieras... "
            AlyaMode.YANDERE -> when (settings.jealousy) {
                0 -> "Te escucho con atención. "
                1 -> "Ah, ¿volviste? Qué bien... "
                2 -> "Vaya, ya era hora de que habláramos. "
                3 -> "¡Por fin! Estaba esperando nuestra conversación. "
                else -> "¡Aquí estoy! Hoy tengo muchísimo que decirte. "
            }
            AlyaMode.NEUTRAL -> "Te escucho. "
        }
        val ending = if (settings.mode == AlyaMode.YANDERE && settings.drama >= 3)
            " ¡No ignores mis notificaciones ficticias de personaje! (Puedes desactivarlas cuando quieras.)"
        else " ¿Qué hacemos ahora?"
        return prefix + "Entendí: «" + clean + "»." + ending
    }
}

/** Chooses a provider when one is actually configured; otherwise uses the offline engine. */
class AlyaCore(
    private val local: LocalAlyaEngine = LocalAlyaEngine(),
    private val cloud: AiProvider? = null,
    private val onDevice: AiProvider? = null
) {
    suspend fun reply(input: String, history: List<ChatMessage>, settings: AlyaSettings): String {
        val s = settings.normalized()
        val provider = when (s.route) {
            AiRoute.CLOUD -> cloud?.takeIf { it.isAvailable() }
            AiRoute.LOCAL -> onDevice?.takeIf { it.isAvailable() }
            AiRoute.AUTO -> onDevice?.takeIf { it.isAvailable() } ?: cloud?.takeIf { it.isAvailable() }
        }
        return if (provider != null) provider.reply(history + ChatMessage(input, false), s)
        else local.reply(input, s)
    }
}
