# Aether Studio — Plataforma IA Minimalista, Conectores Universales y Actualización Dual

Rediseño completo hacia **Aether Studio**, una plataforma de inteligencia artificial minimalista en modo oscuro inspirada en **Claude**, **ChatGPT** y **Manus**, equipada con conectores interactivos universales directamente en el chat (YouTube, música y Hip-Hop, redes, diseño, IA y servicios web), navegador integrado limpio con Google Chrome real y un sistema dual de notificaciones de actualización para todos los usuarios de la APK.

---

## Decisiones Confirmadas y Puntos Críticos

> [!IMPORTANT]
> Todas tus respuestas fueron incorporadas como base obligatoria del rediseño. Ten en cuenta los detalles técnicos de cómo operan las actualizaciones masivas y los conectores seguros en Android.

- **Identidad y Nombre (`Aether Studio`)**: Se reemplaza por completo la marca anterior en el nombre de la aplicación, pantalla de inicio, encabezados, configuración y nuevo ícono adaptativo + emblema minimalista diseñado específicamente para Aether Studio.
- **Estética Minimalista Oscura (`Estilo Claude y ChatGPT`)**: Se eliminan los bordes neón saturados, tarjetas recargadas y encabezados múltiples apilados. La app abrirá en un lienzo limpio de grafito mate, tipografía editorial de alta legibilidad, acento cálido terracota/ámbar y amplio espacio negativo.
- **Sistema Dual de Actualizaciones (`Google Play + Manifiesto JSON / GitHub Releases`)**:
  - **Cómo llega a millones de dispositivos**: Cuando publiques una nueva versión en Google Play Console o subas un nuevo APK junto a un archivo `version.json` (por ejemplo en GitHub Releases o tu servidor), **Aether Studio** detectará automáticamente la nueva versión al abrirse y mostrará un cuadro modal claro con el botón **Actualizar ahora** y la lista de novedades (*Qué hay de nuevo*).
  - **Nota técnica transparente**: La app no descarga ni ejecuta código dinámico oculto fuera de Play (prohibido por políticas de Android/Google Play). En el modo Play usa la librería oficial **Google Play In-App Updates**; en el modo Manifiesto Remoto abre la descarga oficial de tu APK o página de lanzamiento directamente en **Google Chrome**, donde el usuario confirma e instala la actualización de forma segura.
- **Conectores Universales en el Chat (incluyendo YouTube, Música y Hip-Hop)**:
  - Cuando pidas en el chat *"Conectar YouTube"*, *"Conectar BeatStars / Hip-Hop"*, *"Conectar Spotify"*, *"Conectar PayPal"*, *"Conectar TikTok"* o cualquier plataforma existente, la IA entregará una **Tarjeta Conector Interactiva** dentro de la misma conversación con acceso directo en **Google Chrome real** (conservando tus cuentas iniciadas), apertura en **Modo PC/Navegador**, y accesos directos al **Estudio MP4** cuando aplique.
  - Por seguridad, la app nunca extrae contraseñas privadas en segundo plano: la autenticación ocurre directamente en tu sesión oficial de Google Chrome.

---

## 1. Visión General y Concepto Central

- **Qué hace Aether Studio**:
  1. **Aether IA (Conversación + Agente Manus + Conectores)**: Un único espacio inteligente y ordenado donde puedes conversar con fluidez en streaming tipo Claude/ChatGPT, activar el **Modo Agente Manus** para investigación web en vivo y generación de entregables (HTML, reportes, guiones, proyectos de video), adjuntar imágenes o videos desde el compositor flotante y recibir **Conectores Interactivos** para prácticamente cualquier plataforma digital.
  2. **Directorio Universal de Conectores**: Catálogo organizado y buscable integrado dentro de la experiencia principal con más de 30 ecosistemas organizados (*YouTube & Video*, *Música, Beats & Hip-Hop*, *Redes Sociales*, *IA & Diseño*, *Google Workspace* y *Negocios & Pagos*), además de síntesis dinámica por IA para cualquier plataforma o enlace nuevo que solicites por chat.
  3. **Estudio Audiovisual MP4**: Editor local con Media3 para recortar videos propios, generar miniaturas 1280×720, narración por voz, SEO automático con Gemini Vision y publicación directa en YouTube / YouTube Studio.
  4. **Google Chrome Integrado Limpio**: Pestaña dedicada con barra omnibox minimalista, búsqueda directa en Google sin desorden visual, acceso inmediato a **Google Chrome real (Custom Tabs)**, modo Escritorio/PC y lectura inteligente de páginas web.
  5. **Motor Dual de Actualizaciones**: Verificador automático al inicio y configurable desde Ajustes para **Google Play In-App Updates** y **Manifiesto Remoto JSON / GitHub Releases**, con cuadro de diálogo oficial de novedades para tus usuarios.

---

## 2. Experiencia de Usuario y Diseño Visual

### Flujos Clave de Usuario
1. **Primera Impresión (Aether IA)**: Al abrir la app aparece un lienzo oscuro sereno con el nuevo emblema minimalista de **Aether Studio**, un saludo limpio centrado, selector compacto de potencia (*Rápido*, *Profundo*, *Agente Manus*) y 4 sugerencias discretas (incluyendo conectar YouTube, crear video, investigar o abrir conectores). En la parte inferior flota una píldora compositora limpia con botón `+` (adjuntar video/imagen o abrir panel de conectores).
2. **Conectores por Conversación**: Escribes *"Conectar YouTube"* o *"Conectar herramientas de Hip-Hop y beats"*; la IA responde con contexto útil y renderiza tarjetas limpias con acciones reales: **Abrir en Google Chrome**, **Abrir en Modo PC**, **Ir al Estudio de Video** y estado de conexión guardado localmente.
3. **Navegador Chrome Ordenado**: Al entrar a **Chrome**, desaparecen las barras múltiples amontonadas. Un único encabezado limpio tipo píldora integra retroceso, avance, candado HTTPS / búsqueda Google, selector compacto de pestañas y acceso de un toque a **Google Chrome real**. Cuando la pestaña está en inicio, muestra accesos limpios estilo nueva pestaña de Chrome (Google, YouTube Studio, YouTube, BeatStars, Drive, Canva).
4. **Aviso de Actualización al Usuario**: Si existe una versión superior en Google Play o en la URL JSON configurada, aparece un diálogo elegante estilo Material 3 con el número de versión, lista de cambios (*changelog*) y acción directa de actualización.

### Identidad Visual y Tema (`Minimalista Oscuro Claude / ChatGPT`)
- **Dirección Estética**: Sobriedad editorial y precisión tecnológica. Superficies mate sin brillos agresivos ni neones saturados, bordes ultrafinos de `1.dp`, jerarquía apoyada en contraste tipográfico y espaciado generoso (`16.dp`–`24.dp`).
- **Paleta de Color Semántica**:
  - Fondo principal (`--background`): Grafito profundo `#0D0E11`
  - Superficie elevada (`--surface`): Carbón suave `#15171C`
  - Tarjetas y compositor (`--surfaceContainer`): Pizarra mate `#1B1D24`
  - Líneas divisorias (`--outline`): Borde sutil `#282B34`
  - Acento primario (`--primary`): Terracota cálido estilo Claude `#E08663` (texto sobre primario `#140C09`)
  - Acento secundario (`--secondary`): Azul hielo sereno `#8AA4FF`
  - Éxito / En línea (`--tertiary`): Verde salvia `#34D399`
  - Tinta principal / secundaria: Marfil suave `#F3F2EE` y gris neutro `#9CA0AB`
- **Tipografía y Jerarquía**:
  - Títulos y marca: **Plus Jakarta Sans** (peso medio/semi-negrita, tracking ajustado `-0.3sp`)
  - Prosa de IA y lectura: **Inter** (`15.sp` / `23.sp` interlineado generoso para lectura cómoda tipo artículo)
  - Código, enlaces y versiones: **JetBrains Mono**
- **Nuevo Logo e Ícono Adaptativo (`Aether Studio`)**:
  - Emblema geométrico minimalista: dos arcos orbitales finos en marfil luminoso y terracota cálido convergiendo en una chispa/prisma central sobre fondo sólido `#0D0E11`, representando inteligencia fluida y producción creativa. Se generará como ícono adaptativo completo (primer plano, fondo sólido y versiones circulares/cuadradas en todas las densidades) más un emblema limpio para estados vacíos.

---

## 3. Decisiones Clave de Producto y Compromisos

- **Decision 1 — Unificación inteligente vs. pestañas fragmentadas**:
  - *Enfoque elegido*: Mantener 4 destinos inferiores limpios y comprensibles (**Aether IA**, **Estudio**, **Chrome**, **Ajustes**), pero unificando dentro de **Aether IA** tanto el chat rápido/profundo estilo Claude/ChatGPT, el modo autónomo paso a paso estilo Manus, el cajón de archivos generados y las tarjetas de conectores interactivos.
  - *Por qué*: El usuario percibía desorganización por tener múltiples barras de pestañas anidadas al abrir la app y pantallas de IA separadas sin conexión entre sí.
  - *Alternativas descartadas*: Mantener `Agente` y `Asistente IA` separados compitiendo por el mismo objetivo conversacional.

- **Decision 2 — Conectores Universales por Registro + Síntesis Dinámica de IA**:
  - *Enfoque elegido*: Combinar un catálogo local ampliado de conectores verificados (Google/YouTube, música e industria Hip-Hop como BeatStars, Genius, SoundCloud, BandLab, DistroKid, Spotify, redes sociales, diseño, IA y pagos) con emisión estructurada de conectores por Gemini para cualquier otro servicio del mundo que pida el usuario, enlazando siempre mediante **Google Chrome Custom Tabs**, **Navegador Modo PC** o **Estudio de Video**.
  - *Por qué*: Garantiza respuestas instantáneas, 100% reales y seguras sin credenciales hardcodeadas ni simulaciones engañosas de OAuth externo.
  - *Alternativas descartadas*: Crear botones falsos de "Conectado" sin abrir la plataforma real o solicitar permisos prohibidos.

- **Decision 3 — Sistema Dual de Actualización Cumpliendo Políticas de Android / Google Play**:
  - *Enfoque elegido*: Integrar **Google Play In-App Updates** (`AppUpdateManager` oficial con flujo flexible/inmediato) junto a un **Verificador de Manifiesto JSON Remoto** (compatible con GitHub Releases o cualquier URL HTTPS configurada en Ajustes, con vista de diálogo de actualización y vista previa de prueba para el administrador).
  - *Por qué*: Funciona tanto si distribuyes la app por Google Play Store como si compartes la APK directa con millones de usuarios mediante enlaces web, sin usar carga dinámica de código prohibida ni permisos invasivos de instalación silenciosa.
  - *Alternativas descartadas*: Auto-descarga e instalación silenciosa de binarios `.dex`/`.apk` dentro del proceso de la app (viola políticas de integridad de Google Play).

---

## 4. Arquitectura Técnica y Estrategia de Datos *(Referencia Técnica)*

### Diagrama de Arquitectura y Componentes

```
┌───────────────────────────────────────────────────────────────────────────┐
│                         Aether Studio (Compose M3)                        │
│  ┌──────────────┐  ┌──────────────┐  ┌──────────────┐  ┌──────────────┐   │
│  │  Aether IA   │  │   Estudio    │  │    Chrome    │  │   Ajustes    │   │
│  │ (Chat/Manus/ │  │ (Media3 MP4/ │  │ (Omnibox +   │  │ (IA/Estudio/ │   │
│  │  Conectores) │  │  Miniaturas) │  │ Custom Tabs) │  │ Actualizador)│   │
│  └──────┬───────┘  └──────┬───────┘  └──────┬───────┘  └──────┬───────┘   │
└─────────┼─────────────────┼─────────────────┼─────────────────┼───────────┘
          │                 │                 │                 │
          ▼                 ▼                 ▼                 ▼
┌───────────────────┐ ┌───────────┐ ┌──────────────────┐ ┌──────────────────┐
│  Motor IA Gemini  │ │  Media3   │ │ ChromeLauncher & │ │  AppUpdateHub    │
│ • Chat Streaming  │ │  Video +  │ │ WebView Sandbox  │ │ • Play Core KTX  │
│ • Manus Planner   │ │ Thumbnail │ │ • Modo PC/Móvil  │ │ • JSON Remoto    │
│ • ConnectorParser │ │ Generator │ │ • Descargas/IA   │ │ • Diálogo Modal  │
└─────────┬─────────┘ └─────┬─────┘ └────────┬─────────┘ └────────┬─────────┘
          │                 │                │                    │
          ▼                 ▼                ▼                    ▼
┌───────────────────────────────────────────────────────────────────────────┐
│                   Persistencia Local (Room SQLite + DataStore)            │
│  • Conversaciones y tarjetas de conectores     • Proyectos y rutas MP4     │
│  • Misiones, pasos y artefactos entregables    • Config. de actualización  │
└───────────────────────────────────────────────────────────────────────────┘
```

### Modelo de Datos y Estado
- **Preferencias Persistentes (DataStore)**: Modo de profundidad de IA, estilo de creador, formato por defecto, velocidad de voz, canal de actualización (`BOTH`, `REMOTE_JSON`, `PLAY_STORE`), URL del manifiesto JSON remoto y lista de conectores marcados como favoritos/activos por el usuario.
- **Base de Datos Local (Room)**: Historial de conversaciones con metadatos de conectores detectados, misiones autónomas estilo Manus con pasos ejecutados, archivos entregables (`.html`, `.md`, código) y proyectos de video/YouTube.
- **Estado de Actualizaciones (`UpdateUiState`)**: Estados sellados (`Idle`, `Checking`, `UpToDate`, `Available(versionCode, versionName, title, changelog, downloadUrl, source)`, `PlayUpdateReady`, `Error`) observados desde el nivel superior de la aplicación para mostrar automáticamente el cuadro de diálogo de actualización cuando corresponda.

### Mapeo Interactivo de Componentes y Flujos
- **Compositor de Aether IA**: Cambia dinámicamente entre conversación streaming rápida/profunda y ejecución autónoma multi-paso Manus; permite adjuntar imagen o video del Photo Picker, abrir el buscador rápido de Conectores y enviar comandos con estado deshabilitado durante generación activa y opción visible de cancelar.
- **Detector y Renderizador de Conectores**: Analiza intenciones de conexión en la respuesta de Gemini (mediante bloque estructurado JSON/etiqueta y coincidencia semántica contra el registro universal de conectores) para mostrar tarjetas interactivas dentro de la burbuja de respuesta con botones funcionales de **Google Chrome**, **Modo PC** y **Estudio**.
- **Navegador Chrome Integrado**: Sincroniza pestañas múltiples, barra omnibox única con búsqueda Google automática, alternancia real de User-Agent Móvil/PC, descargas por `DownloadManager`, lector con IA y lanzamiento en un toque hacia `ChromeLauncher` (Google Chrome real).
- **Diálogo Global de Actualización**: Se dispara automáticamente al iniciar si `UpdateChannel` encuentra una versión superior en Google Play o en el manifiesto JSON remoto, o manualmente desde **Ajustes → Buscar actualizaciones** (incluyendo un botón de vista previa para comprobar exactamente cómo verán el cuadro tus usuarios).
