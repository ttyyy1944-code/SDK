# Android Bridge — permisos

El control del teléfono se implementa mediante APIs oficiales y permisos concedidos por el usuario.

| Capacidad | Mecanismo | Límite |
|---|---|---|
| Abrir una app | Intent de lanzamiento | Solo apps instaladas y accesibles |
| Elegir archivos | Storage Access Framework | Solo archivos elegidos por el usuario |
| Notificaciones | Notification Listener | Activación manual en Ajustes Android |
| Panel flotante | SYSTEM_ALERT_WINDOW | Permiso especial y apagado desde ajustes |
| Accesibilidad | AccessibilityService | Solo automatizaciones transparentes, descriptivas y activadas por el usuario |
| Ajustes del sistema | Settings intents | No modificar ajustes protegidos en silencio |

Nunca solicitar permisos innecesarios, capturar contraseñas, ocultar actividad, ni intentar eludir controles del sistema. Las acciones sensibles deben mostrar una confirmación antes de ejecutarse.
