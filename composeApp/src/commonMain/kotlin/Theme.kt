import androidx.compose.material3.ColorScheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import themes.GreenColorBase
import themes.MainColorBase
import themes.PurpleColorBase
import themes.RedColorBase

typealias lightScheme = ColorScheme
typealias darkScheme = ColorScheme

    @Composable
    expect fun AppTheme(
        darkTheme: Boolean,
        dynamicColor: Boolean,
        selectedTheme: MyThemeColor,
        content: @Composable () -> Unit
    )

    fun getSelectedThemeColors(myThemeSelected: MyThemeColor) : Pair<lightScheme, darkScheme> {
        return when (myThemeSelected) {
            MyThemeColor.MAIN -> createColorSchemes(MainColorBase)
            MyThemeColor.GREEN -> createColorSchemes(GreenColorBase)
            MyThemeColor.RED -> createColorSchemes(RedColorBase)
            MyThemeColor.PURPLE -> createColorSchemes(PurpleColorBase)
        }
    }
    fun createColorSchemes(palette: MaterialThemeColorsPalette): Pair<lightScheme, darkScheme> {
        val lightColors = lightColorScheme(
            primary = palette.primaryLight,
            onPrimary = palette.onPrimaryLight,
            primaryContainer = palette.primaryContainerLight,
            onPrimaryContainer = palette.onPrimaryContainerLight,
            secondary = palette.secondaryLight,
            //DEFAULTS
            onSecondary = Color.Black,
            secondaryContainer = Color.White,
            onSecondaryContainer = Color.Black,
            background = Color(0xFFFFFFFF),
            onBackground = Color(0xFF000000),
            surface = Color(0xFFF7F7F7),
            onSurface = Color(0xFF121212),
            error = Color.Red,
            onError = Color.White,
            errorContainer = Color(0xFFFFEAEA),
            onErrorContainer = Color(0xFF690000),
            surfaceVariant = Color(0xFFE0E0E0),
            onSurfaceVariant = Color(0xFF404040),
            outline = Color(0xFF707070),
            outlineVariant = Color(0xFFA0A0A0),
            inverseOnSurface = Color.White,
            inverseSurface = Color(0xFF1E1E1E),
            inversePrimary = palette.primaryLight,
            scrim = Color.Black
        )

        val darkColors = darkColorScheme(
            primary = palette.primaryDark,
            onPrimary = palette.onPrimaryDark,
            primaryContainer = palette.primaryContainerDark,
            onPrimaryContainer = palette.onPrimaryContainerDark,
            secondary = palette.secondaryLight,
            //DEFAULTS
            onSecondary = Color.White,
            secondaryContainer = Color.DarkGray,
            onSecondaryContainer = Color.White,
            background = Color(0xFF121212),
            onBackground = Color(0xFFFFFFFF),
            surface = Color(0xFF1C1C1C),
            onSurface = Color(0xFFEFEFEF),
            error = Color.Red,
            onError = Color.White,
            errorContainer = Color(0xFF370000),
            onErrorContainer = Color(0xFFFFB4AB),
            surfaceVariant = Color(0xFF2A2A2A),
            onSurfaceVariant = Color(0xFFCAC4D0),
            outline = Color(0xFF8A8A8A),
            outlineVariant = Color(0xFF4A4A4A),
            inverseOnSurface = Color.Black,
            inverseSurface = Color(0xFFE0E0E0),
            inversePrimary = palette.primaryDark,
            scrim = Color.Black
        )

        return Pair(lightColors, darkColors)
    }