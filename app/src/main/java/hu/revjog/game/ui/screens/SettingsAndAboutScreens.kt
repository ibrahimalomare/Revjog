package hu.revjog.game.ui.screens

import androidx.compose.foundation.Image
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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import hu.revjog.game.R
import hu.revjog.game.data.preferences.AnimationSpeed
import hu.revjog.game.data.preferences.AppLanguage
import hu.revjog.game.data.preferences.BoardThemeId
import hu.revjog.game.ui.viewmodel.SettingsViewModel

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun SettingsScreen(
    viewModel: SettingsViewModel,
    onBack: () -> Unit
) {
    val settings by viewModel.settings.collectAsStateWithLifecycle()
    var showResetDialog by remember { mutableStateOf(false) }

    if (showResetDialog) {
        AlertDialog(
            onDismissRequest = { showResetDialog = false },
            title = { Text(stringResource(R.string.settings_reset_confirm_title)) },
            text = { Text(stringResource(R.string.settings_reset_confirm_body)) },
            confirmButton = {
                TextButton(onClick = {
                    viewModel.resetStatistics()
                    showResetDialog = false
                }) { Text(stringResource(R.string.action_confirm)) }
            },
            dismissButton = {
                TextButton(onClick = { showResetDialog = false }) {
                    Text(stringResource(R.string.action_cancel))
                }
            }
        )
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(stringResource(R.string.settings_title)) },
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
            // Language
            Text(stringResource(R.string.settings_language), style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.primary)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilterChip(
                    selected = settings.language == AppLanguage.SYSTEM,
                    onClick = { viewModel.setLanguage(AppLanguage.SYSTEM) },
                    label = { Text(stringResource(R.string.settings_lang_system)) }
                )
                FilterChip(
                    selected = settings.language == AppLanguage.HUNGARIAN,
                    onClick = { viewModel.setLanguage(AppLanguage.HUNGARIAN) },
                    label = { Text(stringResource(R.string.settings_lang_hu)) }
                )
                FilterChip(
                    selected = settings.language == AppLanguage.ENGLISH,
                    onClick = { viewModel.setLanguage(AppLanguage.ENGLISH) },
                    label = { Text(stringResource(R.string.settings_lang_en)) }
                )
            }

            // Audio & Haptics
            Text(stringResource(R.string.settings_audio_section), style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.primary)
            SettingSwitchRow(stringResource(R.string.settings_sound_effects), settings.soundEffectsEnabled, viewModel::setSoundEffects)
            SettingSwitchRow(stringResource(R.string.settings_music), settings.musicEnabled, viewModel::setMusic)
            SettingSwitchRow(stringResource(R.string.settings_vibration), settings.vibrationEnabled, viewModel::setVibration)

            // Appearance & Gameplay
            Text(stringResource(R.string.settings_gameplay_section), style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.primary)
            Text(stringResource(R.string.settings_board_theme), style = MaterialTheme.typography.bodyLarge)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilterChip(
                    selected = settings.boardTheme == BoardThemeId.PEASANT,
                    onClick = { viewModel.setBoardTheme(BoardThemeId.PEASANT) },
                    label = { Text(stringResource(R.string.theme_peasant)) }
                )
                FilterChip(
                    selected = settings.boardTheme == BoardThemeId.MERCHANT,
                    onClick = { viewModel.setBoardTheme(BoardThemeId.MERCHANT) },
                    label = { Text(stringResource(R.string.theme_merchant)) }
                )
                FilterChip(
                    selected = settings.boardTheme == BoardThemeId.NOBLE,
                    onClick = { viewModel.setBoardTheme(BoardThemeId.NOBLE) },
                    label = { Text(stringResource(R.string.theme_noble)) }
                )
            }

            Text(stringResource(R.string.settings_animation_speed), style = MaterialTheme.typography.bodyLarge)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilterChip(
                    selected = settings.animationSpeed == AnimationSpeed.SLOW,
                    onClick = { viewModel.setAnimationSpeed(AnimationSpeed.SLOW) },
                    label = { Text(stringResource(R.string.settings_speed_slow)) }
                )
                FilterChip(
                    selected = settings.animationSpeed == AnimationSpeed.NORMAL,
                    onClick = { viewModel.setAnimationSpeed(AnimationSpeed.NORMAL) },
                    label = { Text(stringResource(R.string.settings_speed_normal)) }
                )
                FilterChip(
                    selected = settings.animationSpeed == AnimationSpeed.FAST,
                    onClick = { viewModel.setAnimationSpeed(AnimationSpeed.FAST) },
                    label = { Text(stringResource(R.string.settings_speed_fast)) }
                )
            }

            SettingSwitchRow(stringResource(R.string.settings_scoring_overlay), settings.showScoringOverlay, viewModel::setScoringOverlay)

            // Accessibility
            Text(stringResource(R.string.settings_accessibility_section), style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.primary)
            SettingSwitchRow(stringResource(R.string.settings_high_contrast), settings.highContrastMode, viewModel::setHighContrast)
            SettingSwitchRow(stringResource(R.string.settings_color_symbols), settings.colorIndependentSymbols, viewModel::setColorSymbols)

            // Data
            Text(stringResource(R.string.settings_data_section), style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.primary)
            OutlinedButton(
                onClick = { showResetDialog = true },
                colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.error),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(stringResource(R.string.settings_reset_stats))
            }
        }
    }
}

@Composable
private fun SettingSwitchRow(
    label: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(text = label, style = MaterialTheme.typography.bodyLarge, modifier = Modifier.weight(1f))
        Switch(checked = checked, onCheckedChange = onCheckedChange)
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AboutScreen(onBack: () -> Unit) {
    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(stringResource(R.string.about_title)) },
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
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Image(
                painter = painterResource(id = R.drawable.ic_revjog_crest),
                contentDescription = stringResource(R.string.cd_revjog_crest),
                modifier = Modifier.size(110.dp)
            )
            Text(
                text = "${stringResource(R.string.app_name)} · ${stringResource(R.string.app_subtitle)}",
                style = MaterialTheme.typography.headlineMedium,
                color = MaterialTheme.colorScheme.primary
            )
            Text(
                text = stringResource(R.string.app_motto),
                style = MaterialTheme.typography.titleMedium,
                fontStyle = FontStyle.Italic
            )

            Card(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(stringResource(R.string.about_intro_title), style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.primary)
                    Text(stringResource(R.string.about_intro_body), style = MaterialTheme.typography.bodyLarge)
                }
            }

            Card(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(stringResource(R.string.about_philosophy_title), style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.primary)
                    Text(stringResource(R.string.about_philosophy_body), style = MaterialTheme.typography.bodyLarge)
                }
            }

            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = stringResource(R.string.about_version),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}
