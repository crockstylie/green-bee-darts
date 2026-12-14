# Pack d'Assets Succès Google Play Jeux — Green Bee Darts

Ce pack contient **tous les visuels, CSV et archives ZIP prêts à importer** pour les **25 succès (1 000 XP exacts)** de **Green Bee Darts** en **5 langues (`en-US`, `fr-FR`, `de-DE`, `es-ES`, `pt-PT`)**.

## Contenu de l'archive

- **`preview_contact_sheet_5x5.png`** : Planche contact des 25 médaillons style Pub Irlandais (laiton brossé & émeraude).
- **`achievements_icons/`** : Les **25 icônes PNG 32-bit `512 × 512 px`** haute définition (`achievement_01_first_pour.png` à `achievement_25_variant_explorer.png`) conformes aux exigences Play Console.
- **`play_console_zips/`** : **6 archives `.zip` prêtes à l'import en 1 clic** dans *Google Play Console > Services de jeux Play > Réussites > Importer des réussites* (sans ligne d'en-tête et sans virgule interne dans les CSV) :
  - `play_games_achievements_ONLY_EN.zip` — Si seule la langue `en-US` est activée dans les propriétés Play Jeux.
  - `play_games_achievements_ONLY_FR.zip` — Si seule la langue `fr-FR` est activée dans les propriétés Play Jeux.
  - `play_games_achievements_EN_plus_FR.zip` — Défaut `en-US` + traduction `fr-FR`.
  - `play_games_achievements_FR_plus_EN.zip` — Défaut `fr-FR` + traduction `en-US`.
  - `play_games_achievements_default_EN_5langs.zip` — Défaut `en-US` + `fr-FR`, `de-DE`, `es-ES`, `pt-PT` *(recommandé après activation des 5 langues dans Propriétés Play Jeux)*.
  - `play_games_achievements_default_FR_5langs.zip` — Défaut `fr-FR` + `en-US`, `de-DE`, `es-ES`, `pt-PT`.
- **`csv_default_EN_5langs/`** : Les 3 fichiers CSV décompressés pour vérification rapide.
- **`android_res/drawable-nodpi/`** : Les **25 médaillons en WebP `256 × 256 px`** ultra-légers (~20 Ko chacun) prêts à copier dans `app/src/main/res/drawable-nodpi/` pour l'affichage dans `StatsScreen` et `AchievementToastBanner` sans alourdir l'APK.
- **`android_res/values/games-ids.xml`** : Modèle blindé (`translatable="false"`, `pgs_app_id`) prêt pour `app/src/main/res/values/games-ids.xml`.

## Import rapide en 3 étapes (Google Play Console)

1. Dans **Services de jeux Play > Configuration > Propriétés > Gérer les traductions**, active les 5 langues (`en-US`, `fr-FR`, `de-DE`, `es-ES`, `pt-PT`).
2. Dans **Services de jeux Play > Réussites**, clique sur **Importer des réussites** et uploade `play_console_zips/play_games_achievements_default_EN_5langs.zip` (ou `default_FR_5langs.zip` selon la langue par défaut de ton projet Play Jeux).
3. Clique sur **Obtenir les ressources** et reporte ton `pgs_app_id` et les 25 IDs `CgkI...` dans `app/src/main/res/values/games-ids.xml`.
