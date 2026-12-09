---
name: ekho-add-game
description: >-
  Runbook structuré et obligatoire pour ajouter ou harmoniser un nouveau jeu dans le Hub EkHo Gaming.
  À activer dès que l'utilisateur demande d'ajouter un nouveau jeu, un nouveau module `:game-*`,
  ou d'aligner un jeu avec l'interface et les systèmes du Hub (classement, sauvegarde Cloud, thèmes, audio Lo-Fi).
---

# Ajouter un nouveau jeu à EkHo Gaming

Suivez ce runbook pas à pas sans sauter d'étape pour garantir un résultat 100 % unifié avec le Hub et les jeux existants (`AstraStack`, `PrismBreak`, `PacNova`, `JungleBlast`).

## Étape 1 — Lire le contrat de référence
1. Lire intégralement `docs/ADD_NEW_GAME.md`.
2. Prendre comme gabarit visuel et structurel `game-pacnova/` (ou `game-jungleblast/` pour un puzzle à grille fixe).
3. En cas de mécaniques ambiguës (contrôles, bonus/malus, règles exactes du gameplay), poser des questions courtes à l'utilisateur avant de coder.

## Étape 2 — Créer le module `:game-<slug>` complet et conforme
1. Utiliser un identifiant `slug` conforme à `^[a-z0-9_-]{2,32}$` (requis par Google Apps Script).
2. Implémenter le socle standard :
   - `build.gradle.kts`, `consumer-rules.pro`, `res/values/strings.xml`, `res/drawable/<slug>_game_cover.xml`.
   - `<Title>GameMeta.kt` : `levelCount = 120`, `maxStars = 360`, `badgeCount = 28`, `isNew = true` (et passer `isNew = false` sur l'ancien dernier jeu).
   - `engine/` : `LevelCatalog` (12 chapitres × 10 niveaux + 12 Boss), `GameModels`, `GameEngine` (avec export/reprise JSON du mode Infini restaurant en `GameStatus.PLAYING`, ou `waitingForFirstInput = true` si déplacement continu).
   - `data/<Title>Repository.kt` : sérialisation `serializeIntMap` avec **`";"`**, `recordIncrementalStats` mettant à jour `endlessHighScore`/`endlessBestWave` en direct quand `isEndless = true`, `resetProgressKeepSettings()`, thème par défaut débloqué à `0 ★`.
   - `data/BadgeCatalog.kt` : 28 badges utilisant uniquement les valeurs exactes de `BadgeIconKind` et `BadgeTier.borderColor`.
   - `<Title>SessionController.kt` : `flushLiveStats` synchro Infini + `evaluateAndShowCelebration`, gestion thèmes perso (`openNewThemeEditor`, `openEditThemeEditor`, `exportCustomTheme`, `importCustomTheme`, `deleteCustomThemeById`).
   - `<Title>GameHost.kt` : câblage complet de `ThemeEditorScreen`, `UnlockCelebrationDialog(..., previewStyle = ...)`, `QuickTutorialDialog`, `AboutScreen` (`appVersionName`, `isCheckingUpdate`, `bridge.onCheckHubUpdates`), `StatsBadgesScreen` (`sharedAudio`).

## Étape 3 — Appliquer la Charte UI/UX stricte des 7 écrans + Tutoriel
Répliquer **exactement** la structure de `game-pacnova` :
- `HomeScreen` : lecteur Lo-Fi, carte 3 colonnes `ÉTOILES`/`SÉRIE`/`RECORD INFINI`, barre dorée `Classement global`, boutons Campagne/Infini centrés, grille 2×2 `MenuTile` (`92.dp`), `Retour à EkHo Gaming`, pied de page `ekho_creator_logo` + `Créé par ekho.re`.
- `LevelSelectScreen` : `CAMPAGNE`, compteur `totalStars/360 ★`, chapitres `I..XII`, carte info du chapitre, grille adaptive `148.dp`.
- `ThemesScreen` : `Vos étoiles` (`22.sp`) en haut à droite, `Créer un thème` + `Importer`, `CoreThemeMiniPreviewCanvas` pleine largeur, `Modifier`/`Exporter`/`Supprimer`.
- `StatsBadgesScreen` : compteur `Badges débloqués` en haut à droite, cartes de stats + grille 2 colonnes `GamingBadgeEmblem(42.dp)`.
- `SettingsScreen` & `AboutScreen` : structures identiques à `game-pacnova`.
- `GameScreen` : **zone de jeu strictement fixe** (barre objectif/Boss `48.dp` constante, alertes/bannières en overlay flottant dans le `Box` du plateau sans jamais décaler le plateau), HUD haut unifié + icône `Bolt` Aide rapide + menu `PAUSE` unifié.
- `QuickTutorialDialog` : `Dialog` + `Surface(24.dp)`, cercle d'icône `64.dp`, points de progression, `Précédent`/`Suivant`/`Passer`.

## Étape 4 — Intégrer au Hub `:core` et `:app` (11 points)
Suivre point par point la section 5 de `docs/ADD_NEW_GAME.md` :
- `settings.gradle.kts`, `app/build.gradle.kts` (+`versionCode` & `versionName`), `ThemePreviewCanvas.kt`, `SoundEngine.kt`, `GameRegistry.kt`, `GameLogoArtwork.kt`, `HubBackupManager.kt`, `HubViewModel.kt`, `MainActivity.kt`, `HubUnitTest.kt`, `README.md`.

## Étape 5 — Vérification obligatoire avant livraison
1. Lancer les tests unitaires sur **tous les modules** + `:app:assembleRelease` (`0` failure, `0` error, `0` skipped), en incluant `HubUnitTest.allRegisteredGamesSatisfyHubIntegrationContract`.
2. Vérifier l'APK avec `aapt2 dump badging` et `apksigner verify --verbose` (`JAVA_HOME` défini, schéma `v2` = `true`).
3. Contrôler `git diff --cached --name-only` (zéro `.jks`/secret/`.apk`), puis commiter, tagger, pousser et publier la Release GitHub.
