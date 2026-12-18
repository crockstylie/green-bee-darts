# ARCHITECTURE.md — Architecture & Cartographie du Code (Green Bee Darts)

> Ce document décrit les Use Cases de référence, l'architecture cible, le moteur universel de fléchettes, la physique 2.5D et les capteurs à 1 main, le mode Compteur avec loupe, l'optimisation batterie, les hooks cosmétiques futurs, l'intégration Google Play Jeux v2 complète, le multijoueur Nearby, le générateur d'assets Play Store et la cartographie des fichiers.

---

## 1. Use Cases Nominaux Validés

- **Acteur** : Joueur souhaitant lancer une partie de fléchettes jouable à **une main** dans une ambiance pub irlandais (*Beenness*), ou utiliser son téléphone comme **compteur de score complet** lors de vraies parties sur cible physique, en solo contre IA, en Pass & Play ou en Nearby, tout en profitant de l'écosystème complet Google Play Jeux.
- **Parcours 1 — Création de partie, 8 Variantes & Éditeur Custom (`SetupScreen`)** :
  1. Choix du **Type de session** : **Jeu Virtuel** (capteurs / tactile) ou **Mode Compteur** (cible physique réelle).
  2. Choix du **Mode de participation** : **Solo / Entraînement**, **Solo vs Bots**, **Pass & Play (2 à 8 joueurs)**, ou **Multijoueur Local sans Internet (Nearby)**.
  3. Choix d'une **Variante** parmi les 8 modes officiels (**X01**, **Cricket**, **Tour du monde**, **Shanghai**, **Killer**, **Halve-It**, **Bob's 27**, **High Score**) ou **Éditeur Custom** (combinaison libre des règles) avec gestion de **Favoris nommés**.
  4. En Jeu Virtuel : choix de la difficulté (**Facile**, **Normal**, **Difficile**, **Légende du Pub**) et bascule du réalisme physique (rebonds fils métalliques, collisions fléchettes).
- **Parcours 2 — Boucle de tir à 1 main (`GameScreen` — Mode Virtuel)** :
  1. **Haut de l'écran (55 %)** : Cible de fléchettes 2D vue de face + fléchettes plantées en perspective 2.5D + bandeau ardoise de score compact (score restant, moyenne 3DA, suggestion de checkout, volée en cours `[D1][D2][D3]`).
  2. **Bas de l'écran (45 %, zone du pouce)** : Zone de tir *Beenness* à une main :
     - Inclinaison du téléphone (`TYPE_GAME_ROTATION_VECTOR` en repère local 3D `R_rel = R_ref^T * R_curr`, zéro *gimbal lock* même smartphone tenu vertical à 90° ou incliné dans un canapé) déplace la mire haute visibilité, avec **auto-calibration instantanée dès que le pouce touche le rail de tir** (aucun bouton Calibrer nécessaire) et **zoom caméra dynamique `×1.90`** sur la zone visée.
     - Le joueur pose son pouce sur le palet laiton/émeraude (`46.dp`) et **glisse vers le bas** avec retour haptique finement incrémentiel pour remplir un verre tulipe de *Beenness* (le **maximum de l'optimum correspond à la pinte 100 % pleine à ras bord**, et la mousse déborde sur les flancs si l'on tire trop fort).
     - Au **relâchement**, la position de visée verrouillée `[t - 80ms, t - 35ms]` avant le lâcher (filtre anti-recul) + la puissance + l'oscillation de difficulté déterminent la trajectoire 2.5D → impact exact (`DartHit`).
  3. Si l'appareil n'a pas de gyroscope (ou si le joueur active le mode tactile), la visée bascule sans couture sur **Tactile pur** (glissement libre + puissance ou réticule oscillant).
- **Parcours 3 — Mode Compteur pour cible réelle (`GameScreen` — Mode Compteur)** :
  1. **Même interface** avec la cible interactive en haut (agrandie et optimisée) + ardoise des scores, bouton `UNDO` (annuler la dernière fléchette ou volée), raccourcis rapides (`MISS`, `BULL`, `DBULL`, clavier numérique optionnel).
  2. **Tap simple** sur un segment enregistre la fléchette.
  3. **Appui long** sur la cible ouvre une **loupe de précision décalée au-dessus du doigt** (zoom `×3.8`, lentille `148.dp`, mire double-contraste + badge temps réel ex. `T20 • 60 pts` fixé sur la lunette) permettant de viser au millimètre les petites cases (Triples, Doubles, Bull) avant de relâcher pour valider.
  4. Compatible **Pass & Play** et **Nearby** (ex. un téléphone près de la cible pour la saisie et un autre sur la table en tableau d'affichage synchronisé).
- **Parcours 4 — Google Play Jeux v2 Complet (`StatsScreen` & `PlayGamesService`)** :
  1. Connexion silencieuse au démarrage, affichage optionnel du profil Play Jeux.
  2. Synchronisation automatique des **25 Succès** (1 000 XP + compteurs infinis locaux), **6 Classements**, **8 Événements** et de la **Sauvegarde Cloud (Snapshots)** avec fusion sans conflit.
- **Parcours 5 — Multijoueur Local Nearby (`LobbyScreen` & `NearbyTransport`)** :
  1. Un appareil crée une table de pub (`P2P_STAR`), les autres rejoignent hors-ligne avec vérification PIN à 4 chiffres.
  2. En Jeu Virtuel : chaque joueur lance sur son propre téléphone ; le client envoie uniquement le `ThrowVector` à l'hôte arbitre, qui calcule l'impact canonique et diffuse l'événement afin que chaque écran rejoue l'animation fluide sans latence.

---

## 2. Vue d'Ensemble (Clean MVVM, UDF & Modules Découplés)

```mermaid
flowchart LR
    UI["Compose UI (Pub Canvas 2.5D / Loupe Compteur / Setup / Stats)"] -->|UiEvent| VM["ViewModels (Game / Setup / Lobby / Settings / Stats)"]
    VM -->|StateFlow<UiState>| UI
    VM <--> Rules["DartRuleEngine + Checkout + Bots (Kotlin Pur)"]
    VM <--> Physics["DartboardGeometry + DartBallisticsEngine (Kotlin Pur)"]
    VM <--> Sensors["AimSensorController (GAME_ROTATION_VECTOR / Lifecycle)"]
    VM <--> Audio["PubSoundEngine (PCM AudioTrack) + Haptics"]
    VM <--> Repo["GameRepository (Room SSOT)"]
    VM <--> Prefs["UserPreferencesRepository (DataStore)"]
    VM <--> PGS["PlayGamesService (PGS v2: Auth, 25 Ach, 6 LB, 8 Evt, Snapshots)"]
    VM <--> Multi["MultiplayerTransport (Pass&Play / Nearby P2P_STAR)"]
```

---

## 3. Organisation des Packages (`fr.antoinehory.greenbeedarts`)

```text
fr.antoinehory.greenbeedarts/
├── GreenBeeApplication.kt               # Initialisation PlayGamesSdk.initialize() au démarrage
├── MainActivity.kt                      # SplashScreen, enableEdgeToEdge(), GreenBeeNavHost
├── domain/                              # KOTLIN PUR (zéro import android.*)
│   ├── board/
│   │   ├── DartSegment.kt               # Modèles Segment (Ring: MISS/SINGLE_INNER/SINGLE_OUTER/DOUBLE/TRIPLE/BULL/DBULL, valeur 1..20/25)
│   │   ├── DartboardGeometry.kt         # Géométrie officielle WDF/PDC normalisée (rayon 1.0, dimensions exactes fils/anneaux, conversion polaire↔segment)
│   │   └── DartPhysicsConfig.kt         # Paramètres de réalisme (wireBounceEnabled, dartCollisionEnabled, wireThicknessFactor)
│   ├── physics/
│   │   ├── DifficultyLevel.kt           # EASY, NORMAL, HARD, PUB_LEGEND (sway, dispersion, sweet spot, fatigue, IA)
│   │   ├── ThrowInput.kt                # Vecteur de lancer (aimX, aimY, power01, holdDurationMs, sensorNoiseSeed)
│   │   ├── DartImpactResult.kt          # Résultat balistique (point final x/y, segment, isBounceOut, collidedDartIndex, flightCurve)
│   │   └── DartBallisticsEngine.kt      # Calcul trajectoire 2.5D, gravité selon puissance, détection fil métallique & collision fléchette
│   ├── rules/
│   │   ├── GameModeId.kt                # X01, CRICKET, AROUND_THE_CLOCK, SHANGHAI, KILLER, HALVE_IT, BOBS_27, HIGH_SCORE, CUSTOM
│   │   ├── DartRulesConfig.kt           # Configuration exhaustive immuable + presets + règles Custom + fingerprint()
│   │   ├── CheckoutCalculator.kt        # Table & calculateur optimal des finitions X01 (2..170, Double/Master/Straight Out)
│   │   ├── DartRuleEngine.kt            # Machine à états pure universelle (Jeu Virtuel + Mode Compteur, Undo complet par pile d'événements)
│   │   └── handlers/                    # Stratégies modulaires par variante
│   │       ├── X01RuleHandler.kt
│   │       ├── CricketRuleHandler.kt
│   │       ├── AroundTheClockRuleHandler.kt
│   │       ├── ShanghaiRuleHandler.kt
│   │       ├── KillerRuleHandler.kt
│   │       ├── HalveItRuleHandler.kt
│   │       ├── Bobs27RuleHandler.kt
│   │       └── HighScoreRuleHandler.kt
│   ├── model/
│   │   ├── MatchState.kt                # État complet immuable de la partie (joueurs, volée, historique, sets/legs, mode virtuel/compteur)
│   │   ├── PlayerState.kt               # Joueur (id, nom, HUMAN/BOT/REMOTE, score, marks Cricket, vies Killer, stats temps réel 3DA/first9)
│   │   ├── VisitRecord.kt               # Historique d'une volée (jusqu'à 3 lancers + score net + bust/checkout)
│   │   ├── PlaySessionType.kt           # VIRTUAL_DARTS ou REAL_BOARD_SCORER
│   │   └── SavedRulesFavorite.kt        # Préréglage personnalisé nommé
│   ├── ai/
│   │   ├── DartBotPolicy.kt             # Contrat IA (choisit cible stratégique selon variante/score + génère lancer réaliste)
│   │   └── PubBotPolicy.kt              # Implémentation IA 4 niveaux (dispersion gaussienne réaliste + choix de checkouts/fermetures Cricket)
│   ├── achievement/
│   │   ├── AchievementDefinition.kt     # Catalogue immuable des 25 succès (1 000 XP, EligibilityScope, rangs de maîtrise)
│   │   ├── AchievementEvaluator.kt      # Évaluateur pur (garde humain + garde VIRTUAL_ONLY + compteurs infinis)
│   │   ├── LeaderboardId.kt             # Catalogue des 6 classements Play Jeux
│   │   └── PlayEventId.kt               # Catalogue des 8 événements Play Jeux
│   └── cosmetics/                       # ARCHITECTURE PRÊTE POUR LE FUTUR (v1 = set par défaut uniquement)
│       ├── CosmeticModels.kt            # BoardSkinId, DartSkinId, PubAmbienceId, CosmeticLoadout, CosmeticUnlockCondition
│       └── CosmeticCatalog.kt           # Registre central (v1 : GREEN_BEE_CLASSIC, extensible sans refactor UI/Room)
├── data/
│   ├── sensors/
│   │   └── AimSensorController.kt       # Sensor.TYPE_GAME_ROTATION_VECTOR, calibration relative, filtre passe-bas, buffer anti-recul 80ms, arrêt éco batterie
│   ├── audio/
│   │   └── PubSoundEngine.kt            # Synthèse PCM AudioTrack sur thread dédié (sisal, bounce-out, Robin Hood, cloche pub, mousse Beenness, 180)
│   ├── local/
│   │   ├── AppDatabase.kt               # RoomDatabase (green_bee_darts.db)
│   │   ├── entity/
│   │   │   ├── SavedMatchEntity.kt      # Sauvegarde/reprise & historique complet
│   │   │   ├── PlayerStatsEntity.kt     # Statistiques cumulées (3DA, 180s, checkout max, distribution segments, mode compteur vs virtuel)
│   │   │   ├── AchievementEntity.kt     # Progression & lifetimeCount infini des 25 succès + flag syncedWithPlayGames
│   │   │   └── RulesFavoriteEntity.kt   # Favoris de règles custom
│   │   └── dao/
│   │       ├── MatchDao.kt
│   │       ├── StatsDao.kt
│   │       ├── AchievementDao.kt
│   │       └── RulesFavoriteDao.kt
│   ├── preferences/
│   │   └── UserPreferencesRepository.kt # DataStore (sensibilité confort, gaucher/droitier, fallback tactile, physique, audio, haptique, keepScreenOn, batterySaver, langue, loadout)
│   ├── repository/
│   │   └── GameRepository.kt            # Orchestration Room, stats, succès et fusion Cloud Snapshots
│   ├── playgames/
│   │   ├── PlayGamesService.kt          # Interface abstraite (NoOp hors-ligne garanti)
│   │   ├── CloudSavePayload.kt          # Modèle JSON compact pour Snapshots + algorithme de fusion déterministe (CloudSaveMerger)
│   │   └── GooglePlayGamesService.kt    # Implémentation complète PGS v2 (Auth, Player, Achievements, Leaderboards, Events, Snapshots, UI natives, fallback IDs)
│   └── multiplayer/
│       ├── MultiplayerTransport.kt      # Interface commune (createTable, joinTable, sendCommand, observeEvents)
│       ├── MultiplayerProtocol.kt       # Messages JSON compacts (MatchSnapshot, ThrowVectorCommand, ScorerHitCommand, UndoCommand)
│       └── NearbyTransport.kt           # Google Nearby Connections (Strategy.P2P_STAR)
└── ui/
    ├── theme/                           # GreenBeeTheme, PubColors (boiseries OLED, vert émeraude, laiton, ardoise, mousse Beenness), Typography
    ├── components/
    │   ├── DartboardCanvas.kt           # Cible 2D haute précision + fléchettes 2.5D + animation vol + loupe appui long (Mode Compteur)
    │   ├── BeennessPowerSlider.kt       # Contrôle 1 main en bas : glissement pouce + jauge pinte Beenness + sweet spot + calibration
    │   ├── ChalkboardScoreHeader.kt     # Ardoise de pub compacte (scores, volée, 3DA, checkout suggéré)
    │   ├── PubComponents.kt             # Boutons laiton/bois, badges, tooltips appui long, dialogues
    │   └── AchievementToastBanner.kt    # Bannière discrète style sous-bock de pub lors d'un déblocage
    ├── navigation/                      # GreenBeeNavHost (HOME, SETUP, GAME, RULES, STATS, SETTINGS, LOBBY, INFO)
    ├── home/                            # Accueil Pub (Jouer, Mode Compteur rapide, Reprendre, Stats/Play Jeux, Règles, Réglages, Infos)
    ├── setup/                           # Configuration variantes, éditeur custom, favoris, joueurs/bots, difficulté, réalisme
    ├── game/                            # Plateau 1 main unifié (Mode Virtuel & Mode Compteur) + GameViewModel
    ├── rules/                           # Guide interactif des 8 variantes + calculateur de checkout
    ├── stats/                           # Stats détaillées, graphiques Canvas, Heatmap cible, 25 Succès, boutons Classements/Cloud Play Jeux
    ├── settings/                        # Réglages capteurs/calibration, physique, batterie/écran allumé, audio/haptique, langue (5), diagnostic PGS
    ├── lobby/                           # Salon Nearby Connections (Hôte/Client, PIN 4 chiffres, choix Virtuel ou Compteur partagé)
    └── info/                            # Fiche Développeur (standard Antoine Crock Hory : site, mail, PayPal, Play Store, 6 réseaux sociaux)

app/src/test/java/fr/antoinehory/greenbeedarts/
├── domain/...                           # Tests unitaires JVM exhaustifs (règles, géométrie, physique, checkout, bots, succès, fusion cloud)
└── tools/                               # GÉNÉRATEUR D'ASSETS PLAY STORE & PLAY CONSOLE (./gradlew :app:generatePlayStoreAssets)
    ├── PlayStoreAssetGeneratorTest.kt   # Point d'entrée Gradle déclenchant toute la chaîne à la volée
    ├── PlayStoreGraphicsRenderer.kt     # Rendu Java2D : icône 512×512, bannière 1024×500, 25 icônes succès, icônes LB/Events, screenshots 1080×1920 (5 langues)
    ├── PlayStoreCopyCatalog.kt          # Source unique des textes Play Store (5 langues) + génération PLAY_STORE.md & metadata/
    ├── ReleaseNotesCatalog.kt           # Source unique des notes de version (15+ locales Play Console, assertion ≤ 500 car.)
    └── PlayConsoleZipPackager.kt        # Génération des CSV officiels (sans en-tête, sans virgule interne) et archives .zip Play Console
```

---

## 4. Cartographie des Fichiers du Projet

*Mettre à jour ce tableau à chaque création, modification structurante ou suppression de fichier.*

| Chemin relatif | Responsabilité | Statut |
| :--- | :--- | :--- |
| `AGENTS.md` | Point d'entrée IA, index documentaire, skills, stack et garde-fous | Actif |
| `docs/ARCHITECTURE.md` | Architecture complète, spécifications moteur/physique/PGS/assets et cartographie | Actif |
| `docs/CODING_STANDARDS.md` | Standards Kotlin/Compose, Canvas 2.5D, capteurs, batterie, audio PCM, PGS v2, Nearby | Actif |
| `docs/ROADMAP.md` | Suivi d'avancement en 6 lots | Actif |
| `docs/DECISIONS.md` | Journal des décisions d'architecture (ADR-001 à ADR-014) | Actif |
| `docs/PLAY_GAMES_SPEC.md` | Spécification complète PGS v2 (25 succès, 6 classements, 8 événements, Snapshots) | Actif |
| `README.md` | Présentation générale et commandes Gradle | Actif |
| `CHANGELOG.md` | Historique des versions | Actif |
| `PLAY_STORE.md` | Fiche Play Store 5 langues (`en`, `fr`, `de`, `es`, `pt`) | Actif |
| `docs/play_store_assets/RELEASE_NOTES_PLAY_CONSOLE.txt` | Notes de version multi-locales Play Console | Actif |
| `POLITIQUE_DE_CONFIDENTIALITE.md` | Politique de confidentialité officielle | Actif |
| `app/build.gradle.kts` | Configuration `:app` (`fr.antoinehory.greenbeedarts`, SDK 37, R8 global ADR-010, KSP, Room, DataStore, Serialization, Play Games v2, v0.4.0) | Actif (Lot 4) |
| `gradle/libs.versions.toml` | Catalogue des dépendances Version Catalog (AGP 9.5.3, KSP 2.3.13, Room 2.8.5, DataStore 1.3.0, Serialization 1.9.0, PGS v2 22.1.0, Coroutines Play Services 1.11.0) | Actif (Lot 4) |
| `app/src/main/keepRules/rules.keep` | Règles R8/ProGuard AGP 9 (conservation `EdgeToEdge.enable`) | Actif (Lot 1) |
| `app/src/main/AndroidManifest.xml` | Déclaration `GreenBeeApplication`, Splash Screen, capteurs optionnels, `VIBRATE`, `localeConfig`, `adjustResize`, `com.google.android.gms.games.APP_ID` (`@string/pgs_app_id`) | Actif (Lot 4) |
| `app/src/main/res/drawable/ic_launcher_*.xml` | Fond émeraude adaptatif & silhouette monochrome XML | Actif (Lot 1) |
| `app/src/main/res/drawable/ic_social_*.xml` | 6 icônes vectorielles réseaux sociaux (`web`, `github`, `x`, `linkedin`, `youtube`, `instagram`) | Actif (Lot 3) |
| `app/src/main/res/drawable/ic_*.xml` | 12 icônes UI Material Rounded légères (`arrow_back`, `arrow_forward`, `undo`, `calibrate`, `eco_moon`, `play`, `stats`, `settings`, `rules_book`, `info`, `star`, `support_pint`) | Actif (Lot 3) |
| `app/src/main/res/drawable-nodpi/green_bee_emblem.png` | Écusson héraldique transparent `512×512` (Accueil & fiche Infos) | Actif (Lot 1) |
| `app/src/main/res/drawable-nodpi/ic_launcher_foreground_art.png` | Avant-plan icône adaptative & Splash Screen `432×432` (zone de sécurité `64 %`) | Actif (Lot 1) |
| `app/src/main/res/drawable-nodpi/achievement_01..25_*.webp` | 25 médaillons WebP `256×256` (~18 Ko chacun) utilisés par `StatsScreen` & `AchievementToastBanner` | Actif (Lot 4) |
| `app/src/main/res/mipmap-*/ic_launcher*.png` | Icônes legacy carrées & rondes générées depuis l’emblème officiel (`48..192 px`) | Actif (Lot 1) |
| `app/src/main/res/font/*.ttf` | Polices OFL embarquées (`cinzel_variable.ttf`, `barlow_condensed_{regular,semibold,bold}.ttf`) | Actif (Lot 3) |
| `app/src/main/res/xml/locales_config.xml` | Configuration officielle Per-App Language (`en`, `fr`, `de`, `es`, `pt`) | Actif (Lot 3) |
| `app/src/main/res/values/games-ids.xml` | IDs réels Google Play Jeux v2 blindés (`translatable="false"`, `app_id`/`pgs_app_id` = `1071920272892`, 25 succès, 8 événements, 6 classements — ADR-011) | Actif (Lot 4) |
| `docs/play_store_assets/play_store_icon_512x512.png` | Icône officielle Google Play Store `512×512` | Actif |
| `docs/play_store_assets/play_store_feature_graphic_1024x500.png` | Bannière officielle Google Play Store `1024×500` (scène Pub & *Beenness*) | Actif |
| `docs/play_store_assets/achievements_icons/*.png` | 25 icônes succès haute définition `512×512` | Prêt (Lot 4/6) |
| `docs/play_store_assets/play_console_zips/*.zip` | 6 archives Play Console prêtes à l'import (`ONLY_EN`, `ONLY_FR`, `EN_plus_FR`, `FR_plus_EN`, `default_EN_5langs`, `default_FR_5langs`) | Prêt (Lot 4/6) |
| `docs/play_store_assets/csv_default_EN_5langs/*.csv` | 3 CSV officiels sans en-tête/virgule + `preview_contact_sheet_5x5.png` & `README_IMPORT_PLAY_CONSOLE.md` | Prêt (Lot 4/6) |
| `app/src/main/res/values/themes.xml` & `colors.xml` | Thème sombre OLED & Splash Screen Android 12+ | Actif (Lot 1) |
| `app/src/main/res/values*/strings.xml` | Traductions complètes 5 langues (`values/` EN, `values-fr/`, `values-de/`, `values-es/`, `values-pt/` + 25 succès & UI PGS v2) | Actif (Lot 4) |
| `app/src/main/java/fr/antoinehory/greenbeedarts/GreenBeeApplication.kt` | Singletons paresseux Room, DataStore, `PlayGamesSdk.initialize()`, `GooglePlayGamesService`, `GameRepository`, `PubSoundEngine`, `PubHaptics` & bus `achievementToasts` | Actif (Lot 4) |
| `app/src/main/java/fr/antoinehory/greenbeedarts/MainActivity.kt` | `attachBaseContext(LocaleHelper)`, `installSplashScreen()`, `enableEdgeToEdge()`, auth silencieuse PGS v2, rejeu file hors-ligne, overlay `AchievementToastBanner` | Actif (Lot 4) |
| `app/src/main/java/fr/antoinehory/greenbeedarts/domain/cosmetics/*` | `CosmeticModels`, `CosmeticCatalog` (`GREEN_BEE_CLASSIC`, `BEENNESS_BRASS`, `IRISH_PUB_DARK`) | Actif (Lot 1) |
| `app/src/main/java/fr/antoinehory/greenbeedarts/domain/board/*` | `DartSegment`, `DartboardGeometry` (WDF/PDC), `DartPhysicsConfig` | Actif (Lot 1) |
| `app/src/main/java/fr/antoinehory/greenbeedarts/domain/physics/*` | `DifficultyLevel`, `ThrowInput`, `DartImpactResult`, `DartBallisticsEngine` | Actif (Lot 1) |
| `app/src/main/java/fr/antoinehory/greenbeedarts/domain/model/*` | `PlaySessionType`, `PlayerState`, `VisitRecord`, `MatchState`, `BotPace`, `SavedRulesFavorite`, `StatsModels` | Actif (Lot 2) |
| `app/src/main/java/fr/antoinehory/greenbeedarts/domain/rules/*` | `GameModeId`, `VariantTargetSpec`, `DartRulesConfig`, `CheckoutCalculator` (single + multi-routes), `RuleHandler`, `DartRuleEngine` + 9 handlers | Actif (Lot 3) |
| `app/src/main/java/fr/antoinehory/greenbeedarts/domain/ai/*` | `DartBotPolicy`, `PubBotPolicy` (4 niveaux, personas pub, targeting sur les 9 modes) | Actif (Lot 2) |
| `app/src/main/java/fr/antoinehory/greenbeedarts/domain/achievement/*` | `AchievementDefinition` (25 succès, 1 000 XP, rangs), `LeaderboardId` (6), `PlayEventId` (8), `AchievementEvaluator` anti-triche pur Kotlin | Actif (Lot 4) |
| `app/src/main/java/fr/antoinehory/greenbeedarts/data/playgames/*` | `PlayGamesService`, `GooglePlayGamesService` (compile-time R.string + fallback ADR-011), `CloudSavePayload` & `CloudSaveMerger` | Actif (Lot 4) |
| `app/src/main/java/fr/antoinehory/greenbeedarts/data/audio/*` | `PubSoundEngine` (PCM Kotlin pur `MODE_STATIC`, 11 événements), `PubHaptics` (`VibrationEffect` calibrés) | Actif (Lot 3) |
| `app/src/main/java/fr/antoinehory/greenbeedarts/data/sensors/AimSensorController.kt` | `TYPE_GAME_ROTATION_VECTOR`, calibration, passe-bas, anti-recul 80 ms, arrêt strict | Actif (Lot 1) |
| `app/src/main/java/fr/antoinehory/greenbeedarts/data/local/*` | `AppDatabase` v2 (`MIGRATION_1_2`), `MatchSerialization`, entités (`SavedMatchEntity`, `PlayerStatsEntity`, `RulesFavoriteEntity` tombstone, `AchievementEntity`, `PendingPlayEventEntity`), DAOs | Actif (Lot 4) |
| `app/src/main/java/fr/antoinehory/greenbeedarts/data/preferences/*` | `UserPreferencesRepository` (DataStore), `LocaleHelper` | Actif (Lot 3) |
| `app/src/main/java/fr/antoinehory/greenbeedarts/data/repository/GameRepository.kt` | SSOT Room + file hors-ligne PGS v2, 25 succès, 6 classements, 8 événements, `syncCloudSave` Snapshots & Title Case titres | Actif (Lot 4) |
| `app/src/main/java/fr/antoinehory/greenbeedarts/ui/theme/*` | `Color.kt`, `Type.kt` (*Cinzel* + *Barlow Condensed* `tnum`), `PubTextures.kt`, `Theme.kt` (`LocalCosmeticLoadout`) | Actif (Lot 3) |
| `app/src/main/java/fr/antoinehory/greenbeedarts/ui/common/LocalizedLabels.kt` | Extensions `localizedLabel()` pour tous les enums de règles/difficulté | Actif (Lot 3) |
| `app/src/main/java/fr/antoinehory/greenbeedarts/ui/common/AchievementResources.kt` | Mapping compile-time `AchievementId` → médaillon WebP + titre/description + `MasteryRank` | Actif (Lot 4) |
| `app/src/main/java/fr/antoinehory/greenbeedarts/ui/components/*` | `PubComponents`, `DartboardCanvas`, `BeennessPowerSlider`, `ChalkboardScoreHeader`, `PubMomentOverlay`, `AchievementToastBanner` | Actif (Lot 4) |
| `app/src/main/java/fr/antoinehory/greenbeedarts/data/multiplayer/*` | `NearbyPermissions`, `MultiplayerProtocol`/`MultiplayerCodec` (`@Serializable`), `MultiplayerTransport`, `NearbyTransport` (`P2P_STAR`), `InMemoryMultiplayerTransport` (loopback JVM) & `MultiplayerSessionController` (hôte autoritaire, PIN, spectateur, craie, réactions, déconnexion) | Actif (Lot 5) |
| `app/src/main/java/fr/antoinehory/greenbeedarts/ui/lobby/*` | `LobbyViewModel`, `LobbyRoute`, `LobbyScreen` (permissions pédagogiques, onglets Hôte/Rejoindre, PIN laiton 4 chiffres, roster, choix rôle Joueur/Tableau) | Actif (Lot 5) |
| `app/src/main/java/fr/antoinehory/greenbeedarts/ui/home/HomeScreen.kt` | Accueil Pub équilibré (Reprise auto Title Case, Virtuel, Compteur, **Table de Pub Locale Nearby**, Favoris 1-tap, Stats, Réglages, Règles, Infos, barre sous-bocks) | Actif (Lot 5) |
| `app/src/main/java/fr/antoinehory/greenbeedarts/ui/setup/SetupScreen.kt` | Configuration 9 variantes + éditeur Custom + sauvegarde Favoris + Pass & Play Humains/Bots Pub | Actif (Lot 3) |
| `app/src/main/java/fr/antoinehory/greenbeedarts/ui/game/*` | `GameViewModel` (bots IA, audio/haptique, Moment Pub, Room, PGS v2, sync Nearby canonique, réactions, craie & reprise locale), `GameRoute`, `GameScreen` | Actif (Lot 5) |
| `app/src/main/java/fr/antoinehory/greenbeedarts/ui/rules/RulesScreen.kt` | Codex dépliable des 8 variantes (+ Custom) & calculateur multi-routes Checkout X01 (`D20/D16/D12/D8`) | Actif (Lot 3) |
| `app/src/main/java/fr/antoinehory/greenbeedarts/ui/info/InfoScreen.kt` | Fiche Développeur Antoine « Crock » Hory, liens sociaux, PayPal, Play Store 5⭐, résumé confidentialité | Actif (Lot 3) |
| `app/src/main/java/fr/antoinehory/greenbeedarts/ui/settings/*` | `SettingsViewModel`, `SettingsScreen` (capteurs, audio/haptique, physique, confort, bots, batterie, langue, **bloc diagnostic PGS v2**, Switch TalkBack fusionnés) | Actif (Lot 4) |
| `app/src/main/java/fr/antoinehory/greenbeedarts/ui/stats/*` | `StatsViewModel`, `StatsScreen` (onglets **Stats / Succès 25 badges WebP**, filtres, XP, rangs locaux, UI natives Play Jeux & Sync Cloud) | Actif (Lot 4) |
| `app/src/main/java/fr/antoinehory/greenbeedarts/ui/navigation/GreenBeeNavHost.kt` | Navigation `HOME`, `SETUP`, `LOBBY`, `GAME`, `STATS`, `SETTINGS`, `RULES`, `INFO` | Actif (Lot 5) |
| `app/src/test/java/fr/antoinehory/greenbeedarts/tools/*` | Générateur & audit Play Store / Play Console (`PlayStoreCopyCatalog`, `ReleaseNotesCatalog`, `PlayConsoleZipPackager`, `PlayStoreGraphicsRenderer`, `PlayStoreAssetGeneratorTest`) exécuté par `:app:generatePlayStoreAssets` | Actif (Lot 6) |
| `app/src/test/java/fr/antoinehory/greenbeedarts/*` | 14 suites JUnit JVM (**74 tests verts** dont `AimSensorControllerMathTest`, `MultiplayerProtocolTest`, `MultiplayerLoopbackTest` & `PlayStoreAssetGeneratorTest`) | Actif (Lot 6) |
| `app/src/androidTest/java/fr/antoinehory/greenbeedarts/data/local/AppDatabaseTest.kt` | Tests instrumentés Room (reprise, séparation stats, favoris CRUD) — **4/4 verts** | Actif (Lot 2) |

---

## 5. Spécifications Techniques Clés

### 5.1. Catalogue Complet des 8 Variantes + Éditeur Custom (`DartRulesConfig`)

| Variante (`GameModeId`) | Paramètres configurables |
| :--- | :--- |
| **X01** | Score initial (`101`, `301`, `501`, `701`, `1001`, ou libre `50..2001`), **In** (`STRAIGHT_IN`, `DOUBLE_IN`, `MASTER_IN`), **Out** (`STRAIGHT_OUT`, `DOUBLE_OUT`, `MASTER_OUT`), Sets (`1..11`) & Legs (`1..11`), ordre de départ alterné, aide au checkout (`ON/OFF`), limite de volées optionnelle. |
| **Cricket** | Mode (`STANDARD`, `CUT_THROAT`, `NO_SCORE`), numéros cibles (`15..20 + Bull` par défaut ou **Random Cricket** tiré en début de partie), nombre de marques pour fermer (`3` par défaut, `1..5` en custom). |
| **Tour du monde (Around the Clock)** | Ordre (`1→20`, `20→1`, `1→20 + Bull`, `1→20 + Bull + DBull`), bonus saut de cases (`OFF`, Doubles sautent 2 / Triples sautent 3), anneaux autorisés (`ALL`, `SINGLES_ONLY`, `DOUBLES_ONLY`, `TRIPLES_ONLY`). |
| **Shanghai** | Tours (`1..7` rapide, `1..20` complet, ou plage custom), victoire instantanée sur **Shanghai** (Simple + Double + Triple du numéro courant en une volée) activable/désactivable. |
| **Killer** | Attribution du numéro personnel (lancer de sélection ou aléatoire), anneau de charge (`DOUBLE` ou `ALL`), nombre de vies (`3..7`), suicide sur son propre numéro (`ON/OFF`), mode aveugle optionnel. |
| **Halve-It** | Séquence de cibles configurable (par défaut : `15, 16, Double, 17, 18, Triple, 19, 20, Bull`), pénalité sur volée ratée (divisé par 2 arrondi à l'inférieur, ou pourcentage custom). |
| **Bob's 27** | Score de départ (`27` ou custom), séquence `D1..D20` (+ `DBull` optionnel), élimination si score `<= 0` ou mode entraînement continu (score négatif autorisé). |
| **High Score** | Nombre de volées (`3`, `5`, `7`, `10`, ou custom), mode score brut ou multiplicateurs spéciaux. |
| **Éditeur Custom** | Combine librement une base (Décompte, Accumulation, Fermeture ou Séquence), les cibles actives, les conditions d'entrée/sortie, les pénalités de volée nulle, et la condition de victoire ; enregistrable en **Favori nommé** dans Room. |

### 5.2. Géométrie Officielle, Contrôles à 1 Main & Physique 2.5D

1. **Géométrie WDF/PDC normalisée (`DartboardGeometry`)** :
   - Ordre horaire officiel des 20 secteurs en partant du haut (12h) : `20, 1, 18, 4, 13, 6, 10, 15, 2, 17, 3, 19, 7, 16, 8, 11, 14, 9, 12, 5`.
   - Rayons normalisés par rapport au bord extérieur du Double (`R_double_outer = 1.0`, correspondant à `170 mm` réels) :
     - Double Bull (50) : `0.000 .. 0.0374` (`6.35 mm`)
     - Single Bull (25) : `0.0374 .. 0.0941` (`16.0 mm`)
     - Triple (intérieur → extérieur) : `0.5824 .. 0.6294` (`99..107 mm`)
     - Double (intérieur → extérieur) : `0.9529 .. 1.0000` (`162..170 mm`)
     - Hors cible (`MISS`) : `> 1.0000`
2. **Contrôle à 1 main & Capteurs (`AimSensorController`)** :
   - Capteur privilégié : `Sensor.TYPE_GAME_ROTATION_VECTOR` calculé en **matrice de rotation relative locale 3D** (`R_rel = R_ref^T * R_curr`) : **zéro gimbal lock** même smartphone tenu vertical à 90° ou incliné en arrière dans un canapé.
   - **Auto-calibration au toucher** : capture instantanée du point zéro dès que le pouce se pose sur le rail de tir (`onPullStart`), éliminant tout décalage de prise en main et rendant inutile tout bouton manuel de calibration.
   - **Filtre anti-recul au relâchement** : tampon circulaire pré-alloué ; lors du `ACTION_UP` du pouce, le moteur lit la position de visée moyenne de la fenêtre `[t - 80ms, t - 35ms]` afin d'éliminer l'à-coup physique du lâcher.
   - **Fallback sans gyroscope** : détection automatique `getDefaultSensor(TYPE_GAME_ROTATION_VECTOR) == null` → bascule silencieuse sur **Visée Tactile** (également sélectionnable manuellement dans les réglages pour jouer dans les transports).
   - **Jauge verre tulipe *Beenness*, zoom `×1.90` & haptique incrémentielle** : glisser le palet laiton/émeraude (`46.dp`) vers le bas déclenche un zoom caméra GPU `×1.90` centré sur la mire double-contraste, des micro-crans haptiques progressifs (`PubHaptics.triggerPullIncrement`) et remplit un verre tulipe 3D en cristal gravé *BEENNESS* ; le **maximum de l'optimum correspond à la pinte 100 % pleine à ras bord**, tandis qu'un dépassement fait mousser et couler la mousse sur les bords extérieurs du verre.
3. **Niveaux de difficulté (hors sensibilité de confort)** :
   - La sensibilité des capteurs reste un **réglage de confort** utilisateur (`0.5× .. 2.0×`).
   - La difficulté agit sur 4 paramètres gameplay :

| Niveau (`DifficultyLevel`) | Oscillation (`sway`) | Aide visuelle (réticule) | Zone optimale puissance | Précision Bot IA (`sigma`) |
| :--- | :--- | :--- | :--- | :--- |
| **Facile** (`EASY`) | Quasi nulle | Point d'impact exact | Très large (`±18 %`) | Débutant (`σ = 0.24`) |
| **Normal** (`NORMAL`) | Respiration douce | Cercle de dispersion moyen | Moyenne (`±11 %`) | Joueur de pub (`σ = 0.14`) |
| **Difficile** (`HARD`) | Marquée | Halo large flou | Étroite (`±6 %`) | Régulier (`σ = 0.075`) |
| **Légende du Pub** (`PUB_LEGEND`) | Effet « 3 pintes de Beenness » | Aucun réticule d'aide | Millimétrée (`±3.5 %`) + fatigue après `2.5 s` | Niveau pro (`σ = 0.038`) |

4. **Réalisme Physique (activable/désactivable)** :
   - **Rebonds sur fils (`wireBounceEnabled`)** : si le point d'impact tombe à moins de `wireHalfWidth` d'un fil radial ou circulaire, calcul probabiliste d'une déviation micro-latérale ou d'un **bounce-out** (fléchette tombe au sol = `0 pt`, animation chute + son métallique).
   - **Collisions entre fléchettes (`dartCollisionEnabled`)** : si une nouvelle fléchette arrive dans le rayon de collision d'une fléchette déjà plantée de la même volée, légère déviation réaliste ou **Robin Hood** rare (empalement sur l'empennage = `0 pt`, succès dédié).

### 5.3. Mode Compteur (Cible Réelle) avec Loupe Appui Long

- Utilise la même `DartboardCanvas` que le jeu virtuel.
- **Tap rapide (< 220 ms)** : enregistre directement le segment touché avec flash lumineux + son sisal doux.
- **Appui long (≥ 220 ms + glisser)** : affiche une **loupe circulaire (`148.dp`) décalée de `-124.dp` en Y** au-dessus du doigt (jamais masquée par le pouce), zoomée `×3.8` sur la zone sous le doigt, avec mire optique double-contraste, surbrillance dorée du segment visé et pilule de prévisualisation (`T20 • 60 pts`) fixée sur la couronne de la loupe. Le relâchement valide le segment exact sous le réticule ; glisser hors de la zone annule la saisie.
- Pile d'**annulation illimitée (`Undo`)** jusqu'au début de la partie, permettant de corriger instantanément une erreur de saisie.

### 5.4. Optimisation Batterie en Mode Écran Allumé (`keepScreenOn`)

1. **Setting explicite** : `keepScreenOn` (activé par défaut en Mode Compteur, configurable en Jeu Virtuel) couplé à un réglage `batteryEcoMode` (*Mode Éco Pub*).
2. **Cycle de vie strict des capteurs** : `AimSensorController` n'enregistre le listener `SensorManager` **que pendant la phase `AwaitingHumanThrow` en Mode Virtuel**. Pendant l'animation de vol, le résumé de volée, le tour des bots, la pause ou l'intégralité du Mode Compteur, les capteurs sont **totalement désenregistrés (0 mA)**.
3. **Rendu événementiel (0 FPS inutile)** : aucune boucle d'animation infinie au repos. En Mode Compteur (où l'écran reste allumé 30 à 60 minutes posé sur une table), le `Canvas` ne se redessine **qu'à l'interaction utilisateur ou réception Nearby**.
4. **Palette Pub sombre OLED** : fond bois/ardoise très sombre (`#0D120E`, `#141A15`) réduisant drastiquement la consommation des dalles AMOLED.
5. **Atténuation intelligente (Dimming éco)** : en Mode Compteur avec `keepScreenOn` + `batteryEcoMode`, après `90 s` sans toucher l'écran, abaisse la luminosité locale de la fenêtre (`window.attributes.screenBrightness = 0.15f`) et la restaure instantanément au premier tap.

### 5.5. Architecture Cosmétique Prête pour le Futur (Sans Déblocage en v1)

- Aucun écran boutique ni déblocage cosmétique en v1, mais **tous les rendus `Canvas` consomment un `CosmeticLoadout` injecté** :
  - `boardSkin: BoardSkinSpec` (couleurs sisal, anneaux, fils, bordure chiffrée — v1 : `GREEN_BEE_CLASSIC`).
  - `dartSkin: DartSkinSpec` (fût laiton/tungstène, tige, motif empennage *Beenness* — v1 : `BEENNESS_BRASS`).
  - `pubAmbience: PubAmbienceSpec` (palette fond, boiserie, ardoise — v1 : `IRISH_PUB_DARK`).
- En v2+, l'ajout de nouveaux skins ne nécessitera que d'ajouter des entrées dans `CosmeticCatalog`, un écran de sélection et de stocker la liste des IDs débloqués dans DataStore / `CloudSavePayload` (champ `unlockedCosmeticIds: Set<String>` déjà réservé dans le schéma).

### 5.6. Générateur d'Assets Play Store & Play Console à la Volée

Déclenchable à tout moment par une commande unique sans émulateur :
```bash
./gradlew :app:generatePlayStoreAssets
```
Ce task exécute `PlayStoreAssetGeneratorTest` (JVM + Java2D `BufferedImage`) et produit dans `docs/play_store_assets/` :
1. **Icône Play Store** : `play_store_icon_512x512.png` (`512 × 512 px`, PNG 32-bit).
2. **Bannière Feature Graphic** : `play_store_feature_graphic_1024x500.png` (`1024 × 500 px`, PNG 32-bit).
3. **Screenshots Play Store (`1080 × 1920 px`, 9:16)** dans les **5 langues** (`screenshots/en-US/`, `fr-FR/`, `de-DE/`, `es-ES/`, `pt-PT/`) : 5 visuels marketing haute fidélité (Tir 1 main Beenness, Mode Compteur + Loupe, 8 Variantes & Custom, Multijoueur Nearby/Pass & Play, Stats & Play Jeux).
4. **Fiches texte Play Store** : régénération de `PLAY_STORE.md` + dossiers prêts Fastlane/Play Console `metadata/<locale>/{title,short_description,full_description}.txt` (`en-US`, `fr-FR`, `de-DE`, `es-ES`, `pt-PT`) avec assertions JUnit strictes (`≤ 30`, `≤ 80`, `≤ 4000` car.).
5. **Release Notes multi-locales** : `RELEASE_NOTES_PLAY_CONSOLE.txt` au format XML Play Console couvrant `en-US`, `en-GB`, `en-AU`, `en-CA`, `en-IN`, `en-SG`, `en-ZA`, `fr-FR`, `fr-CA`, `de-DE`, `es-ES`, `es-419`, `es-US`, `pt-PT`, `pt-BR` avec assertion JUnit `≤ 500` car. par balise.
6. **Pack Google Play Jeux** :
   - 25 icônes `512 × 512 px` des succès (`achievements_icons/*.png`).
   - 3 CSV officiels (`AchievementsMetadata.csv`, `AchievementsLocalizations.csv`, `AchievementsIconsMappings.csv` sans en-tête et sans virgule interne).
   - Archives `.zip` prêtes à l'import Play Console : `ONLY_EN`, `ONLY_FR`, `EN_plus_FR`, `FR_plus_EN`, `default_EN_5langs`, `default_FR_5langs`.
   - 6 icônes `512 × 512 px` des Classements (`leaderboards_icons/*.png`) et 8 icônes `512 × 512 px` des Événements (`events_icons/*.png`).
