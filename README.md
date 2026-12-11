# CHIMBA TV Premium — entorno de trabajo 2.0.1

Este paquete es el **proyecto fuente Android Studio** para continuar CHIMBA TV Premium. No es todavía una APK compilada ni una prueba de reproducción en dispositivo.

## Qué incluye esta versión de trabajo

- Interfaz premium en español, con identidad visual propia de CHIMBA TV.
- Diseño adaptable a móvil vertical, móvil horizontal y Android TV.
- Icono y recursos gráficos CHIMBA TV incluidos.
- Dos listas base permanentes:
  1. Catálogo principal IPTV-org: `https://iptv-org.github.io/iptv/index.m3u`.
  2. Lista adicional de deportes incluida en `app/src/main/assets/canales_deportes.m3u`.
- Sección **Mis listas** con opción visible para agregar listas M3U desde archivo o URL y administrar/eliminar listas añadidas.
- Las dos listas base están protegidas desde la interfaz y no se eliminan al quitar listas personalizadas.
- Búsqueda, categorías y favoritos.
- Reproductor Media3/ExoPlayer conservado sin cambios respecto al proyecto fuente base 1.0.0 que se tomó como referencia.

## Importante sobre el audio

`PlayerActivity.java` se conserva byte por byte desde el proyecto fuente base 1.0.0. Esto mantiene la misma implementación del reproductor que se decidió preservar. Aun así, esta versión 2.0.1 debe compilarse e instalarse y probarse con los mismos canales que tenían audio; el resultado no se debe dar por confirmado hasta esa prueba. La disponibilidad, los códecs y el audio también dependen de cada emisión externa.

## Compilar en GitHub Actions

El workflow está configurado para compilar al subir cambios a `main` o `premium-rebuild-v2`, y también permite ejecución manual.

1. Trabaja en la rama `premium-rebuild-v2`; no hagas cambios en `main`.
2. Sube el contenido de esta carpeta al directorio raíz del repositorio, conservando las carpetas y rutas.
3. Confirma y envía los cambios (`Commit` y `Push`) desde GitHub Desktop.
4. En GitHub abre **Actions** y entra en **Build CHIMBA TV APK**.
5. Cuando termine correctamente, abre la ejecución y descarga el artefacto `CHIMBA-TV-Premium-2.0.1-APK`.
6. Dentro del artefacto encontrarás `app-debug.apk`.

## Prueba recomendada

Antes de reemplazar la APK que tienes instalada, conserva el instalador actual. Instala la nueva compilación y prueba primero uno de los canales exactos que reproducía con audio en la versión 1.0.0. Después prueba la lista deportiva, el giro de pantalla y, por último, agregar y eliminar una lista M3U personalizada.

## Estructura

- `app/src/main/java/com/chimba/tv/`: código de la aplicación.
- `app/src/main/assets/canales_deportes.m3u`: segunda lista base.
- `app/src/main/res/`: icono y recursos gráficos.
- `.github/workflows/main.yml`: compilación automática de APK.

CHIMBA TV es un reproductor. Utiliza únicamente listas y emisiones para las que tengas autorización de acceso y reproducción.
