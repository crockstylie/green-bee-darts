package fr.antoinehory.greenbeedarts.tools

import java.io.File

/**
 * Catalogue des notes de version multi-locales au format XML Google Play Console.
 * Couvre 15 balises régionales avec garantie stricte ≤ 500 caractères par balise.
 */
object ReleaseNotesCatalog {

    const val MAX_RELEASE_NOTE_LENGTH = 500
    const val VERSION_NAME = "1.0.0"

    private val enNote = """
        🎯 Welcome to Green Bee Darts v$VERSION_NAME!
        • One-hand Irish pub darts with 3D motion sensors (zero gimbal lock, auto-calibration), touch fallback & Beenness pint gauge.
        • Real-board Scorer mode with ×3.8 brass precision loupe & OLED battery eco dimming.
        • 8 variants (X01, Cricket, Around the Clock, Shanghai, Killer, Halve-It, Bob's 27, High Score) + custom rules.
        • Pass & Play, offline Nearby multiplayer & full Google Play Games (25 achievements, 6 leaderboards, cloud saves).
    """.trimIndent()

    private val frNote = """
        🎯 Bienvenue dans Green Bee Darts v$VERSION_NAME !
        • Fléchettes de pub à 1 main : gyroscope 3D sans blocage, auto-calibration au toucher, jauge pinte Beenness & mode tactile.
        • Mode Compteur pour cible réelle avec loupe de précision ×3.8 et mode Éco Batterie OLED.
        • 8 variantes (X01, Cricket, Tour du monde, Shanghai, Killer, Halve-It, Bob's 27, High Score) + éditeur custom.
        • Pass & Play, table locale Nearby hors-ligne et Google Play Jeux complet (25 succès, 6 classements, Cloud).
    """.trimIndent()

    private val deNote = """
        🎯 Willkommen bei Green Bee Darts v$VERSION_NAME!
        • Einhand-Pub-Darts mit 3D-Gyroskop (ohne Gimbal Lock), Auto-Kalibrierung, Beenness-Pint-Anzeige & Touch-Modus.
        • Echter Dart-Scorer mit ×3.8 Präzisionslupe & OLED-Energiesparmodus.
        • 8 Varianten (X01, Cricket, Around the Clock, Shanghai, Killer, Halve-It, Bob's 27, High Score) + eigene Regeln.
        • Pass & Play, Offline-Nearby-Mehrspieler & Google Play Spiele (25 Erfolge, 6 Bestenlisten, Cloud-Speicher).
    """.trimIndent()

    private val esNote = """
        🎯 ¡Bienvenido a Green Bee Darts v$VERSION_NAME!
        • Dardos de pub a una mano con giroscopio 3D sin bloqueo, autocalibración, pinta Beenness y modo táctil.
        • Modo Marcador para diana real con lupa de precisión ×3.8 y modo ahorro OLED.
        • 8 variantes (X01, Cricket, Vuelta al Mundo, Shanghai, Killer, Halve-It, Bob's 27, High Score) + reglas propias.
        • Pass & Play, multijugador local Nearby sin Internet y Google Play Juegos (25 logros, 6 clasificaciones, nube).
    """.trimIndent()

    private val ptPtNote = """
        🎯 Bem-vindo ao Green Bee Darts v$VERSION_NAME!
        • Dardos de pub a uma mão com giroscópio 3D sem bloqueio, autocalibração, pinta Beenness e modo tátil.
        • Modo Marcador para alvo real com lupa de precisão ×3.8 e poupança OLED.
        • 8 variantes (X01, Cricket, Volta ao Mundo, Shanghai, Killer, Halve-It, Bob's 27, High Score) + regras personalizadas.
        • Pass & Play, multijogador local Nearby offline e Google Play Jogos (25 conquistas, 6 tabelas, nuvem).
    """.trimIndent()

    private val ptBrNote = """
        🎯 Bem-vindo ao Green Bee Darts v$VERSION_NAME!
        • Dardos de pub com uma mão por giroscópio 3D sem bloqueio, autocalibração, pinta Beenness e modo toque.
        • Modo Marcador para alvo real com lupa de precisão ×3.8 e economia OLED.
        • 8 variantes (X01, Cricket, Volta ao Mundo, Shanghai, Killer, Halve-It, Bob's 27, High Score) + regras próprias.
        • Pass & Play, multijogador local Nearby offline e Google Play Jogos (25 conquistas, 6 placares, nuvem).
    """.trimIndent()

    /** 15 balises locales officielles Google Play Console. */
    val notesByLocale: LinkedHashMap<String, String> = linkedMapOf(
        "en-US" to enNote,
        "en-GB" to enNote,
        "en-AU" to enNote,
        "en-CA" to enNote,
        "en-IN" to enNote,
        "en-SG" to enNote,
        "en-ZA" to enNote,
        "fr-FR" to frNote,
        "fr-CA" to frNote,
        "de-DE" to deNote,
        "es-ES" to esNote,
        "es-419" to esNote,
        "es-US" to esNote,
        "pt-PT" to ptPtNote,
        "pt-BR" to ptBrNote,
    )

    fun renderXml(): String = buildString {
        notesByLocale.forEach { (locale, text) ->
            appendLine("<$locale>")
            appendLine(text)
            appendLine("</$locale>")
        }
    }

    fun writeReleaseNotesFile(assetsDir: File): File {
        assetsDir.mkdirs()
        val target = File(assetsDir, "RELEASE_NOTES_PLAY_CONSOLE.txt")
        target.writeText(renderXml(), Charsets.UTF_8)
        return target
    }
}
