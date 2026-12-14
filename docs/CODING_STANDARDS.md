# CODING_STANDARDS.md — Standards de Code & Best Practices (Green Bee Darts)

> Conventions de code, idiomes Kotlin/Compose, performance Canvas 2.5D, gestion capteurs/batterie et règles de qualité obligatoires pour **Green Bee Darts**.

---

## 1. Conventions Kotlin & Pureté du Domaine

- **Langue du code** :
  - Identifiants (classes, fonctions, propriétés, colonnes SQL, clés JSON) en **anglais** clair (`DartRuleEngine`, `DartboardGeometry`, `CheckoutCalculator`, `BeennessPowerSlider`).
  - Documentation KDoc et commentaires explicatifs en **français**.
- **Pureté absolue de `domain/`** :
  - Aucun import `android.*`, `androidx.*` ou `com.google.*` dans `domain/`.
  - Toutes les variantes de règles, la géométrie WDF/PDC, la balistique 2.5D, l'IA bot, les succès et la fusion Cloud Snapshots doivent s'exécuter en quelques millisecondes sous `./gradlew :app:testDebugUnitTest`.
- **Immuabilité & Null-safety** :
  - Privilégier `val` et collections immuables (`List`, `Set`, `Map`) dans tous les états UI.
  - Proscrire `!!`. Utiliser `?:`, `let`, `require(...)` ou des retours anticipés.
- **Injection des sources non-déterministes** :
  - Injecter `Clock`, `Random` / `BallisticsRng` et `CoroutineDispatcher` dans les constructeurs avec valeurs par défaut pour garantir des tests déterministes à 100 %.
- **Gestion des erreurs** :
  - Utiliser des `sealed interface` explicites (`RuleValidationError`, `PlayGamesResult`, `MultiplayerError`).
  - Ne jamais avaler une `CancellationException`.

---

## 2. Capteurs, Batterie & Threading (Zéro ANR)

- **Main Thread réservé à l'UI** :
  - Room, DataStore, synthèse audio PCM, sérialisation Snapshots/Nearby et calculs d'IA s'exécutent sur `Dispatchers.IO` ou `Dispatchers.Default`.
- **Discipline stricte de `SensorManager`** :
  - Utiliser `Sensor.TYPE_GAME_ROTATION_VECTOR` avec `SensorManager.SENSOR_DELAY_GAME` **uniquement pendant la phase active de visée humaine en Mode Virtuel**.
  - **Désenregistrer immédiatement** le listener dès que la fléchette est lâchée, pendant le tour d'un bot, lors d'une pause (`ON_PAUSE`), ou dans tout le Mode Compteur.
  - Toujours vérifier `sensorManager.getDefaultSensor(Sensor.TYPE_GAME_ROTATION_VECTOR) != null` et basculer silencieusement sur le mode tactile en cas d'absence.
- **Optimisation Batterie en mode `keepScreenOn`** :
  - Appliquer `Modifier.keepScreenOn()` (ou `FLAG_KEEP_SCREEN_ON`) uniquement sur `GameScreen` lorsque le réglage utilisateur est actif.
  - Zéro `LaunchedEffect` à boucle infinie quand aucun lancer ni oscillation n'est en cours.
  - Implémenter le dimming doux (`screenBrightness = 0.15f`) après inactivité configurable en Mode Compteur + restauration immédiate à la sortie ou au toucher (`WindowManager.LayoutParams.BRIGHTNESS_OVERRIDE_NONE`).

---

## 3. Jetpack Compose, Canvas 2.5D & Ergonomie à 1 Main

- **State Hoisting strict** :
  - Séparer `XxxRoute(viewModel)` (`collectAsStateWithLifecycle()`) et `XxxScreen(uiState, onEvent, modifier)`.
- **Performance du `DartboardCanvas`** :
  - Pré-calculer les `Path`, coordonnées d'anneaux, angles de secteurs et styles de texte dans `remember(size, cosmeticLoadout)` — **zéro allocation d'objet à l'intérieur du bloc `drawWithCache` / `Canvas` à chaque frame**.
  - Mettre en cache le fond statique de la cible dans une couche graphique (`drawWithCache` / `rememberGraphicsLayer()`) afin que seul le réticule et la fléchette en vol soient redessinés à 60/120 fps.
  - Lire `CosmeticLoadout` depuis `BoardSkinSpec` / `DartSkinSpec` (jamais de couleurs codées en dur dans le dessin de la cible).
- **Ergonomie à 1 main (Portrait prioritaire)** :
  - Moitié supérieure : lecture seule (ardoise de score compacte + cible 2.5D).
  - Moitié inférieure : zone interactive au pouce (glissement *Beenness* vers le bas, bouton calibration `🎯`, bouton `UNDO` en Mode Compteur).
  - Support du mode **Droitier / Gaucher** inversant les boutons secondaires latéraux.
  - Respect strict de `WindowInsets.safeDrawing` (aucune commande sous la barre de geste système) et `enableEdgeToEdge()` avant `super.onCreate()`.
- **Loupe Appui Long (Mode Compteur)** :
  - Déclenchement fluide via `pointerInput` (`detectTapGestures` / gestionnaire bas niveau `awaitEachGesture`) : tap court = saisie immédiate ; maintien ≥ `220 ms` = affichage loupe décalée au-dessus du doigt (`-110.dp`) + tracking continu + validation au relâchement.

---

## 4. Audio PCM & Retours Haptiques

- **Zéro asset audio lourd** : tous les effets sonores (`PubSoundEngine`) sont synthétisés en PCM 16-bit Kotlin pur (`AudioTrack` en `MODE_STATIC` pré-généré en mémoire au démarrage sur `Dispatchers.Default` pour une latence quasi nulle `< 15 ms` à l'impact).
- Respecter le réglage `soundEnabled` et le mode silencieux système.

---

## 5. Persistance Room, Google Play Jeux v2 & Nearby

- **Room (Single Source of Truth)** :
  - Séparation stricte `@Entity` (`data/local/entity/`) et modèles `domain/`.
  - Toujours fournir des `Migration` explicites dès la v1+ (pas de `fallbackToDestructiveMigration` en production).
- **Google Play Jeux v2 (`GooglePlayGamesService`)** :
  - Initialiser `PlayGamesSdk.initialize(this)` dans `GreenBeeApplication.onCreate()`.
  - Encapsuler **tous** les clients (`GamesSignInClient`, `PlayersClient`, `AchievementsClient`, `LeaderboardsClient`, `EventsClient`, `SnapshotsClient`) derrière `PlayGamesService`.
  - **Anti-triche & Bots** : vérifier `actor.type == PlayerType.HUMAN` et `EligibilityScope` avant toute incrémentation de succès, soumission de classement ou événement.
  - **Blindage splits Play Store** : déclarer tous les IDs dans `res/values/games-ids.xml` uniquement avec `translatable="false"` et `tools:ignore="MissingTranslation"`, utiliser `@string/pgs_app_id` dans `AndroidManifest.xml`, et prévoir un fallback Kotlin vérifié en production.
  - **Snapshots Cloud** : résolution de conflit obligatoire par fusion déterministe (`CloudSaveMerger`), jamais par écrasement aveugle.
- **Nearby Connections (`NearbyTransport`)** :
  - Demander les permissions de proximité (`BLUETOOTH_*`, `NEARBY_WIFI_DEVICES`, `ACCESS_FINE_LOCATION` API 29–30) uniquement à l'entrée dans `LobbyScreen` avec écran pédagogique préalable.
  - Libérer systématiquement (`stopAdvertising()`, `stopDiscovery()`, `stopAllEndpoints()`) dans `onCleared()` et à la fermeture de session.

---

## 6. Générateur d'Assets Play Store & Build Release R8

- **Générateur déterministe sur JVM** :
  - La tâche Gradle `:app:generatePlayStoreAssets` doit fonctionner sur Windows/Linux/macOS sans appareil connecté ni émulateur.
  - Chaque texte généré passe par des assertions JUnit sur les quotas Google Play (`title ≤ 30`, `short ≤ 80`, `full ≤ 4000`, `releaseNotes ≤ 500`, `achievementName ≤ 100`, `achievementDesc ≤ 500`, aucune virgule interne dans les CSV Play Console).
- **Build Release R8** :
  - `isMinifyEnabled = true`, `isShrinkResources = true`, optimisation R8 globale (**jamais de `packageScope` partiel**).
  - Conserver `EdgeToEdge.enable*` dans `app/proguard-rules.pro` et contraindre `androidx.fragment:fragment:1.9.1+` pour la conformité Play Console API 35+.
