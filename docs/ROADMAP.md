# ROADMAP.md — Suivi d'Avancement du Projet (6 Lots) — Green Bee Darts

> L'agent IA doit consulter ce fichier avant chaque session, proposer 3 à 5 suggestions avant d'entamer un nouveau Lot, et ne jamais démarrer le Lot `N+1` avant validation complète des tests du Lot `N`.

Légende : `[x]` Terminé | `[/]` En cours | `[ ]` À faire

---

## Lot 1 : Socle, Géométrie WDF/PDC, Moteur Pur (X01 + Cricket), Capteurs 1 Main, Canvas 2.5D & Mode Compteur
- [x] Initialisation du projet Android `fr.antoinehory.greenbeedarts` (`gradle/libs.versions.toml`, `app/build.gradle.kts`, `AndroidManifest.xml`, `GreenBeeApplication`, R8 global, `app/src/main/keepRules/rules.keep`)
- [x] Création des assets XML de démarrage (`ic_launcher_foreground.xml`, `ic_launcher_background.xml` thème abeille verte/cible, `themes.xml` Splash Screen Android 12+)
- [x] Architecture cosmétique prête pour le futur (`domain/cosmetics/CosmeticModels.kt`, `CosmeticCatalog.kt` avec set `GREEN_BEE_CLASSIC`)
- [x] Implémentation du cœur géométrique & physique pur Kotlin (`domain/board/`, `domain/physics/`) :
  - `DartboardGeometry` (dimensions exactes WDF/PDC, conversion coordonnées ↔ `DartSegment`)
  - `DartBallisticsEngine` (trajectoire 2.5D, gravité selon puissance, 4 niveaux de `DifficultyLevel`, rebonds sur fils `wireBounceEnabled` et collisions `dartCollisionEnabled` activables/désactivables)
- [x] Implémentation du moteur de règles pur Kotlin (`domain/rules/`) :
  - `DartRuleEngine` (architecture modulaire à handlers + pile `Undo` illimitée, partagé Jeu Virtuel & Mode Compteur)
  - `X01RuleHandler` (301/501/701/custom, Straight/Double/Master In & Out, Sets/Legs, Bust) + `CheckoutCalculator`
  - `CricketRuleHandler` (Standard, Cut-Throat, No-Score, Random Cricket)
- [x] Implémentation contrôle à 1 main (`data/sensors/AimSensorController.kt`) :
  - `Sensor.TYPE_GAME_ROTATION_VECTOR`, calibration relative, filtre passe-bas, verrouillage anti-recul (`60–80 ms`), fallback tactile automatique, arrêt strict hors visée
- [x] UI Pub V1 (`ui/game/`, `ui/components/`) :
  - `DartboardCanvas` (cible 2D haute précision mise en cache + fléchettes 2.5D + animation vol/bounce-out + **loupe de précision appui long ×2.5 cerclée laiton** en Mode Compteur)
  - `BeennessPowerSlider` (plaque laiton rivetée, glissement pouce vers le bas, jauge pinte *Beenness* + sweet spot, boutons `CALIBRER`/`UNDO`, mode Gaucher/Droitier)
  - `ChalkboardScoreHeader` (ardoise craie X01 + checkout / tableau colonnes Cricket avec `/`, `X`, `⊗`)
  - `HomeScreen`, `SetupScreen` V1 (Solo / Pass & Play, Virtuel / Compteur) et `GameScreen`
- [x] Tests unitaires JVM exhaustifs (`DartboardGeometryTest`, `DartBallisticsEngineTest`, `X01RuleHandlerTest`, `CricketRuleHandlerTest`, `CheckoutCalculatorTest`) — **25/25 verts**

---

## Lot 2 : Catalogue Complet des 8 Variantes, Éditeur Custom, Bots IA, Persistance Room & Statistiques
- [x] Implémentation des 6 autres handlers de règles (`domain/rules/handlers/`) + mode Custom :
  - `AroundTheClockRuleHandler` (ordres, bonus double/triple, filtres anneaux)
  - `ShanghaiRuleHandler` (victoire instantanée Shanghai)
  - `KillerRuleHandler` (numéro personnel, vies, suicide optionnel)
  - `HalveItRuleHandler` (séquence configurable, division par 2)
  - `Bobs27RuleHandler` (séquence doubles, mode élimination ou entraînement)
  - `HighScoreRuleHandler` (nombre de volées configurable)
  - **Éditeur Custom** complet dans `SetupScreen` (`CustomRuleHandler`) + sauvegarde en **Favoris nommés** (`RulesFavoriteEntity`) + raccourcis 1-tap / édition / duplication / suppression sur `HomeScreen`
- [x] Implémentation des Bots IA (`domain/ai/PubBotPolicy.kt`) :
  - 4 profils alignés sur `DifficultyLevel` avec personnalités pub (`Paddy`, `Murphy`, `Seamus`, `MacNamara`), choix stratégique sur les 9 modes, dispersion gaussienne réaliste et rythme réglable (`FAST` / `NORMAL` / `RELAXED`)
- [x] Création de la base Room (`data/local/AppDatabase.kt`) :
  - `SavedMatchEntity` & `MatchDao` (sauvegarde automatique en cours + reprise depuis l'accueil + historique volée par volée)
  - `PlayerStatsEntity` & `StatsDao` (séparation stricte stats Virtuel vs Mode Compteur, 3DA, First-9, checkout max, 180s, distribution segments pour Heatmap)
  - `RulesFavoriteEntity` & `RulesFavoriteDao`
- [x] Création de `UserPreferencesRepository` (DataStore) & `SettingsScreen` :
  - Sensibilité capteurs de confort, mode tactile pur, mode droitier/gaucher, halo cible recommandée, réalisme physique (fils/collisions), rythme bots, `keepScreenOn` + **Mode Éco Batterie** (dimming auto `90 s` Mode Compteur)
- [x] Création de `StatsScreen` :
  - Filtre **Virtuel / Compteur / Comparaison côte à côte**, réinitialisation sécurisée, graphiques Compose `Canvas` (évolution 3DA, répartition segments, **Heatmap d'impacts sur la cible**, historique dépliable des parties)
- [x] Bonus pré-Lot validés : personnalités de bots & rythme, halo émeraude/laiton de cible recommandée sur `DartboardCanvas`, comparaison côte à côte Virtuel vs Compteur + reset sécurisé, favoris rapides 1-tap / duplication / édition depuis `HomeScreen`
- [x] Tests unitaires JVM de toutes les variantes, de l'éditeur custom, de `PubBotPolicy` et de `MatchSerialization` (**42/42 verts**) + tests instrumentés Room sur `emulator-5554` (**4/4 verts**)

---

## Lot 3 : Direction Artistique Pub *Beenness*, Audio PCM, Haptique, Optimisation Batterie, Règles, `InfoScreen` & i18n (5 Langues)
- [x] Finition visuelle Pub Irlandais *Beenness* (`GreenBeeTheme`, inspirée du mood board officiel) :
  - **Typographie Pub OFL embarquée (`res/font/*.ttf`)** : *Cinzel* variable (`cinzel_variable.ttf`) + *Barlow Condensed* (`regular`/`semibold`/`bold`) — 100 % hors-ligne, léger, chiffres tabulaires `tnum`
  - **Matières procédurales en cache (`PubTextures.kt`, `ImageBitmap`)** : boiserie acajou/noyer texturée, ardoise craie poussiéreuse, grain sisal fin, laiton brossé micro-strié (0 allocation par frame, OLED sombre)
  - **Cabinet bois 2.5D & éclairage chaud** : cadre mouluré chanfreiné autour de la cible, ombre portée interne et cône lumineux chaud d’applique de pub
  - **Ornements & finitions laiton/verre** : doubles liserés laiton biseautés, vis fendues/rivets en relief (`drawBrassRivet`), reflets spéculaires & mousse animée de la pinte *Beenness* (bulles uniquement pendant la traction), **bague laiton biseautée + reflet verre courbé** sur la loupe ×2.5, fléchettes 2.5D sculptées (moletage fût, collerette métallique, ailettes dégradées)
  - **Marques Cricket craie iconiques** : progression `/` → `X` → `⊗` cerclé or laiton sur l’ardoise (hauteurs figées `24.dp`/`27.dp` préservées)
  - **Équilibre plein écran `HomeScreen`** : emblème `220.dp`, ligne `Règles`/`À propos`, barre sous-bocks (`8+ / 100% / ×2.5`) sans favoris
  - **Finition `SetupScreen`, `SettingsScreen` & accessibilité** : localisation complète des enums (`LocalizedLabels.kt`), nettoyage sémantique `VisitDartPips` (`clearAndSetSemantics`), transitions respectant « Réduire les animations »
  - **« Moment Pub »** (`PubMomentOverlay.kt`) : cachets craie/laiton (`180!`, `CHECKOUT!`, `SHANGHAI!`, `BULLSEYE!`, `ROBIN HOOD!`, `BOUNCE-OUT`, `SLÁINTE!`) + flash applique chaude + micro-secousse cabinet (`reduceAnimations` respecté, 0 FPS au repos)
- [x] Synthèse Audio PCM Kotlin pur (`data/audio/PubSoundEngine.kt`, `AudioTrack MODE_STATIC`) + Haptique calibrée (`data/audio/PubHaptics.kt`) :
  - Impact sisal, Bull, rebond métallique sur fil, collision *Robin Hood*, mousse/verre *Beenness*, cloche de pub, fanfares `180`/`Checkout`/`Shanghai`, tic sous-bock & undo + slider de volume + **Mode Pub silencieux (haptique seul)** + bouton **Tester** dans `SettingsScreen`
- [x] Audit & optimisation Batterie (`keepScreenOn`) :
  - 0 capteur actif hors visée, 0 FPS forcé au repos, dimming auto `90 s` Mode Compteur avec **premier tap anti-fausse-frappe** (`game_eco_wake_hint`) + bouton manuel bougie (`☾`)
- [x] Création de `RulesScreen` :
  - Codex dépliable des 8 variantes (+ Custom) + **calculateur multi-routes de Checkout X01** avec double préféré (`D20`, `D16`, `D12`, `D8`), pré-rempli automatiquement depuis `[?]` en pleine partie
- [x] Création de `InfoScreen` (aligné standard développeur Antoine Crock Hory) :
  - Liens `antoinehory.fr`, `contact@antoinehory.fr`, soutien PayPal (`paypal.me/kuroku`), notation 5 ⭐ Play Store (`fr.antoinehory.greenbeedarts`), catalogue `pub:Crock`, 6 icônes vectorielles XML réseaux sociaux, version dynamique via `PackageManager`, résumé confidentialité
- [x] Traduction complète en **5 langues** : `values/` (EN défaut), `values-fr/`, `values-de/`, `values-es/`, `values-pt/` + `res/xml/locales_config.xml` + `LocaleHelper` (API 33+ `LocaleManager` / API 29–32 `SharedPreferences` + `wrapContext`) + sélecteur `SYS | FR | EN | DE | ES | PT`
- [x] Vérification tests unitaires JVM (**45/45 verts** dont multi-routes `CheckoutCalculatorTest`) & build Release R8 complet (`:app:assembleRelease`)

---

## Lot 4 : Intégration Google Play Jeux v2 Complète (25 Succès, 6 Classements, 8 Événements, Snapshots Cloud)
- [x] Import du pack d'assets officiel des 25 succès :
  - `app/src/main/res/drawable-nodpi/achievement_01..25_*.webp` (25 médaillons `256×256`, ~18 Ko chacun pour `StatsScreen` & `AchievementToastBanner`)
  - `app/src/main/res/values/games-ids.xml` blindé (`translatable="false"`, vrais IDs exportés de la Play Console : `1071920272892`, 25 succès, 6 classements, 8 événements)
  - `docs/play_store_assets/achievements_icons/*.png` (`512×512`), `csv_default_EN_5langs/*.csv`, 6 archives `play_console_zips/*.zip`, `preview_contact_sheet_5x5.png` & `README_IMPORT_PLAY_CONSOLE.md`
- [x] Ajout de `com.google.android.gms:play-services-games-v2` (`22.1.0`) + `kotlinx-coroutines-play-services` (`1.11.0`) et initialisation `PlayGamesSdk.initialize()` dans `GreenBeeApplication` + `meta-data` `@string/pgs_app_id` dans `AndroidManifest.xml`
- [x] Création de `AchievementEntity` / `AchievementDao` / `PendingPlayEventEntity` / `PendingPlayEventDao` (Room v2 + `MIGRATION_1_2` explicite + flag `syncedWithPlayGames` pour file d'attente hors-ligne) + tombstones `isDeleted` sur `rules_favorites` + fallback Kotlin compile-time des IDs (`ADR-011`)
- [x] Implémentation du catalogue des **25 Succès (1 000 XP)** dans `domain/achievement/` (`AchievementDefinition.kt`, `LeaderboardId.kt`, `PlayEventId.kt`, `AchievementEvaluator.kt`) :
  - Standards, Incrémentiels et Secrets, garde stricte joueur humain + `EligibilityScope` (`VIRTUAL_ONLY`, `SCORER_ONLY`, `ANY_MODE`)
  - Compteurs à vie infinis (`lifetimeCount`) + rangs de maîtrise locaux (*Cuivre → Laiton → Argent → Or → Beenness Reserve*)
  - **Toast sous-bock `AchievementToastBanner`** (haut d'écran hors zone de tir, son de cloche / haptique calibrée, respect de `reduceAnimations` et du Mode Pub silencieux)
- [x] **Onglet dédié « Succès » (25 badges WebP)** dans `StatsScreen` :
  - Filtres `Tous / Débloqués / Secrets / En cours`, barre de progression incrémentielle (`1 000 fléchettes`, `10 parties Compteur`, `5 variantes`), badge *Mode Virtuel uniquement* et `lifetimeCount` infini même hors-ligne
- [x] Implémentation des **6 Classements (`LeaderboardsClient`)** et **8 Événements (`EventsClient`)** (soumission asynchrone filtrée mode virtuel humain)
- [x] **Mode « Hors-ligne gracieux » & file d'attente de sync** : persistance Room immédiate et rejouement automatique de `syncedWithPlayGames = false` et `pending_play_events` à la reconnexion Play Jeux
- [x] Implémentation de la **Sauvegarde Cloud (`SnapshotsClient`)** :
  - Sérialisation compacte `CloudSavePayload` (stats, 25 succès, favoris de règles avec tombstones, futur `unlockedCosmeticIds`)
  - Résolution de conflit déterministe `CloudSaveMerger` (max sur records/compteurs, min sur `fastest501Darts`, union horodatée sur favoris)
  - **Bloc diagnostic PGS v2** (`Connecté en tant que …` / `Hors ligne — Mode local`), bouton manuel **Synchroniser Cloud** + accès directs UI natives Play Jeux (Succès & Classements)
- [x] **Micro-polish accessibilité & reprise** : formatage Title Case du bandeau de reprise sur `HomeScreen` (ex. `501 Double Out` au lieu de `501 DOUBLE OUT`) et fusion sémantique `toggleable(role = Role.Switch)` dans `SettingsScreen` (suppression des nœuds `NAF`)
- [x] Traductions Lot 4 complètes dans les 5 langues (`en`, `fr`, `de`, `es`, `pt`), version `0.4.0` (`versionCode = 4`)
- [x] Tests unitaires JVM sur `AchievementEvaluatorTest` (dont anti-triche Mode Compteur & Bots) et `CloudSaveMergerTest` — **59/59 verts** + `:app:assembleDebug` & `:app:assembleRelease` (R8 global) verts

---

## Lot 5 : Multijoueur Local sans Internet (Google Nearby Connections `P2P_STAR`)
- [x] Ajout de `com.google.android.gms:play-services-nearby:19.3.0` dans `libs.versions.toml` (compatible Kotlin 2.2.10), `versionCode = 5` / `versionName = "0.5.0"`
- [x] Définition de `MultiplayerTransport`, `MultiplayerProtocol` (JSON `kotlinx.serialization`) et `InMemoryMultiplayerTransport` (harnais loopback JVM)
- [x] Implémentation de `NearbyTransport` (`Strategy.P2P_STAR`, service ID `fr.antoinehory.greenbeedarts.nearby.v1`) et `MultiplayerSessionController` autoritaire :
  - **Mode Virtuel** : l'hôte fait autorité sur `DartRuleEngine` et `DartBallisticsEngine` ; les clients envoient leur `ThrowInput` et rejouent l'animation 2.5D canonique reçue ; pairs distants marqués `PlayerType.REMOTE` (anti-triche succès)
  - **Mode Compteur partagé** : un appareil saisit sur la cible interactive (avec loupe) et les autres affichent l'ardoise de score + cible en temps réel ; passage de la craie en 1 tap (`PassChalkCommand`)
  - **Bonus validés Lot 5** : rôle **Tableau d'affichage / Spectateur** (`SPECTATOR_SCOREBOARD`, lecture seule + `keepScreenOn` OLED), nom de table pub & **PIN géant laiton à 4 chiffres** (*Table Clover • 4821*), **3 réactions sous-bock** (`🍺 Sláinte!`, `🎯 Nice!`, `🔥 180!`) avec cloche/haptique + anti-spam cooldown, et **résilience aux micro-déconnexions** (*Reconnexion…* + *Continuer en local*, *Passer le tour* / *Pass & Play* après > 15 s)
- [x] Gestion pédagogique des permissions Android 10–16 (`BLUETOOTH_*`, `NEARBY_WIFI_DEVICES` avec `neverForLocation`, `ACCESS_FINE_LOCATION` API 29–30) uniquement à l'ouverture du salon (`NearbyPermissions`)
- [x] Création de `LobbyViewModel` & `LobbyScreen`, entrée **Table de Pub Locale** sur `HomeScreen`, route `LOBBY` dans `GreenBeeNavHost`, intégration dans `GameViewModel`/`GameScreen` et traductions 5 langues (`en`, `fr`, `de`, `es`, `pt`)
- [x] Tests de protocole sérialisation/désérialisation (`MultiplayerProtocolTest`) et loopback bout en bout hôte ↔ 2 clients (`MultiplayerLoopbackTest`) — **65/65 tests unitaires JVM verts** + `:app:assembleDebug` & `:app:assembleRelease` (R8 global) verts
- [x] **Peaufinage Gameplay, Gyroscope 3D & Rendu 2.5D pré-Lot 6 (`ADR-015`)** : gyroscope en repère local 3D sans *gimbal lock* (posture verticale 90° / canapé) + auto-calibration au poser du pouce (suppression bouton `CALIBRER`), verre tulipe *Beenness* 3D avec blason doré intégré, optimum pinte pleine à ras bord & mousse débordante, palet sculpté `46.dp` + haptique incrémentielle, mire double-contraste + zoom focus GPU `×1.90` (Virtuel) & loupe `×3.8` (Compteur), fléchettes 2.5D à empennage cruciforme 4 ailettes — **68/68 tests unitaires JVM verts** + `:app:assembleRelease` vert
- [/] Vérification terrain sur 2 appareils physiques (prête à recetter manuellement)

---

## Lot 6 : Générateur Automatisé d'Assets Play Store & Play Console + Recettage Final Release
- [x] Implémentation de la suite JVM `app/src/test/.../tools/` + tâche Gradle `./gradlew :app:generatePlayStoreAssets` :
  - `PlayStoreGraphicsRenderer` : mode **Préservation des artworks HD** par défaut (réutilisation de `play_store_icon_512x512.png`, `play_store_feature_graphic_1024x500.png`, 25 médaillons `achievements_icons/`, 6 icônes classements & 8 icônes événements déjà illustrés ; fallback Java2D si absent ou `-PforceRegenIcons=true`) + génération des **5 screenshots marketing `1080×1920` alignés v1.0 (`ADR-015`) dans les 5 langues (`en-US`, `fr-FR`, `de-DE`, `es-ES`, `pt-PT`)** + planche de revue `screenshots_overview_<locale>.png` par langue
  - `PlayStoreCopyCatalog` : génération synchronisée de `PLAY_STORE.md` et `docs/play_store_assets/metadata/<locale>/{title,short_description,full_description}.txt` avec assertions de longueur Play Store (`≤ 30 / ≤ 80 / ≤ 4000`)
  - `ReleaseNotesCatalog` : génération de `RELEASE_NOTES_PLAY_CONSOLE.txt` sur **15 balises locales XML** (`en-US`, `en-GB`, `en-AU`, `en-CA`, `en-IN`, `en-SG`, `en-ZA`, `fr-FR`, `fr-CA`, `de-DE`, `es-ES`, `es-419`, `es-US`, `pt-PT`, `pt-BR`), assertion ≤ 500 car. par balise
  - `PlayConsoleZipPackager` : génération des 3 CSV officiels sans en-tête/virgule + 6 archives `.zip` prêtes à l'import Play Console (`ONLY_EN`, `ONLY_FR`, `EN_plus_FR`, `FR_plus_EN`, `default_EN_5langs`, `default_FR_5langs`) embarquant les 25 icônes HD
  - `PlayStoreAssetGeneratorTest` : audit automatisé complet (quotas texte, intégrité CSV/ZIP, cohérence croisée `games-ids.xml` ↔ enums Kotlin sans placeholder & 1 000 XP exacts, blindage splits `ADR-011`, dimensions exactes des PNG)
- [x] Montée en version **`1.0.0`** (`versionCode = 6`) dans `app/build.gradle.kts`, mise à jour `home_edition_badge` (`v1.0`) dans les 5 `strings.xml` + nettoyage `home_lot1_badge` + fallback `InfoScreen` `1.0.0`
- [x] Branchement des vrais IDs Play Console (`1071920272892` + 25 succès, 6 classements, 8 événements `CgkI...`) dans `res/values/games-ids.xml` et fallbacks Kotlin (`AchievementDefinition`, `LeaderboardId`, `PlayEventId`)
- [x] Validation Release automatisée (`:app:generatePlayStoreAssets`, **74/74 tests unitaires JVM verts**, build AAB Release R8 `:app:bundleRelease` vert) + mise à jour finale `ROADMAP.md`, `ARCHITECTURE.md`, `CHANGELOG.md` et `PLAY_STORE.md`
- [ ] Recettage manuel final Play Console & terrain : certificats SHA-1 (Debug, Upload, Play App Signing), Play Games v2 sur appareil réel (succès, classements, événements, Snapshots), capteurs 1 main, Mode Compteur + loupe, batterie `keepScreenOn`, Nearby 2 téléphones
