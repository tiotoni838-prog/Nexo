# Compilaciones y descargas de NEXO RED

## Página pública de descargas

La entrada pública para usuarios es el [README principal](https://github.com/tiotoni838-prog/Nexo) y la página [Descargas oficiales](https://github.com/tiotoni838-prog/Nexo/releases/tag/nexo-red-latest). El README incluye enlaces directos por sistema operativo.

El workflow `.github/workflows/release-packages.yml` genera paquetes cuando hay cambios en `nexo-red-development`, al publicar una etiqueta `v*` o al ejecutarlo manualmente.

## Paquetes publicados

- **Android:** `NEXO-RED-Android.apk`, APK universal único.
- **Windows:** `nexo-red-windows-setup.exe`, instalador con accesos directos y desinstalador. También se conserva ZIP portátil.
- **Linux:** `nexo-red-linux-amd64.deb` para Debian/Ubuntu x86-64. También se conserva TAR.GZ portátil.
- **macOS:** `nexo-red-macos.dmg`. La aplicación todavía no está firmada/notarizada por Apple, por lo que Gatekeeper puede mostrar advertencias.
- **Web:** `nexo-red-web.zip`, paquete del sitio estático que debe alojarse en un servidor web.
- **iOS:** la compilación sin firma se conserva como artefacto interno de Actions, pero no se publica como instalador. No es un IPA válido para instalar en un iPhone físico.

Los artefactos temporales de Actions se conservan 30 días. Los Assets de GitHub Releases permanecen hasta que se reemplacen en la siguiente publicación.

## Firma Android y actualizaciones instaladas

Para instalar una versión encima de otra, Android exige el mismo applicationId y una firma compatible. El workflow admite una clave persistente. Configura estos secretos de repositorio antes de distribuir una versión estable:

- `ANDROID_KEYSTORE_BASE64`: keystore JKS codificado en Base64.
- `ANDROID_KEYSTORE_PASSWORD`: contraseña del keystore.
- `ANDROID_KEY_ALIAS`: alias de la clave.
- `ANDROID_KEY_PASSWORD`: contraseña de la clave.

El script `tool/configure_android_signing.py` escribe el keystore solo en el runner y genera `android/key.properties`, que está excluido del repositorio. Si faltan los cuatro secretos, el workflow usa la configuración temporal que Flutter genera para compilar; esa compilación no debe considerarse una clave de actualización estable.

**Importante:** si la versión de prueba instalada se firmó con una clave temporal de otro runner, la nueva clave persistente no podrá actualizarla encima. Puede ser necesaria una transición de instalación manual. Desinstalar una app puede borrar sus datos locales; exporta cualquier dato importante antes.

Nunca subas el keystore, `key.properties`, contraseñas ni certificados al repositorio público.

## Distribución iOS

Un iPhone físico requiere una aplicación firmada y un perfil de aprovisionamiento válido. Se necesita un equipo Apple Developer y configurar certificado, perfil, Bundle ID y Team ID. La publicación final debe hacerse por un canal permitido por Apple, como TestFlight/App Store o una distribución empresarial autorizada. Una carpeta `.app` comprimida o un ZIP de simulador no es un instalador de iPhone. No se publica un archivo engañoso con extensión IPA si no puede instalarse.

## Noticias y actualizaciones

La app consulta el manifiesto de la plataforma mediante Content API y muestra una opción de descarga cuando encuentra un build más nuevo. No instala de forma silenciosa: Android y los sistemas de escritorio requieren que el usuario confirme la instalación. iOS debe usar su canal oficial de distribución.

Para que el aviso funcione, el Content API debe desplegarse, `NEXO_API_BASE_URL` debe configurarse como variable y `NEXO_ADMIN_TOKEN` debe estar guardado como secreto del repositorio. Tras publicar los assets, GitHub Actions registra automáticamente manifiestos Android, Windows, Linux y macOS. iOS se añadirá cuando exista una versión firmada y distribuible.

## Calidad y compatibilidad

El mínimo Android configurado es Android 10 (API 29). Esto declara el mínimo del paquete, pero la compatibilidad real también depende de los plugins y debe comprobarse en dispositivos físicos.

Una compilación correcta solo demuestra que el código compila en ese runner. No demuestra que mensajería, cifrado extremo a extremo, Bluetooth, llamadas, sincronización o contactos en red estén terminados. Antes de una versión estable hacen falta pruebas entre dispositivos reales, revisión de seguridad y pruebas de actualización en sitio.
