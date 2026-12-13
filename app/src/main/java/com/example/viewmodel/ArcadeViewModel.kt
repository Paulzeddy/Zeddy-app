package com.example.viewmodel

import android.app.Application
import android.content.Context
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.AchievementEntity
import com.example.data.ArcadeDatabase
import com.example.data.ArcadeRepository
import com.example.data.DailyChallengeEntity
import com.example.data.GameRecordEntity
import com.example.data.LocalLeaderboardEntity
import com.example.data.PlayerProfileEntity
import com.example.model.GameCategory
import com.example.util.ProgressBackupHelper
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

enum class ArcadeTab(val label: String) {
    HOME("Home"),
    LIBRARY("All 105"),
    DAILY("Daily"),
    AWARDS("Awards"),
    SETTINGS("Settings")
}

enum class LibrarySort(val label: String) {
    DEFAULT("Curated"),
    AZ("A–Z"),
    HIGH_SCORE("Best Score"),
    MOST_PLAYED("Most Played")
}

data class ArcadeUiState(
    val selectedTab: ArcadeTab = ArcadeTab.HOME,
    val activeGameId: String? = null,
    val searchQuery: String = "",
    val selectedCategory: GameCategory? = null,
    val favoritesOnly: Boolean = false,
    val sortMode: LibrarySort = LibrarySort.DEFAULT,
    val records: Map<String, GameRecordEntity> = emptyMap(),
    val achievements: Map<String, AchievementEntity> = emptyMap(),
    val dailyChallenges: List<DailyChallengeEntity> = emptyList(),
    val profile: PlayerProfileEntity = PlayerProfileEntity(),
    val leaderboard: List<LocalLeaderboardEntity> = emptyList(),
    val lastEarnedXp: Int = 0
)

private data class FilterState(
    val tab: ArcadeTab = ArcadeTab.HOME,
    val activeGameId: String? = null,
    val searchQuery: String = "",
    val selectedCategory: GameCategory? = null,
    val favoritesOnly: Boolean = false,
    val sortMode: LibrarySort = LibrarySort.DEFAULT,
    val lastEarnedXp: Int = 0
)

class ArcadeViewModel(application: Application) : AndroidViewModel(application) {

    private val repository = ArcadeRepository(
        ArcadeDatabase.getInstance(application).arcadeDao()
    )

    private val filterState = MutableStateFlow(FilterState())

    private val coreDataFlow = combine(
        repository.allRecords,
        repository.allAchievements,
        repository.observeTodayChallenges()
    ) { records, achievements, dailies ->
        Triple(records, achievements, dailies)
    }

    val uiState: StateFlow<ArcadeUiState> = combine(
        filterState,
        coreDataFlow,
        repository.profile,
        repository.leaderboard
    ) { filter, (records, achievements, dailies), profile, leaderboard ->
        ArcadeUiState(
            selectedTab = filter.tab,
            activeGameId = filter.activeGameId,
            searchQuery = filter.searchQuery,
            selectedCategory = filter.selectedCategory,
            favoritesOnly = filter.favoritesOnly,
            sortMode = filter.sortMode,
            records = records,
            achievements = achievements,
            dailyChallenges = dailies,
            profile = profile,
            leaderboard = leaderboard,
            lastEarnedXp = filter.lastEarnedXp
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = ArcadeUiState()
    )

    init {
        viewModelScope.launch {
            repository.ensureInitialized()
        }
    }

    fun selectTab(tab: ArcadeTab) {
        filterState.value = filterState.value.copy(tab = tab)
    }

    fun openCategory(category: GameCategory?) {
        filterState.value = filterState.value.copy(
            tab = ArcadeTab.LIBRARY,
            selectedCategory = category,
            favoritesOnly = false
        )
    }

    fun openFavorites() {
        filterState.value = filterState.value.copy(
            tab = ArcadeTab.LIBRARY,
            selectedCategory = null,
            favoritesOnly = true
        )
    }

    fun updateSearch(query: String) {
        filterState.value = filterState.value.copy(searchQuery = query)
    }

    fun selectCategoryFilter(category: GameCategory?) {
        filterState.value = filterState.value.copy(selectedCategory = category)
    }

    fun toggleFavoritesFilter() {
        filterState.value = filterState.value.copy(favoritesOnly = !filterState.value.favoritesOnly)
    }

    fun selectSort(sort: LibrarySort) {
        filterState.value = filterState.value.copy(sortMode = sort)
    }

    fun launchGame(gameId: String) {
        filterState.value = filterState.value.copy(activeGameId = gameId, lastEarnedXp = 0)
        viewModelScope.launch {
            repository.recordGameOpened(gameId)
        }
    }

    fun closeGame() {
        filterState.value = filterState.value.copy(activeGameId = null)
    }

    fun toggleFavorite(gameId: String) {
        viewModelScope.launch {
            repository.toggleFavorite(gameId)
        }
    }

    fun recordGameResult(gameId: String, score: Int, won: Boolean, difficulty: Int) {
        viewModelScope.launch {
            val xp = repository.recordSessionResult(gameId, score, won, difficulty)
            filterState.value = filterState.value.copy(lastEarnedXp = xp)
        }
    }

    fun updatePlayerName(name: String) {
        viewModelScope.launch { repository.updateProfileName(name) }
    }

    fun updateThemeMode(mode: Int) {
        viewModelScope.launch { repository.updateThemeMode(mode) }
    }

    fun updateHaptics(enabled: Boolean) {
        viewModelScope.launch { repository.updateHaptics(enabled) }
    }

    fun updateSoundEffects(enabled: Boolean) {
        viewModelScope.launch { repository.updateSoundEffects(enabled) }
    }

    fun updateMusicEnabled(enabled: Boolean) {
        viewModelScope.launch { repository.updateMusicEnabled(enabled) }
    }

    fun updateMusicPlaylistMode(mode: Int) {
        viewModelScope.launch { repository.updateMusicPlaylistMode(mode) }
    }

    fun updateOnlineRadioEnabled(enabled: Boolean) {
        viewModelScope.launch { repository.updateOnlineRadioEnabled(enabled) }
    }

    fun updateAvatarIndex(index: Int) {
        viewModelScope.launch { repository.updateAvatarIndex(index) }
    }

    fun buyOrEquipBoardTheme(themeIndex: Int, price: Int) {
        viewModelScope.launch { repository.buyOrEquipBoardTheme(themeIndex, price) }
    }

    fun buyOrEquipTitle(title: String, price: Int) {
        viewModelScope.launch { repository.buyOrEquipTitle(title, price) }
    }

    fun switchLocalPlayer(name: String, avatarIndex: Int) {
        viewModelScope.launch {
            repository.updateProfileName(name)
            repository.updateAvatarIndex(avatarIndex)
        }
    }

    suspend fun exportProgressToUri(context: Context, uri: Uri): Result<Unit> = runCatching {
        val json = repository.exportBackupJson()
        ProgressBackupHelper.writeToUri(context, uri, json).getOrThrow()
    }

    suspend fun importProgressFromUri(context: Context, uri: Uri): Result<Int> = runCatching {
        val json = ProgressBackupHelper.readFromUri(context, uri).getOrThrow()
        repository.importBackupJson(json).getOrThrow()
    }

    fun resetStats() {
        viewModelScope.launch { repository.resetAllStats() }
    }
}
