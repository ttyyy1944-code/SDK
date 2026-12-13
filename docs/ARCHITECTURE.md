# ALYA AI — Arquitectura

## Objetivo
Aplicación Android nativa, orientada primero a móvil, con cerebro híbrido, personalidad configurable, memoria local, herramientas Android, panel flotante, Agent Builder y plugins.

## Capas
- **Alya Core:** mantiene el contexto, selecciona proveedor y entrega respuestas.
- **Providers:** adaptadores independientes para modelo local y servicio remoto. Ningún proveedor remoto se considera activo hasta que el usuario configure su endpoint/credencial.
- **Personality:** Tsundere, Yandere teatral y Neutral; intensidad de celos/drama de 0 a 4. La actuación no debe fomentar aislamiento, amenazas ni dependencia.
- **Memory:** historial local con límite de 100 mensajes; borrar historial desde ajustes.
- **Android Bridge:** acciones explícitas usando APIs Android. Cada capacidad declara permisos, propósito y confirmación.
- **Floating Panel:** overlay opcional con permiso del sistema; siempre habrá alternativa dentro de la app.
- **Agent Builder:** grafo validado, límite de 20 nodos y 30 pasos por ejecución, timeout de 60 s, cancelación y confirmación para acciones sensibles.
- **Plugins:** manifiesto, identificador, versión, permisos mínimos, activación/desactivación y validación. No cargar código arbitrario de terceros dentro del proceso principal.
- **Developer Tools:** editor de texto, JSON, consola de diagnóstico y herramientas de proyecto con sandbox; nunca ejecutar código desconocido con privilegios del teléfono.

## Enrutamiento híbrido
1. AUTO: proveedor local disponible primero; nube como alternativa si está configurada.
2. LOCAL: no enviar conversación a la nube.
3. CLOUD: usar servicio remoto solo tras configuración y consentimiento.
4. Sin proveedor: respuesta local de respaldo; indicar que no es un modelo generativo conectado.

## Estado de implementación
- Android/Compose, chat inicial y workflow APK: base creada.
- Motor local de respaldo, contratos de proveedores y memoria local: añadidos en esta etapa.
- Adaptadores reales de modelos local/nube, cifrado de memoria, pantalla de ajustes, Android Bridge, overlay, Agent Builder visual, gestor de plugins y suite de pruebas: siguientes entregas; no declarar completos hasta integrarlos y probarlos.

## Criterios de aceptación
- Compila en GitHub Actions.
- Chat local funciona sin conexión.
- Historial persiste y se puede borrar.
- AUTO no inventa que un proveedor está conectado.
- Cada permiso Android se solicita al momento de usar la función.
- Flujos limitan nodos, pasos y duración y permiten cancelar.
- Plugins muestran permisos y pueden desactivarse.
- El APK se instala y abre en un dispositivo Android compatible.
