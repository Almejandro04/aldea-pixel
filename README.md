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

## Dirección visual

La cordillera, el bosque, los reflejos y los cielos se dibujan en capas de pixel art nativas. La mañana tiene luz marfil, aves y mariposas; la tarde, bruma coral y faroles parpadeantes; la noche, tonos índigo, humo suave, faroles y luciérnagas. La plaza suma una fuente con chorro, gotas y ondas animadas, y la pradera inferior añade piedras de sendero, flores y hierba que se mece; todo se congela con **Pausar**.
La barra superior (con emblema solar/lunar animado), los botones, los tres menús del sistema y los diálogos usan marcos pixelados XML y la fuente Pixelify Sans. Las referencias guiaron la luz y la composición; no se copiaron fondos de las imágenes.

Comprueba el dibujo y el movimiento en los tres horarios, tanto en vertical como en horizontal. Prueba un toque justo encima y otro sobre una montaña: solo el cielo responde. Desde el menú de opciones, **Pausar** debe congelar también el movimiento ambiental.

## Icono

Icono adaptativo en pixel art (casita con ventana encendida, luna creciente y cordillera nocturna) con capa monocromática en `app/src/main/res/drawable/ic_launcher_*.xml` y `app/src/main/res/mipmap-anydpi/`.

## Abrir e instalar

1. Abre la carpeta en Android Studio y sincroniza. El proyecto conserva las versiones de Gradle/AGP y el SDK 37 de Menu2; requiere Android Studio compatible y JDK 21 para el daemon.
2. Selecciona un emulador o conecta un teléfono Android 8.0+ con depuración USB. Pulsa Run; para un APK de prueba, ejecuta ./gradlew :app:assembleDebug (Windows: gradlew.bat :app:assembleDebug).
3. Prueba los tres menús, el gesto del cielo y la pausa de animación.

Inspiración visual: [Crow / Awwwards](https://www.awwwards.com/sites/crow), sin reutilizar sus imágenes. Tipografía: Pixelify Sans (SIL OFL 1.1).
