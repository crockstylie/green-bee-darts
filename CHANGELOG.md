# 📋 Changelog — Green Bee Darts

Toutes les modifications notables apportées à ce projet sont documentées dans ce fichier.
Le format est basé sur [Keep a Changelog](https://keepachangelog.com/fr/1.0.0/).

---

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
