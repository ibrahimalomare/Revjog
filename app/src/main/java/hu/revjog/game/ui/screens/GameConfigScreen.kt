package hu.revjog.game.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import hu.revjog.game.R
import hu.revjog.game.data.repository.ActiveMatchConfig
import hu.revjog.game.engine.model.AiDifficulty
import hu.revjog.game.engine.model.GameMode
import hu.revjog.game.engine.model.MatchFormat
import hu.revjog.game.engine.model.PlayerColor

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun GameConfigScreen(
    initialMode: GameMode,
    onBack: () -> Unit,
    onStartMatch: (ActiveMatchConfig) -> Unit
) {
    val defaultP1 = stringResource(R.string.config_default_player_1)
    val defaultP2 = stringResource(R.string.config_default_player_2)
    val lightLabel = stringResource(R.string.color_light)
    val darkLabel = stringResource(R.string.color_dark)

    var mode by remember { mutableStateOf(initialMode) }
    var format by remember {
        mutableStateOf(
            if (initialMode == GameMode.PRACTICE) MatchFormat.SINGLE_ROUND else MatchFormat.OFFICIAL_TWO_ROUND
        )
    }
    var lightName by remember { mutableStateOf(defaultP1) }
    var darkName by remember { mutableStateOf(defaultP2) }
    var humanColor by remember { mutableStateOf(PlayerColor.LIGHT) }
    var startingProposer by remember { mutableStateOf(PlayerColor.LIGHT) }
    var aiDifficulty by remember { mutableStateOf(AiDifficulty.MEDIUM) }
    var aiLightDifficulty by remember { mutableStateOf(AiDifficulty.MEDIUM) }
    var aiDarkDifficulty by remember { mutableStateOf(AiDifficulty.HARD) }
    var timerSeconds by remember { mutableIntStateOf(0) }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(stringResource(R.string.config_title)) },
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
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Game Mode Selector
            SectionLabel(stringResource(R.string.config_game_mode))
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                GameMode.entries.forEach { m ->
                    FilterChip(
                        selected = mode == m,
                        onClick = {
                            mode = m
                            if (m == GameMode.PRACTICE) format = MatchFormat.SINGLE_ROUND
                        },
                        label = { Text(gameModeLabel(m)) }
                    )
                }
            }

            // Match Format (Single Round vs Official Two-Round)
            if (mode != GameMode.PRACTICE) {
                SectionLabel(stringResource(R.string.config_match_format))
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(
                        selected = format == MatchFormat.SINGLE_ROUND,
                        onClick = { format = MatchFormat.SINGLE_ROUND },
                        label = { Text(stringResource(R.string.config_single_round)) }
                    )
                    FilterChip(
                        selected = format == MatchFormat.OFFICIAL_TWO_ROUND,
                        onClick = { format = MatchFormat.OFFICIAL_TWO_ROUND },
                        label = { Text(stringResource(R.string.config_official_two_round)) }
                    )
                }
            }

            // Player Names (Local Multiplayer)
            if (mode == GameMode.LOCAL_MULTIPLAYER) {
                OutlinedTextField(
                    value = lightName,
                    onValueChange = { lightName = it },
                    label = { Text(stringResource(R.string.config_player_light_name)) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = darkName,
                    onValueChange = { darkName = it },
                    label = { Text(stringResource(R.string.config_player_dark_name)) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            }

            // Human Color & AI Difficulty (VS AI)
            if (mode == GameMode.VS_AI) {
                SectionLabel(stringResource(R.string.config_human_color))
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    FilterChip(
                        selected = humanColor == PlayerColor.LIGHT,
                        onClick = { humanColor = PlayerColor.LIGHT },
                        label = { Text(lightLabel) }
                    )
                    FilterChip(
                        selected = humanColor == PlayerColor.DARK,
                        onClick = { humanColor = PlayerColor.DARK },
                        label = { Text(darkLabel) }
                    )
                }

                SectionLabel(stringResource(R.string.config_ai_difficulty))
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    AiDifficulty.entries.forEach { diff ->
                        FilterChip(
                            selected = aiDifficulty == diff,
                            onClick = { aiDifficulty = diff },
                            label = { Text(aiDifficultyLabel(diff)) }
                        )
                    }
                }
            }

            // Dual AI Difficulties (AI vs AI)
            if (mode == GameMode.AI_VS_AI) {
                SectionLabel(stringResource(R.string.config_ai_light_difficulty))
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    AiDifficulty.entries.forEach { diff ->
                        FilterChip(
                            selected = aiLightDifficulty == diff,
                            onClick = { aiLightDifficulty = diff },
                            label = { Text(aiDifficultyLabel(diff)) }
                        )
                    }
                }

                SectionLabel(stringResource(R.string.config_ai_dark_difficulty))
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    AiDifficulty.entries.forEach { diff ->
                        FilterChip(
                            selected = aiDarkDifficulty == diff,
                            onClick = { aiDarkDifficulty = diff },
                            label = { Text(aiDifficultyLabel(diff)) }
                        )
                    }
                }
            }

            // Starting Proposer
            SectionLabel(stringResource(R.string.config_starting_proposer))
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                FilterChip(
                    selected = startingProposer == PlayerColor.LIGHT,
                    onClick = { startingProposer = PlayerColor.LIGHT },
                    label = { Text(lightLabel) }
                )
                FilterChip(
                    selected = startingProposer == PlayerColor.DARK,
                    onClick = { startingProposer = PlayerColor.DARK },
                    label = { Text(darkLabel) }
                )
            }

            // Optional Turn Timer (disabled in Practice Mode where thinking time is unlimited)
            if (mode != GameMode.PRACTICE && mode != GameMode.AI_VS_AI) {
                SectionLabel(stringResource(R.string.config_turn_timer))
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf(0, 30, 60, 120).forEach { sec ->
                        FilterChip(
                            selected = timerSeconds == sec,
                            onClick = { timerSeconds = sec },
                            label = {
                                Text(
                                    if (sec == 0) stringResource(R.string.config_timer_off)
                                    else stringResource(R.string.config_timer_seconds, sec)
                                )
                            }
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            val resolvedLightName = when (mode) {
                GameMode.LOCAL_MULTIPLAYER -> lightName.ifBlank { lightLabel }
                GameMode.VS_AI -> if (humanColor == PlayerColor.LIGHT) defaultP1 else "AI (${aiDifficultyLabel(aiDifficulty)})"
                GameMode.AI_VS_AI -> "AI (${aiDifficultyLabel(aiLightDifficulty)})"
                GameMode.PRACTICE -> lightLabel
            }
            val resolvedDarkName = when (mode) {
                GameMode.LOCAL_MULTIPLAYER -> darkName.ifBlank { darkLabel }
                GameMode.VS_AI -> if (humanColor == PlayerColor.DARK) defaultP1 else "AI (${aiDifficultyLabel(aiDifficulty)})"
                GameMode.AI_VS_AI -> "AI (${aiDifficultyLabel(aiDarkDifficulty)})"
                GameMode.PRACTICE -> darkLabel
            }

            Button(
                onClick = {
                    val cfg = ActiveMatchConfig(
                        gameMode = mode,
                        matchFormat = if (mode == GameMode.PRACTICE) MatchFormat.SINGLE_ROUND else format,
                        lightPlayerName = resolvedLightName,
                        darkPlayerName = resolvedDarkName,
                        humanColor = if (mode == GameMode.VS_AI) humanColor else null,
                        lightAiDifficulty = when (mode) {
                            GameMode.VS_AI -> if (humanColor == PlayerColor.DARK) aiDifficulty else null
                            GameMode.AI_VS_AI -> aiLightDifficulty
                            else -> null
                        },
                        darkAiDifficulty = when (mode) {
                            GameMode.VS_AI -> if (humanColor == PlayerColor.LIGHT) aiDifficulty else null
                            GameMode.AI_VS_AI -> aiDarkDifficulty
                            else -> null
                        },
                        startingProposerRound1 = startingProposer,
                        turnTimerSeconds = if (mode == GameMode.PRACTICE || mode == GameMode.AI_VS_AI) 0 else timerSeconds
                    )
                    onStartMatch(cfg)
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(54.dp)
            ) {
                Text(stringResource(R.string.config_start_match), style = MaterialTheme.typography.titleMedium)
            }
        }
    }
}

@Composable
private fun SectionLabel(text: String) {
    Text(
        text = text,
        style = MaterialTheme.typography.titleMedium,
        color = MaterialTheme.colorScheme.primary
    )
}

@Composable
fun gameModeLabel(mode: GameMode): String = when (mode) {
    GameMode.LOCAL_MULTIPLAYER -> stringResource(R.string.menu_local_multiplayer)
    GameMode.VS_AI -> stringResource(R.string.menu_vs_ai)
    GameMode.AI_VS_AI -> stringResource(R.string.menu_ai_vs_ai)
    GameMode.PRACTICE -> stringResource(R.string.menu_practice_mode)
}

@Composable
fun aiDifficultyLabel(difficulty: AiDifficulty): String = when (difficulty) {
    AiDifficulty.BEGINNER -> stringResource(R.string.ai_beginner)
    AiDifficulty.EASY -> stringResource(R.string.ai_easy)
    AiDifficulty.MEDIUM -> stringResource(R.string.ai_medium)
    AiDifficulty.HARD -> stringResource(R.string.ai_hard)
    AiDifficulty.MASTER -> stringResource(R.string.ai_master)
}
