package themes

import MaterialThemeColorsPalette
import androidx.compose.ui.graphics.Color

object RedColorBase : MaterialThemeColorsPalette {
    override val primaryLight: Color = Color(0xFFFFCDD2) 
    override val onPrimaryLight: Color = Color(0xFFB71C1C)
    override val primaryContainerLight: Color = Color(0xFFFFEBEE)
    override val onPrimaryContainerLight: Color = Color(0xFF7F0000)
    override val secondaryLight: Color = Color(0xFFD32F2F)

    override val primaryDark: Color = Color(0xFFB71C1C)
    override val onPrimaryDark: Color = Color(0xFFFFEBEE)
    override val primaryContainerDark: Color = Color(0xFF7F0000)
    override val onPrimaryContainerDark: Color = Color(0xFFFFCDD2)
    override val secondaryDark: Color = Color(0xFFEF9A9A)
}

