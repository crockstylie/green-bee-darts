package fr.antoinehory.greenbeedarts.tools

import fr.antoinehory.greenbeedarts.domain.achievement.AchievementId
import fr.antoinehory.greenbeedarts.domain.achievement.AchievementType
import java.io.File
import java.io.FileOutputStream
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream

/**
 * Génère les 3 CSV officiels Play Console (sans en-tête et sans virgule interne)
 * ainsi que les 6 archives `.zip` prêtes à l'import Google Play Jeux :
 * - `play_games_achievements_ONLY_EN.zip`
 * - `play_games_achievements_ONLY_FR.zip`
 * - `play_games_achievements_EN_plus_FR.zip`
 * - `play_games_achievements_FR_plus_EN.zip`
 * - `play_games_achievements_default_EN_5langs.zip`
 * - `play_games_achievements_default_FR_5langs.zip`
 */
object PlayConsoleZipPackager {

    const val MAX_ACHIEVEMENT_NAME_LENGTH = 100
    const val MAX_ACHIEVEMENT_DESC_LENGTH = 500

    data class LocalizedCopy(
        val name: String,
        val description: String,
    )

    data class AchievementExportEntry(
        val id: AchievementId,
        val copies: Map<String, LocalizedCopy>,
    ) {
        val iconFileName: String get() = "${id.iconResName}.png"
        val isIncremental: Boolean get() = id.type == AchievementType.INCREMENTAL
        val initialState: String get() = if (id.isSecret) "HIDDEN" else "REVEALED"
    }

    data class ZipProfile(
        val fileName: String,
        val defaultLocale: String,
        val additionalLocales: List<String>,
    )

    val zipProfiles: List<ZipProfile> = listOf(
        ZipProfile("play_games_achievements_ONLY_EN.zip", "en-US", emptyList()),
        ZipProfile("play_games_achievements_ONLY_FR.zip", "fr-FR", emptyList()),
        ZipProfile("play_games_achievements_EN_plus_FR.zip", "en-US", listOf("fr-FR")),
        ZipProfile("play_games_achievements_FR_plus_EN.zip", "fr-FR", listOf("en-US")),
        ZipProfile("play_games_achievements_default_EN_5langs.zip", "en-US", listOf("fr-FR", "de-DE", "es-ES", "pt-PT")),
        ZipProfile("play_games_achievements_default_FR_5langs.zip", "fr-FR", listOf("en-US", "de-DE", "es-ES", "pt-PT")),
    )

    val entries: List<AchievementExportEntry> = listOf(
        AchievementExportEntry(
            id = AchievementId.FIRST_POUR,
            copies = mapOf(
                "en-US" to LocalizedCopy("First Pour", "Complete your very first match at the Green Bee Pub."),
                "fr-FR" to LocalizedCopy("Première Pinte", "Terminer votre toute première partie au Green Bee Pub."),
                "de-DE" to LocalizedCopy("Erstes Pint", "Schließe dein allererstes Spiel im Green Bee Pub ab."),
                "es-ES" to LocalizedCopy("Primera Pinta", "Completa tu primera partida en el Green Bee Pub."),
                "pt-PT" to LocalizedCopy("Primeira Pinta", "Conclua a sua primeira partida no Green Bee Pub."),
            ),
        ),
        AchievementExportEntry(
            id = AchievementId.ON_THE_OCHE,
            copies = mapOf(
                "en-US" to LocalizedCopy("On the Oche", "Score at least 60 points in a single visit in virtual mode."),
                "fr-FR" to LocalizedCopy("Sur l'Oche", "Marquer au moins 60 points en une volée en mode virtuel."),
                "de-DE" to LocalizedCopy("An der Oche", "Erziele mindestens 60 Punkte in einer Aufnahme im virtuellen Modus."),
                "es-ES" to LocalizedCopy("En la Oche", "Consigue al menos 60 puntos en una tirada en modo virtual."),
                "pt-PT" to LocalizedCopy("Na Linha de Oche", "Marque pelo menos 60 pontos numa ronda no modo virtual."),
            ),
        ),
        AchievementExportEntry(
            id = AchievementId.TON_UP,
            copies = mapOf(
                "en-US" to LocalizedCopy("Ton Up!", "Score 100 points or more in a single X01 visit."),
                "fr-FR" to LocalizedCopy("Ton Up!", "Marquer 100 points ou plus en une seule volée de X01."),
                "de-DE" to LocalizedCopy("Ton Up!", "Erziele 100 Punkte oder mehr in einer einzigen X01-Aufnahme."),
                "es-ES" to LocalizedCopy("Ton Up!", "Consigue 100 puntos o más en una sola tirada de X01."),
                "pt-PT" to LocalizedCopy("Ton Up!", "Marque 100 pontos ou mais numa única ronda de X01."),
            ),
        ),
        AchievementExportEntry(
            id = AchievementId.TON_40,
            copies = mapOf(
                "en-US" to LocalizedCopy("Ton-40", "Score 140 points or more in a single X01 visit."),
                "fr-FR" to LocalizedCopy("Ton-40", "Marquer 140 points ou plus en une seule volée de X01."),
                "de-DE" to LocalizedCopy("Ton-40", "Erziele 140 Punkte oder mehr in einer einzigen X01-Aufnahme."),
                "es-ES" to LocalizedCopy("Ton-40", "Consigue 140 puntos o más en una sola tirada de X01."),
                "pt-PT" to LocalizedCopy("Ton-40", "Marque 140 pontos ou mais numa única ronda de X01."),
            ),
        ),
        AchievementExportEntry(
            id = AchievementId.ONE_HUNDRED_AND_EIGHTY,
            copies = mapOf(
                "en-US" to LocalizedCopy("ONE HUNDRED AND EIGHTY!", "Hit three Triple 20s in the same visit for 180 points."),
                "fr-FR" to LocalizedCopy("ONE HUNDRED AND EIGHTY!", "Planter trois Triple 20 dans la même volée pour 180 points."),
                "de-DE" to LocalizedCopy("ONE HUNDRED AND EIGHTY!", "Triff drei Triple 20 in einer Aufnahme für 180 Punkte."),
                "es-ES" to LocalizedCopy("ONE HUNDRED AND EIGHTY!", "Clava tres Triples 20 en la misma tirada para sumar 180 puntos."),
                "pt-PT" to LocalizedCopy("ONE HUNDRED AND EIGHTY!", "Acerte três Triplos 20 na mesma ronda para somar 180 pontos."),
            ),
        ),
        AchievementExportEntry(
            id = AchievementId.BEE_STING_BULL,
            copies = mapOf(
                "en-US" to LocalizedCopy("Bee Sting Bull", "Land a dart straight into the Double Bull for 50 points."),
                "fr-FR" to LocalizedCopy("Piqûre au Cœur", "Planter une fléchette en plein Double Bull pour 50 points."),
                "de-DE" to LocalizedCopy("Bienenstich-Bull", "Triff mit einem Dart genau ins Bullseye für 50 Punkte."),
                "es-ES" to LocalizedCopy("Picadura en el Centro", "Clava un dardo directo en la diana doble para sumar 50 puntos."),
                "pt-PT" to LocalizedCopy("Picada no Centro", "Acerte com um dardo direto no Double Bull para somar 50 pontos."),
            ),
        ),
        AchievementExportEntry(
            id = AchievementId.HAT_TRICK,
            copies = mapOf(
                "en-US" to LocalizedCopy("Hat Trick", "Land three Bulls (25 or 50) in the same visit."),
                "fr-FR" to LocalizedCopy("Hat Trick", "Planter trois Bulls (25 ou 50) au cours de la même volée."),
                "de-DE" to LocalizedCopy("Hat Trick", "Triff drei Bulls (25 oder 50) in einer einzigen Aufnahme."),
                "es-ES" to LocalizedCopy("Hat Trick", "Clava tres Bulls (25 o 50) durante la misma tirada."),
                "pt-PT" to LocalizedCopy("Hat Trick", "Acerte três Bulls (25 ou 50) durante a mesma ronda."),
            ),
        ),
        AchievementExportEntry(
            id = AchievementId.TON_CHECKOUT,
            copies = mapOf(
                "en-US" to LocalizedCopy("Ton+ Checkout", "Win an X01 leg with a checkout of 100 points or more."),
                "fr-FR" to LocalizedCopy("Ton+ Checkout", "Conclure une manche de X01 avec un checkout de 100 points ou plus."),
                "de-DE" to LocalizedCopy("Ton+ Checkout", "Beende ein X01-Leg mit einem Checkout von 100 Punkten oder mehr."),
                "es-ES" to LocalizedCopy("Cierre Ton+", "Gana un leg de X01 con un cierre de 100 puntos o más."),
                "pt-PT" to LocalizedCopy("Checkout Ton+", "Vença um leg de X01 com um checkout de 100 pontos ou mais."),
            ),
        ),
        AchievementExportEntry(
            id = AchievementId.THE_BIG_FISH,
            copies = mapOf(
                "en-US" to LocalizedCopy("The Big Fish", "Pull off the perfect 170 checkout (T20 - T20 - Double Bull)."),
                "fr-FR" to LocalizedCopy("The Big Fish", "Réussir le checkout parfait à 170 (T20 - T20 - Double Bull)."),
                "de-DE" to LocalizedCopy("The Big Fish", "Schaffe das perfekte 170er-Checkout (T20 - T20 - Bullseye)."),
                "es-ES" to LocalizedCopy("The Big Fish", "Consigue el cierre perfecto de 170 (T20 - T20 - Diana doble)."),
                "pt-PT" to LocalizedCopy("The Big Fish", "Conclua o checkout perfeito de 170 (T20 - T20 - Double Bull)."),
            ),
        ),
        AchievementExportEntry(
            id = AchievementId.NINE_DARTER_LEGEND,
            copies = mapOf(
                "en-US" to LocalizedCopy("Nine-Darter Legend", "Win a 501 Double Out leg in exactly 9 darts."),
                "fr-FR" to LocalizedCopy("Légende des 9 Fléchettes", "Remporter une manche de 501 Double Out en exactement 9 fléchettes."),
                "de-DE" to LocalizedCopy("Nine-Darter-Legende", "Gewinne ein 501-Double-Out-Leg mit genau 9 Darts."),
                "es-ES" to LocalizedCopy("Leyenda de 9 Dardos", "Gana un leg de 501 Double Out en exactamente 9 dardos."),
                "pt-PT" to LocalizedCopy("Lenda dos 9 Dardos", "Vença um leg de 501 Double Out em exatamente 9 dardos."),
            ),
        ),
        AchievementExportEntry(
            id = AchievementId.ROBIN_HOOD,
            copies = mapOf(
                "en-US" to LocalizedCopy("Robin Hood", "Strike a dart already stuck in the board with collisions enabled."),
                "fr-FR" to LocalizedCopy("Robin des Bois", "Toucher une fléchette déjà plantée avec les collisions activées."),
                "de-DE" to LocalizedCopy("Robin Hood", "Triff einen bereits steckenden Dart bei aktivierten Kollisionen."),
                "es-ES" to LocalizedCopy("Robin Hood", "Impacta un dardo ya clavado con las colisiones activadas."),
                "pt-PT" to LocalizedCopy("Robin Hood", "Atinja um dardo já espetado com as colisões ativadas."),
            ),
        ),
        AchievementExportEntry(
            id = AchievementId.CURSE_OF_THE_WIRE,
            copies = mapOf(
                "en-US" to LocalizedCopy("Curse of the Wire", "Suffer a metallic wire bounce-out with realistic physics enabled."),
                "fr-FR" to LocalizedCopy("Maudit Fil de Fer", "Subir un rebond métallique sur fil avec le réalisme activé."),
                "de-DE" to LocalizedCopy("Fluch des Drahtes", "Erlebe einen Abpraller am Metalldraht bei aktivierter Physik."),
                "es-ES" to LocalizedCopy("Maldición del Alambre", "Sufre un rebote en el alambre metálico con física realista activa."),
                "pt-PT" to LocalizedCopy("Maldição do Arame", "Sofra um ressalto no arame metálico com física realista ativa."),
            ),
        ),
        AchievementExportEntry(
            id = AchievementId.CRICKET_MASTER,
            copies = mapOf(
                "en-US" to LocalizedCopy("Cricket Master", "Win a full match of Cricket."),
                "fr-FR" to LocalizedCopy("Maître du Cricket", "Remporter une partie complète de Cricket."),
                "de-DE" to LocalizedCopy("Cricket-Meister", "Gewinne ein vollständiges Spiel im Modus Cricket."),
                "es-ES" to LocalizedCopy("Maestro del Cricket", "Gana una partida completa de Cricket."),
                "pt-PT" to LocalizedCopy("Mestre do Cricket", "Vença uma partida completa de Cricket."),
            ),
        ),
        AchievementExportEntry(
            id = AchievementId.WHITE_HORSE,
            copies = mapOf(
                "en-US" to LocalizedCopy("White Horse", "Hit three different unclosed triples in a single Cricket visit."),
                "fr-FR" to LocalizedCopy("White Horse", "Fermer trois triples ouverts distincts en une volée de Cricket."),
                "de-DE" to LocalizedCopy("White Horse", "Triff drei verschiedene offene Triples in einer Cricket-Aufnahme."),
                "es-ES" to LocalizedCopy("White Horse", "Cierra tres triples abiertos distintos en una tirada de Cricket."),
                "pt-PT" to LocalizedCopy("White Horse", "Feche três triplos abertos distintos numa ronda de Cricket."),
            ),
        ),
        AchievementExportEntry(
            id = AchievementId.AROUND_THE_PUB,
            copies = mapOf(
                "en-US" to LocalizedCopy("Around the Pub", "Complete a full match of Around the Clock."),
                "fr-FR" to LocalizedCopy("Tour du Pub", "Terminer une partie complète de Tour du monde."),
                "de-DE" to LocalizedCopy("Rund um den Pub", "Schließe ein komplettes Spiel Around the Clock ab."),
                "es-ES" to LocalizedCopy("Vuelta al Pub", "Completa una partida entera de Vuelta al Mundo."),
                "pt-PT" to LocalizedCopy("Volta ao Pub", "Conclua uma partida completa de Volta ao Mundo."),
            ),
        ),
        AchievementExportEntry(
            id = AchievementId.SHANGHAI_EXPRESS,
            copies = mapOf(
                "en-US" to LocalizedCopy("Shanghai Express", "Score a Shanghai (Single + Double + Triple of the active number)."),
                "fr-FR" to LocalizedCopy("Shanghai Express", "Réussir un Shanghai (Simple + Double + Triple du numéro actif)."),
                "de-DE" to LocalizedCopy("Shanghai Express", "Erziele ein Shanghai (Single + Double + Triple der aktiven Zahl)."),
                "es-ES" to LocalizedCopy("Shanghai Express", "Consigue un Shanghai (Simple + Doble + Triple del número activo)."),
                "pt-PT" to LocalizedCopy("Shanghai Express", "Consiga um Shanghai (Simples + Duplo + Triplo do número ativo)."),
            ),
        ),
        AchievementExportEntry(
            id = AchievementId.PUB_KILLER,
            copies = mapOf(
                "en-US" to LocalizedCopy("Pub Killer", "Win a match of Killer."),
                "fr-FR" to LocalizedCopy("Killer du Comptoir", "Remporter une partie de Killer."),
                "de-DE" to LocalizedCopy("Pub-Killer", "Gewinne ein Spiel im Modus Killer."),
                "es-ES" to LocalizedCopy("Killer del Pub", "Gana una partida del modo Killer."),
                "pt-PT" to LocalizedCopy("Killer do Pub", "Vença uma partida no modo Killer."),
            ),
        ),
        AchievementExportEntry(
            id = AchievementId.UNSCATHED_HALVE_IT,
            copies = mapOf(
                "en-US" to LocalizedCopy("Unscathed Halve-It", "Finish a Halve-It match without ever having your score halved."),
                "fr-FR" to LocalizedCopy("Sans Coupure", "Terminer un Halve-It sans jamais voir votre score divisé par deux."),
                "de-DE" to LocalizedCopy("Unversehrtes Halve-It", "Beende Halve-It ohne dass deine Punkte jemals halbiert werden."),
                "es-ES" to LocalizedCopy("Sin Cortes", "Termina un Halve-It sin que tu puntuación se divida nunca entre dos."),
                "pt-PT" to LocalizedCopy("Intacto no Halve-It", "Termine um Halve-It sem nunca ter a sua pontuação dividida ao meio."),
            ),
        ),
        AchievementExportEntry(
            id = AchievementId.BOBS_27_SURVIVOR,
            copies = mapOf(
                "en-US" to LocalizedCopy("Bob's 27 Survivor", "Finish a complete Bob's 27 match with a positive score."),
                "fr-FR" to LocalizedCopy("Survivant de Bob", "Terminer une partie complète de Bob's 27 avec un score positif."),
                "de-DE" to LocalizedCopy("Bob's-27-Überlebender", "Beende eine komplette Partie Bob's 27 mit positivem Punktestand."),
                "es-ES" to LocalizedCopy("Superviviente de Bob", "Termina una partida completa de Bob's 27 con puntuación positiva."),
                "pt-PT" to LocalizedCopy("Sobrevivente de Bob", "Conclua uma partida completa de Bob's 27 com pontuação positiva."),
            ),
        ),
        AchievementExportEntry(
            id = AchievementId.CHALK_KEEPER,
            copies = mapOf(
                "en-US" to LocalizedCopy("Chalk Keeper", "Score 10 full matches using the real-board Scorer mode."),
                "fr-FR" to LocalizedCopy("Arbitre de Pub", "Arbitrer 10 parties complètes grâce au Mode Compteur réel."),
                "de-DE" to LocalizedCopy("Kreide-Hüter", "Zähle 10 vollständige Spiele im echten Dart-Scorer-Modus."),
                "es-ES" to LocalizedCopy("Árbitro de Pub", "Anota 10 partidas completas usando el Modo Marcador real."),
                "pt-PT" to LocalizedCopy("Árbitro de Pub", "Registe 10 partidas completas usando o Modo Marcador real."),
            ),
        ),
        AchievementExportEntry(
            id = AchievementId.BEENNESS_LEGEND,
            copies = mapOf(
                "en-US" to LocalizedCopy("Beenness Legend", "Defeat an AI bot on Pub Legend difficulty."),
                "fr-FR" to LocalizedCopy("Légende de la Beenness", "Battre un bot IA en difficulté Légende du Pub."),
                "de-DE" to LocalizedCopy("Beenness-Legende", "Besiege einen KI-Bot auf der Schwierigkeit Pub-Legende."),
                "es-ES" to LocalizedCopy("Leyenda de la Beenness", "Derrota a un bot de IA en dificultad Leyenda del Pub."),
                "pt-PT" to LocalizedCopy("Lenda da Beenness", "Derrote um bot de IA na dificuldade Lenda do Pub."),
            ),
        ),
        AchievementExportEntry(
            id = AchievementId.STEADY_HAND,
            copies = mapOf(
                "en-US" to LocalizedCopy("Steady Hand", "Win a match on Hard or Pub Legend difficulty using motion sensors."),
                "fr-FR" to LocalizedCopy("Main de Chirurgien", "Gagner une partie en Difficile ou Légende avec la visée capteurs."),
                "de-DE" to LocalizedCopy("Ruhige Hand", "Gewinne auf Schwer oder Pub-Legende mit Bewegungssensor-Steuerung."),
                "es-ES" to LocalizedCopy("Pulso Firme", "Gana una partida en Difícil o Leyenda usando los sensores de movimiento."),
                "pt-PT" to LocalizedCopy("Mão Firme", "Vença uma partida em Difícil ou Lenda usando a mira por sensores."),
            ),
        ),
        AchievementExportEntry(
            id = AchievementId.PUB_REGULAR,
            copies = mapOf(
                "en-US" to LocalizedCopy("Pub Regular", "Throw 1000 darts in virtual mode."),
                "fr-FR" to LocalizedCopy("Habitué du Green Bee", "Lancer 1000 fléchettes en mode virtuel."),
                "de-DE" to LocalizedCopy("Stammgast im Green Bee", "Wirf 1000 Darts im virtuellen Modus."),
                "es-ES" to LocalizedCopy("Habitual del Green Bee", "Lanza 1000 dardos en modo virtual."),
                "pt-PT" to LocalizedCopy("Cliente Habitual", "Lance 1000 dardos no modo virtual."),
            ),
        ),
        AchievementExportEntry(
            id = AchievementId.A_ROUND_FOR_FRIENDS,
            copies = mapOf(
                "en-US" to LocalizedCopy("A Round for Friends", "Complete a Pass & Play or Nearby multiplayer match."),
                "fr-FR" to LocalizedCopy("Tournée Générale", "Terminer une partie multijoueur Pass & Play ou Nearby."),
                "de-DE" to LocalizedCopy("Runde für Freunde", "Schließe ein Pass & Play- oder Nearby-Mehrspielerspiel ab."),
                "es-ES" to LocalizedCopy("Ronda para Amigos", "Completa una partida multijugador Pass & Play o Nearby."),
                "pt-PT" to LocalizedCopy("Ronda entre Amigos", "Conclua uma partida multijogador Pass & Play ou Nearby."),
            ),
        ),
        AchievementExportEntry(
            id = AchievementId.RULE_CONNOISSEUR,
            copies = mapOf(
                "en-US" to LocalizedCopy("Rule Connoisseur", "Win at least one match across 5 different game variants."),
                "fr-FR" to LocalizedCopy("Connaisseur de Règles", "Remporter au moins une partie dans 5 variantes différentes."),
                "de-DE" to LocalizedCopy("Regel-Kenner", "Gewinne mindestens eine Partie in 5 verschiedenen Spielvarianten."),
                "es-ES" to LocalizedCopy("Conocedor de Reglas", "Gana al menos una partida en 5 variantes de juego distintas."),
                "pt-PT" to LocalizedCopy("Conhecedor de Regras", "Vença pelo menos uma partida em 5 variantes de jogo diferentes."),
            ),
        ),
    )

    fun buildMetadataCsv(defaultLocale: String): String = buildString {
        entries.sortedBy { it.id.displayOrder }.forEach { entry ->
            val copy = requireNotNull(entry.copies[defaultLocale]) { "Locale manquante : $defaultLocale" }
            val incFlag = if (entry.isIncremental) "TRUE" else "FALSE"
            val steps = if (entry.isIncremental) entry.id.targetSteps.toString() else ""
            appendLine("${copy.name},${copy.description},$incFlag,$steps,${entry.initialState},${entry.id.xpPoints},${entry.id.displayOrder}")
        }
    }

    fun buildLocalizationsCsv(defaultLocale: String, additionalLocales: List<String>): String = buildString {
        entries.sortedBy { it.id.displayOrder }.forEach { entry ->
            val defaultName = requireNotNull(entry.copies[defaultLocale]).name
            additionalLocales.forEach { locale ->
                val copy = requireNotNull(entry.copies[locale]) { "Locale manquante : $locale" }
                appendLine("$defaultName,${copy.name},${copy.description},$locale")
            }
        }
    }

    fun buildIconsMappingsCsv(defaultLocale: String): String = buildString {
        entries.sortedBy { it.id.displayOrder }.forEach { entry ->
            val defaultName = requireNotNull(entry.copies[defaultLocale]).name
            appendLine("$defaultName,${entry.iconFileName}")
        }
    }

    fun packageAll(assetsDir: File) {
        val iconsDir = File(assetsDir, "achievements_icons")
        val csvDir = File(assetsDir, "csv_default_EN_5langs").apply { mkdirs() }
        val zipDir = File(assetsDir, "play_console_zips").apply { mkdirs() }

        // Export décompressé de référence (défaut EN + 4 autres langues)
        File(csvDir, "AchievementsMetadata.csv").writeText(buildMetadataCsv("en-US"), Charsets.UTF_8)
        File(csvDir, "AchievementsLocalizations.csv").writeText(
            buildLocalizationsCsv("en-US", listOf("fr-FR", "de-DE", "es-ES", "pt-PT")),
            Charsets.UTF_8,
        )
        File(csvDir, "AchievementsIconsMappings.csv").writeText(buildIconsMappingsCsv("en-US"), Charsets.UTF_8)

        // 6 archives ZIP prêtes à l'import Play Console
        zipProfiles.forEach { profile ->
            val zipFile = File(zipDir, profile.fileName)
            ZipOutputStream(FileOutputStream(zipFile)).use { zos ->
                writeTextEntry(zos, "AchievementsMetadata.csv", buildMetadataCsv(profile.defaultLocale))
                if (profile.additionalLocales.isNotEmpty()) {
                    writeTextEntry(
                        zos,
                        "AchievementsLocalizations.csv",
                        buildLocalizationsCsv(profile.defaultLocale, profile.additionalLocales),
                    )
                }
                writeTextEntry(zos, "AchievementsIconsMappings.csv", buildIconsMappingsCsv(profile.defaultLocale))
                entries.sortedBy { it.id.displayOrder }.forEach { entry ->
                    val iconFile = File(iconsDir, entry.iconFileName)
                    require(iconFile.exists()) { "Icône manquante pour le ZIP Play Console : ${iconFile.absolutePath}" }
                    zos.putNextEntry(ZipEntry(entry.iconFileName))
                    zos.write(iconFile.readBytes())
                    zos.closeEntry()
                }
            }
        }
    }

    private fun writeTextEntry(zos: ZipOutputStream, name: String, content: String) {
        zos.putNextEntry(ZipEntry(name))
        zos.write(content.toByteArray(Charsets.UTF_8))
        zos.closeEntry()
    }
}
