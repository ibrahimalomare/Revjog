package hu.revjog.game.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Undo
import androidx.compose.material.icons.filled.GridOn
import androidx.compose.material.icons.filled.Lightbulb
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import hu.revjog.game.R
import hu.revjog.game.engine.model.GameMode
import hu.revjog.game.engine.model.HintReason
import hu.revjog.game.engine.model.MatchFormat
import hu.revjog.game.engine.model.PlayerColor
import hu.revjog.game.engine.model.TurnPhase
import hu.revjog.game.ui.components.RevjogBoard
import hu.revjog.game.ui.theme.BoardThemes
import hu.revjog.game.ui.theme.EbonyDisc
import hu.revjog.game.ui.theme.PolishedBone
import hu.revjog.game.ui.viewmodel.GameplayViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun GameplayScreen(
    viewModel: GameplayViewModel,
    onNavigateBackToMenu: () -> Unit,
    onMatchFinished: () -> Unit
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val settings by viewModel.settings.collectAsStateWithLifecycle()
    var showExitDialog by remember { mutableStateOf(false) }

    val state = uiState.matchState
    val boardTheme = remember(settings.boardTheme, settings.highContrastMode) {
        BoardThemes.resolve(settings.boardTheme, settings.highContrastMode)
    }

    LaunchedEffect(state.isMatchFinished) {
        if (state.isMatchFinished) {
            onMatchFinished()
        }
    }

    if (showExitDialog) {
        AlertDialog(
            onDismissRequest = { showExitDialog = false },
            title = { Text(stringResource(R.string.game_exit_confirm_title)) },
            text = { Text(stringResource(R.string.game_exit_confirm_body)) },
            confirmButton = {
                TextButton(onClick = {
                    showExitDialog = false
                    onNavigateBackToMenu()
                }) { Text(stringResource(R.string.action_confirm)) }
            },
            dismissButton = {
                TextButton(onClick = { showExitDialog = false }) {
                    Text(stringResource(R.string.action_cancel))
                }
            }
        )
    }

    val lightName = uiState.config.lightPlayerName.ifBlank { stringResource(R.string.color_light) }
    val darkName = uiState.config.darkPlayerName.ifBlank { stringResource(R.string.color_dark) }
    val activeName = if (state.activePlayer == PlayerColor.LIGHT) lightName else darkName
    val totalRounds = if (state.matchFormat == MatchFormat.OFFICIAL_TWO_ROUND) 2 else 1

    val hintPositions = buildSet {
        uiState.activeHint?.recommendedProposal?.let { add(it.first); add(it.second) }
        uiState.activeHint?.recommendedAllocation?.let { add(it) }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text(stringResource(R.string.app_name), style = MaterialTheme.typography.titleLarge)
                        Text(
                            text = "${stringResource(R.string.game_round_indicator, state.roundNumber, totalRounds)} · ${stringResource(R.string.game_turn_indicator, state.currentTurnNumber)}",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                },
                navigationIcon = {
                    IconButton(onClick = { showExitDialog = true }) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = stringResource(R.string.action_back))
                    }
                },
                actions = {
                    IconButton(onClick = viewModel::toggleScoringOverlay) {
                        Icon(
                            imageVector = Icons.Default.GridOn,
                            contentDescription = stringResource(R.string.game_overlay_toggle),
                            tint = if (uiState.showScoringOverlay) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                        )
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
                .padding(horizontal = 14.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            // Player Score Cards
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                PlayerScoreCard(
                    name = lightName,
                    isLight = true,
                    roundScore = state.scoreSummary.lightScore,
                    combinedScore = if (totalRounds == 2) state.combinedLightScore else null,
                    isActive = state.activePlayer == PlayerColor.LIGHT && !state.isRoundFinished,
                    roleLabel = if (state.proposer == PlayerColor.LIGHT) {
                        stringResource(R.string.phase_propose)
                    } else {
                        stringResource(R.string.phase_choose)
                    },
                    modifier = Modifier.weight(1f)
                )
                PlayerScoreCard(
                    name = darkName,
                    isLight = false,
                    roundScore = state.scoreSummary.darkScore,
                    combinedScore = if (totalRounds == 2) state.combinedDarkScore else null,
                    isActive = state.activePlayer == PlayerColor.DARK && !state.isRoundFinished,
                    roleLabel = if (state.proposer == PlayerColor.DARK) {
                        stringResource(R.string.phase_propose)
                    } else {
                        stringResource(R.string.phase_choose)
                    },
                    modifier = Modifier.weight(1f)
                )
            }

            // Remaining Empty Cells & Optional Turn Timer Row
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = stringResource(R.string.game_remaining_cells, state.board.emptyCount),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                if (uiState.remainingTurnSeconds != null) {
                    Text(
                        text = stringResource(R.string.config_timer_seconds, uiState.remainingTurnSeconds!!),
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
            }

            // Interactive 6x6 Révjog Board
            RevjogBoard(
                board = state.board,
                scoreSummary = state.scoreSummary,
                phase = state.phase,
                proposer = state.proposer,
                allocator = state.allocator,
                selectedDraftPositions = uiState.selectedDraftPositions,
                pendingProposal = state.pendingProposal,
                previewAllocatorPosition = uiState.previewAllocatorPosition,
                lastTurn = state.lastTurn,
                hintPositions = hintPositions,
                themeStyle = boardTheme,
                showScoringOverlay = uiState.showScoringOverlay,
                showColorSymbols = settings.colorIndependentSymbols,
                animationDurationMs = (240 * settings.animationSpeed.multiplier).toInt(),
                interactive = uiState.isCurrentTurnHuman() && !state.isRoundFinished && !uiState.isAiThinking,
                onCellClick = viewModel::onCellClicked
            )

            // Round 1 -> Round 2 Transition Banner (Official Two-Round Match)
            if (state.isRoundFinished && !state.isMatchFinished) {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer)
                ) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text(
                            text = stringResource(
                                R.string.game_round_1_complete,
                                state.scoreSummary.lightScore,
                                state.scoreSummary.darkScore
                            ),
                            style = MaterialTheme.typography.bodyLarge
                        )
                        Button(
                            onClick = viewModel::startRound2,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(stringResource(R.string.game_start_round_2))
                        }
                    }
                }
            } else if (uiState.isAiThinking) {
                Card(modifier = Modifier.fillMaxWidth()) {
                    Text(
                        text = stringResource(R.string.game_ai_thinking),
                        style = MaterialTheme.typography.titleMedium,
                        modifier = Modifier.padding(14.dp)
                    )
                }
            } else if (uiState.isCurrentTurnHuman() && !state.isRoundFinished) {
                // Phase-Specific Human Interaction Card
                Card(modifier = Modifier.fillMaxWidth()) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        if (state.phase == TurnPhase.PROPOSAL) {
                            val draft = uiState.selectedDraftPositions
                            val promptText = when (draft.size) {
                                0 -> stringResource(R.string.game_propose_instruction, activeName)
                                1 -> stringResource(R.string.game_propose_one_selected, draft[0].label)
                                else -> stringResource(R.string.game_propose_ready, draft[0].label, draft[1].label)
                            }
                            Text(text = promptText, style = MaterialTheme.typography.bodyLarge)
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                OutlinedButton(
                                    onClick = viewModel::clearDraftSelection,
                                    enabled = draft.isNotEmpty(),
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Text(stringResource(R.string.game_clear_selection))
                                }
                                Button(
                                    onClick = viewModel::confirmProposal,
                                    enabled = draft.size == 2,
                                    modifier = Modifier.weight(1.3f)
                                ) {
                                    Text(stringResource(R.string.game_confirm_proposal))
                                }
                            }
                        } else {
                            // Phase B — Allocation: show BOTH possible allocations clearly before confirming!
                            val prop = state.pendingProposal
                            Text(
                                text = stringResource(R.string.game_choose_instruction, activeName),
                                style = MaterialTheme.typography.bodyLarge
                            )
                            if (prop != null) {
                                val opt1Score = uiState.previewOption1Score
                                val opt2Score = uiState.previewOption2Score
                                AllocationOptionCard(
                                    text = stringResource(
                                        R.string.game_allocation_preview_option,
                                        prop.first.label,
                                        prop.second.label,
                                        opt1Score?.lightScore ?: state.scoreSummary.lightScore,
                                        opt1Score?.darkScore ?: state.scoreSummary.darkScore
                                    ),
                                    selected = uiState.previewAllocatorPosition == prop.first,
                                    onClick = { viewModel.selectAllocationOption(prop.first) }
                                )
                                AllocationOptionCard(
                                    text = stringResource(
                                        R.string.game_allocation_preview_option,
                                        prop.second.label,
                                        prop.first.label,
                                        opt2Score?.lightScore ?: state.scoreSummary.lightScore,
                                        opt2Score?.darkScore ?: state.scoreSummary.darkScore
                                    ),
                                    selected = uiState.previewAllocatorPosition == prop.second,
                                    onClick = { viewModel.selectAllocationOption(prop.second) }
                                )
                                Button(
                                    onClick = viewModel::confirmAllocation,
                                    enabled = uiState.previewAllocatorPosition != null,
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Text(stringResource(R.string.game_confirm_allocation))
                                }
                            }
                        }
                    }
                }
            }

            // Strategic Hint Display (Practice Mode only)
            uiState.activeHint?.let { hint ->
                val coordLabel = hint.recommendedProposal?.let { "${it.first.label} & ${it.second.label}" }
                    ?: hint.recommendedAllocation?.label.orEmpty()
                val hintRes = when (hint.reasonKey) {
                    HintReason.IMMEDIATE_RARITY_POINT -> R.string.hint_immediate_rarity
                    HintReason.BLOCK_OPPONENT_RARITY -> R.string.hint_block_rarity
                    HintReason.CREATE_RARITY_TRAP -> R.string.hint_create_trap
                    HintReason.INTERIOR_OVERLAP_CONTROL -> R.string.hint_interior_control
                    HintReason.BALANCED_CONTROL -> R.string.hint_balanced
                }
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer)
                ) {
                    Text(
                        text = stringResource(hintRes, coordLabel),
                        style = MaterialTheme.typography.bodyMedium,
                        modifier = Modifier.padding(12.dp)
                    )
                }
            }

            // Practice Mode Controls (Undo & Hint — never available in official competitive matches)
            if (uiState.isUndoAndHintPermitted) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedButton(
                        onClick = viewModel::undoLastMove,
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(Icons.AutoMirrored.Filled.Undo, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.size(6.dp))
                        Text(stringResource(R.string.game_undo))
                    }
                    OutlinedButton(
                        onClick = viewModel::requestHint,
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(Icons.Default.Lightbulb, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.size(6.dp))
                        Text(stringResource(R.string.game_hint))
                    }
                }
            }

            // AI vs AI Controls (Pause/Resume & Speed Slider)
            if (uiState.config.gameMode == GameMode.AI_VS_AI && !state.isMatchFinished) {
                Card(modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(stringResource(R.string.game_speed), style = MaterialTheme.typography.labelLarge)
                            OutlinedButton(onClick = viewModel::toggleAiPause) {
                                Icon(
                                    if (uiState.isAiPaused) Icons.Default.PlayArrow else Icons.Default.Pause,
                                    contentDescription = null
                                )
                                Spacer(modifier = Modifier.size(6.dp))
                                Text(
                                    if (uiState.isAiPaused) stringResource(R.string.game_resume)
                                    else stringResource(R.string.game_pause)
                                )
                            }
                        }
                        Slider(
                            value = (2000L - uiState.aiSpeedDelayMs).toFloat(),
                            onValueChange = { viewModel.setAiSpeedDelay((2000f - it).toLong()) },
                            valueRange = 200f..1850f
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun PlayerScoreCard(
    name: String,
    isLight: Boolean,
    roundScore: Int,
    combinedScore: Int?,
    isActive: Boolean,
    roleLabel: String,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier,
        border = if (isActive) BorderStroke(2.dp, MaterialTheme.colorScheme.primary) else null,
        colors = CardDefaults.cardColors(
            containerColor = if (isActive) MaterialTheme.colorScheme.surfaceVariant else MaterialTheme.colorScheme.surface
        )
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Box(
                    modifier = Modifier
                        .size(22.dp)
                        .clip(CircleShape)
                        .background(if (isLight) PolishedBone else EbonyDisc)
                )
                Column {
                    Text(text = name, style = MaterialTheme.typography.labelLarge, maxLines = 1)
                    Text(
                        text = roleLabel,
                        style = MaterialTheme.typography.bodyMedium,
                        color = if (isActive) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            Column(horizontalAlignment = Alignment.End) {
                Text(
                    text = roundScore.toString(),
                    style = MaterialTheme.typography.headlineMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary
                )
                if (combinedScore != null) {
                    Text(
                        text = "Σ $combinedScore",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}

@Composable
private fun AllocationOptionCard(
    text: String,
    selected: Boolean,
    onClick: () -> Unit
) {
    Card(
        onClick = onClick,
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(10.dp),
        border = BorderStroke(
            width = if (selected) 2.dp else 1.dp,
            color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant
        ),
        colors = CardDefaults.cardColors(
            containerColor = if (selected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surface
        )
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.bodyMedium,
            modifier = Modifier.padding(12.dp)
        )
    }
}
