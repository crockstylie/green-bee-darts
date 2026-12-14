# Guide Google Play Console — 6 Classements & 8 Événements (Green Bee Darts)

> **Note Play Console :** Contrairement aux Succès, Google Play Console ne propose pas d'import ZIP groupé pour les Classements ni pour les Événements. Chaque élément se crée en quelques clics dans *Services de jeux Play > Configuration et gestion > Classements / Événements* en uploadant l'icône `512 × 512 px` correspondante et en copiant-collant les libellés ci-dessous dans les 5 langues (`en-US`, `fr-FR`, `de-DE`, `es-ES`, `pt-PT`).

---

## 1. Les 6 Classements (`leaderboards_icons/*.png`)

| # | Clé `games-ids.xml` | Fichier Icône `512×512` | Format | Décimales | Ordre | Limites recommandées |
| :-: | :--- | :--- | :--- | :-: | :---: | :--- |
| 01 | `leaderboard_high_score` | `leaderboard_01_high_score.png` | Numérique entier | 0 | **Plus élevé en premier** | Min `0`, Max `1260` (7 volées × 180) |
| 02 | `leaderboard_best_3da` | `leaderboard_02_best_3da.png` | Numérique (2 décimales) | **2** | **Plus élevé en premier** | Min `0`, Max `16700` (167.00 en centièmes) |
| 03 | `leaderboard_fastest_501` | `leaderboard_03_fastest_501.png` | Numérique entier | 0 | **Plus bas en premier** | Min `9`, Max `300` |
| 04 | `leaderboard_total_180s` | `leaderboard_04_total_180s.png` | Numérique entier | 0 | **Plus élevé en premier** | Min `1`, Max illimité |
| 05 | `leaderboard_bobs_27` | `leaderboard_05_bobs_27.png` | Numérique entier | 0 | **Plus élevé en premier** | Min `1`, Max `1437` |
| 06 | `leaderboard_legend_wins` | `leaderboard_06_legend_wins.png` | Numérique entier | 0 | **Plus élevé en premier** | Min `1`, Max illimité |

### Traductions prêtes à copier-coller (6 Classements × 5 Langues)

| # | `en-US` (Défaut) | `fr-FR` | `de-DE` | `es-ES` | `pt-PT` |
| :-: | :--- | :--- | :--- | :--- | :--- |
| 01 | Best High Score | Meilleur High Score | Bester High Score | Mejor High Score | Melhor High Score |
| 02 | Best 501 3-Dart Average | Meilleure Moyenne 3DA (501) | Bester 501 3-Dart-Average | Mejor Media 3 Dardos (501) | Melhor Média 3 Dardos (501) |
| 03 | Fastest 501 (Darts) | 501 le plus rapide (Fléchettes) | Schnellstes 501 (Darts) | 501 más rápido (Dardos) | 501 mais rápido (Dardos) |
| 04 | Total 180s | Total de 180 | 180er Gesamt | Total de 180s | Total de 180s |
| 05 | Bob's 27 High Score | Record Bob's 27 | Bob's 27 Rekord | Récord de Bob's 27 | Recorde Bob's 27 |
| 06 | Pub Legend Wins | Victoires Légende du Pub | Siege gegen Pub-Legende | Victorias Leyenda del Pub | Vitórias Lenda do Pub |

---

## 2. Les 8 Événements (`events_icons/*.png`)

### 01. `event_darts_thrown` — `event_01_darts_thrown.png`
| Locale | Nom | Description |
| :--- | :--- | :--- |
| `en-US` | Darts Thrown | Total virtual darts thrown by the player. |
| `fr-FR` | Fléchettes lancées | Total des fléchettes virtuelles lancées par le joueur. |
| `de-DE` | Geworfene Darts | Gesamtzahl der vom Spieler geworfenen virtuellen Darts. |
| `es-ES` | Dardos lanzados | Total de dardos virtuales lanzados por el jugador. |
| `pt-PT` | Dardos lançados | Total de dardos virtuais lançados pelo jogador. |

### 02. `event_matches_completed` — `event_02_matches_completed.png`
| Locale | Nom | Description |
| :--- | :--- | :--- |
| `en-US` | Matches Completed | Total matches finished across all variants. |
| `fr-FR` | Parties terminées | Total des parties terminées toutes variantes confondues. |
| `de-DE` | Abgeschlossene Spiele | Gesamtzahl der beendeten Spiele in allen Varianten. |
| `es-ES` | Partidas completadas | Total de partidas finalizadas en todas las variantes. |
| `pt-PT` | Partidas concluídas | Total de partidas concluídas em todas as variantes. |

### 03. `event_180_scored` — `event_03_180_scored.png`
| Locale | Nom | Description |
| :--- | :--- | :--- |
| `en-US` | 180s Scored | Maximum 180-point visits achieved in virtual mode. |
| `fr-FR` | 180 réalisés | Volées maximales à 180 points réussies en mode virtuel. |
| `de-DE` | Erzielte 180er | Maximale 180-Punkte-Aufnahmen im virtuellen Modus. |
| `es-ES` | 180s conseguidos | Tiradas máximas de 180 puntos logradas en modo virtual. |
| `pt-PT` | 180s alcançados | Rondas máximas de 180 pontos conseguidas no modo virtual. |

### 04. `event_bullseyes_hit` — `event_04_bullseyes_hit.png`
| Locale | Nom | Description |
| :--- | :--- | :--- |
| `en-US` | Bullseyes Hit | Double Bulls (50 pts) landed in virtual mode. |
| `fr-FR` | Double Bulls | Double Bulls (50 pts) plantés en mode virtuel. |
| `de-DE` | Bullseyes getroffen | Im virtuellen Modus getroffene Bullseyes (50 Pkt.). |
| `es-ES` | Dianas dobles | Dianas dobles (50 pts) clavadas en modo virtual. |
| `pt-PT` | Double Bulls | Double Bulls (50 pts) acertados no modo virtual. |

### 05. `event_checkouts_completed` — `event_05_checkouts_completed.png`
| Locale | Nom | Description |
| :--- | :--- | :--- |
| `en-US` | Checkouts Completed | Successful X01 checkouts in virtual mode. |
| `fr-FR` | Checkouts réussis | Finitions X01 réussies en mode virtuel. |
| `de-DE` | Checkouts geschafft | Erfolgreiche X01-Checkouts im virtuellen Modus. |
| `es-ES` | Cierres completados | Cierres X01 exitosos en modo virtual. |
| `pt-PT` | Checkouts concluídos | Checkouts X01 bem-sucedidos no modo virtual. |

### 06. `event_bounce_outs` — `event_06_bounce_outs.png`
| Locale | Nom | Description |
| :--- | :--- | :--- |
| `en-US` | Wire Bounce-Outs | Darts deflected off the metallic wire spider. |
| `fr-FR` | Rebonds sur fils | Fléchettes ayant rebondi sur les fils métalliques. |
| `de-DE` | Draht-Abpraller | Vom Metalldraht abgeprallte Darts. |
| `es-ES` | Rebotes en alambre | Dardos rebotados contra el alambre metálico. |
| `pt-PT` | Ressaltos no arame | Dardos que ressaltaram no arame metálico. |

### 07. `event_scorer_matches` — `event_07_scorer_matches.png`
| Locale | Nom | Description |
| :--- | :--- | :--- |
| `en-US` | Scorer Matches | Real-board matches scored using Scorer mode. |
| `fr-FR` | Parties Mode Compteur | Parties sur cible réelle arbitrées avec le Mode Compteur. |
| `de-DE` | Scorer-Spiele | Echte Dart-Partien gezählt im Scorer-Modus. |
| `es-ES` | Partidas Marcador | Partidas en diana real anotadas con el Modo Marcador. |
| `pt-PT` | Partidas Marcador | Partidas em alvo real registadas no Modo Marcador. |

### 08. `event_multiplayer_matches` — `event_08_multiplayer_matches.png`
| Locale | Nom | Description |
| :--- | :--- | :--- |
| `en-US` | Multiplayer Matches | Pass & Play or Nearby multiplayer matches completed. |
| `fr-FR` | Parties Multijoueur | Parties multijoueur Pass & Play ou Nearby terminées. |
| `de-DE` | Mehrspieler-Spiele | Abgeschlossene Pass & Play- oder Nearby-Partien. |
| `es-ES` | Partidas Multijugador | Partidas multijugador Pass & Play o Nearby terminadas. |
| `pt-PT` | Partidas Multijogador | Partidas multijogador Pass & Play ou Nearby concluídas. |
