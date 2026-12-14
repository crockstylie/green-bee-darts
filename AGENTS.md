# AGENTS.md — Source de Vérité Principale (Green Bee Darts)

> **RÈGLE CRITIQUE POUR L'AGENT IA (ANTIGRAVITY) :**
> Ce fichier est ton point d'entrée obligatoire. Pour préserver ta fenêtre de contexte et garantir un code cohérent, **ne lis pas l'intégralité du codebase à l'aveugle**. Consulte d'abord cet index et uniquement le fichier de documentation ou le Skill correspondant à ta tâche.

---

## 1. Index des Sources de Vérité

| Fichier | Rôle | Quand le lire / mettre à jour ? |
| :--- | :--- | :--- |
| [`AGENTS.md`](./AGENTS.md) | Règles globales, stack technique, skills, pipeline assets, garde-fous | Au début de chaque tâche |
| [`docs/ARCHITECTURE.md`](./docs/ARCHITECTURE.md) | Architecture, moteur de règles fléchettes, physique 2.5D/capteurs, batterie, cosmétiques futurs, PGS v2, Nearby, générateur d'assets, cartographie des fichiers | Avant de créer/modifier une classe ou l'architecture |
| [`docs/CODING_STANDARDS.md`](./docs/CODING_STANDARDS.md) | Standards Kotlin/Compose, Canvas 2.5D, capteurs, batterie (`keepScreenOn`), audio PCM, Room, PGS v2, Nearby & générateur Gradle | Avant d'écrire ou refactoriser du code |
| [`docs/ROADMAP.md`](./docs/ROADMAP.md) | Découpage en 6 lots, état d'avancement (`[x]` / `[/]` / `[ ]`) | Au début et à la fin de chaque fonctionnalité |
| [`docs/DECISIONS.md`](./docs/DECISIONS.md) | Journal des décisions techniques (ADR) | Lors d'un choix technique ou d'un arbitrage |
| [`docs/PLAY_GAMES_SPEC.md`](./docs/PLAY_GAMES_SPEC.md) | Spécification exhaustive Google Play Jeux v2 : 25 Succès (1 000 XP), 6 Classements, 8 Événements, Snapshots Cloud & guide import ZIP | Lors de l'implémentation PGS v2 ou mise à jour Play Console |
| [`README.md`](./README.md) | Présentation générale du jeu, modes, stack et commandes Gradle (dont génération d'assets) | Lors d'un changement majeur de fonctionnalité ou de build |
| [`CHANGELOG.md`](./CHANGELOG.md) | Historique des versions et nouveautés | À chaque livraison de version ou de lot |
| [`PLAY_STORE.md`](./PLAY_STORE.md) | Textes Google Play Console traduits en 5 langues (`en`, `fr`, `de`, `es`, `pt`) + specs assets | Régénéré/vérifié avant chaque publication |
| [`docs/play_store_assets/RELEASE_NOTES_PLAY_CONSOLE.txt`](./docs/play_store_assets/RELEASE_NOTES_PLAY_CONSOLE.txt) | Notes de version Google Play Console multi-locales (≤ 500 car. / locale) | Régénéré à chaque montée de version ou livraison de Lot |
| [`POLITIQUE_DE_CONFIDENTIALITE.md`](./POLITIQUE_DE_CONFIDENTIALITE.md) | Politique de confidentialité officielle (100 % offline, zéro pub, zéro Firebase, capteurs, PGS v2, Nearby) | En cas d'évolution touchant aux données ou permissions |

---

## 2. Protocole d'Économie de Contexte & Pilotage

1. **Ciblage chirurgical** : Utilise la cartographie dans [`docs/ARCHITECTURE.md`](./docs/ARCHITECTURE.md) pour identifier directement le fichier concerné sans scanner tout le projet.
2. **Lectures partielles** : Utilise les outlines de fichiers (`view_file_outline`) ou des plages de lignes sur les fichiers volumineux.
3. **Avancement strict par Lot & Suggestions pré-Lot** :
   - Ne démarre pas le Lot `N+1` tant que les tests unitaires et la checklist du Lot `N` dans [`docs/ROADMAP.md`](./docs/ROADMAP.md) ne sont pas validés.
   - **Avant de coder un nouveau Lot**, propose brièvement à l'utilisateur 3 à 5 suggestions d'améliorations pertinentes (ergonomie 1 main, fun, pub *Beenness*, finition) pour ce lot afin qu'il valide le périmètre exact.
4. **Mise à jour continue** :
   - Dès qu'un nouveau fichier Kotlin est créé ou déplacé, mets à jour la cartographie dans [`docs/ARCHITECTURE.md`](./docs/ARCHITECTURE.md).
   - Dès qu'une étape est validée, coche-la dans [`docs/ROADMAP.md`](./docs/ROADMAP.md).
   - Dès qu'une décision structurante est prise, ajoute une entrée concise dans [`docs/DECISIONS.md`](./docs/DECISIONS.md).
   - À chaque livraison de Lot ou nouvelle version, mets à jour [`CHANGELOG.md`](./CHANGELOG.md), `ReleaseNotesCatalog.kt` et relance `./gradlew :app:generatePlayStoreAssets` pour régénérer à la volée les assets, textes, release notes et archives ZIP Play Console.

---

## 3. Skills Agentiques à Activer selon la Tâche

Avant d'implémenter l'un des sujets ci-dessous, **lis le fichier `SKILL.md` correspondant** via `read_file` pour appliquer les patterns officiels Android Studio :

| Domaine d'intervention | Skill à activer | Chemin du Skill |
| :--- | :--- | :--- |
| **Insets & Affichage plein écran** (Barres système, gestion Edge-to-Edge) | `edge-to-edge` | `~/.android-studio/skills/edge-to-edge/SKILL.md` |
| **Performance UI Compose** (Stabilité, recompositions cible `Canvas` 2.5D & économie batterie) | `jetpack-compose-performance` | `~/.android-studio/skills/jetpack-compose-performance/SKILL.md` |
| **Audit ANR & Threading** (Room, capteurs, audio PCM, PGS v2 Snapshots, Nearby Connections) | `anr-audit-and-fix` | `~/.android-studio/skills/anr-audit-and-fix/SKILL.md` |
| **UI Adaptative** (Portrait 1 main prioritaire, tablettes/grands écrans pour Mode Compteur) | `adaptive` | `~/.android-studio/skills/adaptive/SKILL.md` |
| **Tests Unitaires & UI** (JUnit moteur fléchettes, physique, bots, DAO Room, générateur d'assets) | `testing-setup` | `~/.android-studio/skills/testing-setup/SKILL.md` |

---

## 4. Stack Technique de Référence

- **Nom de l'application** : `Green Bee Darts`
- **Package racine / Namespace** : `fr.antoinehory.greenbeedarts`
- **SDK** : `minSdk = 29`, `targetSdk = 37`, `compileSdk = 37`
- **Langage & Build** : Kotlin `2.2.10`, AGP `9.5.1`, KSP `2.3.13`, Java 11, Version Catalog (`gradle/libs.versions.toml`)
- **Langues supportées (5)** : Français (`fr`), Anglais (`en`, langue par défaut Play Store), Allemand (`de`), Espagnol (`es`), Portugais (`pt`) — avec sélecteur in-app et `locales_config.xml`.
- **UI & Direction Artistique (Pub Irlandais × *Beenness*)** :
  - Jetpack Compose (BOM `2026.02.01`), Material 3, Edge-to-Edge activé (`GreenBeeTheme`).
  - Ambiance **Pub Irlandais chaleureux** : boiseries sombres (optimisées OLED/batterie), vert trèfle/abeille émeraude, laiton doré, ardoise craie, stout noire & mousse crème **Beenness** (jeu de mots Guinness + Bee).
  - Rendu **100 % natif Compose `Canvas`** (cible 2D vue de face haute précision + animation 2.5D de vol/perspective des fléchettes + jauge de tir façon pinte de Beenness) et `VectorDrawable` XML — **aucun moteur 3D ou librairie graphique lourde**.
  - Icône XML adaptative + Splash Screen Android 12+ (`androidx.core:core-splashscreen:1.2.0`).
  - **Architecture cosmétique prête pour le futur** : `CosmeticLoadout` (`BoardSkin`, `DartSkin`, `PubAmbience`) câblé dès la v1 avec le set par défaut *Green Bee Classic*, sans système de déblocage en v1 mais extensible sans refactor.
- **Audio & Haptique** :
  - Synthèse audio **PCM Kotlin pur** (`AudioTrack`, zéro fichier MP3/OGG lourd) : impact sisal, rebond métallique sur fil (*bounce-out*), collision fléchette (*Robin Hood*), son de pinte/cloche de pub, fanfare 180/Checkout.
  - Retours haptiques calibrés (`HapticFeedback` / `VibrationEffect`).
- **Persistance Locale (100 % Offline, Zéro Firebase)** :
  - AndroidX Room (`2.8.5` via KSP) : parties sauvegardées (reprise + historique complet volée par volée), statistiques détaillées, progression & compteurs infinis des 25 succès, favoris de règles personnalisées.
  - AndroidX DataStore Preferences (`1.1.3`) : réglages capteurs (sensibilité de confort, calibration, mode gaucher/droitier, fallback tactile), réalisme physique (fils/collisions), audio/haptique, `keepScreenOn` + mode éco batterie, langue active.
- **Capteurs & Contrôles à 1 main** :
  - `Sensor.TYPE_GAME_ROTATION_VECTOR` (fusion gyroscope + accéléromètre sans dérive magnétique), filtre passe-bas, verrouillage anti-recul (`60–80 ms` avant relâchement), fallback tactile pur automatique si capteur absent ou désactivé.
- **Google Play Jeux v2 (Maximum de fonctionnalités)** :
  - `com.google.android.gms:play-services-games-v2` : Auth silencieuse + Profil joueur, **25 Succès** (1 000 XP, standards/incrémentiels/secrets + compteurs infinis locaux), **6 Classements**, **8 Événements**, **Sauvegarde Cloud (Snapshots)** avec fusion sans conflit, UI native Play Jeux.
- **Multijoueur Local sans Internet** :
  - **Pass & Play** (2 à 8 joueurs humains/bots sur un appareil) + **Google Nearby Connections** (`com.google.android.gms:play-services-nearby`, `P2P_STAR`) pour Jeu Virtuel ET Mode Compteur partagé.
- **Générateur d'Assets Play Store & Play Console à la volée** :
  - Tâche Gradle `./gradlew :app:generatePlayStoreAssets` exécutant une suite JVM (`app/src/test/.../tools/PlayStoreAssetGeneratorTest.kt`) générant : icône `512×512`, bannière `1024×500`, screenshots `1080×1920` dans les 5 langues, textes `PLAY_STORE.md` + metadata par langue, `RELEASE_NOTES_PLAY_CONSOLE.txt` multi-locales, 25 icônes de succès + CSV + archives `.zip` Play Console, et icônes Classements/Événements.

---

## 5. Garde-Fous Critiques (Résumé)

> Pour le détail complet des règles de code, consulter [`docs/CODING_STANDARDS.md`](./docs/CODING_STANDARDS.md).

1. **Isolation stricte du domaine (`domain/`)** : Le moteur de règles (`DartRuleEngine`), la géométrie de cible (`DartboardGeometry`), la physique balistique (`DartBallisticsEngine`), les bots IA (`DartBotPolicy`), l'aide au checkout (`CheckoutCalculator`) et l'évaluateur de succès (`AchievementEvaluator`) doivent être du **Kotlin pur sans aucun import `android.*`**, testables à 100 % sur JVM.
2. **Moteur unique Jeu Virtuel + Mode Compteur** : Le Mode Compteur (cible réelle avec cible cliquable + appui long loupe) alimente exactement le même `DartRuleEngine` que le Jeu Virtuel. Toutefois, les succès/classements d'adresse virtuelle sont strictement verrouillés au mode virtuel humain (`EligibilityScope.VIRTUAL_ONLY`) pour empêcher toute triche.
3. **Zéro Firebase, Zéro Pub, Zéro Donnée Privée** : Aucun SDK publicitaire, aucun Analytics tiers, aucun backend Firebase. Tout est 100 % offline ; les seuls services optionnels sont Google Play Jeux v2 et Nearby Connections.
4. **Batterie maîtrisée en mode `keepScreenOn`** : Arrêt immédiat des capteurs hors phase de visée (jamais actifs en Mode Compteur, en menu ou pendant le tour d'un bot), boucle d'animation `Canvas` strictement événementielle (0 FPS forcé au repos), dimming intelligent après inactivité sur tableau de score, palette sombre à faible luminance OLED.
5. **Blindage Play Jeux v2 contre les splits Play Store (ADR-011)** : Toutes les clés Play Jeux dans `res/values/games-ids.xml` portent `translatable="false"` sans doublon dans `values-fr/en/de/es/pt/`. `AndroidManifest.xml` utilise `@string/pgs_app_id` avec repli Kotlin sécurisé.
6. **R8 complet en Release (ADR-010)** : Ne jamais restreindre `optimization` avec un `packageScope` partiel dans `app/build.gradle.kts` pour éviter tout `IllegalAccessError` sur `kotlin.sequences.*` au démarrage en Release.
7. **Zéro dépendance lourde** : Aucun moteur 3D (Unity/LibGDX), aucune librairie d'animation lourde (Lottie), aucun fichier audio compressé volumineux.
