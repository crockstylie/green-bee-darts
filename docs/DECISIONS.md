# DECISIONS.md — Journal des Décisions Techniques (ADR) — Green Bee Darts

> Ce fichier consigne les arbitrages structurants d'architecture, de gameplay, de physique, de distribution et de qualité pour **Green Bee Darts**.

---

## ADR-001 : Identité du projet — « Green Bee Darts » (`fr.antoinehory.greenbeedarts`)
- **Date** : 2026-12-14
- **Contexte** : Concevoir un jeu mobile de fléchettes + compteur complet à identité chaleureuse de **pub irlandais** servant de la **Beenness** (jeu de mots *Guinness* + *Bee*), lisible à l'international dans 5 langues (`en`, `fr`, `de`, `es`, `pt`).
- **Décision** : Nommer l'application **Green Bee Darts** (15 / 30 car. Play Store) avec le package `fr.antoinehory.greenbeedarts`.
- **Conséquences** : Identité mémorable, cohérence forte entre le thème pub/abeille verte, la jauge de tir façon pinte de Beenness et les assets Play Store.

## ADR-002 : Contrôle à 1 main via `TYPE_GAME_ROTATION_VECTOR` + Jauge *Beenness* + Anti-recul
- **Date** : 2026-12-14
- **Contexte** : Jouer à une main avec la cible en haut et le tir au pouce en bas expose à trois risques : la dérive du gyroscope brut, le bruit de l'accéléromètre brut, et le sursaut physique du téléphone au moment où le pouce relâche l'écran.
- **Décision** :
  1. Utiliser le capteur virtuel fusionné `Sensor.TYPE_GAME_ROTATION_VECTOR` (sans magnétomètre) avec calibration relative.
  2. Verrouiller la position de visée sur une fenêtre glissante `[t - 80ms, t - 40ms]` avant le relâchement pour annuler le recul du pouce.
  3. Fournir un fallback tactile pur automatique si le capteur est absent (ou par choix utilisateur).
- **Conséquences** : Visée fluide, précise et jouable dans toutes les postures (debout, assis, transports).

## ADR-003 : Dissociation Sensibilité de Confort vs Niveaux de Difficulté
- **Date** : 2026-12-14
- **Contexte** : Faire varier la sensibilité du gyroscope avec la difficulté détériore le confort de prise en main et donne une sensation de bug.
- **Décision** : Laisser la sensibilité des capteurs en réglage de confort utilisateur, et faire varier les 4 niveaux de difficulté (*Facile*, *Normal*, *Difficile*, *Légende du Pub*) sur l'oscillation naturelle (*sway*), l'aide visuelle de réticule, la largeur du *sweet spot* de puissance (+ fatigue) et la dispersion des bots IA.
- **Conséquences** : Courbe de progression juste, intuitive et amusante (notamment l'effet « 3 pintes de Beenness » en *Légende du Pub*).

## ADR-004 : Moteur Universel Unique (`DartRuleEngine`) pour Jeu Virtuel & Mode Compteur
- **Date** : 2026-12-14
- **Contexte** : L'application propose 8 variantes majeures + un éditeur de règles custom, jouables à la fois en virtuel et sur cible physique réelle.
- **Décision** : Unifier toute la logique métier dans `DartRuleEngine` (Kotlin pur) recevant des `DartSegment` indifféremment du moteur balistique ou de la cible cliquable (avec loupe de précision sur appui long). Dissocier l'éligibilité des succès/classements via `EligibilityScope` (`VIRTUAL_ONLY`, `SCORER_ONLY`, `ANY_MODE`).
- **Conséquences** : Zéro duplication de règles, parité 100 % des fonctionnalités (checkout, stats, Undo, Nearby), et intégrité totale des classements Play Jeux.

## ADR-005 : Réalisme Physique (Rebonds & Collisions) Activable/Désactivable
- **Date** : 2026-12-14
- **Contexte** : Les rebonds sur fils métalliques (*bounce-outs*) et collisions entre fléchettes (*Robin Hood*) enrichissent le réalisme du pub mais peuvent frustrer certains joueurs occasionnels.
- **Décision** : Implémenter une géométrie WDF/PDC exacte avec fils et collisions dans `DartBallisticsEngine`, mais exposer deux bascules explicites (`wireBounceEnabled`, `dartCollisionEnabled`) dans les réglages et la création de partie.
- **Conséquences** : Expérience authentique par défaut, configurable à la carte.

## ADR-006 : Stratégie Batterie Stricte pour `keepScreenOn`
- **Date** : 2026-12-14
- **Contexte** : En Mode Compteur ou en longues sessions Pass & Play, l'écran reste allumé longtemps, ce qui peut drainer la batterie si les capteurs ou le rendu tournent en continu.
- **Décision** : Désenregistrer les capteurs hors phase de visée active, mettre en cache la cible dans `drawWithCache` (0 FPS forcé au repos), adopter une palette pub sombre AMOLED, et ajouter un mode éco abaissant la luminosité de la fenêtre après `90 s` d'inactivité en Mode Compteur.
- **Conséquences** : Autonomie préservée sur de vraies soirées fléchettes au pub.

## ADR-007 : Architecture Cosmétique Extensible sans Déblocage en v1
- **Date** : 2026-12-14
- **Contexte** : Garder une v1 focalisée sans développer de boutique/progression cosmétique, tout en préparant son ajout futur.
- **Décision** : Injecter `CosmeticLoadout` (`BoardSkinSpec`, `DartSkinSpec`, `PubAmbienceSpec`) dans tous les composants Canvas dès le Lot 1 (avec l'unique set `GREEN_BEE_CLASSIC` actif en v1) et réserver le champ `unlockedCosmeticIds` dans le schéma de sauvegarde Cloud.
- **Conséquences** : Ajout de futurs cosmétiques en v2+ sans aucun refactor du moteur graphique ni migration destructive.

## ADR-008 : Rendu Natif Compose Canvas 2.5D & Audio PCM Pur (Zéro Dépendance Lourde)
- **Date** : 2026-12-14
- **Contexte** : Maintenir un APK léger, rapide et fluide à 60/120 fps sans moteur 3D ni fichiers audio volumineux.
- **Décision** : Dessiner la cible 2D, la perspective 2.5D des fléchettes et la jauge *Beenness* en Compose `Canvas` pur, et synthétiser tous les bruitages en PCM 16-bit (`AudioTrack` en `MODE_STATIC`).
- **Conséquences** : Temps de build rapide, latence audio < 15 ms, APK compact.

## ADR-009 : 100 % Offline, Zéro Firebase & Maximum Google Play Jeux v2
- **Date** : 2026-12-14
- **Contexte** : Garantir zéro coût serveur, zéro collecte de données privées, zéro pub et exploiter tout le potentiel natif de Google Play Jeux v2.
- **Décision** : Aucun backend Firebase. Implémenter l'ensemble des piliers PGS v2 : Auth silencieuse, Profil joueur, 25 Succès (1 000 XP + compteurs infinis locaux), 6 Classements, 8 Événements et Sauvegarde Cloud via **Snapshots** (`SnapshotsClient`) avec fusion déterministe sans conflit. Couvrir le multijoueur local hors-ligne par **Pass & Play** et **Google Nearby Connections** (`P2P_STAR`).
- **Conséquences** : Sauvegarde multi-appareils gratuite sans backend, respect maximal de la vie privée et fonctionnement complet hors-ligne.

## ADR-010 : Optimisation R8 Globale sans `packageScope` Partiel
- **Date** : 2026-12-14
- **Contexte** : Retour d'expérience critique d'un crash Release ART (`IllegalAccessError` sur `kotlin.sequences.*`) causé par un `packageScope` R8 partiel sous AGP 9.
- **Décision** : Activer l'optimisation R8 globale en Release sans restriction `packageScope`, conserver `EdgeToEdge.enable*` dans `proguard-rules.pro` et forcer `androidx.fragment:fragment:1.9.1+`.
- **Conséquences** : AAB/APK Release stable et conforme aux contrôles Play Console API 35+.

## ADR-011 : Blindage des Identifiants Play Jeux v2 contre les Splits de Langue Play Store
- **Date** : 2026-12-14
- **Contexte** : Les splits localisés Play Store (`split_config.<lang>.apk`) peuvent réinjecter d'anciens placeholders si des clés PGS existent dans des dossiers traduits.
- **Décision** : Isoler tous les IDs PGS dans `res/values/games-ids.xml` uniquement avec `translatable="false"` et `tools:ignore="MissingTranslation"`, utiliser `@string/pgs_app_id` dans le Manifest et intégrer un repli déterministe en Kotlin dans `GooglePlayGamesService`.
- **Conséquences** : Immunité totale aux caches de traduction de la Play Console sur les 5 langues.

## ADR-012 : Internationalisation Native en 5 Langues (`en`, `fr`, `de`, `es`, `pt`)
- **Date** : 2026-12-14
- **Contexte** : Cible forte en Europe (notamment Royaume-Uni, Irlande, Allemagne, France, Espagne, Portugal) où la culture pub/fléchettes est très populaire.
- **Décision** : Supporter nativement 5 langues (`en`, `fr`, `de`, `es`, `pt`) dans l'app, le Play Store et les archives Play Jeux, avec `en-US` comme langue par défaut Play Store.
- **Conséquences** : Vocabulaire fléchettes authentique dans chaque marché clé (*Double Out*, *Checkout*, *Leg*, *Doppel-Out*, *Cierre*, etc.).

## ADR-013 : Générateur d'Assets Play Store & Play Console à la Volée via Gradle / Tests JVM
- **Date** : 2026-12-14
- **Contexte** : Générer manuellement icônes, bannières, screenshots dans 5 langues, release notes multi-locales et ZIP de succès à chaque mise à jour est chronophage et source d'erreurs de quotas.
- **Décision** : Intégrer un générateur déterministe JVM (`PlayStoreAssetGeneratorTest`) exposé par la tâche Gradle `./gradlew :app:generatePlayStoreAssets`, produisant tous les visuels PNG, les textes validés par assertions, les Release Notes XML et les archives `.zip` Play Console en une seule commande.
- **Conséquences** : Publications rapides, reproductibles et sans erreur de format Play Console.

## ADR-014 : Protocole de Suggestions Pré-Lot & Alignement `InfoScreen` Développeur
- **Date** : 2026-12-14
- **Contexte** : Assurer une identité développeur homogène avec les autres applications du catalogue (`pub:Crock`) et un pilotage collaboratif lot par lot.
- **Décision** : Reprendre le modèle `InfoScreen` (Antoine Crock HORY, `antoinehory.fr`, `contact@antoinehory.fr`, `paypal.me/kuroku`, notation 5 ⭐, 6 icônes vectorielles réseaux sociaux) aux couleurs Pub *Green Bee*, et soumettre 3 à 5 suggestions ciblées avant de coder chaque nouveau Lot.
- **Conséquences** : Finition homogène sur tout le portfolio Google Play.

## ADR-015 : Gyroscope 3D en Repère Local (`R_ref^T * R_curr`), Auto-Calibration au Toucher & Pinte Pleine / Mousse Débordante
- **Date** : 2026-12-18
- **Contexte** : Retour terrain sur le ressenti de tir : (1) `SensorManager.getOrientation` subissait un *gimbal lock* sévère (inversion du tangage et saut de `±180°` du roulis) lorsque le smartphone était tenu verticalement (« debout » à ~90° ou incliné en arrière dans un canapé) ; (2) appuyer sur un bouton `CALIBRER` séparé décalait la prise en main avant de revenir sur le rail ; (3) le palet, la pinte *Beenness*, la mire, le zoom et les fléchettes plantées manquaient de lisibilité et de plaisir tactile.
- **Décision** :
  1. Calculer la visée directement par matrice relative dans le repère local 3D de référence (`R_rel = R_ref^T * R_curr`), garantissant zéro singularité quelle que soit l'inclinaison du joueur, et déclencher la calibration automatiquement dès le poser du pouce sur le rail de tir (suppression du bouton `CALIBRER`).
  2. Aligner le maximum de l'optimum sur la **pinte *Beenness* 100 % pleine à ras bord** (verre tulipe 3D en unités `dp` avec blason abeille + sérigraphie dorée sous reflet verrier) et faire déborder/couler la mousse sur les bords extérieurs au-delà de l'optimum, accompagné d'un palet sculpté `46.dp` et de micro-crans haptiques progressifs (`PRIMITIVE_LOW_TICK` / `PRIMITIVE_CLICK`).
  3. Ajouter un zoom caméra GPU fluide (`×1.90`) avec mire double-contraste réactive lors de l'armement en Mode Virtuel, porter la loupe du Mode Compteur à `×3.8` (`148.dp`), et redessiner les fléchettes 2.5D avec fût torpille cylindrique et empennage cruciforme 4 ailettes.
- **Conséquences** : Prise en main immédiate dans toutes les postures (debout, assis, affalé dans un canapé), lecture instinctive de la puissance sans quitter la cible des yeux et rendu pub nettement plus qualitatif.
