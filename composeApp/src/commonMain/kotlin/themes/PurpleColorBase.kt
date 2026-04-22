package themes

import MaterialThemeColorsPalette
import androidx.compose.ui.graphics.Color

object PurpleColorBase : MaterialThemeColorsPalette {
    // Jasny motyw
    override val primaryLight: Color = Color(0xFFE0BBE4)
    override val onPrimaryLight: Color = Color(0xFF1D1D1D)
    override val primaryContainerLight: Color = Color(0xFFF3E5F5)
    override val onPrimaryContainerLight: Color = Color(0xFF2E003E)
    override val secondaryLight: Color = Color(0xFFD1C4E9)

    // Ciemny motyw
     override val primaryDark: Color = Color(0xFF7B1FA2)
    override val onPrimaryDark: Color = Color(0xFFFFFFFF)
    override val primaryContainerDark: Color = Color(0xFF4A0072)
    override val onPrimaryContainerDark: Color = Color(0xFFF3E5F5)
    override val secondaryDark: Color = Color(0xFF9575CD)
}