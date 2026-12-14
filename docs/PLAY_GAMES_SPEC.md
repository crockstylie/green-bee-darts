# PLAY_GAMES_SPEC.md — Spécification Complète Google Play Jeux v2 (Green Bee Darts)

> Référentiel unique des **25 Succès (1 000 XP exacts)**, **6 Classements**, **8 Événements** et de la **Sauvegarde Cloud (Snapshots)** pour Google Play Console et le générateur automatisé `./gradlew :app:generatePlayStoreAssets`.

---

## 1. Règles d'Intégrité & Anti-Triche (`EligibilityScope`)

Chaque succès, classement ou événement porte une portée stricte :
- **`VIRTUAL_ONLY`** : déclenchable **uniquement** par un joueur **humain** en **Jeu Virtuel** (empêche de tricher un 180 ou un 9-Darter en cliquant manuellement en Mode Compteur).
- **`SCORER_ONLY`** : spécifique au **Mode Compteur** sur cible réelle.
- **`ANY_MODE`** : valide en Jeu Virtuel comme en Mode Compteur (ex. terminer une partie, explorer les variantes, jouer en multijoueur).
- **Règle Bots absolue** : les actions d'un Bot IA ne débloquent ni n'incrémentent **jamais** aucun succès, classement ou événement.
- **Compteurs Infinis Locaux** : dans Room (`AchievementEntity`), chaque succès maintient `lifetimeCount` même après déblocage Play Jeux, avec 5 rangs de maîtrise locaux : *Cuivre (×1)* → *Laiton (×5)* → *Argent (×15)* → *Or (×50)* → *Beenness Reserve (×100)*.

---

## 2. Les 25 Succès Google Play Jeux (Total = 1 000 XP exact)

> **Contrainte CSV Play Console** : aucun nom ni aucune description ne doit contenir de virgule `,` afin de garantir un import ZIP propre dans `AchievementsMetadata.csv` et `AchievementsLocalizations.csv`.

| # | Clé XML (`games-ids.xml`) | Nom (FR / EN) | Description (FR) | Type | Étapes | État initial | Portée | XP |
| :-: | :--- | :--- | :--- | :---: | :-: | :---: | :---: | :-: |
| **01** | `achievement_first_pour` | **Première Pinte** / *First Pour* | Terminer votre toute première partie au Green Bee Pub. | Standard | — | Révélé | `ANY_MODE` | **25** |
| **02** | `achievement_on_the_oche` | **Sur l'Oche** / *On the Oche* | Marquer au moins 60 points en une volée en mode virtuel. | Standard | — | Révélé | `VIRTUAL_ONLY` | **25** |
| **03** | `achievement_ton_up` | **Ton Up!** / *Ton Up!* | Marquer 100 points ou plus en une seule volée de X01. | Standard | — | Révélé | `VIRTUAL_ONLY` | **25** |
| **04** | `achievement_ton40` | **Ton-40** / *Ton-40* | Marquer 140 points ou plus en une seule volée de X01. | Standard | — | Révélé | `VIRTUAL_ONLY` | **50** |
| **05** | `achievement_one_hundred_and_eighty` | **ONE HUNDRED AND EIGHTY!** | Planter trois Triple 20 dans la même volée (180 pts). | Standard | — | Révélé | `VIRTUAL_ONLY` | **75** |
| **06** | `achievement_bee_sting_bull` | **Piqûre au Cœur** / *Bee Sting Bull* | Planter une fléchette en plein Double Bull (50 pts). | Standard | — | Révélé | `VIRTUAL_ONLY` | **25** |
| **07** | `achievement_hat_trick` | **Hat Trick** / *Hat Trick* | Planter trois Bulls (25 ou 50) au cours de la même volée. | Standard | — | Révélé | `VIRTUAL_ONLY` | **50** |
| **08** | `achievement_ton_checkout` | **Ton+ Checkout** / *Ton+ Checkout* | Conclure une manche de X01 avec un checkout de 100 pts ou plus. | Standard | — | Révélé | `VIRTUAL_ONLY` | **50** |
| **09** | `achievement_the_big_fish` | **The Big Fish** / *The Big Fish* | Réussir le checkout parfait à 170 (T20 - T20 - Double Bull). | Standard | — | **Secret** | `VIRTUAL_ONLY` | **50** |
| **10** | `achievement_ninedarter_legend` | **Légende des 9 Fléchettes** / *Nine-Darter Legend* | Remporter une manche de 501 Double Out en exactement 9 fléchettes. | Standard | — | **Secret** | `VIRTUAL_ONLY` | **100** |
| **11** | `achievement_robin_hood` | **Robin des Bois** / *Robin Hood* | Toucher une fléchette déjà plantée avec les collisions activées. | Standard | — | **Secret** | `VIRTUAL_ONLY` | **25** |
| **12** | `achievement_curse_of_the_wire` | **Maudit Fil de Fer** / *Curse of the Wire* | Subir un rebond métallique (bounce-out) avec le réalisme activé. | Standard | — | Révélé | `VIRTUAL_ONLY` | **25** |
| **13** | `achievement_cricket_master` | **Maître du Cricket** / *Cricket Master* | Remporter une partie de Cricket. | Standard | — | Révélé | `VIRTUAL_ONLY` | **25** |
| **14** | `achievement_white_horse` | **White Horse** / *White Horse* | Fermer trois triples ouverts distincts en une volée de Cricket. | Standard | — | Révélé | `VIRTUAL_ONLY` | **50** |
| **15** | `achievement_around_the_pub` | **Tour du Pub** / *Around the Pub* | Terminer une partie complète de Tour du monde. | Standard | — | Révélé | `VIRTUAL_ONLY` | **25** |
| **16** | `achievement_shanghai_express` | **Shanghai Express** / *Shanghai Express* | Réussir un Shanghai (Simple + Double + Triple du numéro actif). | Standard | — | Révélé | `VIRTUAL_ONLY` | **50** |
| **17** | `achievement_pub_killer` | **Killer du Comptoir** / *Pub Killer* | Remporter une partie de Killer. | Standard | — | Révélé | `VIRTUAL_ONLY` | **25** |
| **18** | `achievement_unscathed_halveit` | **Sans Coupure** / *Unscathed Halve-It* | Terminer un Halve-It sans jamais voir votre score divisé par deux. | Standard | — | Révélé | `VIRTUAL_ONLY` | **50** |
| **19** | `achievement_bobs_27_survivor` | **Survivant de Bob** / *Bob's 27 Survivor* | Terminer une partie complète de Bob's 27 avec un score positif. | Standard | — | Révélé | `VIRTUAL_ONLY` | **50** |
| **20** | `achievement_chalk_keeper` | **Arbitre de Pub** / *Chalk Keeper* | Arbitrer 10 parties complètes grâce au Mode Compteur réel. | **Incrémentiel** | **10** | Révélé | `SCORER_ONLY` | **25** |
| **21** | `achievement_beenness_legend` | **Légende de la Beenness** / *Beenness Legend* | Battre un bot IA en difficulté Légende du Pub. | Standard | — | Révélé | `VIRTUAL_ONLY` | **50** |
| **22** | `achievement_steady_hand` | **Main de Chirurgien** / *Steady Hand* | Gagner une partie en Difficile ou Légende avec la visée capteurs. | Standard | — | Révélé | `VIRTUAL_ONLY` | **50** |
| **23** | `achievement_pub_regular` | **Habitué du Green Bee** / *Pub Regular* | Lancer 1 000 fléchettes en mode virtuel. | **Incrémentiel** | **1000** | Révélé | `VIRTUAL_ONLY` | **25** |
| **24** | `achievement_a_round_for_friends` | **Tournée Générale** / *A Round for Friends* | Terminer une partie multijoueur Pass & Play ou Nearby. | Standard | — | Révélé | `ANY_MODE` | **25** |
| **25** | `achievement_rule_connoisseur` | **Connaisseur de Règles** / *Rule Connoisseur* | Remporter au moins une partie dans 5 variantes différentes. | **Incrémentiel** | **5** | Révélé | `ANY_MODE` | **25** |

*(Vérification : 13 × 25 XP + 10 × 50 XP + 1 × 75 XP + 1 × 100 XP = **1 000 XP exacts**.)*

---

## 3. Les 6 Classements Google Play Jeux (`LeaderboardsClient`)

Tous les classements sont strictement réservés aux joueurs **humains** en **Jeu Virtuel** (`VIRTUAL_ONLY`).

| # | Clé XML (`games-ids.xml`) | Nom (FR / EN) | Format Play Console | Ordre | Détail technique |
| :-: | :--- | :--- | :--- | :---: | :--- |
| **01** | `leaderboard_best_high_score` | **Meilleur High Score** / *Best High Score* | Numérique entier | Décroissant | Score final sur 7 volées (standard) |
| **02** | `leaderboard_best_501_3dart_average` | **Meilleure Moyenne 3DA (501)** / *Best 501 3-Dart Average* | Numérique **2 décimales** | Décroissant | Envoyé en centièmes (`(avg * 100).toLong()`, ex. `82.45` → `8245`) sur partie gagnée 501 |
| **03** | `leaderboard_fastest_501_darts` | **501 le plus rapide (Fléchettes)** / *Fastest 501 (Darts)* | Numérique entier | **Croissant** | Nombre minimal de fléchettes pour finir un 501 Double Out (`min = 9`) |
| **04** | `leaderboard_total_180s` | **Total de 180** / *Total 180s* | Numérique entier | Décroissant | Cumul à vie du joueur |
| **05** | `leaderboard_bobs_27_high_score` | **Record Bob's 27** / *Bob's 27 High Score* | Numérique entier | Décroissant | Meilleur score final positif à Bob's 27 |
| **06** | `leaderboard_pub_legend_wins` | **Victoires Légende du Pub** / *Pub Legend Wins* | Numérique entier | Décroissant | Cumul à vie des victoires face au bot `PUB_LEGEND` |

---

## 4. Les 8 Événements Google Play Jeux (`EventsClient`)

| # | Clé XML (`games-ids.xml`) | Nom (FR / EN) | Déclencheur |
| :-: | :--- | :--- | :--- |
| **01** | `event_darts_thrown` | **Fléchettes lancées** / *Darts Thrown* | Chaque volée virtuelle humaine (`+nbFléchettes`) |
| **02** | `event_matches_completed` | **Parties terminées** / *Matches Completed* | Fin de toute partie humaine (`+1`) |
| **03** | `event_180s_scored` | **180 réalisés** / *180s Scored* | Volée virtuelle à 180 pts (`+1`) |
| **04** | `event_bullseyes_hit` | **Double Bulls** / *Bullseyes Hit* | Impact virtuel Double Bull (`+1`) |
| **05** | `event_checkouts_completed` | **Checkouts réussis** / *Checkouts Completed* | Finition X01 virtuelle réussie (`+1`) |
| **06** | `event_wire_bounceouts` | **Rebonds sur fils** / *Wire Bounce-Outs* | Rebond virtuel sur fil métallique (`+1`) |
| **07** | `event_scorer_matches` | **Parties Mode Compteur** / *Scorer Matches* | Fin de partie en Mode Compteur (`+1`) |
| **08** | `event_multiplayer_matches` | **Parties Multijoueur** / *Multiplayer Matches* | Fin de partie Pass & Play ou Nearby (`+1`) |

---

## 5. Sauvegarde Cloud (`SnapshotsClient`) & Fusion sans Conflit

- **Identifiant de Snapshot** : `green_bee_darts_profile_v1`
- **Déclencheurs de sync** : au démarrage après auth silencieuse (téléchargement + fusion locale), en fin de partie, à la création/suppression d'un favori de règles, et sur action manuelle « Synchroniser Cloud » dans *Stats / Réglages*.
- **Contenu JSON compact (`CloudSavePayload`, `< 50 Ko`)** :
  - `schemaVersion: Int` (`1`)
  - `updatedAtEpochMs: Long`
  - `stats: PlayerStatsSnapshot` (tous les compteurs cumulatifs + meilleurs records)
  - `achievements: Map<String, AchievementProgressSnapshot>` (`isUnlocked`, `unlockedAtEpochMs`, `lifetimeCount`, `progressSteps`)
  - `rulesFavorites: List<SavedRulesFavorite>` (identifiés par UUID + `updatedAtEpochMs` + tombstone `deleted`)
  - `unlockedCosmeticIds: Set<String>` (réservé v2+)
- **Politique de fusion (`CloudSaveMerger`)** :
  - Compteurs cumulatifs & `lifetimeCount` : `max(local, remote)` (ne jamais régresser).
  - Records « plus haut est meilleur » (`best3da`, `highestCheckout`, `bestHighScore`) : `max(local, remote)`.
  - Record « plus bas est meilleur » (`fastest501Darts`) : `minNonNull(local, remote)`.
  - Succès : `isUnlocked = local || remote`, `unlockedAt = minNonNull(local, remote)`.
  - Favoris de règles : union par UUID avec arbitrage `last-write-wins` sur `updatedAtEpochMs`.
  - Cosmétiques futurs : union ensembliste `local union remote`.

---

## 6. Rappel Configuration Play Console (Pièges Évités)

1. **Langues Play Jeux** : dans *Services de jeux Play > Configuration > Propriétés > Gérer les traductions*, activer `en-US`, `fr-FR`, `de-DE`, `es-ES`, `pt-PT` avant d'importer l'archive `play_games_achievements_default_EN_5langs.zip` (sinon utiliser `ONLY_EN` ou `ONLY_FR` en premier import).
2. **Certificats SHA-1 OAuth** : enregistrer les 3 empreintes Android (Play App Signing Production, Clé d'upload locale, Clé Debug).
3. **Blindage splits** : conserver `res/values/games-ids.xml` exclusivement dans `res/values/` avec `translatable="false"` + clé `@string/pgs_app_id` dans `AndroidManifest.xml` + table de repli Kotlin dans `GooglePlayGamesService`.
