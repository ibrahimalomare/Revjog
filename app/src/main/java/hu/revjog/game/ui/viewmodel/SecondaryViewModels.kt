package hu.revjog.game.ui.viewmodel

import androidx.appcompat.app.AppCompatDelegate
import androidx.core.os.LocaleListCompat
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import hu.revjog.game.audio.SoundManager
import hu.revjog.game.data.db.AchievementEntity
import hu.revjog.game.data.db.MatchHistoryEntity
import hu.revjog.game.data.preferences.AnimationSpeed
import hu.revjog.game.data.preferences.AppLanguage
import hu.revjog.game.data.preferences.BoardThemeId
import hu.revjog.game.data.preferences.SettingsRepository
import hu.revjog.game.data.preferences.UserSettings
import hu.revjog.game.data.repository.GameRepository
import hu.revjog.game.domain.AchievementId
import hu.revjog.game.domain.PlayerStatistics
import hu.revjog.game.domain.StatisticsCalculator
import hu.revjog.game.engine.board.Board
import hu.revjog.game.engine.model.PlayerColor
import hu.revjog.game.engine.model.Position
import hu.revjog.game.engine.model.Proposal
import hu.revjog.game.engine.model.ScoreSummary
import hu.revjog.game.engine.model.TurnPhase
import hu.revjog.game.engine.model.TurnRecord
import hu.revjog.game.engine.rules.ScoringEngine
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

// --- Replay ViewModel ---

data class ReplayUiState(
    val match: MatchHistoryEntity? = null,
    val turns: List<TurnRecord> = emptyList(),
    val currentStep: Int = 0, // 0 = empty board, 1..turns.size
    val board: Board = Board.empty(),
    val scoreSummary: ScoreSummary = ScoringEngine.evaluate(Board.empty()),
    val isPlaying: Boolean = false
) {
    val currentTurn: TurnRecord? get() = if (currentStep in 1..turns.size) turns[currentStep - 1] else null
}

@HiltViewModel
class ReplayViewModel @Inject constructor(
    private val gameRepository: GameRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow(ReplayUiState())
    val uiState: StateFlow<ReplayUiState> = _uiState.asStateFlow()
    private var playJob: Job? = null

    fun loadMatch(matchId: Long) {
        viewModelScope.launch {
            val match = gameRepository.getMatchById(matchId) ?: return@launch
            val turns = gameRepository.decodeHistory(match.historyJson)
            _uiState.value = ReplayUiState(
                match = match,
                turns = turns,
                currentStep = 0,
                board = Board.empty(),
                scoreSummary = ScoringEngine.evaluate(Board.empty())
            )
        }
    }

    fun stepTo(index: Int) {
        val st = _uiState.value
        val clamped = index.coerceIn(0, st.turns.size)
        val board = reconstructBoardAtStep(st.turns, clamped)
        _uiState.update {
            it.copy(
                currentStep = clamped,
                board = board,
                scoreSummary = ScoringEngine.evaluate(board)
            )
        }
    }

    fun stepForward() = stepTo(_uiState.value.currentStep + 1)
    fun stepBackward() = stepTo(_uiState.value.currentStep - 1)
    fun jumpToStart() = stepTo(0)
    fun jumpToEnd() = stepTo(_uiState.value.turns.size)

    fun toggleAutoPlay() {
        if (_uiState.value.isPlaying) {
            playJob?.cancel()
            _uiState.update { it.copy(isPlaying = false) }
        } else {
            _uiState.update { it.copy(isPlaying = true) }
            playJob = viewModelScope.launch {
                while (_uiState.value.currentStep < _uiState.value.turns.size) {
                    delay(850L)
                    stepForward()
                }
                _uiState.update { it.copy(isPlaying = false) }
            }
        }
    }

    private fun reconstructBoardAtStep(turns: List<TurnRecord>, step: Int): Board {
        if (step <= 0) return Board.empty()
        val targetRound = turns[step - 1].roundNumber
        var board = Board.empty()
        for (i in 0 until step) {
            val t = turns[i]
            if (t.roundNumber != targetRound) continue
            board = board.withPairPlaced(
                pos1 = t.allocation.allocatorPosition,
                color1 = t.allocator,
                pos2 = t.allocation.proposerPosition,
                color2 = t.proposer
            )
        }
        return board
    }
}

// --- Statistics ViewModel ---

data class StatisticsUiState(
    val stats: PlayerStatistics = PlayerStatistics(),
    val matches: List<MatchHistoryEntity> = emptyList()
)

@HiltViewModel
class StatisticsViewModel @Inject constructor(
    gameRepository: GameRepository
) : ViewModel() {

    val uiState: StateFlow<StatisticsUiState> = gameRepository.observeMatchHistory()
        .map { list -> StatisticsUiState(StatisticsCalculator.calculate(list), list) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), StatisticsUiState())
}

// --- Achievements ViewModel ---

@HiltViewModel
class AchievementsViewModel @Inject constructor(
    gameRepository: GameRepository
) : ViewModel() {

    val achievements: StateFlow<List<AchievementEntity>> = gameRepository.observeAchievements()
        .map { stored ->
            val byId = stored.associateBy { it.achievementId }
            AchievementId.entries.map { id ->
                byId[id.name] ?: AchievementEntity(
                    achievementId = id.name,
                    isUnlocked = false,
                    progressCurrent = 0,
                    progressTarget = id.target,
                    unlockedAtMs = null
                )
            }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())
}

// --- Settings ViewModel ---

@HiltViewModel
class SettingsViewModel @Inject constructor(
    private val settingsRepository: SettingsRepository,
    private val gameRepository: GameRepository,
    private val soundManager: SoundManager
) : ViewModel() {

    val settings: StateFlow<UserSettings> = settingsRepository.settingsFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), UserSettings())

    fun setLanguage(lang: AppLanguage) {
        viewModelScope.launch {
            settingsRepository.setLanguage(lang)
            val locales = when (lang) {
                AppLanguage.SYSTEM -> LocaleListCompat.getEmptyLocaleList()
                AppLanguage.HUNGARIAN -> LocaleListCompat.forLanguageTags("hu")
                AppLanguage.ENGLISH -> LocaleListCompat.forLanguageTags("en")
            }
            AppCompatDelegate.setApplicationLocales(locales)
        }
    }

    fun setSoundEffects(enabled: Boolean) = viewModelScope.launch {
        settingsRepository.setSoundEffects(enabled)
        soundManager.updateSettings(settings.value.copy(soundEffectsEnabled = enabled))
    }

    fun setMusic(enabled: Boolean) = viewModelScope.launch {
        settingsRepository.setMusic(enabled)
        soundManager.updateSettings(settings.value.copy(musicEnabled = enabled))
    }

    fun setVibration(enabled: Boolean) = viewModelScope.launch {
        settingsRepository.setVibration(enabled)
        soundManager.updateSettings(settings.value.copy(vibrationEnabled = enabled))
    }

    fun setAnimationSpeed(speed: AnimationSpeed) = viewModelScope.launch {
        settingsRepository.setAnimationSpeed(speed)
    }

    fun setBoardTheme(theme: BoardThemeId) = viewModelScope.launch {
        settingsRepository.setBoardTheme(theme)
    }

    fun setScoringOverlay(enabled: Boolean) = viewModelScope.launch {
        settingsRepository.setScoringOverlay(enabled)
    }

    fun setHighContrast(enabled: Boolean) = viewModelScope.launch {
        settingsRepository.setHighContrast(enabled)
    }

    fun setColorSymbols(enabled: Boolean) = viewModelScope.launch {
        settingsRepository.setColorIndependentSymbols(enabled)
    }

    fun resetStatistics() = viewModelScope.launch {
        gameRepository.resetAllStatistics()
    }
}

// --- Interactive 8-Step Tutorial ViewModel ---

data class TutorialUiState(
    val stepIndex: Int = 0, // 0..7
    val board: Board = Board.empty(),
    val phase: TurnPhase = TurnPhase.PROPOSAL,
    val selectedDraft: List<Position> = emptyList(),
    val pendingProposal: Proposal? = null,
    val stepCompleted: Boolean = true
) {
    val scoreSummary: ScoreSummary get() = ScoringEngine.evaluate(board)
}

@HiltViewModel
class TutorialViewModel @Inject constructor() : ViewModel() {

    private val _uiState = MutableStateFlow(TutorialUiState())
    val uiState: StateFlow<TutorialUiState> = _uiState.asStateFlow()

    init {
        loadStep(0)
    }

    fun nextStep() {
        val next = (_uiState.value.stepIndex + 1).coerceAtMost(7)
        loadStep(next)
    }

    fun prevStep() {
        val prev = (_uiState.value.stepIndex - 1).coerceAtLeast(0)
        loadStep(prev)
    }

    fun onTutorialCellClick(pos: Position) {
        val st = _uiState.value
        when (st.stepIndex) {
            1 -> {
                // Step 2: Interactive Proposal — tap two empty cells
                val draft = st.selectedDraft.toMutableList()
                if (draft.contains(pos)) draft.remove(pos) else {
                    if (draft.size == 2) draft.removeAt(0)
                    draft.add(pos)
                }
                _uiState.update {
                    it.copy(
                        selectedDraft = draft,
                        stepCompleted = draft.size == 2
                    )
                }
            }
            2 -> {
                // Step 3: Interactive Allocation — tap one of the two proposed cells
                val prop = st.pendingProposal ?: return
                if (!prop.contains(pos)) return
                val other = prop.other(pos)
                val nextBoard = st.board.withPairPlaced(pos, PlayerColor.DARK, other, PlayerColor.LIGHT)
                _uiState.update {
                    it.copy(
                        board = nextBoard,
                        pendingProposal = null,
                        phase = TurnPhase.PROPOSAL,
                        stepCompleted = true
                    )
                }
            }
        }
    }

    private fun loadStep(index: Int) {
        val state = when (index) {
            0 -> TutorialUiState(stepIndex = 0, board = Board.empty(), stepCompleted = true)
            1 -> TutorialUiState(stepIndex = 1, board = Board.empty(), phase = TurnPhase.PROPOSAL, stepCompleted = false)
            2 -> TutorialUiState(
                stepIndex = 2,
                board = Board.empty(),
                phase = TurnPhase.ALLOCATION,
                pendingProposal = Proposal(Position.fromLabel("C3"), Position.fromLabel("D4")),
                stepCompleted = false
            )
            3 -> {
                val b = Board.empty()
                    .withPairPlaced(Position.fromLabel("C3"), PlayerColor.LIGHT, Position.fromLabel("D4"), PlayerColor.DARK)
                    .withPairPlaced(Position.fromLabel("C4"), PlayerColor.DARK, Position.fromLabel("D3"), PlayerColor.LIGHT)
                TutorialUiState(stepIndex = 3, board = b, stepCompleted = true)
            }
            4 -> {
                // Law of Rarity: 1 Light + 3 Dark in top-left 2x2 -> Light +1
                val cells = ByteArray(36)
                cells[0] = Board.LIGHT_BYTE
                cells[1] = Board.DARK_BYTE
                cells[6] = Board.DARK_BYTE
                cells[7] = Board.DARK_BYTE
                TutorialUiState(stepIndex = 4, board = Board.fromRaw(cells), stepCompleted = true)
            }
            5 -> {
                // Overlapping 2x2 squares: 3x3 block of Dark with 1 Light in center (C3) -> 4 points!
                val cells = ByteArray(36)
                for (r in 1..3) {
                    for (c in 1..3) {
                        cells[r * 6 + c] = if (r == 2 && c == 2) Board.LIGHT_BYTE else Board.DARK_BYTE
                    }
                }
                TutorialUiState(stepIndex = 5, board = Board.fromRaw(cells), stepCompleted = true)
            }
            6 -> {
                // Fork / Strategy illustration
                val cells = ByteArray(36)
                cells[7] = Board.DARK_BYTE
                cells[8] = Board.DARK_BYTE
                cells[13] = Board.DARK_BYTE
                cells[15] = Board.LIGHT_BYTE
                cells[20] = Board.LIGHT_BYTE
                cells[21] = Board.LIGHT_BYTE
                TutorialUiState(
                    stepIndex = 6,
                    board = Board.fromRaw(cells),
                    phase = TurnPhase.ALLOCATION,
                    pendingProposal = Proposal(Position(2, 2), Position(2, 4)),
                    stepCompleted = true
                )
            }
            else -> TutorialUiState(stepIndex = 7, board = Board.empty(), stepCompleted = true)
        }
        _uiState.value = state
    }
}
