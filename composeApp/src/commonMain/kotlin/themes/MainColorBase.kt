package themes

import MaterialThemeColorsPalette
import androidx.compose.ui.graphics.Color


object MainColorBase : MaterialThemeColorsPalette {
    override val primaryLight : Color = Color(0xFFF0F0F0)
    override val onPrimaryLight : Color = Color(0xFF2D2D2D)
    override val primaryContainerLight : Color = Color(0xFFFFFCFD)
    override val onPrimaryContainerLight : Color = Color(0xFF030303)
    override val secondaryLight: Color = Color(0xFFA4A2A3)


    override val primaryDark: Color = Color(0xFF000000)
    override val onPrimaryDark : Color = Color(0xFFFFFFFF)
    override val primaryContainerDark : Color = Color(0xFF424041)
    override val onPrimaryContainerDark : Color = Color(0xFFFAF9F7)
    override val secondaryDark: Color = Color(0xFF888687)
}