# Compilaciones y descargas de NEXO RED

## Compilaciones automáticas

Configura la variable de repositorio `NEXO_API_BASE_URL` con la URL del Content API para que todas las compilaciones incluyan el centro de noticias y el comprobador de versiones.

El workflow `.github/workflows/release-packages.yml` se ejecuta en cada
actualización de `nexo-red-development`, al publicar una etiqueta `v*` o al
lanzarlo manualmente desde GitHub Actions. Cada ejecución genera paquetes de
prueba descargables; cuando se ejecuta con una etiqueta `v*` y todas las
plataformas compilan, también crea un GitHub Release permanente.

Cuando finaliza correctamente, publica artefactos descargables en la ejecución:

- Android: APK release dividido por ABI (arm64-v8a, armeabi-v7a y x86_64).
- iOS dispositivo: IPA sin firma para la configuración universal de iPhone/iPad.
- iOS simulador: paquete .app para simulador, archivado en ZIP.
- Windows: carpeta de distribución comprimida en ZIP.
- Linux: bundle de distribución en TAR.GZ.
- macOS: aplicación .app en ZIP.
- Web: carpeta estática compilada.

Los artefactos de Actions se conservan durante 30 días. No son enlaces de
descarga permanentes ni una publicación en una tienda.

## Restricciones de iOS

El paquete de dispositivo iOS sin firma no se puede instalar directamente en
un iPhone. Para distribución real se necesita firma válida, perfiles de
aprovisionamiento y configuración de cuenta Apple Developer. No compartir
certificados ni claves privadas en el repositorio o en el chat; deben guardarse
como secretos protegidos de GitHub Actions y configurarse en un flujo de firma.

El paquete de simulador sirve para pruebas en simulador, no para instalarlo en
un iPhone físico.

## Estado de calidad

Una compilación correcta solo demuestra que el código compila en ese runner.
No demuestra que las funciones de mensajería, cifrado, Bluetooth, llamadas o
sincronización estén terminadas. Antes de publicar una versión estable se
requieren pruebas en dispositivos físicos, revisión de seguridad y una lista
de funciones realmente disponibles.

## Cómo descargar

1. Abrir la pestaña Actions del repositorio.
2. Elegir la ejecución **NEXO RED Release Packages**.
3. Esperar a que todos los trabajos terminen correctamente.
4. Descargar el artefacto correspondiente en la sección Artifacts.

Si una tarea falla o sigue en cola, no habrá un paquete completo para esa
plataforma en esa ejecución.
