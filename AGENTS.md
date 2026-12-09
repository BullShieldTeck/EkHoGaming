# EkHo Gaming — Règles du dépôt

- **Obligation lors de l'ajout ou de la modification d'un module de jeu `:game-*`** :
  1. Charger et exécuter le skill `.agents/skills/ekho-add-game/SKILL.md` et la documentation de référence `docs/ADD_NEW_GAME.md`.
  2. Conserver une parité UI/UX stricte avec les modules de référence `game-pacnova` et `game-jungleblast` sur les 7 écrans (`HomeScreen`, `LevelSelectScreen`, `GameScreen`, `ThemesScreen`, `StatsBadgesScreen`, `SettingsScreen`, `AboutScreen`), le `QuickTutorialDialog`, le menu `PAUSE`, et l'éditeur de thèmes.
  3. Garder une **zone de jeu strictement fixe** (aucun décalage vertical lors de l'affichage de bandeaux ou d'alertes — utiliser des hauteurs fixes et des overlays flottants dans l'arène).
  4. Respecter toutes les signatures `:core` documentées dans `docs/ADD_NEW_GAME.md`, utiliser `";"` pour `serializeIntMap`/`parseIntMap`, flusher les records Infini en direct dans `flushLiveStats` pour le classement mondial, et faire passer `HubUnitTest.allRegisteredGamesSatisfyHubIntegrationContract`.
  5. Ne jamais commiter ni afficher le contenu de `keystore.local.txt`, `*.jks`, `leaderboard.local.properties` ou `*.apk`.
