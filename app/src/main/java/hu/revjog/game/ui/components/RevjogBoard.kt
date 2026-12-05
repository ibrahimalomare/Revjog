package hu.revjog.game.ui.components

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import hu.revjog.game.R
import hu.revjog.game.engine.board.Board
import hu.revjog.game.engine.model.PlayerColor
import hu.revjog.game.engine.model.Position
import hu.revjog.game.engine.model.Proposal
import hu.revjog.game.engine.model.ScoreSummary
import hu.revjog.game.engine.model.TurnPhase
import hu.revjog.game.engine.model.TurnRecord
import hu.revjog.game.ui.theme.BoardThemeStyle

/**
 * Interactive 6x6 Révjog board with:
 * - Coordinates A–F and 1–6 rendered outside the playable grid
 * - Subtle Danube/Tisza Renaissance carvings on the outer wooden frame only
 * - Smooth animated disc placement
 * - Proposal selection highlights, allocation preview ghosts, and last-turn rings
 * - Optional 2x2 Law of Rarity scoring-square overlay
 * - Color-independent engraved symbols & TalkBack content descriptions
 */
@Composable
fun RevjogBoard(
    board: Board,
    scoreSummary: ScoreSummary,
    phase: TurnPhase,
    proposer: PlayerColor,
    allocator: PlayerColor,
    selectedDraftPositions: List<Position>,
    pendingProposal: Proposal?,
    previewAllocatorPosition: Position?,
    lastTurn: TurnRecord?,
    hintPositions: Set<Position>,
    themeStyle: BoardThemeStyle,
    showScoringOverlay: Boolean,
    showColorSymbols: Boolean,
    animationDurationMs: Int,
    interactive: Boolean,
    onCellClick: (Position) -> Unit,
    modifier: Modifier = Modifier
) {
    val colLabels = listOf("A", "B", "C", "D", "E", "F")

    Box(
        modifier = modifier
            .fillMaxWidth()
            .aspectRatio(1f)
            .clip(RoundedCornerShape(14.dp))
            .background(themeStyle.frameOuter)
            .border(2.5.dp, themeStyle.frameAccent, RoundedCornerShape(14.dp))
            .padding(8.dp)
    ) {
        // Decorative Danube & Tisza river wave border strictly outside the 6x6 playable grid
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height
            val waveTop = Path().apply {
                moveTo(w * 0.12f, 4.dp.toPx())
                quadraticTo(w * 0.31f, 0f, w * 0.5f, 4.dp.toPx())
                quadraticTo(w * 0.69f, 8.dp.toPx(), w * 0.88f, 4.dp.toPx())
            }
            val waveBottom = Path().apply {
                moveTo(w * 0.12f, h - 4.dp.toPx())
                quadraticTo(w * 0.31f, h - 8.dp.toPx(), w * 0.5f, h - 4.dp.toPx())
                quadraticTo(w * 0.69f, h, w * 0.88f, h - 4.dp.toPx())
            }
            drawPath(waveTop, color = themeStyle.riverMotifColor, style = Stroke(width = 1.6.dp.toPx()))
            drawPath(waveBottom, color = themeStyle.riverMotifColor, style = Stroke(width = 1.6.dp.toPx()))
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 4.dp, vertical = 6.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // Column coordinates A–F (outside playable grid)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 20.dp, end = 6.dp, bottom = 2.dp),
                horizontalArrangement = Arrangement.SpaceEvenly
            ) {
                colLabels.forEach { colLabel ->
                    Text(
                        text = colLabel,
                        color = themeStyle.coordinateText,
                        fontFamily = FontFamily.Serif,
                        fontWeight = FontWeight.Bold,
                        fontSize = 12.sp,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            Row(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                // Row coordinates 1–6 (outside playable grid)
                Column(
                    modifier = Modifier
                        .width(20.dp)
                        .fillMaxSize(),
                    verticalArrangement = Arrangement.SpaceEvenly,
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    for (r in 1..6) {
                        Text(
                            text = r.toString(),
                            color = themeStyle.coordinateText,
                            fontFamily = FontFamily.Serif,
                            fontWeight = FontWeight.Bold,
                            fontSize = 12.sp,
                            textAlign = TextAlign.Center
                        )
                    }
                }

                // Playable 6x6 Grid Container
                BoxWithConstraints(
                    modifier = Modifier
                        .weight(1f)
                        .aspectRatio(1f)
                        .clip(RoundedCornerShape(6.dp))
                        .background(themeStyle.frameInner)
                        .border(1.5.dp, themeStyle.frameAccent, RoundedCornerShape(6.dp))
                ) {
                    val gridModifier = Modifier.fillMaxSize()

                    // 6x6 Touchable Cells
                    Column(modifier = gridModifier) {
                        for (r in 0 until Position.BOARD_SIZE) {
                            Row(modifier = Modifier.weight(1f).fillMaxWidth()) {
                                for (c in 0 until Position.BOARD_SIZE) {
                                    val pos = Position(r, c)
                                    val occupant = board.get(pos)
                                    val isDraftSelected = selectedDraftPositions.contains(pos)
                                    val isProposed = pendingProposal?.contains(pos) == true
                                    val isLastTurnPos = lastTurn != null && (
                                        lastTurn.allocation.allocatorPosition == pos ||
                                            lastTurn.allocation.proposerPosition == pos
                                        )
                                    val isHint = hintPositions.contains(pos)

                                    // Determine preview disc color during Allocation phase
                                    val previewColor: PlayerColor? = if (
                                        phase == TurnPhase.ALLOCATION &&
                                        pendingProposal != null &&
                                        previewAllocatorPosition != null &&
                                        pendingProposal.contains(pos)
                                    ) {
                                        if (pos == previewAllocatorPosition) allocator else proposer
                                    } else null

                                    val cellDesc = when {
                                        occupant == PlayerColor.LIGHT -> stringResource(R.string.cd_cell_light, pos.label)
                                        occupant == PlayerColor.DARK -> stringResource(R.string.cd_cell_dark, pos.label)
                                        isProposed -> stringResource(R.string.cd_cell_proposed, pos.label)
                                        else -> stringResource(R.string.cd_cell_empty, pos.label)
                                    }

                                    val canTap = interactive && when (phase) {
                                        TurnPhase.PROPOSAL -> occupant == null
                                        TurnPhase.ALLOCATION -> isProposed
                                    }

                                    BoardCell(
                                        pos = pos,
                                        occupant = occupant,
                                        previewColor = previewColor,
                                        isDraftSelected = isDraftSelected,
                                        isProposed = isProposed,
                                        isPreviewChosen = previewAllocatorPosition == pos,
                                        isLastTurnPos = isLastTurnPos,
                                        isHint = isHint,
                                        themeStyle = themeStyle,
                                        showColorSymbols = showColorSymbols,
                                        animationDurationMs = animationDurationMs,
                                        canTap = canTap,
                                        contentDescriptionText = cellDesc,
                                        onClick = { onCellClick(pos) },
                                        modifier = Modifier
                                            .weight(1f)
                                            .fillMaxSize()
                                    )
                                }
                            }
                        }
                    }

                    // Optional 2x2 Law of Rarity Scoring-Square Overlay
                    if (showScoringOverlay && scoreSummary.completedScoringSquares.isNotEmpty()) {
                        Canvas(modifier = Modifier.fillMaxSize()) {
                            val cellW = size.width / 6f
                            val cellH = size.height / 6f
                            scoreSummary.completedScoringSquares.forEach { sq ->
                                val x = sq.topLeftCol * cellW + 3.dp.toPx()
                                val y = sq.topLeftRow * cellH + 3.dp.toPx()
                                val w = cellW * 2f - 6.dp.toPx()
                                val h = cellH * 2f - 6.dp.toPx()
                                val fillColor = if (sq.winner == PlayerColor.LIGHT) {
                                    themeStyle.rarityLightOverlay
                                } else {
                                    themeStyle.rarityDarkOverlay
                                }
                                val borderColor = if (sq.winner == PlayerColor.LIGHT) {
                                    themeStyle.lightDiscRim
                                } else {
                                    themeStyle.darkDiscRim
                                }
                                drawRoundRect(
                                    color = fillColor,
                                    topLeft = Offset(x, y),
                                    size = Size(w, h),
                                    cornerRadius = CornerRadius(6.dp.toPx())
                                )
                                drawRoundRect(
                                    color = borderColor,
                                    topLeft = Offset(x, y),
                                    size = Size(w, h),
                                    cornerRadius = CornerRadius(6.dp.toPx()),
                                    style = Stroke(width = 2.dp.toPx())
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun BoardCell(
    pos: Position,
    occupant: PlayerColor?,
    previewColor: PlayerColor?,
    isDraftSelected: Boolean,
    isProposed: Boolean,
    isPreviewChosen: Boolean,
    isLastTurnPos: Boolean,
    isHint: Boolean,
    themeStyle: BoardThemeStyle,
    showColorSymbols: Boolean,
    animationDurationMs: Int,
    canTap: Boolean,
    contentDescriptionText: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val isEven = (pos.row + pos.col) % 2 == 0
    val baseBg = if (isEven) themeStyle.cellLight else themeStyle.cellDark

    val discScale by animateFloatAsState(
        targetValue = if (occupant != null) 1f else 0f,
        animationSpec = tween(durationMillis = animationDurationMs.coerceIn(80, 450)),
        label = "discScale_${pos.label}"
    )

    Box(
        modifier = modifier
            .background(baseBg)
            .border(0.6.dp, themeStyle.gridLine)
            .semantics { contentDescription = contentDescriptionText }
            .clickable(enabled = canTap, role = Role.Button, onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val center = Offset(size.width / 2f, size.height / 2f)
            val radius = size.minDimension * 0.38f

            // Strategic hint ring (Practice Mode only)
            if (isHint && occupant == null) {
                drawCircle(
                    color = Color(0xFF4CAF50).copy(alpha = 0.35f),
                    radius = radius * 1.12f,
                    center = center
                )
                drawCircle(
                    color = Color(0xFF81C784),
                    radius = radius * 1.12f,
                    center = center,
                    style = Stroke(width = 2.2.dp.toPx())
                )
            }

            // Proposal selection or pending proposal highlight
            if (isDraftSelected || isProposed) {
                val hlColor = if (isPreviewChosen) themeStyle.allocationPreview else themeStyle.proposalHighlight
                drawCircle(
                    color = hlColor.copy(alpha = 0.28f),
                    radius = radius * 1.14f,
                    center = center
                )
                drawCircle(
                    color = hlColor,
                    radius = radius * 1.14f,
                    center = center,
                    style = Stroke(width = 2.5.dp.toPx())
                )
            }

            // Last turn highlight ring
            if (isLastTurnPos && occupant != null) {
                drawCircle(
                    color = themeStyle.lastTurnRing,
                    radius = radius * 1.14f,
                    center = center,
                    style = Stroke(width = 2.dp.toPx())
                )
            }

            // Placed disc or Allocation preview ghost disc
            val drawColor = occupant ?: previewColor
            if (drawColor != null) {
                val alpha = if (occupant != null) 1f else 0.72f
                val r = if (occupant != null) radius * discScale else radius * 0.92f
                if (r > 1f) {
                    val fill = if (drawColor == PlayerColor.LIGHT) themeStyle.lightDiscFill else themeStyle.darkDiscFill
                    val rim = if (drawColor == PlayerColor.LIGHT) themeStyle.lightDiscRim else themeStyle.darkDiscRim
                    val sym = if (drawColor == PlayerColor.LIGHT) themeStyle.lightDiscSymbol else themeStyle.darkDiscSymbol

                    // Subtle drop shadow
                    drawCircle(
                        color = Color.Black.copy(alpha = 0.28f * alpha),
                        radius = r,
                        center = Offset(center.x + 1.5.dp.toPx(), center.y + 2.dp.toPx())
                    )
                    // Polished disc body with subtle radial highlight
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(fill.copy(alpha = alpha), fill.copy(alpha = alpha * 0.88f)),
                            center = Offset(center.x - r * 0.25f, center.y - r * 0.25f),
                            radius = r * 1.3f
                        ),
                        radius = r,
                        center = center
                    )
                    // Engraved rim
                    drawCircle(
                        color = rim.copy(alpha = alpha),
                        radius = r,
                        center = center,
                        style = Stroke(width = 1.8.dp.toPx())
                    )
                    // Color-independent accessibility emblem:
                    // Light disc -> inner circle rosette; Dark disc -> engraved diamond
                    if (showColorSymbols) {
                        if (drawColor == PlayerColor.LIGHT) {
                            drawCircle(
                                color = sym.copy(alpha = alpha * 0.85f),
                                radius = r * 0.34f,
                                center = center,
                                style = Stroke(width = 1.6.dp.toPx())
                            )
                        } else {
                            val d = r * 0.36f
                            val diamond = Path().apply {
                                moveTo(center.x, center.y - d)
                                lineTo(center.x + d, center.y)
                                lineTo(center.x, center.y + d)
                                lineTo(center.x - d, center.y)
                                close()
                            }
                            drawPath(
                                path = diamond,
                                color = sym.copy(alpha = alpha * 0.85f),
                                style = Stroke(width = 1.6.dp.toPx())
                            )
                        }
                    }
                }
            }
        }
    }
}
