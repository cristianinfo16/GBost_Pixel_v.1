# GBost Pixel

Launcher/game center nativo para Android con una introducción animada, biblioteca de juegos, recomendaciones y una burbuja flotante opcional.

## Funciones

- Detecta juegos instalados que Android identifica como juegos y algunos títulos conocidos por su nombre (Roblox, Pokémon, LEGO y Minecraft).
- Permite abrir un juego desde la biblioteca. El panel flotante solo se inicia cuando está activado y Android concedió el permiso de superposición.
- Permite seleccionar uno o varios juegos y abrir sus páginas de ajustes del sistema para que el usuario gestione manualmente la caché.
- Incluye consejos de configuración dentro de los juegos; no altera los juegos ni promete aumentar los FPS.

## Límites de Android

Android no permite que una app normal borre directamente la caché de otras aplicaciones ni fuerce sus FPS. El borrado se confirma manualmente en Ajustes del sistema. La burbuja necesita permiso de superposición y muestra una notificación persistente mientras está activa; se cierra con × o desde esa notificación.

## Compilar

Requisitos: JDK 17 o posterior, Gradle 8.9 o posterior y Android SDK Platform 35.

```sh
gradle assembleDebug
```

El APK de depuración se genera en `app/build/outputs/apk/debug/app-debug.apk`.
