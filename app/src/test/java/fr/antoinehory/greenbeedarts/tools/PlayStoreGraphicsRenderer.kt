package fr.antoinehory.greenbeedarts.tools

import fr.antoinehory.greenbeedarts.domain.board.DartboardGeometry
import java.awt.BasicStroke
import java.awt.Color
import java.awt.Font
import java.awt.GradientPaint
import java.awt.Graphics2D
import java.awt.LinearGradientPaint
import java.awt.RadialGradientPaint
import java.awt.RenderingHints
import java.awt.geom.Arc2D
import java.awt.geom.Ellipse2D
import java.awt.geom.GeneralPath
import java.awt.geom.Point2D
import java.awt.geom.RoundRectangle2D
import java.awt.image.BufferedImage
import java.io.File
import javax.imageio.ImageIO
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/**
 * Générateur graphique JVM (Java2D) pour Green Bee Darts :
 * - Mode « Préservation des artworks HD » par défaut : réutilise les illustrations déjà
 *   présentes (`play_store_icon_512x512.png`, `play_store_feature_graphic_1024x500.png`,
 *   25 médaillons `achievements_icons/`, 6 classements & 8 événements) et ne dessine le
 *   fallback vectoriel que si un fichier manque ou si `forceRegenIcons = true`.
 * - Génère les 5 screenshots marketing `1080 × 1920 px` dans les 5 langues (`en-US`,
 *   `fr-FR`, `de-DE`, `es-ES`, `pt-PT`) alignés sur le rendu v1.0 (`ADR-015`) + une planche
 *   de revue `screenshots_overview_<locale>.png` par langue.
 */
object PlayStoreGraphicsRenderer {

    const val ICON_SIZE = 512
    const val FEATURE_WIDTH = 1024
    const val FEATURE_HEIGHT = 500
    const val SCREENSHOT_WIDTH = 1080
    const val SCREENSHOT_HEIGHT = 1920

    // Palette Pub Irlandais × Beenness (alignée sur ui/theme/Color.kt)
    private val bgWoodDark = Color(0x0D, 0x12, 0x0E)
    private val bgWoodMid = Color(0x1D, 0x16, 0x10)
    private val bgWoodWarm = Color(0x2B, 0x1F, 0x15)
    private val emeraldDeep = Color(0x0E, 0x42, 0x26)
    private val emeraldBright = Color(0x1A, 0x6B, 0x3C)
    private val brassGold = Color(0xD8, 0xAE, 0x52)
    private val brassBright = Color(0xF5, 0xD7, 0x84)
    private val brassDark = Color(0x8C, 0x6A, 0x24)
    private val creamFoam = Color(0xF5, 0xEB, 0xD2)
    private val stoutDark = Color(0x18, 0x0B, 0x07)
    private val stoutRuby = Color(0x4A, 0x1A, 0x0D)
    private val chalkSlate = Color(0x16, 0x20, 0x1B)
    private val dartRed = Color(0xC9, 0x2A, 0x2A)
    private val dartGreen = Color(0x1B, 0x6E, 0x3D)
    private val dartCream = Color(0xEF, 0xE3, 0xC6)
    private val dartBlack = Color(0x14, 0x15, 0x14)
    private val wireSilver = Color(0xC6, 0xCE, 0xD4)

    data class ScreenshotCopy(
        val locale: String,
        val slides: List<SlideCopy>,
    )

    data class SlideCopy(
        val fileName: String,
        val badge: String,
        val headline: String,
        val subtitle: String,
        val highlights: List<String>,
    )

    val screenshotFileNames: List<String> = listOf(
        "01_virtual_one_hand.png",
        "02_scorer_magnifier.png",
        "03_variants_custom.png",
        "04_nearby_multiplayer.png",
        "05_stats_play_games.png",
    )

    val leaderboardIconFileNames: List<String> = listOf(
        "leaderboard_01_high_score.png",
        "leaderboard_02_best_3da.png",
        "leaderboard_03_fastest_501.png",
        "leaderboard_04_total_180s.png",
        "leaderboard_05_bobs_27.png",
        "leaderboard_06_legend_wins.png",
    )

    val eventIconFileNames: List<String> = listOf(
        "event_01_darts_thrown.png",
        "event_02_matches_completed.png",
        "event_03_180_scored.png",
        "event_04_bullseyes_hit.png",
        "event_05_checkouts_completed.png",
        "event_06_bounce_outs.png",
        "event_07_scorer_matches.png",
        "event_08_multiplayer_matches.png",
    )

    val localizedScreenshots: List<ScreenshotCopy> = listOf(
        ScreenshotCopy(
            locale = "en-US",
            slides = listOf(
                SlideCopy(
                    fileName = screenshotFileNames[0],
                    badge = "3D GYRO • ONE-HANDED",
                    headline = "Aim. Pull. Pour.",
                    subtitle = "3D motion aiming, auto-calibration & Beenness pint gauge",
                    highlights = listOf("Zero Gimbal Lock", "×1.90 Focus Zoom", "Touch Fallback"),
                ),
                SlideCopy(
                    fileName = screenshotFileNames[1],
                    badge = "REAL-BOARD SCORER",
                    headline = "Pinpoint ×3.8 Loupe",
                    subtitle = "Tap or hold to score real darts with OLED battery eco mode",
                    highlights = listOf("Unlimited Undo", "X01 Checkouts", "90s Eco Dimming"),
                ),
                SlideCopy(
                    fileName = screenshotFileNames[2],
                    badge = "8 VARIANTS + CUSTOM",
                    headline = "Every Pub Classic",
                    subtitle = "X01, Cricket, Shanghai, Killer, Bob's 27 & 4 Irish Pub AI Bots",
                    highlights = listOf("Custom Rules Editor", "1-Tap Favorites", "4 AI Regulars"),
                ),
                SlideCopy(
                    fileName = screenshotFileNames[3],
                    badge = "OFFLINE NEARBY P2P",
                    headline = "Local Pub Table",
                    subtitle = "Play together with zero internet — 4-digit brass PIN & Spectator",
                    highlights = listOf("Pass & Play (2–8)", "Pass the Chalk", "Coaster Reactions"),
                ),
                SlideCopy(
                    fileName = screenshotFileNames[4],
                    badge = "GOOGLE PLAY GAMES v2",
                    headline = "Stats & 25 Trophies",
                    subtitle = "Board impact Heatmap, 1,000 XP, 6 Leaderboards & Cloud Saves",
                    highlights = listOf("Virtual vs Scorer", "Mastery Ranks", "100% Ad-Free"),
                ),
            ),
        ),
        ScreenshotCopy(
            locale = "fr-FR",
            slides = listOf(
                SlideCopy(
                    fileName = screenshotFileNames[0],
                    badge = "GYRO 3D • À UNE MAIN",
                    headline = "Visez. Tirez. Servez.",
                    subtitle = "Visée capteurs 3D, auto-calibration & pinte tulipe Beenness",
                    highlights = listOf("Zéro Gimbal Lock", "Zoom Focus ×1.90", "Mode Tactile"),
                ),
                SlideCopy(
                    fileName = screenshotFileNames[1],
                    badge = "MODE COMPTEUR RÉEL",
                    headline = "Loupe Précision ×3.8",
                    subtitle = "Tapez ou maintenez sur cible réelle • Mode Éco Batterie OLED",
                    highlights = listOf("Undo Illimité", "Checkouts X01", "Dimming 90 s"),
                ),
                SlideCopy(
                    fileName = screenshotFileNames[2],
                    badge = "8 VARIANTES + CUSTOM",
                    headline = "Tous les Classiques",
                    subtitle = "X01, Cricket, Shanghai, Killer, Bob's 27 & 4 Bots du Pub",
                    highlights = listOf("Éditeur Custom", "Favoris 1-Tap", "4 Bots IA Pub"),
                ),
                SlideCopy(
                    fileName = screenshotFileNames[3],
                    badge = "NEARBY HORS-LIGNE",
                    headline = "Table de Pub Locale",
                    subtitle = "Multijoueur sans Internet • PIN laiton 4 chiffres & Spectateur",
                    highlights = listOf("Pass & Play (2–8)", "Passage de Craie", "Sous-bocks Pub"),
                ),
                SlideCopy(
                    fileName = screenshotFileNames[4],
                    badge = "GOOGLE PLAY JEUX v2",
                    headline = "Stats & 25 Succès",
                    subtitle = "Heatmap d'impacts, 1 000 XP, 6 Classements & Sauvegarde Cloud",
                    highlights = listOf("Virtuel / Compteur", "Rangs Locaux", "100 % Sans Pub"),
                ),
            ),
        ),
        ScreenshotCopy(
            locale = "de-DE",
            slides = listOf(
                SlideCopy(
                    fileName = screenshotFileNames[0],
                    badge = "3D-GYRO • EINHÄNDIG",
                    headline = "Zielen. Ziehen. Wurf.",
                    subtitle = "3D-Sensor-Zielen, Auto-Kalibrierung & Beenness-Pint-Anzeige",
                    highlights = listOf("Kein Gimbal Lock", "×1.90 Fokus-Zoom", "Touch-Modus"),
                ),
                SlideCopy(
                    fileName = screenshotFileNames[1],
                    badge = "ECHTER DART-SCORER",
                    headline = "Präzisionslupe ×3.8",
                    subtitle = "Tippen oder halten für echte Scheiben • OLED-Sparmodus",
                    highlights = listOf("Endlos-Undo", "X01-Checkouts", "90s Eco-Dimming"),
                ),
                SlideCopy(
                    fileName = screenshotFileNames[2],
                    badge = "8 VARIANTEN + CUSTOM",
                    headline = "Alle Pub-Klassiker",
                    subtitle = "X01, Cricket, Shanghai, Killer, Bob's 27 & 4 Pub-KI-Bots",
                    highlights = listOf("Regel-Editor", "1-Tap Favoriten", "4 KI-Gegner"),
                ),
                SlideCopy(
                    fileName = screenshotFileNames[3],
                    badge = "OFFLINE NEARBY P2P",
                    headline = "Lokaler Pub-Tisch",
                    subtitle = "Spielen ohne Internet • 4-stelliger Messing-PIN & Zuschauer",
                    highlights = listOf("Pass & Play (2–8)", "Kreide weitergeben", "Bierdeckel-Calls"),
                ),
                SlideCopy(
                    fileName = screenshotFileNames[4],
                    badge = "GOOGLE PLAY SPIELE v2",
                    headline = "Stats & 25 Erfolge",
                    subtitle = "Treffer-Heatmap, 1.000 XP, 6 Bestenlisten & Cloud-Save",
                    highlights = listOf("Virtuell / Scorer", "Meisterränge", "100 % Werbefrei"),
                ),
            ),
        ),
        ScreenshotCopy(
            locale = "es-ES",
            slides = listOf(
                SlideCopy(
                    fileName = screenshotFileNames[0],
                    badge = "GIRO 3D • UNA MANO",
                    headline = "Apunta. Tira. Sirve.",
                    subtitle = "Mira con sensores 3D, autocalibración y pinta Beenness",
                    highlights = listOf("Sin Bloqueo 3D", "Zoom ×1.90", "Modo Táctil"),
                ),
                SlideCopy(
                    fileName = screenshotFileNames[1],
                    badge = "MARCADOR DIANA REAL",
                    headline = "Lupa Precisión ×3.8",
                    subtitle = "Toca o mantén en diana real • Modo ahorro OLED",
                    highlights = listOf("Undo Ilimitado", "Cierres X01", "Ahorro 90 s"),
                ),
                SlideCopy(
                    fileName = screenshotFileNames[2],
                    badge = "8 VARIANTES + CUSTOM",
                    headline = "Todos los Clásicos",
                    subtitle = "X01, Cricket, Shanghai, Killer, Bob's 27 y 4 Bots de Pub",
                    highlights = listOf("Editor Reglas", "Favoritos 1-Toque", "4 Bots IA Pub"),
                ),
                SlideCopy(
                    fileName = screenshotFileNames[3],
                    badge = "NEARBY SIN INTERNET",
                    headline = "Mesa de Pub Local",
                    subtitle = "Multijugador sin conexión • PIN latón 4 dígitos y Espectador",
                    highlights = listOf("Pass & Play (2–8)", "Pasar la Tiza", "Posavasos Pub"),
                ),
                SlideCopy(
                    fileName = screenshotFileNames[4],
                    badge = "GOOGLE PLAY JUEGOS v2",
                    headline = "Stats y 25 Logros",
                    subtitle = "Mapa de calor, 1.000 XP, 6 Clasificaciones y Nube",
                    highlights = listOf("Virtual / Marcador", "Rangos Locales", "100 % Sin Anuncios"),
                ),
            ),
        ),
        ScreenshotCopy(
            locale = "pt-PT",
            slides = listOf(
                SlideCopy(
                    fileName = screenshotFileNames[0],
                    badge = "GIRO 3D • UMA MÃO",
                    headline = "Aponte. Puxe. Sirva.",
                    subtitle = "Mira por sensores 3D, autocalibração e pinta Beenness",
                    highlights = listOf("Sem Bloqueio 3D", "Zoom ×1.90", "Modo Tátil"),
                ),
                SlideCopy(
                    fileName = screenshotFileNames[1],
                    badge = "MARCADOR ALVO REAL",
                    headline = "Lupa Precisão ×3.8",
                    subtitle = "Toque ou segure no alvo real • Poupança OLED",
                    highlights = listOf("Undo Ilimitado", "Checkouts X01", "Poupança 90 s"),
                ),
                SlideCopy(
                    fileName = screenshotFileNames[2],
                    badge = "8 VARIANTES + CUSTOM",
                    headline = "Todos os Clássicos",
                    subtitle = "X01, Cricket, Shanghai, Killer, Bob's 27 e 4 Bots do Pub",
                    highlights = listOf("Editor Regras", "Favoritos 1-Toque", "4 Bots IA Pub"),
                ),
                SlideCopy(
                    fileName = screenshotFileNames[3],
                    badge = "NEARBY OFFLINE",
                    headline = "Mesa de Pub Local",
                    subtitle = "Multijogador sem Internet • PIN latão 4 dígitos e Espectador",
                    highlights = listOf("Pass & Play (2–8)", "Passar o Giz", "Reações Pub"),
                ),
                SlideCopy(
                    fileName = screenshotFileNames[4],
                    badge = "GOOGLE PLAY JOGOS v2",
                    headline = "Stats e 25 Conquistas",
                    subtitle = "Mapa de calor, 1.000 XP, 6 Tabelas e Gravação Cloud",
                    highlights = listOf("Virtual / Marcador", "Patentes Locais", "100 % Sem Anúncios"),
                ),
            ),
        ),
    )

    fun generateAll(assetsDir: File, forceRegenIcons: Boolean = false) {
        assetsDir.mkdirs()

        // 1. Préservation des artworks HD existants (ou fallback Java2D si manquant / forcé)
        val iconFile = File(assetsDir, "play_store_icon_512x512.png")
        if (forceRegenIcons || !iconFile.exists()) {
            writePng(renderFallbackIcon(), iconFile)
        }
        val featureFile = File(assetsDir, "play_store_feature_graphic_1024x500.png")
        if (forceRegenIcons || !featureFile.exists()) {
            writePng(renderFallbackFeatureGraphic(loadImageOrNull(iconFile)), featureFile)
        }

        val achDir = File(assetsDir, "achievements_icons").apply { mkdirs() }
        PlayConsoleZipPackager.entries.forEach { entry ->
            val target = File(achDir, entry.iconFileName)
            if (forceRegenIcons || !target.exists()) {
                writePng(renderFallbackMedallion(entry.id.displayOrder.toString(), "${entry.id.xpPoints} XP"), target)
            }
        }

        val lbEventsRoot = File(assetsDir, "green-bee-darts-leaderboards-events-assets")
        val lbDir = File(lbEventsRoot, "leaderboards_icons").apply { mkdirs() }
        leaderboardIconFileNames.forEachIndexed { idx, name ->
            val target = File(lbDir, name)
            if (forceRegenIcons || !target.exists()) {
                writePng(renderFallbackMedallion("LB${idx + 1}", "RANK"), target)
            }
        }
        val evDir = File(lbEventsRoot, "events_icons").apply { mkdirs() }
        eventIconFileNames.forEachIndexed { idx, name ->
            val target = File(evDir, name)
            if (forceRegenIcons || !target.exists()) {
                writePng(renderFallbackMedallion("EV${idx + 1}", "EVENT"), target)
            }
        }

        // Chargement des artworks HD pour les intégrer dans les screenshots marketing
        val appIcon = loadImageOrNull(iconFile)
        val showcaseMedallions = listOf(
            "achievement_05_maximum_180.png",
            "achievement_09_big_fish_170.png",
            "achievement_10_nine_darter.png",
            "achievement_21_beenness_legend.png",
            "achievement_20_chalk_keeper.png",
            "achievement_14_white_horse.png",
        ).mapNotNull { loadImageOrNull(File(achDir, it)) }

        // 2. Génération des 5 screenshots marketing 1080×1920 × 5 langues + planche de revue
        val screenshotsRoot = File(assetsDir, "screenshots").apply { mkdirs() }
        localizedScreenshots.forEach { localeSet ->
            val localeDir = File(screenshotsRoot, localeSet.locale).apply { mkdirs() }
            val renderedSlides = mutableListOf<BufferedImage>()
            localeSet.slides.forEachIndexed { slideIndex, copy ->
                val img = renderMarketingScreenshot(
                    slideIndex = slideIndex,
                    copy = copy,
                    appIcon = appIcon,
                    showcaseMedallions = showcaseMedallions,
                )
                writePng(img, File(localeDir, copy.fileName))
                renderedSlides += img
            }
            val overview = renderOverviewSheet(localeSet.locale, renderedSlides)
            writePng(overview, File(screenshotsRoot, "screenshots_overview_${localeSet.locale}.png"))
        }
    }

    private fun renderMarketingScreenshot(
        slideIndex: Int,
        copy: SlideCopy,
        appIcon: BufferedImage?,
        showcaseMedallions: List<BufferedImage>,
    ): BufferedImage {
        val img = BufferedImage(SCREENSHOT_WIDTH, SCREENSHOT_HEIGHT, BufferedImage.TYPE_INT_ARGB)
        val g = img.createGraphics()
        enableHighQuality(g)

        // Fond boiserie Pub Irlandais + vignette lumineuse émeraude/laiton
        drawPubWoodBackground(g, SCREENSHOT_WIDTH, SCREENSHOT_HEIGHT)
        drawBrassCornerOrnaments(g, SCREENSHOT_WIDTH, SCREENSHOT_HEIGHT)

        // Pilule badge en haut
        drawBadgePill(g, copy.badge, SCREENSHOT_WIDTH / 2, 108)

        // Titre & sous-titre marketing
        g.font = Font(Font.SERIF, Font.BOLD, 80)
        drawCenteredTextWithShadow(g, copy.headline, SCREENSHOT_WIDTH / 2, 224, brassBright, Color(0, 0, 0, 175))

        g.font = Font(Font.SANS_SERIF, Font.PLAIN, 33)
        drawCenteredWrappedText(g, copy.subtitle, SCREENSHOT_WIDTH / 2, 286, 940, 42, creamFoam)

        // Cadre téléphone Android laiton/ébène centré
        val phoneX = 140
        val phoneY = 390
        val phoneW = 800
        val phoneH = 1360
        drawPhoneBezel(g, phoneX, phoneY, phoneW, phoneH)

        // Zone écran interne du téléphone (clippée)
        val screenX = phoneX + 22
        val screenY = phoneY + 22
        val screenW = phoneW - 44
        val screenH = phoneH - 44
        val oldClip = g.clip
        g.clip = RoundRectangle2D.Double(screenX.toDouble(), screenY.toDouble(), screenW.toDouble(), screenH.toDouble(), 52.0, 52.0)

        when (slideIndex) {
            0 -> drawSlideVirtualOneHand(g, screenX, screenY, screenW, screenH)
            1 -> drawSlideScorerMagnifier(g, screenX, screenY, screenW, screenH)
            2 -> drawSlideVariantsAndCustom(g, screenX, screenY, screenW, screenH, appIcon)
            3 -> drawSlideNearbyMultiplayer(g, screenX, screenY, screenW, screenH)
            else -> drawSlideStatsAndPlayGames(g, screenX, screenY, screenW, screenH, showcaseMedallions)
        }
        g.clip = oldClip

        // Pilules de fonctionnalités en bas sous le téléphone
        drawFooterHighlights(g, copy.highlights, SCREENSHOT_WIDTH / 2, 1838)

        g.dispose()
        return img
    }

    private fun drawSlideVirtualOneHand(g: Graphics2D, sx: Int, sy: Int, sw: Int, sh: Int) {
        // Fond écran sombre OLED Pub
        g.paint = GradientPaint(sx.toFloat(), sy.toFloat(), bgWoodDark, sx.toFloat(), (sy + sh).toFloat(), Color(0x16, 0x10, 0x0C))
        g.fillRect(sx, sy, sw, sh)

        // Ardoise de score X01 compacte
        drawChalkHeader(
            g = g,
            x = sx + 28,
            y = sy + 52,
            w = sw - 56,
            h = 150,
            modeLabel = "501 DOUBLE OUT • LEG 1/3",
            scoreMain = "141",
            subInfo = "3DA 88.5  •  CO: T20 • T19 • D12",
            darts = listOf("T20", "T20", "•"),
        )

        // Cible WDF/PDC haute précision avec fléchettes 2.5D + mire double-contraste zoomée
        val boardCx = sx + sw / 2.0
        val boardCy = sy + 500.0
        val boardR = 250.0
        drawDartboard(g, boardCx, boardCy, boardR)

        // 2 fléchettes 2.5D plantées en T20
        val t20Angle = -PI / 2.0
        val t20R = boardR * (DartboardGeometry.TRIPLE_INNER_RADIUS + DartboardGeometry.TRIPLE_OUTER_RADIUS) * 0.5
        drawDart25D(g, boardCx + cos(t20Angle - 0.04) * t20R, boardCy + sin(t20Angle - 0.04) * t20R, 1.0)
        drawDart25D(g, boardCx + cos(t20Angle + 0.03) * (t20R + 6), boardCy + sin(t20Angle + 0.03) * (t20R + 6), 1.0)

        // Mire double-contraste (halo zoom ×1.90)
        val aimX = boardCx + 2.0
        val aimY = boardCy - t20R + 4.0
        g.color = Color(0xF5, 0xD7, 0x84, 70)
        g.fill(Ellipse2D.Double(aimX - 42, aimY - 42, 84.0, 84.0))
        g.color = Color(0, 0, 0, 200)
        g.stroke = BasicStroke(5.5f)
        g.draw(Ellipse2D.Double(aimX - 24, aimY - 24, 48.0, 48.0))
        g.color = brassBright
        g.stroke = BasicStroke(2.6f)
        g.draw(Ellipse2D.Double(aimX - 24, aimY - 24, 48.0, 48.0))
        g.drawLine((aimX - 34).toInt(), aimY.toInt(), (aimX - 10).toInt(), aimY.toInt())
        g.drawLine((aimX + 10).toInt(), aimY.toInt(), (aimX + 34).toInt(), aimY.toInt())
        g.drawLine(aimX.toInt(), (aimY - 34).toInt(), aimX.toInt(), (aimY - 10).toInt())
        g.drawLine(aimX.toInt(), (aimY + 10).toInt(), aimX.toInt(), (aimY + 34).toInt())

        // Plaque laiton inférieure + Pinte tulipe Beenness pleine à ras bord + rail de tir 1 main
        val panelY = sy + 810
        val panelH = sh - 840
        drawBrassPlaque(g, sx + 28, panelY, sw - 56, panelH)

        // Verre tulipe Beenness 3D à gauche-centre
        drawBeennessTulipPint(g, sx + 165, panelY + 55, 190, 340, fillRatio = 1.0)

        // Rail de tir gradué + palet sculpté à droite (ergonomie pouce droit)
        val railX = sx + sw - 185
        val railY = panelY + 60
        val railW = 92
        val railH = 330
        g.color = Color(0x0E, 0x16, 0x12)
        g.fill(RoundRectangle2D.Double(railX.toDouble(), railY.toDouble(), railW.toDouble(), railH.toDouble(), 46.0, 46.0))
        g.color = brassGold
        g.stroke = BasicStroke(3f)
        g.draw(RoundRectangle2D.Double(railX.toDouble(), railY.toDouble(), railW.toDouble(), railH.toDouble(), 46.0, 46.0))

        // Zone verte sweet-spot au bas du rail
        g.color = Color(0x1A, 0x6B, 0x3C, 160)
        g.fill(RoundRectangle2D.Double((railX + 8).toDouble(), (railY + railH - 122).toDouble(), (railW - 16).toDouble(), 76.0, 24.0, 24.0))

        // Palet sculpté laiton/émeraude en position optimale
        val puckCx = railX + railW / 2.0
        val puckCy = railY + railH - 84.0
        g.paint = RadialGradientPaint(Point2D.Double(puckCx - 10, puckCy - 10), 46f, floatArrayOf(0f, 0.7f, 1f), arrayOf(brassBright, brassGold, brassDark))
        g.fill(Ellipse2D.Double(puckCx - 38, puckCy - 38, 76.0, 76.0))
        g.color = emeraldDeep
        g.fill(Ellipse2D.Double(puckCx - 24, puckCy - 24, 48.0, 48.0))
        g.color = creamFoam
        g.stroke = BasicStroke(3f)
        g.draw(Ellipse2D.Double(puckCx - 24, puckCy - 24, 48.0, 48.0))

        // Étiquette « SWEET SPOT • 100% »
        g.font = Font(Font.SANS_SERIF, Font.BOLD, 22)
        drawCenteredText(g, "BEENNESS • SWEET SPOT", sx + sw / 2, panelY + panelH - 36, brassBright)
    }

    private fun drawSlideScorerMagnifier(g: Graphics2D, sx: Int, sy: Int, sw: Int, sh: Int) {
        g.paint = GradientPaint(sx.toFloat(), sy.toFloat(), bgWoodDark, sx.toFloat(), (sy + sh).toFloat(), Color(0x10, 0x17, 0x13))
        g.fillRect(sx, sy, sw, sh)

        // Ardoise dual-joueur Mode Compteur
        drawChalkHeader(
            g = g,
            x = sx + 28,
            y = sy + 52,
            w = sw - 56,
            h = 150,
            modeLabel = "SCORER • 501 DOUBLE OUT",
            scoreMain = "170",
            subInfo = "Crock: 170 (T20 • T20 • DBULL)   |   Seamus: 212",
            darts = listOf("T20", "T20", "?"),
        )

        // Grande cible interactive
        val boardCx = sx + sw / 2.0
        val boardCy = sy + 640.0
        val boardR = 300.0
        drawDartboard(g, boardCx, boardCy, boardR)

        // Point touché (Double Bull / T20) + Loupe optique ×3.8 décalée au-dessus
        val touchX = boardCx
        val touchY = boardCy - boardR * 0.605
        val loupeCx = boardCx + 130.0
        val loupeCy = sy + 365.0
        val loupeR = 128.0

        // Ligne de visée entre le doigt et la loupe
        g.color = Color(0xF5, 0xD7, 0x84, 140)
        g.stroke = BasicStroke(3f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND, 1f, floatArrayOf(8f, 8f), 0f)
        g.drawLine(touchX.toInt(), touchY.toInt(), loupeCx.toInt(), (loupeCy + loupeR).toInt())

        // Contenu zoomé ×3.8 dans la lentille
        val savedClip = g.clip
        g.clip = Ellipse2D.Double(loupeCx - loupeR, loupeCy - loupeR, loupeR * 2, loupeR * 2)
        g.color = dartBlack
        g.fillRect((loupeCx - loupeR).toInt(), (loupeCy - loupeR).toInt(), (loupeR * 2).toInt(), (loupeR * 2).toInt())
        // Représentation zoomée du Triple 20 rouge avec fils métalliques
        g.color = dartRed
        g.fillRect((loupeCx - 140).toInt(), (loupeCy - 36).toInt(), 280, 72)
        g.color = Color(0xF5, 0xD7, 0x84, 90)
        g.fillRect((loupeCx - 140).toInt(), (loupeCy - 36).toInt(), 280, 72)
        g.color = wireSilver
        g.stroke = BasicStroke(4f)
        g.drawLine((loupeCx - 140).toInt(), (loupeCy - 36).toInt(), (loupeCx + 140).toInt(), (loupeCy - 36).toInt())
        g.drawLine((loupeCx - 140).toInt(), (loupeCy + 36).toInt(), (loupeCx + 140).toInt(), (loupeCy + 36).toInt())
        // Réticule optique centré
        g.color = Color.WHITE
        g.stroke = BasicStroke(3f)
        g.drawLine((loupeCx - 28).toInt(), loupeCy.toInt(), (loupeCx + 28).toInt(), loupeCy.toInt())
        g.drawLine(loupeCx.toInt(), (loupeCy - 28).toInt(), loupeCx.toInt(), (loupeCy + 28).toInt())
        g.clip = savedClip

        // Couronne laiton de la loupe + pilule `T20 • 60 pts`
        g.color = brassGold
        g.stroke = BasicStroke(10f)
        g.draw(Ellipse2D.Double(loupeCx - loupeR, loupeCy - loupeR, loupeR * 2, loupeR * 2))
        g.color = emeraldDeep
        g.fill(RoundRectangle2D.Double(loupeCx - 102, loupeCy - loupeR - 26, 204.0, 48.0, 24.0, 24.0))
        g.color = brassBright
        g.stroke = BasicStroke(3f)
        g.draw(RoundRectangle2D.Double(loupeCx - 102, loupeCy - loupeR - 26, 204.0, 48.0, 24.0, 24.0))
        g.font = Font(Font.SANS_SERIF, Font.BOLD, 24)
        drawCenteredText(g, "T20 • 60 PTS", loupeCx.toInt(), (loupeCy - loupeR + 6).toInt(), creamFoam)

        // Barre de raccourcis Mode Compteur en bas
        val barY = sy + 1015
        val buttons = listOf("MISS", "BULL 25", "DBULL 50", "UNDO")
        val btnW = (sw - 92) / 4
        buttons.forEachIndexed { idx, label ->
            val bx = sx + 28 + idx * (btnW + 12)
            g.color = if (idx == 3) brassDark else chalkSlate
            g.fill(RoundRectangle2D.Double(bx.toDouble(), barY.toDouble(), btnW.toDouble(), 92.0, 22.0, 22.0))
            g.color = brassGold
            g.stroke = BasicStroke(2.5f)
            g.draw(RoundRectangle2D.Double(bx.toDouble(), barY.toDouble(), btnW.toDouble(), 92.0, 22.0, 22.0))
            g.font = Font(Font.SANS_SERIF, Font.BOLD, 24)
            drawCenteredText(g, label, bx + btnW / 2, barY + 55, creamFoam)
        }

        // Bannière OLED Battery Eco
        g.color = Color(0x0E, 0x42, 0x26, 200)
        g.fill(RoundRectangle2D.Double((sx + 60).toDouble(), (sy + 1155).toDouble(), (sw - 120).toDouble(), 78.0, 22.0, 22.0))
        g.color = brassGold
        g.stroke = BasicStroke(2f)
        g.draw(RoundRectangle2D.Double((sx + 60).toDouble(), (sy + 1155).toDouble(), (sw - 120).toDouble(), 78.0, 22.0, 22.0))
        g.font = Font(Font.SANS_SERIF, Font.BOLD, 23)
        drawCenteredText(g, "OLED ECO MODE • KEEP SCREEN ON", sx + sw / 2, sy + 1202, brassBright)
    }

    private fun drawSlideVariantsAndCustom(g: Graphics2D, sx: Int, sy: Int, sw: Int, sh: Int, appIcon: BufferedImage?) {
        g.paint = GradientPaint(sx.toFloat(), sy.toFloat(), bgWoodWarm, sx.toFloat(), (sy + sh).toFloat(), bgWoodDark)
        g.fillRect(sx, sy, sw, sh)

        // Blason réel Green Bee Darts en tête
        if (appIcon != null) {
            val iconW = 190
            val ix = sx + (sw - iconW) / 2
            val iy = sy + 46
            val oldClip = g.clip
            g.clip = RoundRectangle2D.Double(ix.toDouble(), iy.toDouble(), iconW.toDouble(), iconW.toDouble(), 38.0, 38.0)
            g.drawImage(appIcon, ix, iy, iconW, iconW, null)
            g.clip = oldClip
            g.color = brassGold
            g.stroke = BasicStroke(4f)
            g.draw(RoundRectangle2D.Double(ix.toDouble(), iy.toDouble(), iconW.toDouble(), iconW.toDouble(), 38.0, 38.0))
        }

        // Grille des 8 variantes officielles (2×4)
        val variants = listOf(
            "X01" to "301 • 501 • 701 • Double Out",
            "CRICKET" to "Standard • Cut-Throat • Random",
            "AROUND CLOCK" to "1 → 20 • Double/Triple Skips",
            "SHANGHAI" to "Instant Shanghai Win",
            "KILLER" to "Lives • Personal Number",
            "HALVE-IT" to "Targets • 50% Penalty",
            "BOB'S 27" to "Doubles Training & Survival",
            "HIGH SCORE" to "7 Visits • Pure Scoring",
        )
        val startY = sy + 272
        val cardW = (sw - 80) / 2
        val cardH = 148
        variants.forEachIndexed { idx, (name, desc) ->
            val col = idx % 2
            val row = idx / 2
            val cx = sx + 28 + col * (cardW + 24)
            val cy = startY + row * (cardH + 20)
            g.color = if (idx == 0) emeraldDeep else chalkSlate
            g.fill(RoundRectangle2D.Double(cx.toDouble(), cy.toDouble(), cardW.toDouble(), cardH.toDouble(), 24.0, 24.0))
            g.color = if (idx == 0) brassBright else brassGold
            g.stroke = BasicStroke(if (idx == 0) 3.5f else 2f)
            g.draw(RoundRectangle2D.Double(cx.toDouble(), cy.toDouble(), cardW.toDouble(), cardH.toDouble(), 24.0, 24.0))

            g.font = Font(Font.SERIF, Font.BOLD, 28)
            g.color = brassBright
            g.drawString(name, cx + 22, cy + 56)
            g.font = Font(Font.SANS_SERIF, Font.PLAIN, 20)
            g.color = creamFoam
            g.drawString(desc, cx + 22, cy + 102)
        }

        // Bandeau Éditeur Custom + Favoris 1-Tap + 4 Bots Pub
        val botY = startY + 4 * (cardH + 20) + 18
        drawBrassPlaque(g, sx + 28, botY, sw - 56, 270)
        g.font = Font(Font.SERIF, Font.BOLD, 30)
        drawCenteredText(g, "CUSTOM RULES & PUB AI BOTS", sx + sw / 2, botY + 56, brassBright)

        val bots = listOf("Paddy" to "Easy", "Murphy" to "Normal", "Seamus" to "Hard", "MacNamara" to "Legend")
        val pillW = (sw - 124) / 4
        bots.forEachIndexed { i, (bot, diff) ->
            val px = sx + 48 + i * (pillW + 10)
            val py = botY + 95
            g.color = chalkSlate
            g.fill(RoundRectangle2D.Double(px.toDouble(), py.toDouble(), pillW.toDouble(), 118.0, 20.0, 20.0))
            g.color = brassGold
            g.stroke = BasicStroke(2f)
            g.draw(RoundRectangle2D.Double(px.toDouble(), py.toDouble(), pillW.toDouble(), 118.0, 20.0, 20.0))
            g.font = Font(Font.SANS_SERIF, Font.BOLD, 22)
            drawCenteredText(g, bot, px + pillW / 2, py + 52, brassBright)
            g.font = Font(Font.SANS_SERIF, Font.PLAIN, 19)
            drawCenteredText(g, diff, px + pillW / 2, py + 90, creamFoam)
        }
    }

    private fun drawSlideNearbyMultiplayer(g: Graphics2D, sx: Int, sy: Int, sw: Int, sh: Int) {
        g.paint = GradientPaint(sx.toFloat(), sy.toFloat(), bgWoodDark, sx.toFloat(), (sy + sh).toFloat(), bgWoodMid)
        g.fillRect(sx, sy, sw, sh)

        // En-tête Table de Pub Locale + PIN Laiton géant 4 chiffres
        drawBrassPlaque(g, sx + 28, sy + 56, sw - 56, 300)
        g.font = Font(Font.SANS_SERIF, Font.BOLD, 24)
        drawCenteredText(g, "LOCAL PUB TABLE • P2P OFFLINE", sx + sw / 2, sy + 110, creamFoam)
        g.font = Font(Font.SERIF, Font.BOLD, 46)
        drawCenteredText(g, "TABLE CLOVER", sx + sw / 2, sy + 178, brassBright)

        // 4 cases PIN laiton `4 8 2 1`
        val pinDigits = listOf("4", "8", "2", "1")
        val boxW = 104
        val gap = 22
        val totalW = pinDigits.size * boxW + (pinDigits.size - 1) * gap
        val pinStartX = sx + (sw - totalW) / 2
        pinDigits.forEachIndexed { idx, digit ->
            val dx = pinStartX + idx * (boxW + gap)
            val dy = sy + 210
            g.color = chalkSlate
            g.fill(RoundRectangle2D.Double(dx.toDouble(), dy.toDouble(), boxW.toDouble(), 114.0, 22.0, 22.0))
            g.color = brassBright
            g.stroke = BasicStroke(3.5f)
            g.draw(RoundRectangle2D.Double(dx.toDouble(), dy.toDouble(), boxW.toDouble(), 114.0, 22.0, 22.0))
            g.font = Font(Font.SERIF, Font.BOLD, 64)
            drawCenteredText(g, digit, dx + boxW / 2, dy + 80, brassBright)
        }

        // Roster des joueurs connectés (Hôte + Client + Tableau Spectateur)
        val roster = listOf(
            Triple("Antoine (Host)", "Active Player • Chalk", emeraldDeep),
            Triple("Liam (Pixel 9)", "Connected • Remote Player", chalkSlate),
            Triple("Pub Tablet", "Spectator Scoreboard • OLED", Color(0x2A, 0x20, 0x12)),
        )
        roster.forEachIndexed { idx, (name, role, fill) ->
            val ry = sy + 402 + idx * 144
            g.color = fill
            g.fill(RoundRectangle2D.Double((sx + 28).toDouble(), ry.toDouble(), (sw - 56).toDouble(), 120.0, 24.0, 24.0))
            g.color = brassGold
            g.stroke = BasicStroke(2.5f)
            g.draw(RoundRectangle2D.Double((sx + 28).toDouble(), ry.toDouble(), (sw - 56).toDouble(), 120.0, 24.0, 24.0))
            g.font = Font(Font.SERIF, Font.BOLD, 32)
            g.color = brassBright
            g.drawString(name, sx + 60, ry + 54)
            g.font = Font(Font.SANS_SERIF, Font.PLAIN, 23)
            g.color = creamFoam
            g.drawString(role, sx + 60, ry + 94)
        }

        // Section Réactions Sous-bocks Pub + Pass the Chalk
        val reactY = sy + 860
        g.font = Font(Font.SERIF, Font.BOLD, 28)
        drawCenteredText(g, "PUB COASTER REACTIONS", sx + sw / 2, reactY, brassBright)
        val coasters = listOf("SLAINTE!", "NICE!", "180!")
        val cR = 82
        coasters.forEachIndexed { idx, label ->
            val cx = sx + 145 + idx * 232
            val cy = reactY + 120
            g.color = emeraldDeep
            g.fill(Ellipse2D.Double((cx - cR).toDouble(), (cy - cR).toDouble(), (cR * 2).toDouble(), (cR * 2).toDouble()))
            g.color = brassGold
            g.stroke = BasicStroke(5f)
            g.draw(Ellipse2D.Double((cx - cR).toDouble(), (cy - cR).toDouble(), (cR * 2).toDouble(), (cR * 2).toDouble()))
            g.font = Font(Font.SERIF, Font.BOLD, 26)
            drawCenteredText(g, label, cx, cy + 10, creamFoam)
        }

        // Bouton Pass the Chalk
        g.color = emeraldBright
        g.fill(RoundRectangle2D.Double((sx + 60).toDouble(), (sy + 1140).toDouble(), (sw - 120).toDouble(), 96.0, 28.0, 28.0))
        g.color = brassBright
        g.stroke = BasicStroke(3f)
        g.draw(RoundRectangle2D.Double((sx + 60).toDouble(), (sy + 1140).toDouble(), (sw - 120).toDouble(), 96.0, 28.0, 28.0))
        g.font = Font(Font.SERIF, Font.BOLD, 30)
        drawCenteredText(g, "PASS THE CHALK • 1-TAP", sx + sw / 2, sy + 1198, creamFoam)
    }

    private fun drawSlideStatsAndPlayGames(
        g: Graphics2D,
        sx: Int,
        sy: Int,
        sw: Int,
        sh: Int,
        medallions: List<BufferedImage>,
    ) {
        g.paint = GradientPaint(sx.toFloat(), sy.toFloat(), bgWoodDark, sx.toFloat(), (sy + sh).toFloat(), bgWoodMid)
        g.fillRect(sx, sy, sw, sh)

        // 3 cartes KPI Stats en haut
        val kpis = listOf("84.2" to "3-DART AVG", "170" to "HIGHEST CO", "1 000" to "PLAY XP")
        val kw = (sw - 80) / 3
        kpis.forEachIndexed { idx, (value, label) ->
            val kx = sx + 28 + idx * (kw + 12)
            val ky = sy + 56
            g.color = chalkSlate
            g.fill(RoundRectangle2D.Double(kx.toDouble(), ky.toDouble(), kw.toDouble(), 138.0, 24.0, 24.0))
            g.color = brassGold
            g.stroke = BasicStroke(2.5f)
            g.draw(RoundRectangle2D.Double(kx.toDouble(), ky.toDouble(), kw.toDouble(), 138.0, 24.0, 24.0))
            g.font = Font(Font.SERIF, Font.BOLD, 46)
            drawCenteredText(g, value, kx + kw / 2, ky + 72, brassBright)
            g.font = Font(Font.SANS_SERIF, Font.BOLD, 20)
            drawCenteredText(g, label, kx + kw / 2, ky + 114, creamFoam)
        }

        // Cible avec Heatmap d'impacts lumineuse
        val hmCx = sx + sw / 2.0
        val hmCy = sy + 445.0
        val hmR = 205.0
        drawDartboard(g, hmCx, hmCy, hmR)
        // Halo thermique sur T20 et Double Bull
        val t20Y = hmCy - hmR * 0.605
        drawHeatBlob(g, hmCx, t20Y, 58f)
        drawHeatBlob(g, hmCx, hmCy, 42f)
        drawHeatBlob(g, hmCx - 35, hmCy + hmR * 0.56, 36f)

        // Vitrine des vrais médaillons HD Play Jeux (2×3)
        val gridY = sy + 695
        drawBrassPlaque(g, sx + 28, gridY, sw - 56, 560)
        g.font = Font(Font.SERIF, Font.BOLD, 30)
        drawCenteredText(g, "25 ACHIEVEMENTS • 6 LEADERBOARDS", sx + sw / 2, gridY + 54, brassBright)

        val cellSize = 185
        val gapX = 34
        val gapY = 26
        val startX = sx + (sw - (cellSize * 3 + gapX * 2)) / 2
        val startY = gridY + 86
        medallions.take(6).forEachIndexed { idx, med ->
            val col = idx % 3
            val row = idx / 3
            val mx = startX + col * (cellSize + gapX)
            val my = startY + row * (cellSize + gapY)
            val savedClip = g.clip
            g.clip = RoundRectangle2D.Double(mx.toDouble(), my.toDouble(), cellSize.toDouble(), cellSize.toDouble(), 24.0, 24.0)
            g.drawImage(med, mx, my, cellSize, cellSize, null)
            g.clip = savedClip
            g.color = brassGold
            g.stroke = BasicStroke(3f)
            g.draw(RoundRectangle2D.Double(mx.toDouble(), my.toDouble(), cellSize.toDouble(), cellSize.toDouble(), 24.0, 24.0))
        }
        g.font = Font(Font.SANS_SERIF, Font.BOLD, 22)
        drawCenteredText(g, "CLOUD SNAPSHOTS SYNC • ZERO FIREBASE", sx + sw / 2, gridY + 530, creamFoam)
    }

    private fun renderOverviewSheet(locale: String, slides: List<BufferedImage>): BufferedImage {
        val thumbW = 500
        val thumbH = 888
        val pad = 40
        val headerH = 110
        val w = pad * 2 + slides.size * thumbW + (slides.size - 1) * 30
        val h = headerH + thumbH + pad + 20
        val sheet = BufferedImage(w, h, BufferedImage.TYPE_INT_ARGB)
        val g = sheet.createGraphics()
        enableHighQuality(g)

        g.color = bgWoodDark
        g.fillRect(0, 0, w, h)
        g.font = Font(Font.SERIF, Font.BOLD, 44)
        drawCenteredText(g, "GREEN BEE DARTS v${PlayStoreCopyCatalog.VERSION_NAME} — SCREENSHOTS ($locale)", w / 2, 70, brassBright)

        slides.forEachIndexed { idx, slide ->
            val x = pad + idx * (thumbW + 30)
            val y = headerH
            g.drawImage(slide, x, y, thumbW, thumbH, null)
            g.color = brassGold
            g.stroke = BasicStroke(3f)
            g.drawRect(x, y, thumbW, thumbH)
        }
        g.dispose()
        return sheet
    }

    // --- Composants de dessin réutilisables ---

    private fun drawDartboard(g: Graphics2D, cx: Double, cy: Double, outerR: Double) {
        // Bague noire extérieure avec numéros
        g.color = dartBlack
        g.fill(Ellipse2D.Double(cx - outerR * 1.18, cy - outerR * 1.18, outerR * 2.36, outerR * 2.36))
        g.color = brassGold
        g.stroke = BasicStroke(4f)
        g.draw(Ellipse2D.Double(cx - outerR * 1.18, cy - outerR * 1.18, outerR * 2.36, outerR * 2.36))

        val order = DartboardGeometry.SECTOR_ORDER
        val stepDeg = 360.0 / 20.0
        for (i in 0 until 20) {
            val startDeg = 90.0 - i * stepDeg - stepDeg / 2.0
            val isEven = i % 2 == 0
            val singleColor = if (isEven) dartBlack else dartCream
            val ringColor = if (isEven) dartRed else dartGreen

            // Double ring
            fillAnnularSector(g, cx, cy, outerR * DartboardGeometry.DOUBLE_INNER_RADIUS, outerR, startDeg, stepDeg, ringColor)
            // Outer single
            fillAnnularSector(g, cx, cy, outerR * DartboardGeometry.TRIPLE_OUTER_RADIUS, outerR * DartboardGeometry.DOUBLE_INNER_RADIUS, startDeg, stepDeg, singleColor)
            // Triple ring
            fillAnnularSector(g, cx, cy, outerR * DartboardGeometry.TRIPLE_INNER_RADIUS, outerR * DartboardGeometry.TRIPLE_OUTER_RADIUS, startDeg, stepDeg, ringColor)
            // Inner single
            fillAnnularSector(g, cx, cy, outerR * DartboardGeometry.SINGLE_BULL_RADIUS, outerR * DartboardGeometry.TRIPLE_INNER_RADIUS, startDeg, stepDeg, singleColor)

            // Fil radial
            val rad = Math.toRadians(90.0 - i * stepDeg - stepDeg / 2.0)
            g.color = wireSilver
            g.stroke = BasicStroke(1.6f)
            g.drawLine(
                (cx + cos(rad) * outerR * DartboardGeometry.SINGLE_BULL_RADIUS).toInt(),
                (cy - sin(rad) * outerR * DartboardGeometry.SINGLE_BULL_RADIUS).toInt(),
                (cx + cos(rad) * outerR).toInt(),
                (cy - sin(rad) * outerR).toInt(),
            )

            // Numéro de secteur sur la bague
            val numRad = Math.toRadians(90.0 - i * stepDeg)
            val nx = cx + cos(numRad) * outerR * 1.09
            val ny = cy - sin(numRad) * outerR * 1.09
            g.font = Font(Font.SANS_SERIF, Font.BOLD, (outerR * 0.105).toInt().coerceAtLeast(14))
            drawCenteredText(g, order[i].toString(), nx.toInt(), (ny + outerR * 0.035).toInt(), creamFoam)
        }

        // Cercles métalliques
        g.color = wireSilver
        g.stroke = BasicStroke(1.8f)
        listOf(
            DartboardGeometry.DOUBLE_INNER_RADIUS,
            DartboardGeometry.DOUBLE_OUTER_RADIUS,
            DartboardGeometry.TRIPLE_INNER_RADIUS,
            DartboardGeometry.TRIPLE_OUTER_RADIUS,
        ).forEach { norm ->
            val r = outerR * norm
            g.draw(Ellipse2D.Double(cx - r, cy - r, r * 2, r * 2))
        }

        // Outer Bull & Double Bull
        val obR = outerR * DartboardGeometry.SINGLE_BULL_RADIUS
        val ibR = outerR * DartboardGeometry.DOUBLE_BULL_RADIUS
        g.color = dartGreen
        g.fill(Ellipse2D.Double(cx - obR, cy - obR, obR * 2, obR * 2))
        g.color = dartRed
        g.fill(Ellipse2D.Double(cx - ibR, cy - ibR, ibR * 2, ibR * 2))
        g.color = wireSilver
        g.draw(Ellipse2D.Double(cx - obR, cy - obR, obR * 2, obR * 2))
        g.draw(Ellipse2D.Double(cx - ibR, cy - ibR, ibR * 2, ibR * 2))
    }

    private fun fillAnnularSector(
        g: Graphics2D,
        cx: Double,
        cy: Double,
        rInner: Double,
        rOuter: Double,
        startDeg: Double,
        extentDeg: Double,
        color: Color,
    ) {
        val path = GeneralPath()
        val outerArc = Arc2D.Double(cx - rOuter, cy - rOuter, rOuter * 2, rOuter * 2, startDeg, extentDeg, Arc2D.OPEN)
        val innerArc = Arc2D.Double(cx - rInner, cy - rInner, rInner * 2, rInner * 2, startDeg + extentDeg, -extentDeg, Arc2D.OPEN)
        path.append(outerArc, false)
        path.append(innerArc, true)
        path.closePath()
        g.color = color
        g.fill(path)
    }

    private fun drawDart25D(g: Graphics2D, tipX: Double, tipY: Double, scale: Double) {
        // Ombre portée
        g.color = Color(0, 0, 0, 120)
        g.stroke = BasicStroke((5 * scale).toFloat(), BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND)
        g.drawLine(tipX.toInt(), tipY.toInt(), (tipX + 42 * scale).toInt(), (tipY + 26 * scale).toInt())

        // Fût laiton + empennage cruciforme vert/or
        val tailX = tipX + 58 * scale
        val tailY = tipY - 56 * scale
        g.color = brassBright
        g.stroke = BasicStroke((7 * scale).toFloat(), BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND)
        g.drawLine(tipX.toInt(), tipY.toInt(), (tipX + 34 * scale).toInt(), (tipY - 32 * scale).toInt())
        g.color = emeraldBright
        g.stroke = BasicStroke((12 * scale).toFloat(), BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND)
        g.drawLine((tipX + 36 * scale).toInt(), (tipY - 34 * scale).toInt(), tailX.toInt(), tailY.toInt())
        g.color = brassGold
        g.stroke = BasicStroke((3 * scale).toFloat())
        g.drawLine((tipX + 36 * scale).toInt(), (tipY - 34 * scale).toInt(), tailX.toInt(), tailY.toInt())
    }

    private fun drawBeennessTulipPint(g: Graphics2D, x: Int, y: Int, w: Int, h: Int, fillRatio: Double) {
        val glass = GeneralPath().apply {
            moveTo((x + w * 0.10), y.toDouble())
            curveTo((x + w * 0.02), (y + h * 0.35), (x + w * 0.24), (y + h * 0.65), (x + w * 0.20), (y + h).toDouble())
            lineTo((x + w * 0.80), (y + h).toDouble())
            curveTo((x + w * 0.76), (y + h * 0.65), (x + w * 0.98), (y + h * 0.35), (x + w * 0.90), y.toDouble())
            closePath()
        }
        val oldClip = g.clip
        g.clip = glass

        // Liquide stout rubis/ébène
        val fillTop = y + h * (1.0 - fillRatio)
        g.paint = GradientPaint(x.toFloat(), fillTop.toFloat(), stoutDark, (x + w).toFloat(), (y + h).toFloat(), stoutRuby)
        g.fillRect(x, fillTop.toInt(), w, (h - (fillTop - y)).toInt() + 2)

        // Col de mousse crème Beenness
        val foamH = (h * 0.16).toInt()
        g.paint = GradientPaint(x.toFloat(), fillTop.toFloat(), creamFoam, x.toFloat(), (fillTop + foamH).toFloat(), Color(0xD8, 0xC6, 0x9C))
        g.fillRect(x, fillTop.toInt(), w, foamH)

        // Sérigraphie dorée BEENNESS
        g.font = Font(Font.SERIF, Font.BOLD, 24)
        drawCenteredText(g, "BEENNESS", x + w / 2, y + (h * 0.56).toInt(), brassBright)

        // Reflet verrier courbé
        g.color = Color(255, 255, 255, 55)
        g.fillRect(x + (w * 0.16).toInt(), y + 10, (w * 0.09).toInt(), h - 24)
        g.clip = oldClip

        // Contour cristal du verre
        g.color = Color(0xE8, 0xDF, 0xC8, 175)
        g.stroke = BasicStroke(3.5f)
        g.draw(glass)
    }

    private fun drawHeatBlob(g: Graphics2D, cx: Double, cy: Double, radius: Float) {
        g.paint = RadialGradientPaint(
            Point2D.Double(cx, cy),
            radius,
            floatArrayOf(0f, 0.45f, 1f),
            arrayOf(Color(255, 230, 80, 210), Color(240, 80, 30, 150), Color(240, 80, 30, 0)),
        )
        g.fill(Ellipse2D.Double(cx - radius, cy - radius, (radius * 2).toDouble(), (radius * 2).toDouble()))
    }

    private fun drawChalkHeader(
        g: Graphics2D,
        x: Int,
        y: Int,
        w: Int,
        h: Int,
        modeLabel: String,
        scoreMain: String,
        subInfo: String,
        darts: List<String>,
    ) {
        g.color = chalkSlate
        g.fill(RoundRectangle2D.Double(x.toDouble(), y.toDouble(), w.toDouble(), h.toDouble(), 24.0, 24.0))
        g.color = brassGold
        g.stroke = BasicStroke(3f)
        g.draw(RoundRectangle2D.Double(x.toDouble(), y.toDouble(), w.toDouble(), h.toDouble(), 24.0, 24.0))

        g.font = Font(Font.SANS_SERIF, Font.BOLD, 20)
        g.color = brassBright
        g.drawString(modeLabel, x + 26, y + 38)

        g.font = Font(Font.SERIF, Font.BOLD, 68)
        g.color = creamFoam
        g.drawString(scoreMain, x + 26, y + 108)

        g.font = Font(Font.SANS_SERIF, Font.PLAIN, 19)
        g.color = Color(0xC9, 0xD2, 0xC4)
        g.drawString(subInfo, x + 26, y + 136)

        // 3 pastilles de volée à droite
        darts.forEachIndexed { idx, d ->
            val dx = x + w - 260 + idx * 80
            val dy = y + 48
            g.color = emeraldDeep
            g.fill(RoundRectangle2D.Double(dx.toDouble(), dy.toDouble(), 68.0, 48.0, 14.0, 14.0))
            g.color = brassGold
            g.stroke = BasicStroke(2f)
            g.draw(RoundRectangle2D.Double(dx.toDouble(), dy.toDouble(), 68.0, 48.0, 14.0, 14.0))
            g.font = Font(Font.SANS_SERIF, Font.BOLD, 21)
            drawCenteredText(g, d, dx + 34, dy + 32, creamFoam)
        }
    }

    private fun drawPubWoodBackground(g: Graphics2D, w: Int, h: Int) {
        g.paint = LinearGradientPaint(
            0f, 0f, 0f, h.toFloat(),
            floatArrayOf(0f, 0.45f, 1f),
            arrayOf(Color(0x0E, 0x26, 0x18), bgWoodMid, bgWoodDark),
        )
        g.fillRect(0, 0, w, h)

        // Lueur émeraude douce en haut
        g.paint = RadialGradientPaint(
            Point2D.Double(w / 2.0, h * 0.18),
            (w * 0.72).toFloat(),
            floatArrayOf(0f, 1f),
            arrayOf(Color(0x1E, 0x7A, 0x45, 72), Color(0, 0, 0, 0)),
        )
        g.fillRect(0, 0, w, h)
    }

    private fun drawBrassCornerOrnaments(g: Graphics2D, w: Int, h: Int) {
        g.color = Color(0xD8, 0xAE, 0x52, 130)
        g.stroke = BasicStroke(3f)
        g.draw(RoundRectangle2D.Double(28.0, 28.0, (w - 56).toDouble(), (h - 56).toDouble(), 34.0, 34.0))
    }

    private fun drawBrassPlaque(g: Graphics2D, x: Int, y: Int, w: Int, h: Int) {
        g.paint = GradientPaint(x.toFloat(), y.toFloat(), Color(0x1B, 0x29, 0x20), x.toFloat(), (y + h).toFloat(), Color(0x10, 0x17, 0x13))
        g.fill(RoundRectangle2D.Double(x.toDouble(), y.toDouble(), w.toDouble(), h.toDouble(), 28.0, 28.0))
        g.color = brassGold
        g.stroke = BasicStroke(3.5f)
        g.draw(RoundRectangle2D.Double(x.toDouble(), y.toDouble(), w.toDouble(), h.toDouble(), 28.0, 28.0))
    }

    private fun drawPhoneBezel(g: Graphics2D, x: Int, y: Int, w: Int, h: Int) {
        // Ombre portée du téléphone
        g.color = Color(0, 0, 0, 140)
        g.fill(RoundRectangle2D.Double((x + 12).toDouble(), (y + 18).toDouble(), w.toDouble(), h.toDouble(), 72.0, 72.0))
        // Coque sombre + liseré laiton
        g.color = Color(0x14, 0x16, 0x15)
        g.fill(RoundRectangle2D.Double(x.toDouble(), y.toDouble(), w.toDouble(), h.toDouble(), 70.0, 70.0))
        g.color = brassGold
        g.stroke = BasicStroke(6f)
        g.draw(RoundRectangle2D.Double(x.toDouble(), y.toDouble(), w.toDouble(), h.toDouble(), 70.0, 70.0))
    }

    private fun drawBadgePill(g: Graphics2D, text: String, centerX: Int, centerY: Int) {
        g.font = Font(Font.SANS_SERIF, Font.BOLD, 26)
        val fm = g.fontMetrics
        val tw = fm.stringWidth(text)
        val pw = tw + 64
        val ph = 54
        g.color = emeraldDeep
        g.fill(RoundRectangle2D.Double((centerX - pw / 2).toDouble(), (centerY - ph / 2).toDouble(), pw.toDouble(), ph.toDouble(), 27.0, 27.0))
        g.color = brassGold
        g.stroke = BasicStroke(2.5f)
        g.draw(RoundRectangle2D.Double((centerX - pw / 2).toDouble(), (centerY - ph / 2).toDouble(), pw.toDouble(), ph.toDouble(), 27.0, 27.0))
        drawCenteredText(g, text, centerX, centerY + 9, brassBright)
    }

    private fun drawFooterHighlights(g: Graphics2D, highlights: List<String>, centerX: Int, centerY: Int) {
        val pillW = 304
        val gap = 22
        val totalW = highlights.size * pillW + (highlights.size - 1) * gap
        val startX = centerX - totalW / 2
        highlights.forEachIndexed { idx, label ->
            val px = startX + idx * (pillW + gap)
            g.color = chalkSlate
            g.fill(RoundRectangle2D.Double(px.toDouble(), (centerY - 30).toDouble(), pillW.toDouble(), 60.0, 30.0, 30.0))
            g.color = brassGold
            g.stroke = BasicStroke(2.5f)
            g.draw(RoundRectangle2D.Double(px.toDouble(), (centerY - 30).toDouble(), pillW.toDouble(), 60.0, 30.0, 30.0))
            g.font = Font(Font.SANS_SERIF, Font.BOLD, 24)
            drawCenteredText(g, label, px + pillW / 2, centerY + 9, creamFoam)
        }
    }

    // --- Fallbacks vectoriels Java2D (utilisés uniquement si un PNG HD manque ou forceRegenIcons=true) ---

    private fun renderFallbackIcon(): BufferedImage {
        val img = BufferedImage(ICON_SIZE, ICON_SIZE, BufferedImage.TYPE_INT_ARGB)
        val g = img.createGraphics()
        enableHighQuality(g)
        g.color = emeraldDeep
        g.fillRect(0, 0, ICON_SIZE, ICON_SIZE)
        drawDartboard(g, ICON_SIZE / 2.0, ICON_SIZE / 2.0, 175.0)
        g.color = brassGold
        g.stroke = BasicStroke(14f)
        g.draw(Ellipse2D.Double(24.0, 24.0, (ICON_SIZE - 48).toDouble(), (ICON_SIZE - 48).toDouble()))
        g.font = Font(Font.SERIF, Font.BOLD, 56)
        drawCenteredTextWithShadow(g, "GREEN BEE", ICON_SIZE / 2, 108, brassBright, Color.BLACK)
        drawCenteredTextWithShadow(g, "DARTS", ICON_SIZE / 2, 444, brassBright, Color.BLACK)
        g.dispose()
        return img
    }

    private fun renderFallbackFeatureGraphic(icon: BufferedImage?): BufferedImage {
        val img = BufferedImage(FEATURE_WIDTH, FEATURE_HEIGHT, BufferedImage.TYPE_INT_ARGB)
        val g = img.createGraphics()
        enableHighQuality(g)
        drawPubWoodBackground(g, FEATURE_WIDTH, FEATURE_HEIGHT)
        drawDartboard(g, 250.0, 250.0, 170.0)
        if (icon != null) {
            g.drawImage(icon, 860, 340, 120, 120, null)
        }
        g.font = Font(Font.SERIF, Font.BOLD, 76)
        drawCenteredTextWithShadow(g, "GREEN BEE DARTS", 690, 235, brassBright, Color.BLACK)
        g.font = Font(Font.SANS_SERIF, Font.BOLD, 28)
        drawCenteredText(g, "IRISH PUB DARTS & REAL-BOARD SCORER", 690, 295, creamFoam)
        g.dispose()
        return img
    }

    private fun renderFallbackMedallion(code: String, subtitle: String): BufferedImage {
        val img = BufferedImage(ICON_SIZE, ICON_SIZE, BufferedImage.TYPE_INT_ARGB)
        val g = img.createGraphics()
        enableHighQuality(g)
        g.color = emeraldDeep
        g.fillRect(0, 0, ICON_SIZE, ICON_SIZE)
        g.color = brassGold
        g.stroke = BasicStroke(14f)
        g.draw(Ellipse2D.Double(32.0, 32.0, (ICON_SIZE - 64).toDouble(), (ICON_SIZE - 64).toDouble()))
        g.font = Font(Font.SERIF, Font.BOLD, 110)
        drawCenteredText(g, code, ICON_SIZE / 2, 275, brassBright)
        g.font = Font(Font.SANS_SERIF, Font.BOLD, 42)
        drawCenteredText(g, subtitle, ICON_SIZE / 2, 360, creamFoam)
        g.dispose()
        return img
    }

    private fun enableHighQuality(g: Graphics2D) {
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON)
        g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON)
        g.setRenderingHint(RenderingHints.KEY_RENDERING, RenderingHints.VALUE_RENDER_QUALITY)
        g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BICUBIC)
    }

    private fun drawCenteredText(g: Graphics2D, text: String, cx: Int, baselineY: Int, color: Color) {
        val fm = g.fontMetrics
        g.color = color
        g.drawString(text, cx - fm.stringWidth(text) / 2, baselineY)
    }

    private fun drawCenteredTextWithShadow(g: Graphics2D, text: String, cx: Int, baselineY: Int, color: Color, shadow: Color) {
        val fm = g.fontMetrics
        val x = cx - fm.stringWidth(text) / 2
        g.color = shadow
        g.drawString(text, x + 3, baselineY + 4)
        g.color = color
        g.drawString(text, x, baselineY)
    }

    private fun drawCenteredWrappedText(
        g: Graphics2D,
        text: String,
        cx: Int,
        startY: Int,
        maxWidth: Int,
        lineHeight: Int,
        color: Color,
    ) {
        val fm = g.fontMetrics
        val words = text.split(" ")
        val lines = mutableListOf<String>()
        var current = StringBuilder()
        for (word in words) {
            val candidate = if (current.isEmpty()) word else "$current $word"
            if (fm.stringWidth(candidate) <= maxWidth) {
                current = StringBuilder(candidate)
            } else {
                lines += current.toString()
                current = StringBuilder(word)
            }
        }
        if (current.isNotEmpty()) lines += current.toString()
        lines.forEachIndexed { idx, line ->
            drawCenteredText(g, line, cx, startY + idx * lineHeight, color)
        }
    }

    private fun loadImageOrNull(file: File): BufferedImage? =
        if (file.exists()) runCatching { ImageIO.read(file) }.getOrNull() else null

    private fun writePng(image: BufferedImage, target: File) {
        target.parentFile?.mkdirs()
        ImageIO.write(image, "PNG", target)
    }
}
