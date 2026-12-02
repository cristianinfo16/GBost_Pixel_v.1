# GBost Pixel 1.2

Launcher/game center nativo para Android con una biblioteca de juegos y un monitor flotante opcional.

## Funciones

- Detecta juegos instalados y muestra sus iconos. Toca el icono para abrir el juego.
- La burbuja opcional muestra la memoria RAM libre y la batería del teléfono.
- Incluye accesos a los ajustes del sistema para la frecuencia de pantalla y el ahorro de batería, si el dispositivo los ofrece.
- La app abre sin una pantalla de introducción.

## Límites de Android

Android no permite que una app normal borre silenciosamente la caché de otras aplicaciones ni consulte su FPS, memoria privada o consumo exacto de batería. La burbuja necesita permiso de superposición y muestra una notificación persistente mientras está activa; se cierra desde el panel o su notificación. Esta app no modifica Roblox ni desbloquea shaders o FPS.

## Compilar

Requisitos: JDK 17 o posterior, Gradle 8.9 o posterior y Android SDK Platform 35.

```sh
gradle assembleDebug
```

El APK de depuración se genera en `app/build/outputs/apk/debug/app-debug.apk`.
