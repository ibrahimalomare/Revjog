package hu.revjog.game.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.FastForward
import androidx.compose.material.icons.filled.FastRewind
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material.icons.filled.SkipPrevious
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import hu.revjog.game.R
import hu.revjog.game.data.preferences.UserSettings
import hu.revjog.game.domain.StatisticsCalculator
import hu.revjog.game.engine.model.PlayerColor
import hu.revjog.game.engine.model.Position
import hu.revjog.game.engine.model.TurnPhase
import hu.revjog.game.ui.components.RevjogBoard
import hu.revjog.game.ui.theme.BoardThemes
import hu.revjog.game.ui.viewmodel.GameplayUiState
import hu.revjog.game.ui.viewmodel.ReplayViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ResultsScreen(
    gameplayUiState: GameplayUiState,
    settings: UserSettings,
    onRematch: () -> Unit,
    onReplay: (Long) -> Unit,
    onMainMenu: () -> Unit
) {
    val state = gameplayUiState.matchState
    val boardTheme = remember(settings.boardTheme, settings.highContrastMode) {
        BoardThemes.resolve(settings.boardTheme, settings.highContrastMode)
    }
    val lightName = gameplayUiState.config.lightPlayerName.ifBlank { stringResource(R.string.color_light) }
    val darkName = gameplayUiState.config.darkPlayerName.ifBlank { stringResource(R.string.color_dark) }
    val winner = state.matchWinner
    val bannerText = when (winner) {
        PlayerColor.LIGHT -> stringResource(R.string.results_winner_banner, lightName)
        PlayerColor.DARK -> stringResource(R.string.results_winner_banner, darkName)
        null -> stringResource(R.string.results_draw_banner)
    }

    Scaffold(
        topBar = {
            TopAppBar(title = { Text(stringResource(R.string.results_title)) })
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = bannerText,
                style = MaterialTheme.typography.headlineMedium,
                color = MaterialTheme.colorScheme.primary
            )

            Card(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(stringResource(R.string.results_final_score), style = MaterialTheme.typography.titleMedium)
                    state.round1Result?.let { r1 ->
                        ScoreRow(stringResource(R.string.results_round_1), "$lightName ${r1.lightScore} – ${r1.darkScore} $darkName")
                    }
                    state.round2Result?.let { r2 ->
                        ScoreRow(stringResource(R.string.results_round_2), "$lightName ${r2.lightScore} – ${r2.darkScore} $darkName")
                        ScoreRow(
                            stringResource(R.string.results_combined),
                            "$lightName ${state.combinedLightScore} – ${state.combinedDarkScore} $darkName",
                            highlight = true
                        )
                    }
                    Text(
                        text = stringResource(
                            R.string.results_duration,
                            StatisticsCalculator.formatDuration(gameplayUiState.elapsedDurationMs)
                        ),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            RevjogBoard(
                board = state.board,
                scoreSummary = state.scoreSummary,
                phase = TurnPhase.PROPOSAL,
                proposer = state.proposer,
                allocator = state.allocator,
                selectedDraftPositions = emptyList(),
                pendingProposal = null,
                previewAllocatorPosition = null,
                lastTurn = state.lastTurn,
                hintPositions = emptySet(),
                themeStyle = boardTheme,
                showScoringOverlay = true,
                showColorSymbols = settings.colorIndependentSymbols,
                animationDurationMs = 0,
                interactive = false,
                onCellClick = {}
            )

            // Breakdown of completed 2x2 scoring squares
            val scoringSquares = state.scoreSummary.completedScoringSquares
            Card(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(
                        text = stringResource(R.string.results_scoring_squares, scoringSquares.size),
                        style = MaterialTheme.typography.titleMedium
                    )
                    scoringSquares.forEach { sq ->
                        val topLeft = Position(sq.topLeftRow, sq.topLeftCol).label
                        val botRight = Position(sq.topLeftRow + 1, sq.topLeftCol + 1).label
                        val scorer = if (sq.winner == PlayerColor.LIGHT) lightName else darkName
                        Text(
                            text = "• $topLeft–$botRight → $scorer (+1)",
                            style = MaterialTheme.typography.bodyMedium
                        )
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Button(onClick = onRematch, modifier = Modifier.weight(1f)) {
                    Text(stringResource(R.string.results_rematch))
                }
                val matchId = gameplayUiState.savedMatchHistoryId
                OutlinedButton(
                    onClick = { if (matchId != null) onReplay(matchId) },
                    enabled = matchId != null,
                    modifier = Modifier.weight(1f)
                ) {
                    Text(stringResource(R.string.results_replay))
                }
            }

            OutlinedButton(onClick = onMainMenu, modifier = Modifier.fillMaxWidth()) {
                Text(stringResource(R.string.results_main_menu))
            }
        }
    }
}

@Composable
private fun ScoreRow(label: String, value: String, highlight: Boolean = false) {
    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
        Text(text = label, style = MaterialTheme.typography.bodyMedium)
        Text(
            text = value,
            style = MaterialTheme.typography.bodyLarge,
            fontWeight = if (highlight) FontWeight.Bold else FontWeight.Medium,
            color = if (highlight) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ReplayScreen(
    matchId: Long,
    viewModel: ReplayViewModel,
    settings: UserSettings,
    onBack: () -> Unit
) {
    LaunchedEffect(matchId) {
        viewModel.loadMatch(matchId)
    }
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val boardTheme = remember(settings.boardTheme, settings.highContrastMode) {
        BoardThemes.resolve(settings.boardTheme, settings.highContrastMode)
    }
    val lightLabel = stringResource(R.string.color_light)
    val darkLabel = stringResource(R.string.color_dark)

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(stringResource(R.string.replay_title)) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = stringResource(R.string.action_back))
                    }
                }
            )
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            val turn = uiState.currentTurn
            Card(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(
                        text = if (turn == null) {
                            stringResource(R.string.replay_initial_board)
                        } else {
                            stringResource(
                                R.string.replay_turn_detail,
                                turn.turnNumber,
                                turn.proposal.first.label,
                                turn.proposal.second.label,
                                if (turn.allocator == PlayerColor.LIGHT) lightLabel else darkLabel,
                                turn.allocation.allocatorPosition.label
                            )
                        },
                        style = MaterialTheme.typography.bodyLarge
                    )
                    Text(
                        text = "$lightLabel: ${uiState.scoreSummary.lightScore}  ·  $darkLabel: ${uiState.scoreSummary.darkScore}",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
            }

            RevjogBoard(
                board = uiState.board,
                scoreSummary = uiState.scoreSummary,
                phase = TurnPhase.PROPOSAL,
                proposer = turn?.proposer ?: PlayerColor.LIGHT,
                allocator = turn?.allocator ?: PlayerColor.DARK,
                selectedDraftPositions = emptyList(),
                pendingProposal = null,
                previewAllocatorPosition = null,
                lastTurn = turn,
                hintPositions = emptySet(),
                themeStyle = boardTheme,
                showScoringOverlay = true,
                showColorSymbols = settings.colorIndependentSymbols,
                animationDurationMs = 150,
                interactive = false,
                onCellClick = {}
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = viewModel::jumpToStart) {
                    Icon(Icons.Default.SkipPrevious, contentDescription = null)
                }
                IconButton(onClick = viewModel::stepBackward) {
                    Icon(Icons.Default.FastRewind, contentDescription = null)
                }
                Button(onClick = viewModel::toggleAutoPlay) {
                    Icon(if (uiState.isPlaying) Icons.Default.Pause else Icons.Default.PlayArrow, contentDescription = null)
                }
                IconButton(onClick = viewModel::stepForward) {
                    Icon(Icons.Default.FastForward, contentDescription = null)
                }
                IconButton(onClick = viewModel::jumpToEnd) {
                    Icon(Icons.Default.SkipNext, contentDescription = null)
                }
            }
            Spacer(modifier = Modifier.height(8.dp))
        }
    }
}
