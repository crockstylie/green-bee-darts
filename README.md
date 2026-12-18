# 🎯🐝 Green Bee Darts

**Green Bee Darts** est un jeu mobile Android de fléchettes et un compteur de score complet dans une ambiance de **pub irlandais** servant de la **Beenness**, jouable **à une main** grâce aux capteurs de mouvement, 100 % hors-ligne, sans publicité et intégrant l'écosystème complet **Google Play Jeux v2**.

---

## ✨ Fonctionnalités principales

### 🎯 Jeu Virtuel à 1 Main & Physique Réaliste
* **Ergonomie 1 main (Portrait)** : cible haute précision en haut de l'écran, contrôle au pouce en bas.
* **Visée par capteurs fusionnés 3D sans *gimbal lock*** (`Sensor.TYPE_GAME_ROTATION_VECTOR` en repère local, jouable debout comme affalé dans un canapé) avec **auto-calibration dès le poser du pouce**, zoom caméra fluide `×1.90`, filtre anti-recul au relâchement et fallback tactile pur automatique.
* **Tir façon pinte tulipe de *Beenness*** : glissez le palet laiton/émeraude vers le bas avec retour haptique finement incrémentiel jusqu'à la **pinte pleine à ras bord** (sans faire déborder la mousse sur les côtés !), puis relâchez.
* **4 niveaux de difficulté** (*Facile*, *Normal*, *Difficile*, *Légende du Pub*) agissant sur l'oscillation, l'aide à la visée, la fenêtre de puissance et l'IA — sans dérégler la sensibilité de confort.
* **Réalisme configurable** : rebonds sur fils métalliques (*bounce-outs*) et collisions entre fléchettes (*Robin Hood*) activables ou désactivables à tout moment.

### 📋 Mode Compteur pour Cible Réelle
* **Même interface familière** avec cible interactive cliquable.
* **Appui long = loupe de précision** décalée au-dessus du doigt (`×3.8`) pour pointer facilement Doubles, Triples et Bulls.
* Annulation illimitée (`Undo`), suggestions automatiques de *checkout*, moyenne 3 fléchettes (3DA), maintien de l'écran allumé (`keepScreenOn`) et **mode Éco Batterie** (arrêt capteurs + dimming intelligent).

### 🎲 Toutes les Variantes + Éditeur Custom
* **8 modes complets** : **X01** (301/501/701/custom, Straight/Double/Master In & Out, Sets/Legs), **Cricket** (Standard, Cut-Throat, No-Score, Random), **Tour du monde**, **Shanghai**, **Killer**, **Halve-It**, **Bob's 27**, **High Score**.
* **Éditeur de règles personnalisées** avec sauvegarde en **Favoris nommés**.

### 🤝 Multijoueur & 🏆 Google Play Jeux v2 Complet
* **Pass & Play** (2 à 8 joueurs humains/bots) et **Multijoueur Local sans Internet** via **Google Nearby Connections** (`P2P_STAR`) en Jeu Virtuel comme en Mode Compteur partagé.
* **Google Play Jeux v2** : **25 Succès** (1 000 XP + compteurs de maîtrise infinis en local), **6 Classements**, **8 Événements** et **Sauvegarde Cloud (Snapshots)** avec fusion sans conflit — **zéro serveur Firebase**.
* **5 langues intégrées** : Anglais (`en`), Français (`fr`), Allemand (`de`), Espagnol (`es`), Portugais (`pt`).

---

## 🛠️ Stack Technique

* **Package / Application ID** : `fr.antoinehory.greenbeedarts`
* **Langage** : Kotlin `2.2.10` (`jvmTarget = 11`)
* **UI** : Jetpack Compose (Material 3, BOM `2026.02.01`), Edge-to-Edge, rendu 2.5D `Canvas` natif, `core-splashscreen`.
* **Architecture** : Clean Architecture + MVVM (`domain` Kotlin pur, `data`, `ui`)
* **Persistance** : Room (`2.8.5`, KSP `2.3.13`) + DataStore (`1.1.3`)
* **Services optionnels** : Google Play Games Services v2, Google Nearby Connections.

---

## 🚀 Compilation, Tests & Générateur d'Assets Play Store

### Prérequis
* **Android Studio** (Meerkat ou plus récent)
* **JDK 17+**
* **Android SDK 37** (`minSdk = 29` / Android 10+)

### Commandes Gradle
```bash
# Compiler l'APK de debug
./gradlew :app:assembleDebug

# Lancer tous les tests unitaires (règles, géométrie, physique, bots, succès, fusion cloud)
./gradlew :app:testDebugUnitTest

# Générer à la volée TOUS les assets Play Store & Play Console
# (icône 512x512, bannière 1024x500, screenshots 5 langues, PLAY_STORE.md,
#  RELEASE_NOTES_PLAY_CONSOLE.txt, 25 icônes succès + CSV + archives .zip)
./gradlew :app:generatePlayStoreAssets

# Compiler le bundle Release optimisé R8
./gradlew :app:bundleRelease
```

---

## 🔒 Confidentialité

**Green Bee Darts** est **100 % jouable hors-ligne**, sans publicité, sans achat intégré bloquant et sans backend tiers. Consultez la [Politique de Confidentialité](POLITIQUE_DE_CONFIDENTIALITE.md).

---

## 👤 Auteur

Développé par **Antoine « Crock » Hory**
* 🌐 Site web : [antoinehory.fr](https://antoinehory.fr)
* 📧 Contact : [contact@antoinehory.fr](mailto:contact@antoinehory.fr)
* ☕ Soutenir le projet : [PayPal.me/kuroku](https://paypal.me/kuroku)
