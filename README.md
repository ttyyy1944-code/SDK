# ALYA AI SDK

Base Android nativa para **Alya AI**, una asistente con cerebro híbrido (local + nube), personalidad configurable, herramientas Android, panel flotante, Agent Builder y plugins.

## Estado actual

**0.1.0 — Foundation**
- Proyecto Android con Kotlin y Jetpack Compose.
- Interfaz inicial de chat.
- Selector de personalidad Tsundere / Yandere (demo local).
- GitHub Actions para compilar y publicar el APK debug como artifact.

> Esta versión es una base visual. Todavía no incluye un modelo de IA conectado, memoria persistente, automatización del teléfono ni sistema de plugins ejecutable.

## Compilar

GitHub Actions ejecuta `gradle :app:assembleDebug` en cada push a `main` y también permite ejecución manual. Descarga el artifact `AlyaAI-debug-apk` desde la ejecución del workflow.

## Arquitectura prevista

- Alya Core: enrutamiento entre modelos locales y nube.
- Personality: perfiles y niveles de intensidad.
- Memory: almacenamiento local controlado.
- Android Bridge: acciones mediante APIs y permisos Android.
- Floating Panel: panel superpuesto con permiso explícito.
- Agent Builder: flujos con límites, cancelación y confirmaciones.
- Plugins: extensiones con permisos mínimos.

## Seguridad

Las acciones sensibles requieren permisos Android y confirmación del usuario. No se implementa acceso oculto ni control irrestricto del dispositivo.
