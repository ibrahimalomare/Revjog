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
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Replay
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import hu.revjog.game.R
import hu.revjog.game.domain.AchievementId
import hu.revjog.game.domain.StatisticsCalculator
import hu.revjog.game.engine.model.AiDifficulty
import hu.revjog.game.ui.viewmodel.AchievementsViewModel
import hu.revjog.game.ui.viewmodel.StatisticsViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun StatisticsScreen(
    viewModel: StatisticsViewModel,
    onBack: () -> Unit,
    onReplayMatch: (Long) -> Unit
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val stats = uiState.stats

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(stringResource(R.string.stats_title)) },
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
            Card(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    StatLine(stringResource(R.string.stats_total_games), stats.totalGames.toString())
                    StatLine(
                        "${stringResource(R.string.stats_wins)} / ${stringResource(R.string.stats_losses)} / ${stringResource(R.string.stats_draws)}",
                        "${stats.wins} / ${stats.losses} / ${stats.draws}"
                    )
                    StatLine(stringResource(R.string.stats_win_rate), "%.1f%%".format(stats.winPercentage))
                    StatLine(stringResource(R.string.stats_avg_score), "%.2f".format(stats.averageScore))
                    StatLine(stringResource(R.string.stats_highest_score), stats.highestScore.toString())
                    StatLine(stringResource(R.string.stats_longest_streak), stats.longestWinStreak.toString())
                    StatLine(stringResource(R.string.stats_avg_duration), StatisticsCalculator.formatDuration(stats.averageDurationMs))
                }
            }

            Card(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(stringResource(R.string.stats_by_ai), style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.primary)
                    AiDifficulty.entries.forEach { diff ->
                        val rec = stats.byAiDifficulty[diff]
                        StatLine(
                            aiDifficultyLabel(diff),
                            if (rec == null) "0 / 0 / 0" else "${rec.wins}W · ${rec.losses}L · ${rec.draws}D"
                        )
                    }
                }
            }

            Card(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(stringResource(R.string.stats_by_role), style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.primary)
                    StatLine(
                        stringResource(R.string.stats_role_proposer),
                        "${stats.startingAsProposer.wins}W · ${stats.startingAsProposer.losses}L · ${stats.startingAsProposer.draws}D"
                    )
                    StatLine(
                        stringResource(R.string.stats_role_allocator),
                        "${stats.startingAsAllocator.wins}W · ${stats.startingAsAllocator.losses}L · ${stats.startingAsAllocator.draws}D"
                    )
                }
            }

            Text(
                text = stringResource(R.string.stats_match_history),
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.primary
            )
            if (uiState.matches.isEmpty()) {
                Text(
                    text = stringResource(R.string.stats_no_matches),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            } else {
                uiState.matches.take(25).forEach { match ->
                    Card(modifier = Modifier.fillMaxWidth()) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(12.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "${match.lightPlayerName} ${match.finalLightScore} – ${match.finalDarkScore} ${match.darkPlayerName}",
                                    style = MaterialTheme.typography.bodyLarge,
                                    fontWeight = FontWeight.SemiBold
                                )
                                Text(
                                    text = StatisticsCalculator.formatDuration(match.durationMs),
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            IconButton(onClick = { onReplayMatch(match.id) }) {
                                Icon(Icons.Default.Replay, contentDescription = stringResource(R.string.results_replay))
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun StatLine(label: String, value: String) {
    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
        Text(text = label, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(text = value, style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.SemiBold)
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AchievementsScreen(
    viewModel: AchievementsViewModel,
    onBack: () -> Unit
) {
    val items by viewModel.achievements.collectAsStateWithLifecycle()

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(stringResource(R.string.achievements_title)) },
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
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            items.forEach { ach ->
                val id = runCatching { AchievementId.valueOf(ach.achievementId) }.getOrNull() ?: return@forEach
                val (titleRes, descRes) = achievementStrings(id)
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(
                        containerColor = if (ach.isUnlocked) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surface
                    )
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Icon(
                            imageVector = if (ach.isUnlocked) Icons.Default.EmojiEvents else Icons.Default.Lock,
                            contentDescription = if (ach.isUnlocked) {
                                stringResource(R.string.achievements_unlocked)
                            } else {
                                stringResource(R.string.achievements_locked)
                            },
                            tint = if (ach.isUnlocked) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text(text = stringResource(titleRes), style = MaterialTheme.typography.titleMedium)
                            Text(
                                text = stringResource(descRes),
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            LinearProgressIndicator(
                                progress = {
                                    (ach.progressCurrent.toFloat() / ach.progressTarget.coerceAtLeast(1)).coerceIn(0f, 1f)
                                },
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                    }
                }
            }
        }
    }
}

private fun achievementStrings(id: AchievementId): Pair<Int, Int> = when (id) {
    AchievementId.FIRST_VICTORY -> R.string.ach_first_victory_title to R.string.ach_first_victory_desc
    AchievementId.DANUBE_MASTER -> R.string.ach_danube_master_title to R.string.ach_danube_master_desc
    AchievementId.ART_OF_RARITY -> R.string.ach_art_of_rarity_title to R.string.ach_art_of_rarity_desc
    AchievementId.PERFECT_PROPOSAL -> R.string.ach_perfect_proposal_title to R.string.ach_perfect_proposal_desc
    AchievementId.THE_STRATEGIST -> R.string.ach_strategist_title to R.string.ach_strategist_desc
    AchievementId.MASTER_OF_CROSSING -> R.string.ach_master_crossing_title to R.string.ach_master_crossing_desc
    AchievementId.NOBLE_TACTICIAN -> R.string.ach_noble_tactician_title to R.string.ach_noble_tactician_desc
    AchievementId.HUNDRED_VICTORIES -> R.string.ach_hundred_victories_title to R.string.ach_hundred_victories_desc
    AchievementId.CLEAN_SHEET -> R.string.ach_clean_sheet_title to R.string.ach_clean_sheet_desc
    AchievementId.WINNING_STREAK -> R.string.ach_winning_streak_title to R.string.ach_winning_streak_desc
}
