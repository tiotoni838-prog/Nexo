package com.example.connectors

import org.json.JSONObject

data class ConnectorSpec(
    val id: String,
    val name: String,
    val category: String,
    val tagline: String,
    val url: String,
    val secondaryUrl: String? = null,
    val secondaryLabel: String? = null,
    val supportsVideoStudio: Boolean = false,
    val keywords: List<String> = emptyList(),
)

data class ParsedAiConnectors(
    val cleanMarkdown: String,
    val connectors: List<ConnectorSpec>,
)

object ConnectorRegistry {
    val categories: List<String> = listOf(
        "Todos",
        "Video y YouTube",
        "Música y Hip-Hop",
        "Google y Productividad",
        "Redes Sociales",
        "IA y Diseño",
        "Pagos y Negocios",
    )

    val allConnectors: List<ConnectorSpec> = listOf(
        // Video y YouTube
        ConnectorSpec(
            id = "youtube_studio",
            name = "YouTube Studio",
            category = "Video y YouTube",
            tagline = "Sube videos, edita título/miniatura, revisa monetización y analíticas",
            url = "https://studio.youtube.com",
            secondaryUrl = "https://www.youtube.com/upload",
            secondaryLabel = "Subir video",
            supportsVideoStudio = true,
            keywords = listOf("youtube studio", "youtube", "monetizar", "monetización", "subir video", "publicar", "canal", "yt"),
        ),
        ConnectorSpec(
            id = "youtube",
            name = "YouTube",
            category = "Video y YouTube",
            tagline = "Explora tendencias, canales y publica desde tu cuenta",
            url = "https://m.youtube.com",
            supportsVideoStudio = true,
            keywords = listOf("youtube", "videos", "shorts", "yt"),
        ),
        ConnectorSpec(
            id = "capcut",
            name = "CapCut Web",
            category = "Video y YouTube",
            tagline = "Edición online, subtítulos automáticos y plantillas",
            url = "https://www.capcut.com",
            supportsVideoStudio = true,
            keywords = listOf("capcut", "editar video", "subtitulos"),
        ),
        ConnectorSpec(
            id = "twitch",
            name = "Twitch Creator",
            category = "Video y YouTube",
            tagline = "Panel de directos, clips y monetización en vivo",
            url = "https://dashboard.twitch.tv",
            supportsVideoStudio = true,
            keywords = listOf("twitch", "stream", "directo"),
        ),
        ConnectorSpec(
            id = "vimeo",
            name = "Vimeo",
            category = "Video y YouTube",
            tagline = "Alojamiento profesional y revisión de video en alta calidad",
            url = "https://vimeo.com",
            supportsVideoStudio = true,
            keywords = listOf("vimeo"),
        ),

        // Música y Hip-Hop
        ConnectorSpec(
            id = "beatstars",
            name = "BeatStars (Hip-Hop & Beats)",
            category = "Música y Hip-Hop",
            tagline = "Licencia, vende o encuentra beats instrumentales de Hip-Hop, Trap y Rap",
            url = "https://www.beatstars.com",
            keywords = listOf("hip hop", "hip-hop", "rap", "trap", "beats", "beatstars", "instrumental", "musica", "música"),
        ),
        ConnectorSpec(
            id = "genius",
            name = "Genius (Letras Hip-Hop)",
            category = "Música y Hip-Hop",
            tagline = "Letras anotadas, créditos de productores y cultura Hip-Hop",
            url = "https://genius.com",
            keywords = listOf("genius", "hip hop", "hip-hop", "letras", "rap", "barras", "freestyle"),
        ),
        ConnectorSpec(
            id = "soundcloud",
            name = "SoundCloud",
            category = "Música y Hip-Hop",
            tagline = "Publica temas, freestyles, remixes y maquetas al instante",
            url = "https://soundcloud.com",
            secondaryUrl = "https://artists.soundcloud.com",
            secondaryLabel = "Artists",
            keywords = listOf("soundcloud", "hip hop", "rap", "audio", "musica", "música", "remix", "freestyle"),
        ),
        ConnectorSpec(
            id = "bandlab",
            name = "BandLab Studio",
            category = "Música y Hip-Hop",
            tagline = "Estudio DAW en la nube para grabar voces rap y mezclar beats",
            url = "https://www.bandlab.com",
            keywords = listOf("bandlab", "grabar", "daw", "hip hop", "beats", "rap", "mezcla"),
        ),
        ConnectorSpec(
            id = "audiomack",
            name = "Audiomack",
            category = "Música y Hip-Hop",
            tagline = "Streaming especializado en Hip-Hop, Trap, Urbano y mixtapes",
            url = "https://audiomack.com",
            keywords = listOf("audiomack", "hip hop", "trap", "mixtape", "urbano"),
        ),
        ConnectorSpec(
            id = "spotify_artists",
            name = "Spotify for Artists",
            category = "Música y Hip-Hop",
            tagline = "Estadísticas de oyentes, lanzamientos y perfil verificado",
            url = "https://artists.spotify.com",
            secondaryUrl = "https://open.spotify.com",
            secondaryLabel = "Abrir Spotify",
            keywords = listOf("spotify", "musica", "música", "cancion", "canción", "oyentes", "hip hop"),
        ),
        ConnectorSpec(
            id = "apple_music",
            name = "Apple Music for Artists",
            category = "Música y Hip-Hop",
            tagline = "Métricas de reproducciones y Shazam en tiempo real",
            url = "https://artists.apple.com",
            keywords = listOf("apple music", "itunes", "musica", "música"),
        ),
        ConnectorSpec(
            id = "distrokid",
            name = "DistroKid",
            category = "Música y Hip-Hop",
            tagline = "Distribuye tu música y beats a Spotify, Apple Music y YouTube",
            url = "https://distrokid.com",
            keywords = listOf("distrokid", "distribuir", "lanzar musica", "album", "álbum"),
        ),
        ConnectorSpec(
            id = "suno",
            name = "Suno AI Music",
            category = "Música y Hip-Hop",
            tagline = "Crea canciones, bases y maquetas con inteligencia artificial",
            url = "https://suno.com",
            keywords = listOf("suno", "crear musica", "beat ia", "hip hop"),
        ),

        // Google y Productividad
        ConnectorSpec(
            id = "google_search",
            name = "Google",
            category = "Google y Productividad",
            tagline = "Búsqueda web y acceso directo con tu sesión en Google Chrome",
            url = "https://www.google.com",
            keywords = listOf("google", "buscar", "chrome", "navegador"),
        ),
        ConnectorSpec(
            id = "google_drive",
            name = "Google Drive",
            category = "Google y Productividad",
            tagline = "Accede a tus videos, proyectos y archivos en la nube",
            url = "https://drive.google.com",
            keywords = listOf("drive", "google drive", "archivos", "nube"),
        ),
        ConnectorSpec(
            id = "gmail",
            name = "Gmail",
            category = "Google y Productividad",
            tagline = "Correos, avisos de YouTube y propuestas de patrocinadores",
            url = "https://mail.google.com",
            keywords = listOf("gmail", "correo", "email", "mail"),
        ),
        ConnectorSpec(
            id = "google_docs",
            name = "Google Docs",
            category = "Google y Productividad",
            tagline = "Guiones, escaletas y documentos colaborativos",
            url = "https://docs.google.com",
            keywords = listOf("docs", "google docs", "documento", "guion"),
        ),
        ConnectorSpec(
            id = "google_calendar",
            name = "Google Calendar",
            category = "Google y Productividad",
            tagline = "Agenda de lanzamientos, rodajes y publicaciones",
            url = "https://calendar.google.com",
            keywords = listOf("calendar", "calendario", "agenda"),
        ),
        ConnectorSpec(
            id = "google_ai_studio",
            name = "Google AI Studio",
            category = "Google y Productividad",
            tagline = "Consola oficial de Gemini para prompts y claves API",
            url = "https://aistudio.google.com",
            keywords = listOf("ai studio", "gemini", "api key"),
        ),
        ConnectorSpec(
            id = "notion",
            name = "Notion",
            category = "Google y Productividad",
            tagline = "Bases de conocimiento, guiones y gestión de proyectos",
            url = "https://www.notion.so",
            keywords = listOf("notion", "notas", "workspace"),
        ),

        // Redes Sociales
        ConnectorSpec(
            id = "tiktok_studio",
            name = "TikTok Studio",
            category = "Redes Sociales",
            tagline = "Publica videos verticales 9:16 y analiza tendencias virales",
            url = "https://www.tiktok.com/tiktokstudio",
            supportsVideoStudio = true,
            keywords = listOf("tiktok", "tik tok", "reels", "viral"),
        ),
        ConnectorSpec(
            id = "instagram",
            name = "Instagram",
            category = "Redes Sociales",
            tagline = "Reels, historias, publicaciones y mensajes directos",
            url = "https://www.instagram.com",
            supportsVideoStudio = true,
            keywords = listOf("instagram", "ig", "insta", "reels"),
        ),
        ConnectorSpec(
            id = "x_twitter",
            name = "X (Twitter)",
            category = "Redes Sociales",
            tagline = "Noticias en vivo, hilos y promoción de contenido",
            url = "https://x.com",
            keywords = listOf("twitter", "x.com", "hilos"),
        ),
        ConnectorSpec(
            id = "meta_business",
            name = "Meta Business Suite",
            category = "Redes Sociales",
            tagline = "Gestiona Facebook Reels, Instagram y monetización Meta",
            url = "https://business.facebook.com",
            supportsVideoStudio = true,
            keywords = listOf("facebook", "meta", "fb"),
        ),
        ConnectorSpec(
            id = "discord",
            name = "Discord",
            category = "Redes Sociales",
            tagline = "Servidores de comunidad, voz y suscriptores",
            url = "https://discord.com/app",
            keywords = listOf("discord", "comunidad", "servidor"),
        ),
        ConnectorSpec(
            id = "whatsapp_web",
            name = "WhatsApp Web",
            category = "Redes Sociales",
            tagline = "Mensajería rápida en modo escritorio dentro de Chrome",
            url = "https://web.whatsapp.com",
            keywords = listOf("whatsapp", "wasap", "chat"),
        ),

        // IA y Diseño
        ConnectorSpec(
            id = "canva",
            name = "Canva",
            category = "IA y Diseño",
            tagline = "Portadas, miniaturas, flyers y gráficos para redes",
            url = "https://www.canva.com",
            keywords = listOf("canva", "diseño", "miniatura", "portada"),
        ),
        ConnectorSpec(
            id = "figma",
            name = "Figma",
            category = "IA y Diseño",
            tagline = "Prototipos de apps, UI/UX y sistemas visuales",
            url = "https://www.figma.com",
            keywords = listOf("figma", "ui", "ux", "diseño"),
        ),
        ConnectorSpec(
            id = "github",
            name = "GitHub",
            category = "IA y Diseño",
            tagline = "Repositorios de código y Releases para distribuir tu APK",
            url = "https://github.com",
            keywords = listOf("github", "codigo", "código", "apk", "release", "repositorio"),
        ),
        ConnectorSpec(
            id = "huggingface",
            name = "Hugging Face",
            category = "IA y Diseño",
            tagline = "Modelos abiertos de IA, datasets y demos Spaces",
            url = "https://huggingface.co",
            keywords = listOf("hugging face", "huggingface", "modelos ia"),
        ),
        ConnectorSpec(
            id = "chatgpt",
            name = "ChatGPT",
            category = "IA y Diseño",
            tagline = "Espacio web de OpenAI ChatGPT",
            url = "https://chatgpt.com",
            keywords = listOf("chatgpt", "openai"),
        ),
        ConnectorSpec(
            id = "claude",
            name = "Claude AI",
            category = "IA y Diseño",
            tagline = "Espacio web oficial de Anthropic Claude",
            url = "https://claude.ai",
            keywords = listOf("claude", "anthropic"),
        ),
        ConnectorSpec(
            id = "grok",
            name = "Grok",
            category = "IA y Diseño",
            tagline = "Asistente Grok en web",
            url = "https://grok.com",
            keywords = listOf("grok"),
        ),

        // Pagos y Negocios
        ConnectorSpec(
            id = "paypal",
            name = "PayPal",
            category = "Pagos y Negocios",
            tagline = "Accede de forma segura a tu cuenta oficial en Google Chrome",
            url = "https://www.paypal.com",
            keywords = listOf("paypal", "pago", "pagos", "cobros", "suscripciones", "dinero"),
        ),
        ConnectorSpec(
            id = "stripe",
            name = "Stripe Dashboard",
            category = "Pagos y Negocios",
            tagline = "Panel oficial de cobros, suscripciones y analítica financiera",
            url = "https://dashboard.stripe.com",
            keywords = listOf("stripe", "pagos", "suscripciones"),
        ),
        ConnectorSpec(
            id = "patreon",
            name = "Patreon",
            category = "Pagos y Negocios",
            tagline = "Membresías y apoyo mensual para tus seguidores",
            url = "https://www.patreon.com",
            keywords = listOf("patreon", "membresia", "membresía"),
        ),
        ConnectorSpec(
            id = "gumroad",
            name = "Gumroad",
            category = "Pagos y Negocios",
            tagline = "Vende beats, plantillas, guías y productos digitales",
            url = "https://gumroad.com",
            keywords = listOf("gumroad", "tienda", "vender"),
        ),
        ConnectorSpec(
            id = "shopify",
            name = "Shopify Admin",
            category = "Pagos y Negocios",
            tagline = "Administra tu tienda de merch y pedidos online",
            url = "https://admin.shopify.com",
            keywords = listOf("shopify", "tienda", "ecommerce"),
        ),
    )

    private val connectorTagRegex = Regex("""\[\[CONNECTOR:(\{.*?\})\]\]""", setOf(RegexOption.DOT_MATCHES_ALL))

    fun searchCatalog(query: String, category: String = "Todos"): List<ConnectorSpec> {
        val q = query.trim().lowercase()
        return allConnectors.filter { spec ->
            val catOk = category == "Todos" || spec.category == category
            val queryOk = q.isEmpty() ||
                spec.name.lowercase().contains(q) ||
                spec.tagline.lowercase().contains(q) ||
                spec.category.lowercase().contains(q) ||
                spec.keywords.any { it.contains(q) || q.contains(it) }
            catOk && queryOk
        }
    }

    fun matchFromIntent(prompt: String): List<ConnectorSpec> {
        val lower = prompt.lowercase()
        val hasConnectIntent = listOf(
            "conectar", "conecta", "conector", "conectores", "entrar", "abrir",
            "vincular", "cuenta", "iniciar sesión", "iniciar sesion", "acceso",
            "youtube studio", "subir video", "monetiz", "hip hop", "hip-hop",
        ).any { lower.contains(it) }

        val directMatches = allConnectors.filter { spec ->
            spec.keywords.any { kw ->
                val regex = Regex("\\b${Regex.escape(kw)}\\b")
                regex.containsMatchIn(lower) || (kw.length >= 5 && lower.contains(kw))
            }
        }

        if (directMatches.isNotEmpty()) {
            return directMatches.distinctBy { it.id }.take(4)
        }
        if (hasConnectIntent) {
            return allConnectors.filter {
                it.id in setOf("youtube_studio", "google_drive", "beatstars", "tiktok_studio")
            }
        }
        return emptyList()
    }

    fun parseConnectorsAndCleanText(rawMarkdown: String, userPromptFallback: String = ""): ParsedAiConnectors {
        val extracted = mutableListOf<ConnectorSpec>()
        val cleanText = connectorTagRegex.replace(rawMarkdown) { match ->
            val jsonStr = match.groupValues.getOrNull(1).orEmpty()
            parseConnectorJson(jsonStr)?.let { spec -> extracted.add(spec) }
            ""
        }.trim()

        val intentMatches = if (userPromptFallback.isNotBlank()) {
            matchFromIntent(userPromptFallback)
        } else {
            emptyList()
        }

        val merged = (extracted + intentMatches).distinctBy { it.url.lowercase() }.take(5)
        return ParsedAiConnectors(
            cleanMarkdown = cleanText,
            connectors = merged,
        )
    }

    private fun parseConnectorJson(jsonStr: String): ConnectorSpec? {
        return runCatching {
            val obj = JSONObject(jsonStr)
            val name = obj.optString("name").trim()
            val url = obj.optString("url").trim()
            if (name.isBlank() || (!url.startsWith("https://") && !url.startsWith("http://"))) {
                return null
            }
            val existing = allConnectors.firstOrNull {
                it.url.equals(url, ignoreCase = true) || it.name.equals(name, ignoreCase = true)
            }
            if (existing != null) return existing

            val category = obj.optString("category").ifBlank { "Conector Web" }
            val tagline = obj.optString("tagline").ifBlank { "Acceso directo seguro vía Google Chrome" }
            val secondaryUrl = obj.optString("secondaryUrl").takeIf { it.startsWith("https://") }
            val secondaryLabel = obj.optString("secondaryLabel").takeIf { it.isNotBlank() }
            val supportsStudio = obj.optBoolean("supportsVideoStudio", false) ||
                url.contains("youtube", ignoreCase = true) ||
                url.contains("tiktok", ignoreCase = true)

            ConnectorSpec(
                id = "dynamic_${name.lowercase().replace(Regex("[^a-z0-9]"), "_")}",
                name = name,
                category = category,
                tagline = tagline,
                url = url,
                secondaryUrl = secondaryUrl,
                secondaryLabel = secondaryLabel,
                supportsVideoStudio = supportsStudio,
            )
        }.getOrNull()
    }
}
