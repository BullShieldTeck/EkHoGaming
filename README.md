# EkHo Gaming

Hub d'arcade Android tout-en-un regroupant plusieurs jeux jouables hors-ligne ou avec compte en ligne, musiques Lo-Fi partagées, thèmes personnalisés et sauvegarde Cloud automatique.

---

## Jeux inclus

| Jeu | Genre | Contenu |
| :--- | :--- | :--- |
| **AstraStack** | Puzzle (type Tetris) | 120 niveaux Campagne avec Boss + mode Arcade Infini + 28 badges |
| **PrismBreak** | Casse-Briques | 120 niveaux Campagne avec Boss + mode Arcade Infini + 28 badges |
| **PacNova** | Labyrinthe (type Pac-Man) | 120 niveaux Campagne avec 12 Archontes Boss + mode Arcade Infini + 28 badges |
| **JungleBlast** | Puzzle (type Block Blast) | Grille 8×8 sans gravité, 120 niveaux avec 12 Gardiens Boss + mode Arcade Infini + 28 badges |
| **ViperFlux** | Serpent (type Snake Arcade) | Circuits néon & portails, 120 niveaux avec 12 Pare-Feu Boss + mode Arcade Infini + 28 badges |
| **OrbStrike** | Bulles (type Bubble Shooter) | Visée par rebonds & cascades, 120 niveaux avec 12 Titans de Corail Boss + mode Arcade Infini + 28 badges |
| **Fuse2048** | Fusion (type 2048 tactique) | Grille 4×4, jokers & sceaux, 120 niveaux avec 12 Golems de Métal Boss + mode Arcade Infini + 28 badges |
| **StarVanguard** | Tir Spatial (type Space Shooter) | Escadrilles & power-ups, 120 niveaux avec 12 Vaisseaux-Mères Boss + mode Arcade Infini + 28 badges |
| **SkyWing** | Vol Arcade (type Flappy Bird) | Archipels Célestes, anneaux & vents, 120 niveaux avec 12 Titans du Vent Boss + mode Arcade Infini + 28 badges |
| **RexDash** | Runner (type Chrome Dino) | Désert Cyber-Crétacé, saut/glissade & fossiles, 120 niveaux avec 12 Méca-Dinos Boss + mode Arcade Infini + 28 badges |
| **GridDuel** | Morpion (1J IA & 2J local) | Arène des Oracles, grilles 3×3 & 4×4, IA Minimax, 120 niveaux avec 12 Oracles Boss + mode Infini + 28 badges |
| **CrownCheckers** | Dames (1J IA & 2J local) | Damier 8×8, captures multiples & Dames, IA Alpha-Beta, 120 niveaux avec 12 Souverains Boss + mode Infini + 28 badges |
| **PoolNova** | Billard (8-Pool Jaunes & Rouges) | Salons Néon, physique 2D réaliste, 1J IA & 2J local, 120 niveaux avec 12 Champions Boss + mode Infini + 28 badges |

---

## Fonctionnalités principales

- **Classements globaux en ligne (Campagne & Infini)** : 2 classements globaux cumulés sur l'ensemble des jeux, avec cache local instantané et mise à jour fluide en arrière-plan.
- **Compte joueur & sauvegarde Cloud optionnelle** :
  - Au 1er lancement, choix entre **Créer un compte** (pseudo unique + mot de passe haché `SHA-256` côté client), **Se connecter** ou **Jouer en invité (100 % hors-ligne)**, avec modification du pseudo ou du mot de passe depuis le profil.
  - **Fusion intelligente automatique** à la connexion : les progrès réalisés en mode invité sont fusionnés sans doublon ni perte avec la sauvegarde Cloud existante.
- **Sauvegarde & reprise du mode Infini** : mettez en pause ou changez de jeu et reprenez votre partie Infini exactement là où vous l'avez laissée sur l'ensemble des **13 jeux** du Hub.
- **Personnalisation de l'accueil & profil accessible** : réorganisez vos jeux par glisser-déposer (`≡`) dans l'ordre qui vous convient et gérez votre compte joueur (connexion, pseudo, mot de passe) depuis les **Réglages** ou le **Classement**.
- **Lecteur audio Open Lo-Fi partagé** : 15 pistes intégrées d'office au format `.ogg`, contrôles de lecture et téléchargement optionnel en un clic du pack complet (+151 pistes depuis [`BullShieldTeck/ekho-games-audio`](https://github.com/BullShieldTeck/ekho-games-audio)).
- **Thèmes visuels & éditeur sur-mesure** : mode Hub **Auto / AMOLED Pur / Clair Pur**, thèmes débloqués par étoiles dans les jeux et créateur de thèmes personnalisés (couleurs, images de fond, timbres sonores).
- **Série quotidienne & gestion des données** : série partagée entre tous les jeux, rappel quotidien local optionnel, accueil épuré avec bouton **Filtrer** et indicateur de défilement, onglet **Données** (masquer, réafficher ou effacer par jeu) et export/import de sauvegarde JSON complète.
- **Mises à jour intégrées** : vérification directe des nouvelles versions depuis les *Releases* GitHub de ce dépôt.

---

## Architecture du projet

```text
EkHoGaming/
├── app/                # Hub principal (accueil, données, réglages, classements, à propos, sauvegarde JSON)
├── core/               # Contrat Hub, audio Lo-Fi, thèmes, badges, client classement, vérif. mises à jour
├── game-astrastack/    # Module complet du jeu AstraStack
├── game-prismbreak/    # Module complet du jeu PrismBreak
├── game-pacnova/       # Module complet du jeu PacNova
├── game-jungleblast/   # Module complet du jeu JungleBlast (Block Blast)
├── game-viperflux/     # Module complet du jeu ViperFlux (Snake Arcade)
├── game-orbstrike/     # Module complet du jeu OrbStrike (Bubble Shooter)
├── game-fuse2048/      # Module complet du jeu Fuse2048 (Fusion 2048)
├── game-starvanguard/  # Module complet du jeu StarVanguard (Tir Spatial)
├── game-skywing/       # Module complet du jeu SkyWing (Vol Arcade)
├── game-rexdash/       # Module complet du jeu RexDash (Runner)
├── game-gridduel/      # Module complet du jeu GridDuel (Morpion 1J IA & 2J)
├── game-crowncheckers/ # Module complet du jeu CrownCheckers (Dames 1J IA & 2J)
└── game-poolnova/      # Module complet du jeu PoolNova (Billard 8-Pool)
```

---

## Installation sur Android

1. Téléchargez la dernière version APK (`EkHoGaming-x.y.z.apk`) depuis la page [**GitHub Releases**](https://github.com/BullShieldTeck/EkHoGaming/releases/latest).
2. Ouvrez le fichier `.apk` sur votre téléphone Android (Android 7.0+ / API 24+) et autorisez l'installation si nécessaire.

---

## Compiler localement

### Prérequis
- Android Studio / JDK 17+ et Android SDK 36

### Configuration optionnelle du classement & signature
1. **Classement & Cloud** *(optionnel, ignoré par Git via `*.local.*`)* : créez un fichier `leaderboard.local.properties` à la racine du projet :
   ```properties
   LEADERBOARD_URL=https://script.google.com/macros/s/VOTRE_DEPLOYMENT_ID/exec
   LEADERBOARD_SECRET=VOTRE_CLE_SECRETE_HMAC
   ```
   Sans ce fichier, l'application compile et fonctionne à 100 % hors-ligne.
2. **Signature Release** : placez votre keystore dans `my-upload-key.jks` et renseignez les variables d'environnement `STORE_PASSWORD`, `KEY_PASSWORD` et `KEY_ALIAS`.

### Commandes Gradle
```bash
# Tests unitaires sur tous les modules
./gradlew :core:testDebugUnitTest :game-astrastack:testDebugUnitTest :game-prismbreak:testDebugUnitTest :game-pacnova:testDebugUnitTest :game-jungleblast:testDebugUnitTest :app:testDebugUnitTest

# APK Release
./gradlew :app:assembleRelease
```

---

## Développement & Ajout d'un nouveau jeu

Pour garantir une intégration **100 % unifiée** (interface, menus, grille fixe, thèmes, classement mondial, sauvegarde Cloud et tests), suivez impérativement :
- Le guide complet : [**`docs/ADD_NEW_GAME.md`**](docs/ADD_NEW_GAME.md)
- Le skill agent & règles projet : [`.agents/skills/ekho-add-game/SKILL.md`](.agents/skills/ekho-add-game/SKILL.md) et [`AGENTS.md`](AGENTS.md)

---

## Crédits & Contact

- Créé par **EkHo** — [ekho.re](https://ekho.re)
- E-mail : `contact@ekho.re`
- WhatsApp : [Contacter sur WhatsApp](https://wa.me/message/G5VZMORW65IQI1)
- Soutenir le projet : [Buy Me a Coffee](https://buymeacoffee.com/ekho974)
- Musiques libres de droits : sélection issue de [btahir/open-lofi](https://github.com/btahir/open-lofi)
