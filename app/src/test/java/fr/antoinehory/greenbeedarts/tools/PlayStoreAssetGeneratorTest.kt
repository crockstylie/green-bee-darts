package fr.antoinehory.greenbeedarts.tools

import fr.antoinehory.greenbeedarts.domain.achievement.AchievementId
import fr.antoinehory.greenbeedarts.domain.achievement.LeaderboardId
import fr.antoinehory.greenbeedarts.domain.achievement.PlayEventId
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File
import java.util.zip.ZipFile
import javax.imageio.ImageIO

/**
 * Suite JVM d'audit et de génération à la volée des assets Play Store & Play Console (ADR-013).
 *
 * - Exécutée en mode génération complète via `./gradlew :app:generatePlayStoreAssets`
 *   (`-Dgreenbee.writeAssets=true`).
 * - Exécutée en mode audit rapide lors de `./gradlew :app:testDebugUnitTest`.
 */
class PlayStoreAssetGeneratorTest {

    private val projectRoot: File by lazy {
        val configured = System.getProperty("greenbee.projectRoot")?.let(::File)
        val userDir = System.getProperty("user.dir") ?: "."
        when {
            configured != null && File(configured, "settings.gradle.kts").exists() -> configured
            File(userDir, "settings.gradle.kts").exists() -> File(userDir)
            else -> File(userDir).parentFile
        }
    }

    private val assetsDir: File get() = File(projectRoot, "docs/play_store_assets")
    private val shouldWriteAssets: Boolean get() = System.getProperty("greenbee.writeAssets").equals("true", ignoreCase = true)
    private val forceRegenIcons: Boolean get() = System.getProperty("greenbee.forceRegenIcons").equals("true", ignoreCase = true)

    @Test
    fun generateAllPlayStoreAndPlayConsoleAssetsWhenRequested() {
        val screenshotsMarker = File(assetsDir, "screenshots/en-US/${PlayStoreGraphicsRenderer.screenshotFileNames.first()}")
        val metadataMarker = File(assetsDir, "metadata/en-US/full_description.txt")
        if (shouldWriteAssets || !screenshotsMarker.exists() || !metadataMarker.exists()) {
            PlayStoreCopyCatalog.writeMetadataFiles(assetsDir)
            PlayStoreCopyCatalog.writePlayStoreMarkdown(projectRoot)
            ReleaseNotesCatalog.writeReleaseNotesFile(assetsDir)
            PlayStoreGraphicsRenderer.generateAll(assetsDir, forceRegenIcons = forceRegenIcons)
            PlayConsoleZipPackager.packageAll(assetsDir)
        }
        assertTrue("PLAY_STORE.md doit exister", File(projectRoot, "PLAY_STORE.md").exists())
        assertTrue("RELEASE_NOTES_PLAY_CONSOLE.txt doit exister", File(assetsDir, "RELEASE_NOTES_PLAY_CONSOLE.txt").exists())
        assertTrue("Les screenshots doivent être générés", screenshotsMarker.exists())
        assertTrue("Les fichiers metadata/<locale> doivent être générés", metadataMarker.exists())
    }

    @Test
    fun playStoreCopyRespectsAllGooglePlayQuotas() {
        assertEquals(5, PlayStoreCopyCatalog.listings.size)
        val expectedLocales = listOf("en-US", "fr-FR", "de-DE", "es-ES", "pt-PT")
        assertEquals(expectedLocales, PlayStoreCopyCatalog.listings.map { it.locale })

        PlayStoreCopyCatalog.listings.forEach { listing ->
            assertTrue("${listing.locale}: titre vide", listing.title.isNotBlank())
            assertTrue(
                "${listing.locale}: titre > ${PlayStoreCopyCatalog.MAX_TITLE_LENGTH} (${listing.title.length})",
                listing.title.length <= PlayStoreCopyCatalog.MAX_TITLE_LENGTH,
            )
            assertTrue("${listing.locale}: short vide", listing.shortDescription.isNotBlank())
            assertTrue(
                "${listing.locale}: short > ${PlayStoreCopyCatalog.MAX_SHORT_DESCRIPTION_LENGTH} (${listing.shortDescription.length})",
                listing.shortDescription.length <= PlayStoreCopyCatalog.MAX_SHORT_DESCRIPTION_LENGTH,
            )
            assertTrue("${listing.locale}: full vide", listing.fullDescription.isNotBlank())
            assertTrue(
                "${listing.locale}: full > ${PlayStoreCopyCatalog.MAX_FULL_DESCRIPTION_LENGTH} (${listing.fullDescription.length})",
                listing.fullDescription.length <= PlayStoreCopyCatalog.MAX_FULL_DESCRIPTION_LENGTH,
            )
        }
    }

    @Test
    fun releaseNotesCover15LocalesAndRespect500CharLimit() {
        val expectedLocales = listOf(
            "en-US", "en-GB", "en-AU", "en-CA", "en-IN", "en-SG", "en-ZA",
            "fr-FR", "fr-CA", "de-DE", "es-ES", "es-419", "es-US", "pt-PT", "pt-BR",
        )
        assertTrue("Au moins 15 locales attendues", ReleaseNotesCatalog.notesByLocale.size >= 15)
        expectedLocales.forEach { locale ->
            val note = ReleaseNotesCatalog.notesByLocale[locale]
            assertNotNull("Locale Release Notes manquante : $locale", note)
            assertTrue(
                "Release note $locale dépasse ${ReleaseNotesCatalog.MAX_RELEASE_NOTE_LENGTH} car. (${note!!.length})",
                note.length <= ReleaseNotesCatalog.MAX_RELEASE_NOTE_LENGTH,
            )
        }
        val xml = ReleaseNotesCatalog.renderXml()
        expectedLocales.forEach { locale ->
            assertTrue("Balise ouvrante <$locale> manquante", xml.contains("<$locale>"))
            assertTrue("Balise fermante </$locale> manquante", xml.contains("</$locale>"))
        }
    }

    @Test
    fun playGamesAchievementsCsvAndZipsAreValid() {
        assertEquals(25, PlayConsoleZipPackager.entries.size)
        assertEquals(AchievementId.entries.toSet(), PlayConsoleZipPackager.entries.map { it.id }.toSet())
        assertEquals(1000, PlayConsoleZipPackager.entries.sumOf { it.id.xpPoints })

        val locales = listOf("en-US", "fr-FR", "de-DE", "es-ES", "pt-PT")
        PlayConsoleZipPackager.entries.forEach { entry ->
            locales.forEach { locale ->
                val copy = entry.copies[locale]
                assertNotNull("${entry.id} manque $locale", copy)
                assertFalse("Virgule interdite dans le nom (${entry.id}/$locale)", copy!!.name.contains(","))
                assertFalse("Virgule interdite dans la description (${entry.id}/$locale)", copy.description.contains(","))
                assertTrue(
                    "Nom trop long (${entry.id}/$locale): ${copy.name.length}",
                    copy.name.length <= PlayConsoleZipPackager.MAX_ACHIEVEMENT_NAME_LENGTH,
                )
                assertTrue(
                    "Description trop longue (${entry.id}/$locale): ${copy.description.length}",
                    copy.description.length <= PlayConsoleZipPackager.MAX_ACHIEVEMENT_DESC_LENGTH,
                )
            }
        }

        // Vérification des 6 archives ZIP générées
        val zipDir = File(assetsDir, "play_console_zips")
        PlayConsoleZipPackager.zipProfiles.forEach { profile ->
            val zipFile = File(zipDir, profile.fileName)
            assertTrue("Archive ZIP manquante : ${zipFile.name}", zipFile.exists())
            ZipFile(zipFile).use { zf ->
                assertNotNull("${profile.fileName}: AchievementsMetadata.csv manquant", zf.getEntry("AchievementsMetadata.csv"))
                assertNotNull("${profile.fileName}: AchievementsIconsMappings.csv manquant", zf.getEntry("AchievementsIconsMappings.csv"))
                if (profile.additionalLocales.isNotEmpty()) {
                    assertNotNull("${profile.fileName}: AchievementsLocalizations.csv manquant", zf.getEntry("AchievementsLocalizations.csv"))
                }
                val metadataLines = zf.getInputStream(zf.getEntry("AchievementsMetadata.csv"))
                    .bufferedReader(Charsets.UTF_8).readLines().filter { it.isNotBlank() }
                assertEquals("${profile.fileName}: 25 lignes attendues", 25, metadataLines.size)
                PlayConsoleZipPackager.entries.forEach { entry ->
                    assertNotNull("${profile.fileName}: icône ${entry.iconFileName} manquante", zf.getEntry(entry.iconFileName))
                }
            }
        }
    }

    @Test
    fun gamesIdsXmlMatchesKotlinCatalogsAndRespectsAdr011() {
        val resDir = File(projectRoot, "app/src/main/res")
        val gamesIdsFile = File(resDir, "values/games-ids.xml")
        assertTrue("values/games-ids.xml doit exister", gamesIdsFile.exists())
        val xmlContent = gamesIdsFile.readText(Charsets.UTF_8)

        val stringRegex = Regex("""<string\s+name="([^"]+)"([^>]*)>([^<]+)</string>""")
        val entries = stringRegex.findAll(xmlContent).associate { m ->
            m.groupValues[1] to Pair(m.groupValues[2], m.groupValues[3].trim())
        }

        // Vérification pgs_app_id numérique réel
        val appId = entries["pgs_app_id"]?.second
        assertNotNull("pgs_app_id manquant", appId)
        assertTrue("pgs_app_id doit être numérique réel", appId!!.all(Char::isDigit) && appId.length >= 8)

        // Chaque entrée doit porter translatable="false" (ADR-011)
        entries.forEach { (key, pair) ->
            assertTrue("Clé $key sans translatable=\"false\" (ADR-011)", pair.first.contains("""translatable="false""""))
            assertFalse("Placeholder détecté sur $key", pair.second.contains("REPLACE_ME", ignoreCase = true))
        }

        // Cohérence croisée 25 succès, 6 classements, 8 événements
        AchievementId.entries.forEach { ach ->
            val xmlId = entries[ach.xmlKey]?.second
            assertEquals("ID Play Jeux divergent pour ${ach.xmlKey}", ach.fallbackPlayGamesId, xmlId)
            assertTrue("${ach.xmlKey} doit commencer par CgkI", xmlId!!.startsWith("CgkI"))
        }
        LeaderboardId.entries.forEach { lb ->
            val xmlId = entries[lb.xmlKey]?.second
            assertEquals("ID Play Jeux divergent pour ${lb.xmlKey}", lb.fallbackPlayGamesId, xmlId)
            assertTrue("${lb.xmlKey} doit commencer par CgkI", xmlId!!.startsWith("CgkI"))
        }
        PlayEventId.entries.forEach { ev ->
            val xmlId = entries[ev.xmlKey]?.second
            assertEquals("ID Play Jeux divergent pour ${ev.xmlKey}", ev.fallbackPlayGamesId, xmlId)
            assertTrue("${ev.xmlKey} doit commencer par CgkI", xmlId!!.startsWith("CgkI"))
        }

        // ADR-011 : aucune clé Play Jeux ni games-ids.xml dans les dossiers traduits
        listOf("values-fr", "values-en", "values-de", "values-es", "values-pt").forEach { dirName ->
            val dir = File(resDir, dirName)
            if (dir.exists()) {
                assertFalse("$dirName/games-ids.xml interdit (ADR-011)", File(dir, "games-ids.xml").exists())
                dir.listFiles { f -> f.extension == "xml" }?.forEach { xmlFile ->
                    val txt = xmlFile.readText(Charsets.UTF_8)
                    assertFalse("Clé pgs_app_id interdite dans $dirName/${xmlFile.name}", txt.contains("name=\"pgs_app_id\""))
                    assertFalse("Clé achievement_ interdite dans $dirName/${xmlFile.name}", txt.contains("name=\"achievement_first_pour\""))
                }
            }
        }
    }

    @Test
    fun generatedGraphicsHaveExactPlayStoreDimensions() {
        assertPngSize(File(assetsDir, "play_store_icon_512x512.png"), 512, 512)
        assertPngSize(File(assetsDir, "play_store_feature_graphic_1024x500.png"), 1024, 500)

        PlayConsoleZipPackager.entries.forEach { entry ->
            assertPngSize(File(assetsDir, "achievements_icons/${entry.iconFileName}"), 512, 512)
        }
        PlayStoreGraphicsRenderer.leaderboardIconFileNames.forEach { name ->
            assertPngSize(File(assetsDir, "green-bee-darts-leaderboards-events-assets/leaderboards_icons/$name"), 512, 512)
        }
        PlayStoreGraphicsRenderer.eventIconFileNames.forEach { name ->
            assertPngSize(File(assetsDir, "green-bee-darts-leaderboards-events-assets/events_icons/$name"), 512, 512)
        }

        PlayStoreGraphicsRenderer.localizedScreenshots.forEach { localeSet ->
            localeSet.slides.forEach { slide ->
                assertPngSize(
                    File(assetsDir, "screenshots/${localeSet.locale}/${slide.fileName}"),
                    PlayStoreGraphicsRenderer.SCREENSHOT_WIDTH,
                    PlayStoreGraphicsRenderer.SCREENSHOT_HEIGHT,
                )
            }
            val overview = File(assetsDir, "screenshots/screenshots_overview_${localeSet.locale}.png")
            assertTrue("Planche de revue manquante : ${overview.name}", overview.exists())
        }
    }

    private fun assertPngSize(file: File, expectedWidth: Int, expectedHeight: Int) {
        assertTrue("PNG manquant : ${file.path}", file.exists())
        val img = ImageIO.read(file)
        assertNotNull("PNG illisible : ${file.path}", img)
        assertEquals("Largeur incorrecte pour ${file.name}", expectedWidth, img.width)
        assertEquals("Hauteur incorrecte pour ${file.name}", expectedHeight, img.height)
    }
}
