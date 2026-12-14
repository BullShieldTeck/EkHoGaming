package re.ekho.gaming.core.hub

import kotlinx.coroutines.flow.StateFlow
import re.ekho.gaming.core.audio.HapticHelper
import re.ekho.gaming.core.audio.MusicPackUiState
import re.ekho.gaming.core.audio.MusicPlaybackState
import re.ekho.gaming.core.audio.SoundEngine
import re.ekho.gaming.core.data.CustomThemeSpec
import re.ekho.gaming.core.data.CustomThemeStore
import re.ekho.gaming.core.ui.theme.SoundTimbre

data class EkHoGameDefinition(
    val id: String,
    val title: String,
    val tagline: String,
    val description: String,
    val category: String,
    val versionLabel: String,
    val levelCount: Int,
    val maxStars: Int,
    val badgeCount: Int,
    val accentPrimaryHex: Long,
    val accentSecondaryHex: Long,
    val isNew: Boolean = false,
    val optionalAssetPackUrl: String? = null,
    val optionalAssetPackSizeMb: Float = 0f
)

data class GameSummaryStats(
    val totalStars: Int = 0,
    val maxStars: Int = 360,
    val highestUnlockedLevel: Int = 1,
    val endlessHighScore: Int = 0,
    val unlockedBadges: Int = 0,
    val totalBadges: Int = 28,
    val gamesPlayed: Int = 0,
    val campaignScoreSum: Int = 0,
    val endlessBestWave: Int = 1
) {
    val hasSavedData: Boolean
        get() = totalStars > 0 || highestUnlockedLevel > 1 || endlessHighScore > 0 || gamesPlayed > 0 || unlockedBadges > 0
}

data class HubSharedAudioState(
    val soundEnabled: Boolean = true,
    val musicEnabled: Boolean = true,
    val soundVolume: Float = 0.85f,
    val musicVolume: Float = 0.4f,
    val hapticsEnabled: Boolean = true,
    val screenShakeEnabled: Boolean = true,
    val soundPackOverride: SoundTimbre? = null,
    val unlockAllThemes: Boolean = false,
    val currentStreakDays: Int = 1,
    val bestStreakDays: Int = 1,
    val keepScreenOn: Boolean = true,
    val leaderboardEnabled: Boolean = false,
    val campaignRank: Int? = null,
    val campaignTotalPlayers: Int = 0,
    val endlessRank: Int? = null,
    val endlessTotalPlayers: Int = 0
)

class HubGameBridge(
    val musicState: StateFlow<MusicPlaybackState>,
    val musicPackState: StateFlow<MusicPackUiState>,
    val sharedAudio: StateFlow<HubSharedAudioState>,
    val customThemes: StateFlow<List<CustomThemeSpec>>,
    val isCheckingUpdate: StateFlow<Boolean>,
    val soundEngine: SoundEngine,
    val hapticHelper: HapticHelper,
    val customThemeStore: CustomThemeStore,
    val appVersionName: String,
    val onRecordDailyActivity: () -> Unit,
    val onSetInActiveGame: (Boolean) -> Unit,
    val onToggleMusic: () -> Unit,
    val onPreviousMusic: () -> Unit,
    val onNextMusic: () -> Unit,
    val onSetMusicVolume: (Float) -> Unit,
    val onToggleSound: () -> Unit,
    val onSetSoundVolume: (Float) -> Unit,
    val onPreviewSfxVolume: () -> Unit,
    val onToggleHaptics: () -> Unit,
    val onToggleScreenShake: () -> Unit,
    val onSetSoundPackOverride: (SoundTimbre?) -> Unit,
    val onSetUnlockAllThemes: (Boolean) -> Unit,
    val onDownloadMusicPack: () -> Unit,
    val onCancelMusicPackDownload: () -> Unit,
    val onDeleteMusicPack: () -> Unit,
    val onCheckHubUpdates: () -> Unit,
    val onOpenLeaderboard: (String) -> Unit = {},
    val onReturnToHub: () -> Unit
)
