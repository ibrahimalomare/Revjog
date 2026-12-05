package hu.revjog.game.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import hu.revjog.game.audio.SoundEffect
import hu.revjog.game.audio.SoundManager
import hu.revjog.game.data.preferences.SettingsRepository
import hu.revjog.game.data.preferences.UserSettings
import hu.revjog.game.data.repository.ActiveMatchConfig
import hu.revjog.game.data.repository.GameRepository
import hu.revjog.game.domain.AchievementTracker
import hu.revjog.game.engine.ai.AiEngine
import hu.revjog.game.engine.model.AiDifficulty
import hu.revjog.game.engine.model.GameMode
import hu.revjog.game.engine.model.MatchFormat
import hu.revjog.game.engine.model.PlayerColor
import hu.revjog.game.engine.model.Position
import hu.revjog.game.engine.model.ScoreSummary
import hu.revjog.game.engine.model.StrategicHint
import hu.revjog.game.engine.model.TurnPhase
import hu.revjog.game.engine.rules.MatchState
import hu.revjog.game.engine.rules.RevjogEngine
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import javax.inject.Inject

data class GameplayUiState(
    val config: ActiveMatchConfig = ActiveMatchConfig(),
    val matchState: MatchState = RevjogEngine.createNewMatch(),
    val selectedDraftPositions: List<Position> = emptyList(),
    val previewAllocatorPosition: Position? = null,
    val previewOption1Score: ScoreSummary? = null,
    val previewOption2Score: ScoreSummary? = null,
    val showScoringOverlay: Boolean = true,
    val isAiThinking: Boolean = false,
    val isAiPaused: Boolean = false,
    val aiSpeedDelayMs: Long = 650L,
    val activeHint: StrategicHint? = null,
    val elapsedDurationMs: Long = 0L,
    val remainingTurnSeconds: Int? = null,
    val savedMatchHistoryId: Long? = null
) {
    val isUndoAndHintPermitted: Boolean
        get() = config.gameMode == GameMode.PRACTICE && config.matchFormat != MatchFormat.OFFICIAL_TWO_ROUND

    fun isCurrentTurnHuman(): Boolean {
        val active = matchState.activePlayer
        return when (config.gameMode) {
            GameMode.LOCAL_MULTIPLAYER, GameMode.PRACTICE -> true
            GameMode.AI_VS_AI -> false
            GameMode.VS_AI -> active == config.humanColor
        }
    }

    fun currentAiDifficulty(): AiDifficulty? {
        val active = matchState.activePlayer
        return when (config.gameMode) {
            GameMode.VS_AI -> if (active == PlayerColor.LIGHT) config.lightAiDifficulty else config.darkAiDifficulty
            GameMode.AI_VS_AI -> if (active == PlayerColor.LIGHT) {
                config.lightAiDifficulty ?: AiDifficulty.MEDIUM
            } else {
                config.darkAiDifficulty ?: AiDifficulty.MEDIUM
            }
            else -> null
        }
    }
}

@HiltViewModel
class GameplayViewModel @Inject constructor(
    private val gameRepository: GameRepository,
    private val settingsRepository: SettingsRepository,
    private val soundManager: SoundManager,
    private val aiEngine: AiEngine
) : ViewModel() {

    private val _uiState = MutableStateFlow(GameplayUiState())
    val uiState: StateFlow<GameplayUiState> = _uiState.asStateFlow()

    val settings: StateFlow<UserSettings> = settingsRepository.settingsFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), UserSettings())

    private var aiJob: Job? = null
    private var timerJob: Job? = null

    init {
        viewModelScope.launch {
            settingsRepository.settingsFlow.collect { s ->
                soundManager.updateSettings(s)
                _uiState.update { it.copy(showScoringOverlay = s.showScoringOverlay) }
            }
        }
    }

    fun startNewMatch(config: ActiveMatchConfig) {
        cancelBackgroundJobs()
        val initial = RevjogEngine.createNewMatch(
            matchFormat = config.matchFormat,
            startingProposer = config.startingProposerRound1
        )
        _uiState.value = GameplayUiState(
            config = config,
            matchState = initial,
            showScoringOverlay = settings.value.showScoringOverlay,
            remainingTurnSeconds = if (config.turnTimerSeconds > 0) config.turnTimerSeconds else null
        )
        persistState()
        startClock()
        triggerAiIfNeeded()
    }

    fun resumeSavedGame() {
        cancelBackgroundJobs()
        viewModelScope.launch {
            val restored = gameRepository.restoreSavedGame()
            if (restored != null) {
                val st = restored.state
                val opt1 = st.pendingProposal?.let { RevjogEngine.previewAllocation(st, it.first) }
                val opt2 = st.pendingProposal?.let { RevjogEngine.previewAllocation(st, it.second) }
                _uiState.value = GameplayUiState(
                    config = restored.config,
                    matchState = st,
                    previewAllocatorPosition = st.pendingProposal?.first,
                    previewOption1Score = opt1,
                    previewOption2Score = opt2,
                    showScoringOverlay = settings.value.showScoringOverlay,
                    elapsedDurationMs = restored.elapsedDurationMs,
                    remainingTurnSeconds = if (restored.config.turnTimerSeconds > 0) restored.config.turnTimerSeconds else null
                )
                startClock()
                triggerAiIfNeeded()
            } else {
                startNewMatch(ActiveMatchConfig())
            }
        }
    }

    fun onCellClicked(pos: Position) {
        val current = _uiState.value
        val state = current.matchState
        if (state.isRoundFinished || state.isMatchFinished || !current.isCurrentTurnHuman() || current.isAiThinking) {
            return
        }

        if (state.phase == TurnPhase.PROPOSAL) {
            if (!state.board.isEmpty(pos)) return
            val draft = current.selectedDraftPositions.toMutableList()
            if (draft.contains(pos)) {
                draft.remove(pos)
            } else {
                if (draft.size == 2) draft.removeAt(0)
                draft.add(pos)
            }
            soundManager.play(SoundEffect.SELECT)
            _uiState.update { it.copy(selectedDraftPositions = draft) }
        } else {
            val prop = state.pendingProposal ?: return
            if (!prop.contains(pos)) return
            soundManager.play(SoundEffect.SELECT)
            _uiState.update { it.copy(previewAllocatorPosition = pos) }
        }
    }

    fun clearDraftSelection() {
        _uiState.update { it.copy(selectedDraftPositions = emptyList()) }
    }

    fun confirmProposal() {
        val current = _uiState.value
        val draft = current.selectedDraftPositions
        if (draft.size != 2) return
        applyProposal(draft[0], draft[1])
    }

    fun selectAllocationOption(pos: Position) {
        val prop = _uiState.value.matchState.pendingProposal ?: return
        if (!prop.contains(pos)) return
        soundManager.play(SoundEffect.SELECT)
        _uiState.update { it.copy(previewAllocatorPosition = pos) }
    }

    fun confirmAllocation() {
        val chosen = _uiState.value.previewAllocatorPosition ?: return
        applyAllocation(chosen)
    }

    private fun applyProposal(first: Position, second: Position) {
        val current = _uiState.value
        val result = RevjogEngine.propose(current.matchState, first, second)
        result.onSuccess { nextState ->
            soundManager.play(SoundEffect.PROPOSE)
            val opt1 = RevjogEngine.previewAllocation(nextState, first)
            val opt2 = RevjogEngine.previewAllocation(nextState, second)
            _uiState.update {
                it.copy(
                    matchState = nextState,
                    selectedDraftPositions = emptyList(),
                    previewAllocatorPosition = first,
                    previewOption1Score = opt1,
                    previewOption2Score = opt2,
                    activeHint = null,
                    remainingTurnSeconds = if (it.config.turnTimerSeconds > 0) it.config.turnTimerSeconds else null
                )
            }
            persistState()
            triggerAiIfNeeded()
        }
    }

    private fun applyAllocation(allocatorPos: Position) {
        val current = _uiState.value
        val result = RevjogEngine.allocate(
            state = current.matchState,
            allocatorPosition = allocatorPos,
            timestampMs = System.currentTimeMillis(),
            roundDurationMs = current.elapsedDurationMs
        )
        result.onSuccess { nextState ->
            val last = nextState.lastTurn
            val scoredNow = (last?.newlyScoredLight ?: 0) > 0 || (last?.newlyScoredDark ?: 0) > 0
            soundManager.play(if (scoredNow) SoundEffect.SCORE_SQUARE else SoundEffect.PLACE_DISC)

            _uiState.update {
                it.copy(
                    matchState = nextState,
                    selectedDraftPositions = emptyList(),
                    previewAllocatorPosition = null,
                    previewOption1Score = null,
                    previewOption2Score = null,
                    activeHint = null,
                    remainingTurnSeconds = if (it.config.turnTimerSeconds > 0) it.config.turnTimerSeconds else null
                )
            }

            if (nextState.isMatchFinished) {
                onMatchFinished(nextState)
            } else {
                persistState()
                if (!nextState.isRoundFinished) {
                    triggerAiIfNeeded()
                }
            }
        }
    }

    fun startRound2() {
        val current = _uiState.value
        RevjogEngine.startNextRound(current.matchState).onSuccess { nextState ->
            _uiState.update {
                it.copy(
                    matchState = nextState,
                    selectedDraftPositions = emptyList(),
                    previewAllocatorPosition = null,
                    previewOption1Score = null,
                    previewOption2Score = null,
                    activeHint = null
                )
            }
            persistState()
            triggerAiIfNeeded()
        }
    }

    fun undoLastMove() {
        val current = _uiState.value
        if (!current.isUndoAndHintPermitted) return
        RevjogEngine.undo(current.matchState, allowUndo = true).onSuccess { prev ->
            soundManager.play(SoundEffect.SELECT)
            _uiState.update {
                it.copy(
                    matchState = prev,
                    selectedDraftPositions = emptyList(),
                    previewAllocatorPosition = null,
                    previewOption1Score = null,
                    previewOption2Score = null,
                    activeHint = null
                )
            }
            persistState()
        }
    }

    fun requestHint() {
        val current = _uiState.value
        if (!current.isUndoAndHintPermitted || current.matchState.isRoundFinished) return
        viewModelScope.launch {
            val hint = withContext(Dispatchers.Default) {
                aiEngine.getStrategicHint(current.matchState)
            }
            _uiState.update { it.copy(activeHint = hint) }
        }
    }

    fun toggleScoringOverlay() {
        _uiState.update { it.copy(showScoringOverlay = !it.showScoringOverlay) }
    }

    fun toggleAiPause() {
        val nextPaused = !_uiState.value.isAiPaused
        _uiState.update { it.copy(isAiPaused = nextPaused) }
        if (!nextPaused) triggerAiIfNeeded() else aiJob?.cancel()
    }

    fun setAiSpeedDelay(delayMs: Long) {
        _uiState.update { it.copy(aiSpeedDelayMs = delayMs.coerceIn(150L, 1800L)) }
    }

    fun rematch() {
        startNewMatch(_uiState.value.config)
    }

    private fun triggerAiIfNeeded() {
        val current = _uiState.value
        val state = current.matchState
        if (state.isRoundFinished || state.isMatchFinished || current.isCurrentTurnHuman() || current.isAiPaused) {
            return
        }
        val diff = current.currentAiDifficulty() ?: return

        aiJob?.cancel()
        aiJob = viewModelScope.launch {
            _uiState.update { it.copy(isAiThinking = true) }
            val delayTime = if (current.config.gameMode == GameMode.AI_VS_AI) {
                _uiState.value.aiSpeedDelayMs
            } else {
                (380L * settings.value.animationSpeed.multiplier).toLong()
            }
            delay(delayTime)

            val freshState = _uiState.value.matchState
            if (freshState.isRoundFinished || freshState.isMatchFinished || _uiState.value.isAiPaused) {
                _uiState.update { it.copy(isAiThinking = false) }
                return@launch
            }

            if (freshState.phase == TurnPhase.PROPOSAL) {
                val proposal = withContext(Dispatchers.Default) {
                    aiEngine.chooseProposal(freshState, diff)
                }
                _uiState.update { it.copy(isAiThinking = false) }
                applyProposal(proposal.first, proposal.second)
            } else {
                val allocPos = withContext(Dispatchers.Default) {
                    aiEngine.chooseAllocation(freshState, diff)
                }
                _uiState.update { it.copy(isAiThinking = false) }
                applyAllocation(allocPos)
            }
        }
    }

    private fun onMatchFinished(finalState: MatchState) {
        cancelBackgroundJobs()
        val cfg = _uiState.value.config
        val winner = finalState.matchWinner
        val effect = when {
            winner == null -> SoundEffect.DRAW
            cfg.gameMode == GameMode.VS_AI && winner == cfg.humanColor -> SoundEffect.WIN
            cfg.gameMode == GameMode.VS_AI && winner != cfg.humanColor -> SoundEffect.LOSE
            else -> SoundEffect.WIN
        }
        soundManager.play(effect)

        viewModelScope.launch {
            val matchId = gameRepository.recordCompletedMatch(
                config = cfg,
                state = finalState,
                durationMs = _uiState.value.elapsedDurationMs
            )
            val allMatches = gameRepository.getAllMatches()
            val existingAch = gameRepository.getAllAchievements().associateBy { it.achievementId }
            val updatedAch = AchievementTracker.evaluateAll(
                matches = allMatches,
                existing = existingAch,
                decodeHistory = gameRepository::decodeHistory
            )
            gameRepository.saveAchievements(updatedAch)
            _uiState.update { it.copy(savedMatchHistoryId = matchId) }
        }
    }

    private fun persistState() {
        val current = _uiState.value
        viewModelScope.launch {
            gameRepository.saveActiveGame(current.config, current.matchState, current.elapsedDurationMs)
        }
    }

    private fun startClock() {
        timerJob?.cancel()
        timerJob = viewModelScope.launch {
            while (true) {
                delay(1000L)
                val cur = _uiState.value
                if (cur.matchState.isMatchFinished || cur.matchState.isRoundFinished || cur.isAiPaused) continue
                _uiState.update { st ->
                    val nextRem = st.remainingTurnSeconds?.let { (it - 1).coerceAtLeast(0) }
                    st.copy(
                        elapsedDurationMs = st.elapsedDurationMs + 1000L,
                        remainingTurnSeconds = nextRem
                    )
                }
            }
        }
    }

    private fun cancelBackgroundJobs() {
        aiJob?.cancel()
        timerJob?.cancel()
    }

    override fun onCleared() {
        cancelBackgroundJobs()
        super.onCleared()
    }
}
