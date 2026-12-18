package fr.antoinehory.greenbeedarts.tools

import java.io.File

/**
 * Catalogue multilingue des fiches Google Play Store (5 langues : en-US, fr-FR, de-DE, es-ES, pt-PT).
 * Source unique pour `PLAY_STORE.md` et les fichiers `docs/play_store_assets/metadata/<locale>/`.
 */
object PlayStoreCopyCatalog {

    const val MAX_TITLE_LENGTH = 30
    const val MAX_SHORT_DESCRIPTION_LENGTH = 80
    const val MAX_FULL_DESCRIPTION_LENGTH = 4000
    const val VERSION_NAME = "1.0.0"

    data class StoreListing(
        val locale: String,
        val languageLabel: String,
        val title: String,
        val shortDescription: String,
        val fullDescription: String,
    )

    val listings: List<StoreListing> = listOf(
        StoreListing(
            locale = "en-US",
            languageLabel = "English (Default)",
            title = "Green Bee Darts",
            shortDescription = "One-hand Irish pub darts & real-board scorer: all variants, AI & Play Games.",
            fullDescription = """
                Step up to the oche at the Green Bee Pub! Green Bee Darts combines an authentic one-handed virtual darts game with a complete real-board dartboard scorer — 100% offline, ad-free, and built for real pub nights.

                🎯 ONE-HAND VIRTUAL DARTS (MOTION SENSORS OR TOUCH)
                • 3D local-frame gyroscope aiming (zero gimbal lock): play standing, seated, or relaxed on the sofa, with instant auto-calibration the moment your thumb touches the throw rail.
                • Beenness tulip pint gauge: pull down with finely tuned haptic ticks until the pint is brim-full, then release — pull too hard and the foam overflows!
                • Smooth ×1.90 focus zoom while aiming, anti-recoil lock on release, and automatic pure-touch fallback on any device.
                • Realistic WDF/PDC board physics: optional metallic wire bounce-outs and dart-on-dart Robin Hood collisions.
                • 4 difficulty levels (Easy, Normal, Hard, Pub Legend) adjusting sway and sweet spot without messing up your comfort sensitivity.

                📋 REAL-BOARD SCORER MODE (WITH ×3.8 PRECISION LOUPE)
                • Tap any segment on the interactive dartboard to score real-life throws.
                • Long-press opens a ×3.8 brass-rimmed precision magnifier offset above your thumb so Triples, Doubles and Bullseyes are effortless.
                • Unlimited Undo, automatic X01 checkout routes, 3-dart average (3DA), keep-screen-on & Battery Eco dimming for long pub sessions.

                🎲 8 OFFICIAL VARIANTS + CUSTOM RULES EDITOR
                • X01 (301/501/701/custom, Straight/Double/Master In & Out, Sets & Legs)
                • Cricket (Standard, Cut-Throat, No-Score, Random Cricket)
                • Around the Clock • Shanghai • Killer • Halve-It • Bob's 27 • High Score
                • Full Custom Rules Editor with named 1-tap Favorites on the home screen.

                🤖 PUB AI BOTS & OFFLINE MULTIPLAYER
                • Face 4 Irish pub regulars (Paddy, Murphy, Seamus, MacNamara) across all 9 modes.
                • Pass & Play (2 to 8 players) on one device.
                • Local Offline Multiplayer via Google Nearby Connections (no Wi-Fi router or internet needed): 4-digit brass PIN table, shared Virtual or Scorer matches, Spectator Scoreboard mode, pass-the-chalk in 1 tap, and pub coaster reactions.

                🏆 FULL GOOGLE PLAY GAMES & RICH STATS
                • 25 Achievements (1,000 XP + local Copper to Beenness Reserve mastery ranks), 6 Leaderboards, 8 Events and conflict-free Cloud Saves (Snapshots).
                • Separate Virtual vs. Real-Board statistics, 3DA history, segment breakdown and impact Heatmap on the board.
                • 5 languages built-in (English, French, German, Spanish, Portuguese). Zero ads, zero tracking, zero Firebase.
            """.trimIndent(),
        ),
        StoreListing(
            locale = "fr-FR",
            languageLabel = "Français",
            title = "Green Bee Darts",
            shortDescription = "Fléchettes de pub à 1 main et compteur réel : toutes variantes et Play Jeux.",
            fullDescription = """
                Prenez place sur la ligne de tir du Green Bee Pub ! Green Bee Darts réunit un jeu de fléchettes virtuel jouable à une main et un compteur complet pour cible réelle — 100 % hors-ligne, sans publicité et taillé pour vos soirées fléchettes.

                🎯 JEU VIRTUEL À 1 MAIN (CAPTEURS 3D OU TACTILE)
                • Visée gyroscope 3D en repère local (zéro blocage) : jouez debout, assis ou au fond du canapé, avec auto-calibration instantanée dès que le pouce touche le rail de tir.
                • Jauge pinte tulipe Beenness : glissez vers le bas avec micro-crans haptiques jusqu'à la pinte pleine à ras bord, puis relâchez — tirez trop fort et la mousse déborde !
                • Zoom focus fluide ×1.90 à l'armement, verrouillage anti-recul au relâchement et mode tactile pur automatique sur tout appareil.
                • Physique WDF/PDC réaliste : rebonds métalliques sur fils (bounce-out) et collisions Robin des Bois activables à la carte.
                • 4 difficultés (Facile, Normal, Difficile, Légende du Pub) sans jamais dérégler votre sensibilité de confort.

                📋 MODE COMPTEUR POUR CIBLE RÉELLE (LOUPE ×3.8)
                • Tapez directement sur la cible interactive pour enregistrer vos vrais lancers.
                • Un appui long ouvre une loupe de précision ×3.8 cerclée de laiton décalée au-dessus du pouce pour viser Doubles, Triples et Bull sans erreur.
                • Annulation illimitée (Undo), suggestions de checkout X01, moyenne 3DA, écran allumé et Mode Éco Batterie OLED.

                🎲 8 VARIANTES OFFICIELLES + ÉDITEUR CUSTOM
                • X01 (301/501/701/libre, Straight/Double/Master In & Out, Sets & Legs)
                • Cricket (Standard, Cut-Throat, No-Score, Random Cricket)
                • Tour du monde • Shanghai • Killer • Halve-It • Bob's 27 • High Score
                • Éditeur de règles personnalisées avec Favoris nommés accessibles en 1 tap.

                🤖 BOTS DU PUB & MULTIJOUEUR LOCAL HORS-LIGNE
                • Affrontez 4 habitués du pub (Paddy, Murphy, Seamus, MacNamara) sur les 9 modes.
                • Pass & Play (2 à 8 joueurs) sur un seul téléphone.
                • Table de Pub Locale via Google Nearby Connections (sans Internet) : code PIN laiton à 4 chiffres, Jeu Virtuel ou Compteur partagé, mode Tableau d'affichage Spectateur, passage de la craie en 1 tap et réactions sous-bock.

                🏆 GOOGLE PLAY JEUX COMPLET & STATS AVANCÉES
                • 25 Succès (1 000 XP + rangs locaux Cuivre à Beenness Reserve), 6 Classements, 8 Événements et Sauvegarde Cloud sans conflit.
                • Statistiques séparées Virtuel / Compteur réel, évolution 3DA et Heatmap d'impacts sur la cible.
                • 5 langues intégrées (FR, EN, DE, ES, PT). Zéro pub, zéro pistage, zéro Firebase.
            """.trimIndent(),
        ),
        StoreListing(
            locale = "de-DE",
            languageLabel = "Deutsch",
            title = "Green Bee Darts",
            shortDescription = "Einhand-Pub-Darts & echter Scorer: alle Varianten, KI, Nearby & Play Spiele.",
            fullDescription = """
                Tritt an die Oche im Green Bee Pub! Green Bee Darts vereint ein echtes Einhand-Dartspiel mit einem vollwertigen Dart-Scorer für echte Scheiben — 100 % offline, werbefrei und wie gemacht für lange Pub-Abende.

                🎯 EINHAND-DARTS (3D-SENSOREN ODER TOUCH)
                • 3D-Gyroskop-Zielen im lokalen Koordinatensystem (ohne Gimbal Lock): spiele im Stehen, Sitzen oder auf dem Sofa — mit sofortiger Auto-Kalibrierung beim Auflegen des Daumens.
                • Beenness-Pint-Anzeige: ziehe mit feinen haptischen Klicks nach unten, bis das Glas randvoll ist, und lass los — ziehst du zu stark, schäumt es über!
                • Sanfter ×1.90-Fokus-Zoom beim Zielen, Anti-Rückstoß-Sperre und automatischer Touch-Modus auf jedem Gerät.
                • Realistische WDF/PDC-Physik mit optionalen Draht-Abprallern (Bounce-Outs) und Robin-Hood-Kollisionen.
                • 4 Schwierigkeitsgrade (Leicht, Normal, Schwer, Pub-Legende) bei gleichbleibender Komfort-Empfindlichkeit.

                📋 ECHTER DART-SCORER (MIT ×3.8 PRÄZISIONSLUPE)
                • Tippe jedes Segment auf der interaktiven Dartscheibe direkt an.
                • Langes Drücken öffnet eine ×3.8 Messing-Lupe über dem Daumen für millimetergenaue Treffer auf Triple, Double und Bullseye.
                • Unbegrenztes Rückgängig (Undo), X01-Checkout-Wege, 3-Dart-Average (3DA), Display-Wachhaltefunktion und OLED-Energiesparmodus.

                🎲 8 OFFIZIELLE VARIANTEN + EIGENE REGELN
                • X01 (301/501/701/frei, Straight/Double/Master In & Out, Sets & Legs)
                • Cricket (Standard, Cut-Throat, No-Score, Random Cricket)
                • Around the Clock • Shanghai • Killer • Halve-It • Bob's 27 • High Score
                • Eigener Regel-Editor mit benannten 1-Tap-Favoriten auf dem Startbildschirm.

                🤖 PUB-KI-BOTS & OFFLINE-MEHRSPIELER
                • Fordere 4 Pub-Stammgäste (Paddy, Murphy, Seamus, MacNamara) in allen 9 Modi heraus.
                • Pass & Play (2 bis 8 Spieler) auf einem Gerät.
                • Lokaler Offline-Mehrspieler via Google Nearby Connections (ohne Internet): 4-stelliger Messing-PIN, gemeinsames Spiel oder geteilter Scorer, Zuschauer-Anzeigetafel, Kreide weitergeben und Bierdeckel-Reaktionen.

                🏆 GOOGLE PLAY SPIELE & DETAIL-STATISTIKEN
                • 25 Erfolge (1.000 XP + lokale Meisterränge), 6 Bestenlisten, 8 Ereignisse und konfliktfreie Cloud-Speicherung.
                • Getrennte Statistiken für Virtuell & Echter Scorer, 3DA-Verlauf und Treffer-Heatmap.
                • 5 Sprachen (EN, FR, DE, ES, PT). Keine Werbung, kein Tracking, kein Firebase.
            """.trimIndent(),
        ),
        StoreListing(
            locale = "es-ES",
            languageLabel = "Español",
            title = "Green Bee Darts",
            shortDescription = "Dardos de pub a una mano y marcador real: todas las variantes y Play Juegos.",
            fullDescription = """
                ¡Ponte en la línea de tiro del Green Bee Pub! Green Bee Darts combina un auténtico juego de dardos a una mano con un marcador completo para diana real — 100 % sin conexión, sin anuncios y pensado para tus noches de pub.

                🎯 DARDOS VIRTUALES A UNA MANO (SENSORES 3D O TÁCTIL)
                • Apuntado con giroscopio 3D en marco local (sin bloqueo de cardán): juega de pie, sentado o en el sofá, con autocalibración instantánea al apoyar el pulgar en el carril.
                • Medidor de pinta Beenness: desliza hacia abajo con pulsos hápticos precisos hasta llenar la pinta al borde y suelta; ¡si tiras demasiado, la espuma se desborda!
                • Zoom fluido ×1.90 al apuntar, bloqueo antirretroceso al soltar y modo táctil puro automático en cualquier dispositivo.
                • Física realista WDF/PDC: rebotes metálicos en alambres y colisiones Robin Hood opcionales.
                • 4 dificultades (Fácil, Normal, Difícil, Leyenda del Pub) sin alterar tu sensibilidad de comodidad.

                📋 MODO MARCADOR PARA DIANA REAL (LUPA ×3.8)
                • Toca cualquier segmento de la diana interactiva para registrar tus tiradas reales.
                • Mantén pulsado para abrir una lupa de precisión ×3.8 con aro de latón por encima del pulgar para acertar Triples, Dobles y Diana sin fallos.
                • Deshacer ilimitado (Undo), rutas de cierre X01, media de 3 dardos (3DA), pantalla siempre activa y modo ahorro OLED.

                🎲 8 VARIANTES OFICIALES + EDITOR DE REGLAS
                • X01 (301/501/701/libre, Straight/Double/Master In & Out, Sets y Legs)
                • Cricket (Estándar, Cut-Throat, Sin Puntos, Random Cricket)
                • Vuelta al Mundo • Shanghai • Killer • Halve-It • Bob's 27 • High Score
                • Editor de reglas personalizadas con Favoritos guardados a 1 toque.

                🤖 BOTS DE PUB Y MULTIJUGADOR LOCAL SIN INTERNET
                • Enfréntate a 4 habituales del pub (Paddy, Murphy, Seamus, MacNamara) en los 9 modos.
                • Pass & Play (2 a 8 jugadores) en un mismo teléfono.
                • Mesa de Pub Local con Google Nearby Connections (sin Internet): PIN de latón de 4 dígitos, modo Virtual o Marcador compartido, pantalla Espectador, pasar la tiza en 1 toque y reacciones posavasos.

                🏆 GOOGLE PLAY JUEGOS COMPLETO Y ESTADÍSTICAS
                • 25 Logros (1.000 XP + rangos locales hasta Beenness Reserve), 6 Clasificaciones, 8 Eventos y guardado en la nube sin conflictos.
                • Estadísticas separadas Virtual / Marcador real, evolución 3DA y mapa de calor en la diana.
                • 5 idiomas integrados (EN, FR, DE, ES, PT). Cero anuncios, cero rastreo, cero Firebase.
            """.trimIndent(),
        ),
        StoreListing(
            locale = "pt-PT",
            languageLabel = "Português",
            title = "Green Bee Darts",
            shortDescription = "Dardos de pub a uma mão e marcador real: todas as variantes e Play Jogos.",
            fullDescription = """
                Chegue à linha de lançamento do Green Bee Pub! Green Bee Darts junta um autêntico jogo de dardos a uma mão a um marcador completo para alvo real — 100 % offline, sem anúncios e feito para noites de pub.

                🎯 DARDOS VIRTUAIS A UMA MÃO (SENSORES 3D OU TÁTIL)
                • Mira por giroscópio 3D em referencial local (sem bloqueio): jogue de pé, sentado ou no sofá, com autocalibração instantânea ao pousar o polegar na calha.
                • Medidor de pinta Beenness: deslize para baixo com cliques táteis precisos até encher a pinta à borda e solte — se puxar demais, a espuma transborda!
                • Zoom fluido ×1.90 ao apontar, bloqueio antirrecuo ao soltar e modo tátil puro automático em qualquer equipamento.
                • Física realista WDF/PDC: ressaltos metálicos nos arames e colisões Robin Hood opcionais.
                • 4 dificuldades (Fácil, Normal, Difícil, Lenda do Pub) sem desregular a sua sensibilidade de conforto.

                📋 MODO MARCADOR PARA ALVO REAL (LUPA ×3.8)
                • Toque em qualquer segmento do alvo interativo para registar os seus lançamentos reais.
                • Prima continuamente para abrir uma lupa de precisão ×3.8 com aro de latão acima do polegar para marcar Triplos, Duplos e Bull sem falhas.
                • Anular ilimitado (Undo), sugestões de checkout X01, média de 3 dardos (3DA), ecrã sempre ligado e modo poupança OLED.

                🎲 8 VARIANTES OFICIAIS + EDITOR PERSONALIZADO
                • X01 (301/501/701/livre, Straight/Double/Master In & Out, Sets e Legs)
                • Cricket (Padrão, Cut-Throat, Sem Pontos, Random Cricket)
                • Volta ao Mundo • Shanghai • Killer • Halve-It • Bob's 27 • High Score
                • Editor de regras personalizadas com Favoritos a 1 toque no ecrã inicial.

                🤖 BOTS DO PUB E MULTIJOGADOR LOCAL OFFLINE
                • Desafie 4 clientes habituais do pub (Paddy, Murphy, Seamus, MacNamara) nos 9 modos.
                • Pass & Play (2 a 8 jogadores) num só telemóvel.
                • Mesa de Pub Local via Google Nearby Connections (sem Internet): PIN de latão de 4 dígitos, modo Virtual ou Marcador partilhado, modo Ecrã de Espectador, passar o giz em 1 toque e reações de base de copo.

                🏆 GOOGLE PLAY JOGOS COMPLETO E ESTATÍSTICAS
                • 25 Conquistas (1.000 XP + patentes locais até Beenness Reserve), 6 Tabelas, 8 Eventos e gravação na nuvem sem conflitos.
                • Estatísticas separadas Virtual / Marcador real, evolução 3DA e mapa de calor no alvo.
                • 5 idiomas integrados (EN, FR, DE, ES, PT). Zero anúncios, zero rastreio, zero Firebase.
            """.trimIndent(),
        ),
    )

    fun writeMetadataFiles(assetsDir: File) {
        val metadataRoot = File(assetsDir, "metadata")
        listings.forEach { listing ->
            val localeDir = File(metadataRoot, listing.locale)
            localeDir.mkdirs()
            File(localeDir, "title.txt").writeText(listing.title + "\n", Charsets.UTF_8)
            File(localeDir, "short_description.txt").writeText(listing.shortDescription + "\n", Charsets.UTF_8)
            File(localeDir, "full_description.txt").writeText(listing.fullDescription + "\n", Charsets.UTF_8)
        }
    }

    fun writePlayStoreMarkdown(projectRoot: File) {
        val sb = StringBuilder()
        sb.appendLine("# 🚀 Fiche Google Play Store — Green Bee Darts (v$VERSION_NAME)")
        sb.appendLine()
        sb.appendLine("> **Fichier généré et validé automatiquement** par `./gradlew :app:generatePlayStoreAssets` depuis `PlayStoreCopyCatalog.kt` et `ReleaseNotesCatalog.kt`.")
        sb.appendLine("> Langues natives gérées : **`en-US` (défaut)**, **`fr-FR`**, **`de-DE`**, **`es-ES`**, **`pt-PT`**.")
        sb.appendLine("> Limites vérifiées par JUnit : Titre ≤ $MAX_TITLE_LENGTH car. | Courte ≤ $MAX_SHORT_DESCRIPTION_LENGTH car. | Complète ≤ $MAX_FULL_DESCRIPTION_LENGTH car. | Release Notes ≤ ${ReleaseNotesCatalog.MAX_RELEASE_NOTE_LENGTH} car.")
        sb.appendLine()
        sb.appendLine("## 🎨 Assets générés dans `docs/play_store_assets/`")
        sb.appendLine()
        sb.appendLine("| Asset | Spécification | Chemin généré |")
        sb.appendLine("| :--- | :--- | :--- |")
        sb.appendLine("| **Icône Play Store** | `512 × 512 px` PNG 32-bit | `docs/play_store_assets/play_store_icon_512x512.png` |")
        sb.appendLine("| **Feature Graphic (Bannière)** | `1024 × 500 px` PNG 32-bit | `docs/play_store_assets/play_store_feature_graphic_1024x500.png` |")
        sb.appendLine("| **Screenshots (×5 × 5 langues)** | `1080 × 1920 px` PNG (9:16) | `docs/play_store_assets/screenshots/<locale>/01..05_*.png` |")
        sb.appendLine("| **Planches de revue Screenshots** | `2760 × 1060 px` PNG (×5 langues) | `docs/play_store_assets/screenshots/screenshots_overview_<locale>.png` |")
        sb.appendLine("| **Textes par locale** | `.txt` prêts Play Console / Fastlane | `docs/play_store_assets/metadata/<locale>/{title,short_description,full_description}.txt` |")
        sb.appendLine("| **Notes de version multi-locales** | Format XML Play Console (15 locales, ≤ 500 car.) | `docs/play_store_assets/RELEASE_NOTES_PLAY_CONSOLE.txt` |")
        sb.appendLine("| **Import ZIP 25 Succès Play Jeux** | 3 CSV + 25 PNG `512 × 512` (6 variantes ZIP) | `docs/play_store_assets/play_console_zips/play_games_achievements_*.zip` |")
        sb.appendLine("| **Icônes Classements & Événements** | 6 + 8 PNG `512 × 512 px` | `docs/play_store_assets/green-bee-darts-leaderboards-events-assets/{leaderboards_icons,events_icons}/*.png` |")
        sb.appendLine()
        sb.appendLine("## 🌍 Aperçu des Titres & Descriptions courtes (v$VERSION_NAME)")
        sb.appendLine()
        sb.appendLine("| Locale | Titre (≤ 30) | Description courte (≤ 80) | Longueur complète (≤ 4000) |")
        sb.appendLine("| :--- | :--- | :--- | :-: |")
        listings.forEach { l ->
            sb.appendLine("| **`${l.locale}`** | `${l.title}` (${l.title.length}/30) | `${l.shortDescription}` (${l.shortDescription.length}/80) | ${l.fullDescription.length}/4000 |")
        }
        sb.appendLine()
        sb.appendLine("---")
        sb.appendLine()
        listings.forEach { l ->
            sb.appendLine("## 🌐 `${l.locale}` — ${l.languageLabel}")
            sb.appendLine()
            sb.appendLine("**Titre (${l.title.length}/$MAX_TITLE_LENGTH)** : `${l.title}`")
            sb.appendLine()
            sb.appendLine("**Description courte (${l.shortDescription.length}/$MAX_SHORT_DESCRIPTION_LENGTH)** : ${l.shortDescription}")
            sb.appendLine()
            sb.appendLine("**Description complète (${l.fullDescription.length}/$MAX_FULL_DESCRIPTION_LENGTH)** :")
            sb.appendLine()
            sb.appendLine("```text")
            sb.appendLine(l.fullDescription)
            sb.appendLine("```")
            sb.appendLine()
        }
        File(projectRoot, "PLAY_STORE.md").writeText(sb.toString(), Charsets.UTF_8)
    }
}
