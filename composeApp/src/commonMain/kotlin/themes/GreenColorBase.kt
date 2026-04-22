package themes

import MaterialThemeColorsPalette
import androidx.compose.ui.graphics.Color

object GreenColorBase : MaterialThemeColorsPalette {
    override val primaryLight: Color = Color(0xFFC8E6C9)
    override val onPrimaryLight: Color = Color(0xFF1B5E20)
    override val primaryContainerLight: Color = Color(0xFFE8F5E9)
    override val onPrimaryContainerLight: Color = Color(0xFF004D40)
    override val secondaryLight: Color = Color(0xFF66BB6A)

    override val primaryDark: Color = Color(0xFF1B5E20)
    override val onPrimaryDark: Color = Color(0xFFE8F5E9)
    override val primaryContainerDark: Color = Color(0xFF004D40)
    override val onPrimaryContainerDark: Color = Color(0xFFC8E6C9)
    override val secondaryDark: Color = Color(0xFF81C784)
}
