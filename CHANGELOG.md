# 📋 Changelog — Green Bee Darts

Toutes les modifications notables apportées à ce projet sont documentées dans ce fichier.
Le format est basé sur [Keep a Changelog](https://keepachangelog.com/fr/1.0.0/).

---

## [0.3.0] - Lot 3 : Direction Artistique Pub *Beenness*, Audio PCM, Haptique, Règles, `InfoScreen` & i18n (5 Langues)
- **Direction Artistique Pub Irlandais × *Beenness*** : polices OFL embarquées (`cinzel_variable.ttf`, `Barlow Condensed` avec chiffres tabulaires `tnum`), textures procédurales mises en cache (`PubTextures.kt` : bois acajou/noyer, ardoise craie, grain sisal, laiton brossé), cabinet bois 2.5D mouluré avec cône lumineux chaud, vis fendues/rivets en relief (`drawBrassRivet`), bulles *Beenness* animées uniquement en traction, bague laiton biseautée & reflet verre courbé sur la loupe ×2.5, fléchettes 2.5D sculptées, marques Cricket craie `/` → `X` → `⊗` cerclées or laiton et `HomeScreen` équilibré pour grands écrans.
- **« Moment Pub »** (`PubMomentOverlay.kt`) : cachets craie/laiton (`180!`, `CHECKOUT!`, `SHANGHAI!`, `BULLSEYE!`, `ROBIN HOOD!`, `BOUNCE-OUT`, `SLÁINTE!`) + flash applique chaude + micro-secousse cabinet respectant « Réduire les animations » (0 FPS au repos).
- **Audio PCM Kotlin pur & Haptique calibrée** (`PubSoundEngine.kt`, `PubHaptics.kt`) : synthèse `AudioTrack.MODE_STATIC` (11 événements, préchauffe asynchrone, respect du mode silencieux système), profils `VibrationEffect` différenciés, slider de volume, **Mode Pub silencieux (haptique seul)** et bouton **Tester cloche & haptique** dans `SettingsScreen`.
- **Batterie & Mode Compteur** : éco dimming après `90 s` avec **premier tap anti-fausse-frappe** (`game_eco_wake_hint`) et bouton de mise en veille manuelle bougie (`☾`).
- **`RulesScreen` & calculateur Checkout multi-routes** : codex dépliable des 8 variantes (+ Custom) et `CheckoutCalculator.suggestRoutes(...)` avec double préféré (`D20/D16/D12/D8`), pré-rempli automatiquement depuis `[?]` en pleine partie.
- **`InfoScreen`** (standard développeur Antoine « Crock » Hory) : `antoinehory.fr`, `contact@antoinehory.fr`, PayPal, Play Store 5⭐, `pub:Crock`, 6 icônes vectorielles XML réseaux sociaux, version dynamique et résumé confidentialité.
- **i18n complète en 5 langues** (`en` défaut, `fr`, `de`, `es`, `pt`) + `res/xml/locales_config.xml` + `LocaleHelper` (API 33+ `LocaleManager` / API 29–32 `SharedPreferences` + `wrapContext`) + localisation de toutes les puces/enums (`LocalizedLabels.kt`) et accessibilité `VisitDartPips`.
- **Tests & Release** : **45/45 tests unitaires JVM verts** (`CheckoutCalculatorTest` étendu multi-routes) et build Release R8 complet (`:app:assembleRelease`) vert.

## [0.2.0] - Lot 2 : 8 Variantes, Éditeur Custom, Bots IA, Persistance Room & Statistiques
- **Catalogue complet des 8 variantes + Éditeur Custom** (`domain/rules/handlers/`) : `AroundTheClockRuleHandler` (ordres, bonus saut Double/Triple, filtres anneaux), `ShanghaiRuleHandler` (victoire instantanée Shanghai), `KillerRuleHandler` (numéro personnel unique, vies, suicide optionnel), `HalveItRuleHandler` (séquence configurable, pénalité %), `Bobs27RuleHandler` (séquence D1..D20 + DBull, élimination ou entraînement), `HighScoreRuleHandler` (bonus multiplicateurs optionnel) et `CustomRuleHandler` (`COUNTDOWN`, `ACCUMULATION`, `CLOSURE`, `SEQUENCE`).
- **Bots IA Pub** (`PubBotPolicy`) : 4 niveaux alignés sur `DifficultyLevel` avec personnalités pub (`Paddy`, `Murphy`, `Seamus`, `MacNamara`), ciblage tactique sur les 9 modes et rythme réglable (`FAST` / `NORMAL` / `RELAXED`).
- **Persistance locale Room 100 % offline** (`AppDatabase` v1 + KSP + DTO `kotlinx.serialization`) : sauvegarde/reprise automatique des parties depuis l'accueil, statistiques humaines strictement séparées **Virtuel vs Mode Compteur** (3DA, First-9, checkout max, 180s/140+/100+, segments, Heatmap 400 impacts), et favoris nommés de règles CRUD.
- **Préférences DataStore & `SettingsScreen`** : sensibilité de confort gyro (`0.5×–2.0×`), mode tactile pur, mode gaucher/droitier, halo cible recommandée, réalisme physique, difficulté par défaut, rythme bots, `keepScreenOn` séparé et **éco dimming 90 s** en Mode Compteur.
- **`StatsScreen`** : onglets **Virtuel / Compteur Réel / Comparer**, courbes Compose `Canvas` (évolution 3DA, **Heatmap d'impacts sur la cible**, répartition des segments), historique dépliable volée par volée et réinitialisation sécurisée.
- **Améliorations bonus intégrées** : personnalités de bots, halo émeraude/laiton de cible recommandée sur `DartboardCanvas`, comparaison côte à côte Virtuel vs Compteur et gestion rapide des Favoris (1-tap, éditer, dupliquer, supprimer) sur `HomeScreen`.
- **Tests** : **42/42 tests unitaires JVM verts** + **4/4 tests instrumentés Room verts** sur `emulator-5554`.

## [0.1.0] - Lot 1 : Socle, Moteur Pur (X01 & Cricket), Capteurs 1 Main, Canvas 2.5D & Mode Compteur
- Initialisation complète du projet Android (`fr.antoinehory.greenbeedarts`, SDK 37, AGP 9.5.3, R8 global, Splash Screen Android 12+, Edge-to-Edge).
- Icône adaptative XML « Médaillon Abeille & Cible » et architecture cosmétique `CosmeticLoadout` (`GREEN_BEE_CLASSIC`, `BEENNESS_BRASS`, `IRISH_PUB_DARK`).
- Moteur Kotlin pur isolé (`domain/`) : géométrie officielle WDF/PDC, balistique 2.5D (rebonds fils, collisions *Robin Hood*, 4 niveaux de difficulté), `DartRuleEngine` unifié avec `Undo` illimité, `X01RuleHandler`, `CricketRuleHandler` et `CheckoutCalculator`.
- Contrôleur capteur `AimSensorController` (`TYPE_GAME_ROTATION_VECTOR`, calibration relative, filtre passe-bas, anti-recul `80 ms`, fallback tactile et arrêt batterie hors visée).
- UI Pub Irlandais × *Beenness* fidèle à la maquette : `HomeScreen`, `SetupScreen`, `GameScreen` (plaque laiton rivetée + pinte *Beenness* + mode Gaucher, ardoise craie X01/Cricket, cible 2.5D + halo checkout, loupe ×2.5 cerclée laiton sur appui long en Mode Compteur + barre `MISS`/`BULL`/`DBULL`/`UNDO`/`VOLÉE SUIV.`).
- 25 tests unitaires JVM verts (`DartboardGeometryTest`, `DartBallisticsEngineTest`, `CheckoutCalculatorTest`, `X01RuleHandlerTest`, `CricketRuleHandlerTest`).
- Passe de finition visuelle Lot 1 (vérifiée sur `emulator-5554` et previews Compose) : icône/médaillon Abeille & Cible simplifié fort contraste (ailes ivoire, abdomen noir/or, halo sombre), pinte tulipe *Beenness* redessinée en Bézier (stout dégradée rubis/ébène, mousse crème bombée, fond de verre épais, crochet *sweet spot* externe), barre supérieure `38.dp` épurée centrée optiquement, **hauteurs figées à 0 px de décalage** en X01 et Cricket, et **3 grands symboles craie/laiton** encerclés à la fermeture des nombres au Cricket.

## [Unreleased] - Initialisation des Sources de Vérité
- Définition complète de l'architecture (`AGENTS.md`, `docs/ARCHITECTURE.md`, `docs/CODING_STANDARDS.md`, `docs/DECISIONS.md`, `docs/ROADMAP.md`, `docs/PLAY_GAMES_SPEC.md`).
- Spécification du moteur universel 8 variantes + éditeur custom, du tir à 1 main par capteurs (*Beenness*), du Mode Compteur avec loupe sur appui long, de Google Play Jeux v2 complet (25 succès / 6 classements / 8 événements / Snapshots), de Nearby Connections et du générateur Gradle d'assets Play Store en 5 langues (`en`, `fr`, `de`, `es`, `pt`).
