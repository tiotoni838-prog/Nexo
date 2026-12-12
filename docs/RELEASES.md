# Compilaciones y descargas de NEXO RED

## Descargas directas

El workflow `.github/workflows/release-packages.yml` compila las plataformas
cuando hay cambios en `nexo-red-development`, al publicar una etiqueta `v*`
o al ejecutarlo manualmente.

En cada compilación correcta de la rama de desarrollo se actualiza la
prepublicación pública **NEXO RED - Última compilación**, con etiqueta
`nexo-red-latest`. Sus archivos se descargan individualmente desde la sección
**Assets** de GitHub Releases. Android se publica como un único APK universal,
por lo que el usuario no tiene que extraer un ZIP para instalarlo.

- Android: APK universal de 32/64 bits ARM y x86-64 en un solo archivo. El mínimo configurado es Android 10 (API 29).
- Windows: instalador `.exe` con accesos directos y desinstalador; se conserva también el ZIP portátil.
- Linux: paquete `.deb` para distribuciones Debian/Ubuntu x86-64, además del TAR.GZ portátil.
- macOS: imagen `.dmg` con la aplicación y acceso a Aplicaciones; también se conserva el ZIP. La app no está firmada/notarizada por Apple y Gatekeeper puede mostrar advertencias.
- Web: paquete ZIP del sitio estático; debe desplegarse en un servidor web.
- iOS: archivo de compilación sin firma y paquete de simulador; no es un IPA
  instalable en un iPhone físico.

Los artefactos temporales de Actions se conservan 30 días. Los Assets de la
prepublicación de GitHub Releases permanecen disponibles hasta que se reemplacen
con la siguiente compilación. Las etiquetas `v*` generan releases versionadas.

## Firma y actualizaciones Android

Para instalar una actualización encima de una instalación anterior, el APK
debe conservar el mismo identificador de paquete y estar firmado con la misma
clave privada. Esta automatización no debe prometer actualizaciones en sitio
hasta configurar una clave de firma Android persistente en secretos protegidos
de GitHub Actions. Si la firma cambia, Android puede exigir desinstalar la
versión anterior, lo que puede borrar los datos locales.

Nunca guardes un keystore ni contraseñas de firma en el repositorio público.
Configura los secretos de firma antes de distribuir actualizaciones estables.

## Restricciones de iOS

La instalación en un iPhone físico requiere firma válida, perfiles de
aprovisionamiento y configuración de Apple Developer o distribución admitida
por Apple. El paquete de simulador sirve para pruebas, no para un iPhone real.
No subir certificados ni claves privadas al repositorio o al chat.

## Compatibilidad y calidad

La compilación fija Android 10 (API 29) como versión mínima mediante el script
de configuración nativa. Esto declara el mínimo del paquete, pero la compatibilidad
real también depende de los plugins y debe comprobarse con pruebas en dispositivos
físicos Android 10 y posteriores.

Una compilación correcta solo demuestra que el código compila en ese runner.
No demuestra que mensajería, cifrado E2E, Bluetooth, llamadas, sincronización o
contactos en red estén terminados. Antes de una versión estable se requieren
pruebas en dispositivos reales, revisión de seguridad y documentación de
funciones disponibles.

## Descargar

1. Abre la página **Releases** del repositorio.
2. Entra en **NEXO RED - Última compilación**.
3. En **Assets**, pulsa directamente el archivo `.apk` para Android.
4. Espera a que termine la descarga y abre el APK para instalarlo.

No uses el ZIP de Actions para instalar Android cuando esté disponible el APK
individual en Releases.
