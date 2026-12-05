package hu.revjog.game.ui.screens

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.BarChart
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Memory
import androidx.compose.material.icons.filled.People
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.School
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.SmartToy
import androidx.compose.material.icons.filled.SportsEsports
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import hu.revjog.game.R
import hu.revjog.game.engine.model.GameMode
import hu.revjog.game.ui.theme.AntiqueBrass
import hu.revjog.game.ui.theme.CarvedWalnut
import hu.revjog.game.ui.theme.DeepOak
import kotlinx.coroutines.delay

@Composable
fun SplashScreen(
    onSplashComplete: () -> Unit
) {
    var visible by remember { mutableStateOf(false) }
    val alpha by animateFloatAsState(
        targetValue = if (visible) 1f else 0f,
        animationSpec = tween(700),
        label = "splashAlpha"
    )

    LaunchedEffect(Unit) {
        visible = true
        delay(1500L)
        onSplashComplete()
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Brush.verticalGradient(listOf(CarvedWalnut, DeepOak, CarvedWalnut))),
        contentAlignment = Alignment.Center
    ) {
        Column(
            modifier = Modifier
                .alpha(alpha)
                .padding(32.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Image(
                painter = painterResource(id = R.drawable.ic_revjog_crest),
                contentDescription = stringResource(R.string.cd_revjog_crest),
                modifier = Modifier.size(150.dp)
            )
            Spacer(modifier = Modifier.height(20.dp))
            Text(
                text = stringResource(R.string.app_name),
                style = MaterialTheme.typography.displaySmall,
                color = MaterialTheme.colorScheme.primary
            )
            Text(
                text = stringResource(R.string.app_subtitle),
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onBackground
            )
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = stringResource(R.string.app_year),
                style = MaterialTheme.typography.titleLarge,
                color = AntiqueBrass
            )
            Spacer(modifier = Modifier.height(20.dp))
            Text(
                text = stringResource(R.string.app_motto),
                style = MaterialTheme.typography.bodyLarge,
                fontStyle = FontStyle.Italic,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center
            )
        }
    }
}

@Composable
fun MainMenuScreen(
    hasSavedGame: Boolean,
    onContinueGame: () -> Unit,
    onOpenConfig: (GameMode) -> Unit,
    onOpenTutorial: () -> Unit,
    onOpenStatistics: () -> Unit,
    onOpenAchievements: () -> Unit,
    onOpenSettings: () -> Unit,
    onOpenAbout: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Brush.verticalGradient(listOf(CarvedWalnut, DeepOak)))
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp, vertical = 24.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Image(
            painter = painterResource(id = R.drawable.ic_revjog_crest),
            contentDescription = stringResource(R.string.cd_revjog_crest),
            modifier = Modifier.size(92.dp)
        )
        Spacer(modifier = Modifier.height(8.dp))
        Text(
            text = stringResource(R.string.app_name),
            style = MaterialTheme.typography.displaySmall,
            color = MaterialTheme.colorScheme.primary
        )
        Text(
            text = "${stringResource(R.string.app_subtitle)} · ${stringResource(R.string.app_year)}",
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Text(
            text = stringResource(R.string.app_motto),
            style = MaterialTheme.typography.bodyMedium,
            fontStyle = FontStyle.Italic,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(top = 4.dp, bottom = 20.dp)
        )

        if (hasSavedGame) {
            MenuPrimaryButton(
                label = stringResource(R.string.menu_continue_game),
                icon = Icons.Default.PlayArrow,
                onClick = onContinueGame
            )
            Spacer(modifier = Modifier.height(10.dp))
        }

        MenuPrimaryButton(
            label = stringResource(R.string.menu_new_game),
            icon = Icons.Default.SportsEsports,
            onClick = { onOpenConfig(GameMode.VS_AI) }
        )
        Spacer(modifier = Modifier.height(10.dp))

        MenuSecondaryButton(
            label = stringResource(R.string.menu_local_multiplayer),
            icon = Icons.Default.People,
            onClick = { onOpenConfig(GameMode.LOCAL_MULTIPLAYER) }
        )
        Spacer(modifier = Modifier.height(8.dp))

        MenuSecondaryButton(
            label = stringResource(R.string.menu_vs_ai),
            icon = Icons.Default.SmartToy,
            onClick = { onOpenConfig(GameMode.VS_AI) }
        )
        Spacer(modifier = Modifier.height(8.dp))

        MenuSecondaryButton(
            label = stringResource(R.string.menu_ai_vs_ai),
            icon = Icons.Default.Memory,
            onClick = { onOpenConfig(GameMode.AI_VS_AI) }
        )
        Spacer(modifier = Modifier.height(8.dp))

        MenuSecondaryButton(
            label = stringResource(R.string.menu_practice_mode),
            icon = Icons.Default.School,
            onClick = { onOpenConfig(GameMode.PRACTICE) }
        )
        Spacer(modifier = Modifier.height(8.dp))

        MenuSecondaryButton(
            label = stringResource(R.string.menu_learn_to_play),
            icon = Icons.Default.School,
            onClick = onOpenTutorial
        )

        Spacer(modifier = Modifier.height(14.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            CompactTileButton(
                label = stringResource(R.string.menu_statistics),
                icon = Icons.Default.BarChart,
                onClick = onOpenStatistics,
                modifier = Modifier.weight(1f)
            )
            CompactTileButton(
                label = stringResource(R.string.menu_achievements),
                icon = Icons.Default.EmojiEvents,
                onClick = onOpenAchievements,
                modifier = Modifier.weight(1f)
            )
        }

        Spacer(modifier = Modifier.height(8.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            CompactTileButton(
                label = stringResource(R.string.menu_settings),
                icon = Icons.Default.Settings,
                onClick = onOpenSettings,
                modifier = Modifier.weight(1f)
            )
            CompactTileButton(
                label = stringResource(R.string.menu_about),
                icon = Icons.Default.Info,
                onClick = onOpenAbout,
                modifier = Modifier.weight(1f)
            )
        }
    }
}

@Composable
private fun MenuPrimaryButton(
    label: String,
    icon: ImageVector,
    onClick: () -> Unit
) {
    Button(
        onClick = onClick,
        modifier = Modifier
            .fillMaxWidth()
            .height(54.dp),
        shape = RoundedCornerShape(12.dp),
        colors = ButtonDefaults.buttonColors(
            containerColor = MaterialTheme.colorScheme.primary,
            contentColor = MaterialTheme.colorScheme.onPrimary
        )
    ) {
        Icon(icon, contentDescription = null, modifier = Modifier.size(20.dp))
        Spacer(modifier = Modifier.size(10.dp))
        Text(text = label, style = MaterialTheme.typography.titleMedium)
    }
}

@Composable
private fun MenuSecondaryButton(
    label: String,
    icon: ImageVector,
    onClick: () -> Unit
) {
    OutlinedButton(
        onClick = onClick,
        modifier = Modifier
            .fillMaxWidth()
            .height(50.dp),
        shape = RoundedCornerShape(12.dp)
    ) {
        Icon(icon, contentDescription = null, modifier = Modifier.size(18.dp))
        Spacer(modifier = Modifier.size(10.dp))
        Text(text = label, style = MaterialTheme.typography.labelLarge)
    }
}

@Composable
private fun CompactTileButton(
    label: String,
    icon: ImageVector,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    OutlinedButton(
        onClick = onClick,
        modifier = modifier
            .height(52.dp)
            .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(12.dp)),
        shape = RoundedCornerShape(12.dp)
    ) {
        Icon(icon, contentDescription = null, modifier = Modifier.size(16.dp))
        Spacer(modifier = Modifier.size(6.dp))
        Text(text = label, style = MaterialTheme.typography.bodyMedium, maxLines = 1)
    }
}
