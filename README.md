# Aldea Pixel

Tarea 05 de Aplicaciones Móviles. App nativa Kotlin basada en Menu2, el proyecto de clase.

| Menú | Cómo probarlo | Resultado |
|---|---|---|
| Opciones | Tres puntos de la barra superior | Ayuda y pausa de la animación |
| Emergente (PopupMenu) | Pulsa Hora del día | Mañana, Tarde y Noche |
| Contextual flotante (ContextMenu) | Mantén pulsada una casa, o usa Casas | Controla la luz y envía al vecino de visita |

Desliza sobre el cielo para empujar las nubes; de noche quedará una estela breve. El paisaje se dibuja en capas 2D sin red ni imágenes externas. El brillo nocturno usa luces locales y reflejos estilizados, no ray tracing.

## Gesto del cielo (evaluación)

Elige **Mañana**, **Tarde** o **Noche** y mantén presionado en el cielo, fuera del pueblo. Observa los rayos solares, los eclipses con la luna ascendente o las espirales estrelladas, respectivamente. Al soltar, el efecto se desvanece en medio segundo. El arrastre de nubes y su estela siguen disponibles; los tres menús no cambian.

## Abrir e instalar

1. Abre la carpeta en Android Studio y sincroniza. El proyecto conserva las versiones de Gradle/AGP y el SDK 37 de Menu2; requiere Android Studio compatible y JDK 21 para el daemon.
2. Selecciona un emulador o conecta un teléfono Android 8.0+ con depuración USB. Pulsa Run; para un APK de prueba, ejecuta ./gradlew :app:assembleDebug (Windows: gradlew.bat :app:assembleDebug).
3. Prueba los tres menús, el gesto del cielo y la pausa de animación.

Inspiración visual: [Crow / Awwwards](https://www.awwwards.com/sites/crow), sin reutilizar sus imágenes.
