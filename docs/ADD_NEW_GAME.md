# Guide officiel : Ajouter un nouveau jeu à EkHo Gaming

Ce document est la **référence contractuelle** pour créer et intégrer un nouveau mini-jeu Android dans le Hub **EkHo Gaming** sans jamais casser l'uniformité visuelle, l'ergonomie, le classement mondial, la sauvegarde Cloud ni les tests.

> **Modules de référence à copier/suivre** : [`game-pacnova/`](../game-pacnova/) et [`game-jungleblast/`](../game-jungleblast/).  
> Tous les écrans hors-jeu (Accueil, Campagne, Thèmes, Stats & Badges, Réglages, À propos, Tutoriel, Menu Pause) **doivent suivre exactement la même architecture et charte UI** que ces deux modules.

---

## 1. Règles d'or avant d'écrire une ligne de code

1. **Un jeu = un module Gradle autonome `:game-<slug>`** (package `re.ekho.gaming.<slug>`), dépendant uniquement de `:core`.
2. **Ne jamais réinventer les écrans du socle** : copier la structure exacte de `HomeScreen`, `LevelSelectScreen`, `ThemesScreen`, `StatsBadgesScreen`, `SettingsScreen`, `AboutScreen`, `QuickTutorialDialog` et du menu `PAUSE` depuis `game-pacnova` / `game-jungleblast`.
3. **Zone de jeu strictement fixe** : les bannières contextuelles, avertissements, ciblages de bonus ou aides ne doivent **jamais** insérer/supprimer de vue dans la colonne principale au-dessus/dessous du plateau (ce qui ferait sauter ou rétrécir la zone de jeu). Elles doivent **flotter en superposition** à l'intérieur du conteneur de l'arène (`Box`) ou vivre dans une barre d'objectif à hauteur fixe (`48.dp`).
4. **Démarrage maîtrisé** : si le jeu implique un déplacement continu (labyrinthe, raquette, runner), démarrer en attente du premier geste utilisateur (`waitingForFirstInput = true`).
5. **1 seul jeu avec le badge `NOUVEAU`** : lors de l'ajout du nouveau jeu (`isNew = true`), passer `isNew = false` dans le `<PrecedentGame>Meta.kt`.
6. **Sécurité & dépôts propres** : ne jamais commiter `.jks`, `keystore.local.txt`, `leaderboard.local.properties` ni `.apk`.

---

## 2. Anatomie obligatoire d'un module `:game-<slug>`

```text
game-<slug>/
├── build.gradle.kts
├── consumer-rules.pro
└── src/
    ├── main/
    │   ├── res/
    │   │   ├── drawable/<slug>_game_cover.xml
    │   │   └── values/strings.xml
    │   └── java/re/ekho/gaming/<slug>/
    │       ├── <Title>GameMeta.kt
    │       ├── <Title>SessionController.kt
    │       ├── <Title>GameHost.kt
    │       ├── data/
    │       │   ├── BadgeCatalog.kt                  # Exactement 28 badges
    │       │   └── <Title>Repository.kt             # DataStore + export/import JSON
    │       ├── engine/
    │       │   ├── GameModels.kt
    │       │   ├── LevelCatalog.kt                  # 12 chapitres × 10 niveaux = 120 niveaux + 12 Boss
    │       │   └── GameEngine.kt
    │       └── ui/
    │           ├── components/
    │           │   ├── QuickTutorialDialog.kt       # 4 slides
    │           │   └── ...                          # Rendu Canvas / plateau / HUD
    │           └── screens/
    │               ├── HomeScreen.kt
    │               ├── LevelSelectScreen.kt
    │               ├── GameScreen.kt
    │               ├── ThemesScreen.kt
    │               ├── StatsBadgesScreen.kt
    │               ├── SettingsScreen.kt
    │               └── AboutScreen.kt
    └── test/java/re/ekho/gaming/<slug>/
        └── <Title>GameUnitTest.kt                   # Tests Robolectric (catalogue, gameplay, Infini, repo)
```

---

## 3. Contrats techniques & Aide-mémoire `:core`

### 3.1 Identifiant (`id`) & Métadonnées (`EkHoGameDefinition`)
- L'`id` (`slug`) **doit** respecter l'expression régulière du backend Google Apps Script : `^[a-z0-9_-]{2,32}$` (ex. `"astrastack"`, `"prismbreak"`, `"pacnova"`, `"jungleblast"`).
- Contrats chiffrés standards du Hub :
  - `levelCount = 120` (12 chapitres × 10 niveaux, avec un **Boss** aux niveaux `10, 20, ..., 120`).
  - `maxStars = 360` (1 à 3★ par niveau).
  - `badgeCount = 28` dans `BadgeCatalog.all`.
  - `isNew = true` uniquement sur le jeu le plus récent.

### 3.2 Sauvegarde Repository (`<Title>Repository.kt`) — Point critique de fusion Cloud
- **Séparateur obligatoire** pour `levelStarsCsv` et `levelBestScoresCsv` : utilisez **`";"`** en sérialisation (`serializeIntMap` -> `joinToString(";")`), et acceptez `";"` (ou `";", ","`) au parsing.  
  *Pourquoi* : `HubBackupManager.mergeCsvIntMaps` découpe uniquement sur `";"` lors de la fusion intelligente entre session Invité et sauvegarde Cloud.
- **`recordIncrementalStats(...)` doit mettre à jour les records Infini en direct** (`isEndless = true`, `endlessScore`, `endlessWave` -> met à jour `ENDLESS_HIGH_SCORE` et `ENDLESS_BEST_WAVE`), et `SessionController.flushLiveStats()` doit l'appeler lors d'une pause ou d'un retour au menu. Ainsi, le classement mondial Infini est synchronisé immédiatement sans attendre un Game Over.
- **Reprise du mode Arcade Infini** : `GameEngine.exportEndlessRunJson()` / `restoreEndlessRunJson(...)` obligatoires pour permettre de quitter/changer de jeu sans perdre la partie en cours. Au chargement (`restoreEndlessRunJson`), mettre le statut à **`GameStatus.PLAYING`** (sauf jeu temps réel nécessitant `waitingForFirstInput = true`).
- **`resetProgressKeepSettings()`** : remet à zéro les niveaux, étoiles et stats tout en conservant `tutorialSeen` et `soundPackOverride`.

### 3.3 Thèmes visuels (`GameTheme`, `ThemeEditorScreen`, `UnlockCelebrationDialog`)
Ne **jamais** deviner de noms de champs — voici les membres exacts existants dans `:core` :

| Classe / Composable `:core` | Signature / Propriétés exactes |
| :--- | :--- |
| `GameTheme` | `id`, `title` *(pas `name`)*, `subtitle`, `unlockHint`, `requiredStars`, `bgTop`, `bgBottom` *(pas `backgroundTop`/`Bottom`)*, `surfaceCard`, `surfaceElevated`, `accentPrimary`, `accentSecondary`, `accentTertiary`, `onAccentPrimary`, `highlightGold`, `positiveAccent`, `malusTextColor`, `textPrimary`, `textSecondary`, `cardBorder`, `soundTimbre`, `brickPalette`, `isLight` |
| `GameThemes.resolveForContext` | `GameThemes.resolveForContext(rawTheme, context, isSystemDark)` |
| `CustomThemeSpec.toGameTheme` | `spec.toGameTheme()` *(sans paramètre)* |
| `SoundTimbre` | `displayName`, `subtitle` *(pas `label`)* |
| `CoreThemeMiniPreviewCanvas` | `CoreThemeMiniPreviewCanvas(themeItem = resolved, previewStyle = ThemePreviewStyle.<SLUG>)` *(pleine largeur `82.dp` par défaut)* |
| `ThemeEditorScreen` | `(activeTheme, initialSpec, previewStyle, onImportImage, onPersistFolder, onCountFolderImages, onPreviewSound, onSaveTheme, onDeleteTheme, onBack)` |
| `UnlockCelebrationDialog` | `(celebration, activeTheme, previewStyle, onActivateTheme, onDismiss)` *(pas `onApplyTheme`)* |
| `MusicPackUiState` | `NotInstalled(bundledCount, extraAvailableCount, estimatedSizeMb)` · `Downloading(progress: Float?, downloadedBytes, totalBytes, phase)` · `Installed(bundledCount, extraCount, diskSizeBytes)` · `Error(message, isOffline)` |
| `HubGameBridge` | `bridge.onCheckHubUpdates` *(pas `onCheckUpdates`)*, `bridge.appVersionName`, `bridge.customThemeStore`, `bridge.soundEngine`, `bridge.hapticHelper` |
| Ressource logo créateur | `re.ekho.gaming.core.R.drawable.ekho_creator_logo` |
| Badges | `BadgeTier` a `.label` et `.borderColor` *(pas `tintHex`)*. Composable : `GamingBadgeEmblem(iconKind = badge.iconKind, tier = badge.tier, unlocked = unlocked, size = 42.dp)`. Enum `BadgeIconKind` : `SHARD_IMPACT`, `TARGET_CROSSHAIR`, `HAMMER_BLAST`, `FLAME_CHEVRON`, `LIGHTNING_TWIN`, `ROYAL_CROWN`, `COMBO_ORBIT`, `CROSSED_BLADES`, `STAR_TRIAD`, `PRISM_DIAMOND`, `INFINITY_CORE`, `ARCHITECT_PRISM`, `NOVA_BURST`, `CHAPTER_GATE`, `GALAXY_MEDAL`, `SOLAR_HALO`, `TITAN_SHIELD`, `CAPSULE_CORE`, `CRYSTAL_HEX`, `CENTURY_CREST`, `APOTHEOSIS_CROWN`, `STAR_CONSTELLATION`, `PRISM_ECLIPSE`, `DUAL_HALBERDS`, `PALETTE_PRISM`, `THEME_CROWN`, `SPECTRAL_SEAL`, `ETERNAL_PRISM`. |

---

## 4. Charte UI/UX obligatoire des 7 écrans + 2 dialogues

Tous les écrans du nouveau jeu doivent répliquer fidèlement ceux de `:game-pacnova` :

1. **`HomeScreen`** :
   - Titre en capitales (`displayLarge`, `36.sp`, `ExtraBold`) + sous-titre `"<Titre> • EkHo Gaming v$appVersionName"`.
   - Lecteur Open Lo-Fi (`testTag("home_music_player")`) : Précédent / Mute Volume / Suivant.
   - Carte stats 3 colonnes cliquable vers Stats : `ÉTOILES` (`"${progress.totalStars} / 360"`), `SÉRIE` (`"${sharedAudio.currentStreakDays} j"`), `RECORD INFINI` (`"${progress.endlessHighScore}"`).
   - Bandeau doré **Classement global** (`Campagne & Infini`, `42.dp`) juste sous la carte stats -> `onOpenLeaderboard()`.
   - Gros bouton **Campagne** (`CoreR.string.action_play_campaign`, `64.dp`) + bouton **Arcade Infini** (`surfaceCard` + bordure `accentSecondary`, affichant `"Reprendre Arcade Infini"` + vague/score si `hasSavedEndlessRun`).
   - Grille **2×2 de tuiles `MenuTile` (`92.dp`)** : `Thèmes`, `Stats & Badges`, `Réglages`, `Crédits` (`Guide`).
   - Bouton `"Retour à EkHo Gaming"` (`48.dp`) + pied de page cliquable `ekho_creator_logo` (`22.dp`) + `"Créé par ekho.re"`.
2. **`LevelSelectScreen`** :
   - Titre `"CAMPAGNE"` + compteur doré `"${progress.totalStars}/360 ★"` en haut à droite.
   - `LazyRow` des 12 chapitres (`Ch. I` … `Ch. XII`) + **carte d'information du chapitre** (`chapter.title` + `subtitle • Boss : bossTitle`) + grille `GridCells.Adaptive(minSize = 148.dp)` avec dialogue explicatif sur clic d'un niveau verrouillé.
3. **`GameScreen`** :
   - HUD haut unifié : Retour, Niveau/Vague + Score, boutons Mute musique, Aide rapide (`Icons.Rounded.Bolt`), Pause (`Icons.Rounded.Pause`).
   - Barre d'objectif / Boss **à hauteur fixe** (`48.dp`).
   - Zone de jeu principale dans un conteneur stable (`Box` ou `BoxWithConstraints` avec `weight(1f)`) ; **aucun message dynamique ne doit modifier les dimensions ou la position du plateau**. Toute alerte temporaire flotte en `Surface` superposée à l'intérieur du conteneur.
   - Menu **PAUSE** unifié : sous-titre Niveau/Vague + Score, 2 boutons compacts `Bruits ON/OFF` & `Vibr. ON/OFF`, barre musicale Open Lo-Fi (Précédent / Titre / Mute / Suivant), sliders indépendants Musique & Bruitages (avec `onPreviewSfxVolume`), boutons `Reprendre`, `Recommencer`, `Quitter`.
   - Écran de fin complète : `CampaignCompleteOverlay(...)` (avec remerciements famille Enzo, Maé, Zoé et `ekho.re`).
4. **`ThemesScreen`** :
   - En-tête `"THÈMES VISUELS"` + gros compteur `"Vos étoiles"` en haut à droite (`22.sp`).
   - Boutons `"Créer un thème"` + `"Importer"` (`.json`).
   - Thèmes personnalisés (`Modifier`, `Exporter`, `Supprimer`) + ambiances intégrées (`GameThemes.all.size`) avec **aperçu pleine largeur `CoreThemeMiniPreviewCanvas`** et dialogue explicatif si verrouillé.
   - *Rappel* : le thème par défaut du nouveau jeu doit être débloqué dès `0 ★` dans `isThemeUnlocked(...)`.
5. **`StatsBadgesScreen`** :
   - Titre `"STATS & BADGES"` + carte `"Badges débloqués"` en haut à droite (`unlocked/28`).
   - `LazyVerticalGrid(GridCells.Adaptive(minSize = 152.dp))` : cartes de statistiques individuelles en haut + cartes de badges 2 colonnes (`GamingBadgeEmblem(42.dp)` à gauche, check/cadenas à droite).
6. **`SettingsScreen`** :
   - Titre `"RÉGLAGES"`.
   - Carte **Audio & Musique Open Lo-Fi** (lecteur + sliders indépendants + téléchargement/suppression du pack complet Lo-Fi partagé).
   - Carte **Sensations & Contrôles / Thèmes** (vibrations, secousses, mode Sandbox `unlockAllThemes`).
   - Carte **Pack sonore `<Titre>`** listant chaque `SoundTimbre.entries` avec `"Tester"` et `"Choisir"`/`"Actif"`.
   - Carte **Maintenance** (`Tutoriel`, `Mises à jour`, `Réinitialiser la progression <Titre>`).
7. **`AboutScreen`** :
   - Titre `"À PROPOS & GUIDE"`, carte principale avec logo `ekho_creator_logo` (`92.dp` cliquable), `ekho.re` souligné, boutons `"Tutoriel"` et `"Mises à jour"`, carte `"Histoire"` (`AutoStories`), et carte `"Guide"` expliquant bonus/malus/jokers/contrôles.
8. **`QuickTutorialDialog`** :
   - `Dialog` centré + `Surface(24.dp)` avec pastille `"Tutoriel • X/4"`, `"Passer"`, cercle d'icône `64.dp`, points de progression, et boutons `"Précédent"` / `"Suivant"` / `"C'est parti !"`.

---

## 5. Checklist obligatoire d'intégration dans `:core` et `:app` (11 étapes)

Ne considérez **jamais** un jeu intégré tant que ces 11 points ne sont pas cochés :

1. [ ] **`settings.gradle.kts`** : ajouter `include(":game-<slug>")`.
2. [ ] **`app/build.gradle.kts`** : ajouter `implementation(project(":game-<slug>"))`, incrémenter `versionCode` (+1) et `versionName`.
3. [ ] **`core/.../ThemePreviewCanvas.kt`** : ajouter `ThemePreviewStyle.<SLUG>` et un mini-aperçu représentatif dans `CoreThemeMiniPreviewCanvas`.
4. [ ] **`core/.../SoundEngine.kt`** : ajouter les effets sonores propres au gameplay si nécessaire.
5. [ ] **Métadonnées & `GameRegistry.kt`** (`app/.../data/GameRegistry.kt`) :
   - Ajouter `const val GAME_<SLUG> = "<slug>"`, ajouter `<Title>GameMeta.definition` à `allGames`, mapper `coverDrawableRes`, et passer `isNew = false` sur les anciens jeux.
6. [ ] **`app/.../ui/components/GameLogoArtwork.kt`** : dessiner une icône vectorielle `Canvas` soignée et lisible dans le `when (game.id)` pour `"<slug>"`.
7. [ ] **`app/.../data/HubBackupManager.kt`** :
   - Ajouter `<slug>Repository: <Title>Repository` dans `exportFullBackupJson`, `exportCloudBackupPayload`, `assembleBackupJson` (`games` JSON), `importFullBackupJson`, et `mergeCloudBackupJson`.
   - Ajouter les clés entières spécifiques du jeu dans `maxKeys` de `mergeGameStateJson(...)`.
8. [ ] **`app/.../ui/HubViewModel.kt`** :
   - Instancier `val <slug>Repository = <Title>Repository(appContext)`.
   - L'ajouter à `gameStats` (`combine` + `initialValue`), à l'observateur Cloud auto-sync *(en regroupant 2 flux si > 5 flux pour respecter le typage `combine`)*, à `eraseGameSave(gameId)`, `exportBackupToUri`, `importBackupFromUri`, `loginAccount` (`mergeCloudBackupJson` + `exportCloudBackupPayload`), `readFreshStats`, et `syncCloudSaveIfChanged`.
9. [ ] **`app/.../MainActivity.kt`** : ajouter la branche `GameRegistry.GAME_<SLUG> -> <Title>GameHost(repository = viewModel.<slug>Repository, bridge = viewModel.gameBridge)`.
10. [ ] **Classements Campagne & Infini** :
    - Vérifier que `GameRegistry.allGames` remonte bien le jeu dans `HubViewModel.syncAllGamesIfChanged` (Campagne : `totalStars`, `campaignScoreSum`, `unlockedBadges`, `highestUnlockedLevel` ; Infini : `endlessHighScore`, `endlessBestWave`).
    - Vérifier le flush incrémental en direct dans `<Title>SessionController.flushLiveStats` + `<Title>Repository.recordIncrementalStats`.
11. [ ] **Tests unitaires & Documentation** :
    - Créer `game-<slug>/src/test/.../<Title>GameUnitTest.kt`.
    - Mettre à jour `app/src/test/java/re/ekho/gaming/HubUnitTest.kt` (`allRegisteredGamesSatisfyHubIntegrationContract()` doit passer !).
    - Mettre à jour `README.md`.

---

## 6. Validation, Build Release signé & Publication GitHub (Windows)

```powershell
Set-Location "C:\Users\EkHo\PROJETS\Games\EkHoGaming"
$env:JAVA_HOME = "C:\Program Files\Android\Android Studio1\jbr"
$env:ANDROID_HOME = "$env:LOCALAPPDATA\Android\Sdk"
$pw = (Get-Content "C:\Users\EkHo\PROJETS\Games\EkHoGaming\keystore.local.txt" -Raw).Trim()
$env:STORE_PASSWORD = $pw; $env:KEY_PASSWORD = $pw; $env:KEY_ALIAS = "upload"

# Retirer l'attribut ReadOnly éventuel sur les dossiers build/
foreach ($dir in Get-ChildItem -Directory -Filter "build" -Recurse -Depth 1) {
    Get-ChildItem -Path $dir.FullName -Recurse -Force -ErrorAction SilentlyContinue | ForEach-Object {
        $_.Attributes = $_.Attributes -band (-bnot [IO.FileAttributes]::ReadOnly)
    }
}

# Lancer TOUS les tests de TOUS les modules + build Release
& "$env:JAVA_HOME\bin\java.exe" "-Dorg.gradle.appname=gradlew" -classpath "gradle\wrapper\gradle-wrapper.jar" org.gradle.wrapper.GradleWrapperMain `
  :core:testDebugUnitTest :game-astrastack:testDebugUnitTest :game-prismbreak:testDebugUnitTest `
  :game-pacnova:testDebugUnitTest :game-jungleblast:testDebugUnitTest :app:testDebugUnitTest :app:assembleRelease --console=plain
```

Avant de pousser et créer la Release :
1. Vérifier les XML JUnit (`*/build/test-results/testDebugUnitTest/TEST-*.xml`) : **0 failure, 0 error, 0 skipped**.
2. Copier `app\build\outputs\apk\release\app-release.apk` vers `C:\Users\EkHo\PROJETS\Games\APK\EkHoGaming\vX.Y.Z\EkHoGaming-X.Y.Z.apk`.
3. Vérifier `aapt2.exe dump badging` (`versionCode`, `versionName`) et `apksigner.bat verify --verbose` (`Verifies`, schéma `v2` = `true`).
4. Inspecter `git diff --cached --name-only` pour garantir l'absence totale de `.jks`, secrets ou `.apk`.
5. Créer tag `vX.Y.Z`, pousser `main` + tag, publier via `"C:\Program Files\GitHub CLI\gh.exe" release create`, et vérifier avec `gh release view vX.Y.Z`.
