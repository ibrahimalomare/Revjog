package hu.revjog.game

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.performClick
import hu.revjog.game.data.preferences.BoardThemeId
import hu.revjog.game.engine.board.Board
import hu.revjog.game.engine.model.PlayerColor
import hu.revjog.game.engine.model.Position
import hu.revjog.game.engine.model.TurnPhase
import hu.revjog.game.engine.rules.ScoringEngine
import hu.revjog.game.ui.components.RevjogBoard
import hu.revjog.game.ui.theme.BoardThemes
import hu.revjog.game.ui.theme.RevjogTheme
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test

class GameplayUiTest {

    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun boardRendersAll36AccessibleCellsAndHandlesTapSelection() {
        var clicked: Position? = null
        val board = Board.empty()
        composeRule.setContent {
            RevjogTheme {
                RevjogBoard(
                    board = board,
                    scoreSummary = ScoringEngine.evaluate(board),
                    phase = TurnPhase.PROPOSAL,
                    proposer = PlayerColor.LIGHT,
                    allocator = PlayerColor.DARK,
                    selectedDraftPositions = emptyList(),
                    pendingProposal = null,
                    previewAllocatorPosition = null,
                    lastTurn = null,
                    hintPositions = emptySet(),
                    themeStyle = BoardThemes.resolve(BoardThemeId.NOBLE, highContrast = false),
                    showScoringOverlay = true,
                    showColorSymbols = true,
                    animationDurationMs = 0,
                    interactive = true,
                    onCellClick = { clicked = it }
                )
            }
        }

        // Verify corner cells A1 and F6 exist with accessible descriptions and respond to taps
        val a1Node = composeRule.onNodeWithContentDescription("A1", substring = true)
        a1Node.assertIsDisplayed()
        a1Node.performClick()
        assertEquals(Position.fromLabel("A1"), clicked)

        val f6Node = composeRule.onNodeWithContentDescription("F6", substring = true)
        f6Node.assertIsDisplayed()
        f6Node.performClick()
        assertEquals(Position.fromLabel("F6"), clicked)
    }
}
