# 🚀 Fiche Google Play Store — Green Bee Darts

> **Fichier généré et validé automatiquement** par `./gradlew :app:generatePlayStoreAssets` depuis `PlayStoreCopyCatalog.kt` et `ReleaseNotesCatalog.kt`.
> Langues natives gérées : **`en-US` (défaut)**, **`fr-FR`**, **`de-DE`**, **`es-ES`**, **`pt-PT`**.
> Limites vérifiées par JUnit : Titre ≤ 30 car. | Courte ≤ 80 car. | Complète ≤ 4 000 car. | Release Notes ≤ 500 car.

## 🎨 Assets générés dans `docs/play_store_assets/`

| Asset | Spécification | Chemin généré |
| :--- | :--- | :--- |
| **Icône Play Store** | `512 × 512 px` PNG 32-bit | `docs/play_store_assets/play_store_icon_512x512.png` |
| **Feature Graphic (Bannière)** | `1024 × 500 px` PNG 32-bit | `docs/play_store_assets/play_store_feature_graphic_1024x500.png` |
| **Screenshots (×5 × 5 langues)** | `1080 × 1920 px` PNG (9:16) | `docs/play_store_assets/screenshots/<locale>/01..05_*.png` |
| **Textes par locale** | `.txt` prêts Play Console | `docs/play_store_assets/metadata/<locale>/{title,short_description,full_description}.txt` |
| **Notes de version multi-locales** | Format XML Play Console (15+ locales, ≤ 500 car.) | `docs/play_store_assets/RELEASE_NOTES_PLAY_CONSOLE.txt` |
| **Import ZIP 25 Succès Play Jeux** | 3 CSV + 25 PNG `512 × 512` (6 variantes ZIP) | `docs/play_store_assets/play_games_achievements_*.zip` |
| **Icônes Classements & Événements** | 6 + 8 PNG `512 × 512 px` | `docs/play_store_assets/{leaderboards_icons,events_icons}/*.png` |

---

## Aperçu des Titres & Descriptions courtes cibles (v1.0.0)

| Locale | Titre (`15 / 30`) | Description courte (`≤ 80`) |
| :--- | :--- | :--- |
| **`en-US`** | `Green Bee Darts` | `One-hand Irish pub darts & real-board scorer: all variants, AI & Play Games.` |
| **`fr-FR`** | `Green Bee Darts` | `Fléchettes de pub à 1 main et compteur réel : toutes variantes et Play Jeux.` |
| **`de-DE`** | `Green Bee Darts` | `Einhand-Pub-Darts & echter Scorer: alle Varianten, KI, Nearby & Play Spiele.` |
| **`es-ES`** | `Green Bee Darts` | `Dardos de pub a una mano y marcador real: todas las variantes y Play Juegos.` |
| **`pt-PT`** | `Green Bee Darts` | `Dardos de pub a uma mão e marcador real: todas as variantes e Play Jogos.` |

*(Les descriptions complètes 5 langues et le bloc XML de Release Notes sont générés intégralement lors de l'exécution du Lot 6 via `./gradlew :app:generatePlayStoreAssets`.)*
