package hu.revjog.game.ui.theme

import androidx.compose.ui.graphics.Color
import hu.revjog.game.data.preferences.BoardThemeId

/**
 * Purely visual styling for the three selectable historical boards.
 * All three themes use identical 6x6 geometry and game rules.
 */
data class BoardThemeStyle(
    val id: BoardThemeId,
    val frameOuter: Color,
    val frameInner: Color,
    val frameAccent: Color,
    val riverMotifColor: Color,
    val cellLight: Color,
    val cellDark: Color,
    val gridLine: Color,
    val coordinateText: Color,
    val lightDiscFill: Color,
    val lightDiscRim: Color,
    val lightDiscSymbol: Color,
    val darkDiscFill: Color,
    val darkDiscRim: Color,
    val darkDiscSymbol: Color,
    val proposalHighlight: Color,
    val allocationPreview: Color,
    val lastTurnRing: Color,
    val rarityLightOverlay: Color,
    val rarityDarkOverlay: Color
)

object BoardThemes {

    val Peasant = BoardThemeStyle(
        id = BoardThemeId.PEASANT,
        frameOuter = Color(0xFF4A3624),
        frameInner = Color(0xFF5D4631),
        frameAccent = Color(0xFF8C7254),
        riverMotifColor = Color(0xFF52666B),
        cellLight = Color(0xFFA78B6B),
        cellDark = Color(0xFF937758),
        gridLine = Color(0xFF4A3624),
        coordinateText = Color(0xFFE7D8C3),
        lightDiscFill = Color(0xFFE9DFCE),
        lightDiscRim = Color(0xFFA69076),
        lightDiscSymbol = Color(0xFF6B5338),
        darkDiscFill = Color(0xFF3A2B22),
        darkDiscRim = Color(0xFF7D634D),
        darkDiscSymbol = Color(0xFFD5C3AA),
        proposalHighlight = Color(0xFFE6B655),
        allocationPreview = Color(0xFF6FA8DC),
        lastTurnRing = Color(0xFFD99B38),
        rarityLightOverlay = Color(0x55FFF3D1),
        rarityDarkOverlay = Color(0x5529465B)
    )

    val Merchant = BoardThemeStyle(
        id = BoardThemeId.MERCHANT,
        frameOuter = Color(0xFF283740),
        frameInner = Color(0xFF394D59),
        frameAccent = Color(0xFFC59B43),
        riverMotifColor = Color(0xFF5D8AA0),
        cellLight = Color(0xFFB59672),
        cellDark = Color(0xFF9D7E5C),
        gridLine = Color(0xFF38271B),
        coordinateText = Color(0xFFF2E6D0),
        lightDiscFill = Color(0xFFF4ECDD),
        lightDiscRim = Color(0xFFC59B43),
        lightDiscSymbol = Color(0xFF7A5B21),
        darkDiscFill = Color(0xFF222A30),
        darkDiscRim = Color(0xFF8CA4B0),
        darkDiscSymbol = Color(0xFFDCE6EB),
        proposalHighlight = Color(0xFFFFCA58),
        allocationPreview = Color(0xFF5FB0C9),
        lastTurnRing = Color(0xFFE0BA63),
        rarityLightOverlay = Color(0x55FFE69B),
        rarityDarkOverlay = Color(0x553B6B82)
    )

    val Noble = BoardThemeStyle(
        id = BoardThemeId.NOBLE,
        frameOuter = Color(0xFF261811),
        frameInner = Color(0xFF382419),
        frameAccent = Color(0xFFC59B43),
        riverMotifColor = Color(0xFF3D6478),
        cellLight = Color(0xFF9F7E59),
        cellDark = Color(0xFF876745),
        gridLine = Color(0xFF2C1B12),
        coordinateText = Color(0xFFE6C574),
        lightDiscFill = Color(0xFFF6EFE0),
        lightDiscRim = Color(0xFFC59B43),
        lightDiscSymbol = Color(0xFF8A6724),
        darkDiscFill = Color(0xFF1A1411),
        darkDiscRim = Color(0xFF9E7B34),
        darkDiscSymbol = Color(0xFFE0BA63),
        proposalHighlight = Color(0xFFFFD15C),
        allocationPreview = Color(0xFF66B2C9),
        lastTurnRing = Color(0xFFE8BE5A),
        rarityLightOverlay = Color(0x58FFE7A0),
        rarityDarkOverlay = Color(0x588B2635)
    )

    fun resolve(id: BoardThemeId, highContrast: Boolean): BoardThemeStyle {
        val base = when (id) {
            BoardThemeId.PEASANT -> Peasant
            BoardThemeId.MERCHANT -> Merchant
            BoardThemeId.NOBLE -> Noble
        }
        return if (!highContrast) base else base.copy(
            cellLight = Color(0xFF554A40),
            cellDark = Color(0xFF433930),
            gridLine = Color(0xFFFFD54F),
            lightDiscFill = Color.White,
            lightDiscRim = Color.Black,
            lightDiscSymbol = Color.Black,
            darkDiscFill = Color(0xFF0A0A0A),
            darkDiscRim = Color.White,
            darkDiscSymbol = Color.White,
            proposalHighlight = Color(0xFFFFEA00),
            allocationPreview = Color(0xFF00E5FF)
        )
    }
}
