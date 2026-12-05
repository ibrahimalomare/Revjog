package hu.revjog.game.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import hu.revjog.game.R
import hu.revjog.game.data.preferences.UserSettings
import hu.revjog.game.engine.model.PlayerColor
import hu.revjog.game.ui.components.RevjogBoard
import hu.revjog.game.ui.theme.BoardThemes
import hu.revjog.game.ui.viewmodel.TutorialViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TutorialScreen(
    viewModel: TutorialViewModel,
    settings: UserSettings,
    onBack: () -> Unit
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val boardTheme = remember(settings.boardTheme, settings.highContrastMode) {
        BoardThemes.resolve(settings.boardTheme, settings.highContrastMode)
    }

    val titles = listOf(
        R.string.tutorial_step1_title,
        R.string.tutorial_step2_title,
        R.string.tutorial_step3_title,
        R.string.tutorial_step4_title,
        R.string.tutorial_step5_title,
        R.string.tutorial_step6_title,
        R.string.tutorial_step7_title,
        R.string.tutorial_step8_title
    )
    val bodies = listOf(
        R.string.tutorial_step1_body,
        R.string.tutorial_step2_body,
        R.string.tutorial_step3_body,
        R.string.tutorial_step4_body,
        R.string.tutorial_step5_body,
        R.string.tutorial_step6_body,
        R.string.tutorial_step7_body,
        R.string.tutorial_step8_body
    )

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(stringResource(R.string.tutorial_title)) },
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
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                text = stringResource(R.string.tutorial_step_counter, uiState.stepIndex + 1),
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.primary
            )
            LinearProgressIndicator(
                progress = { (uiState.stepIndex + 1) / 8f },
                modifier = Modifier.fillMaxWidth()
            )

            Card(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = stringResource(titles[uiState.stepIndex]),
                        style = MaterialTheme.typography.titleLarge,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Text(
                        text = stringResource(bodies[uiState.stepIndex]),
                        style = MaterialTheme.typography.bodyLarge
                    )
                    if (uiState.stepIndex == 1 || uiState.stepIndex == 2) {
                        Text(
                            text = if (uiState.stepCompleted) {
                                stringResource(R.string.tutorial_step_completed)
                            } else {
                                stringResource(R.string.tutorial_try_now)
                            },
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                }
            }

            RevjogBoard(
                board = uiState.board,
                scoreSummary = uiState.scoreSummary,
                phase = uiState.phase,
                proposer = PlayerColor.LIGHT,
                allocator = PlayerColor.DARK,
                selectedDraftPositions = uiState.selectedDraft,
                pendingProposal = uiState.pendingProposal,
                previewAllocatorPosition = null,
                lastTurn = null,
                hintPositions = emptySet(),
                themeStyle = boardTheme,
                showScoringOverlay = uiState.stepIndex >= 4,
                showColorSymbols = settings.colorIndependentSymbols,
                animationDurationMs = 200,
                interactive = uiState.stepIndex == 1 || uiState.stepIndex == 2,
                onCellClick = viewModel::onTutorialCellClick
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedButton(
                    onClick = viewModel::prevStep,
                    enabled = uiState.stepIndex > 0,
                    modifier = Modifier.weight(1f)
                ) {
                    Text(stringResource(R.string.action_back))
                }
                Button(
                    onClick = {
                        if (uiState.stepIndex == 7) onBack() else viewModel.nextStep()
                    },
                    enabled = uiState.stepCompleted,
                    modifier = Modifier.weight(1f)
                ) {
                    Text(
                        if (uiState.stepIndex == 7) stringResource(R.string.action_finish)
                        else stringResource(R.string.action_next)
                    )
                }
            }
        }
    }
}
