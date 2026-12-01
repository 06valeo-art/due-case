package it.duecase.app.ui

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import it.duecase.app.R

val Papa = Color(0xFFEE6A4C)
val Mamma = Color(0xFF4877DD)
val Ink = Color(0xFF2A2238)
val Fondo = Color(0xFFFFF7F0)
val Bordo = Color(0xFFF0E2D6)
val Bordo2 = Color(0xFFE3D4C7)
val Grigio = Color(0xFF7A6E80)
val Grigio2 = Color(0xFF5D5266)
val Sole = Color(0xFFFFC24B)
val SoleChiaro = Color(0xFFFFF0C9)
val SoleScuro = Color(0xFF8A6512)
val Altro = Color(0xFF9A8E9F)
val Pesca = Color(0xFFFFE3D6)
val Sabbia = Color(0xFFF4E8DE)
val Viola = Color(0xFFF7F1FB)

val Nunito = FontFamily(
    Font(R.font.nunito_medium, FontWeight.Medium),
    Font(R.font.nunito_bold, FontWeight.Bold),
    Font(R.font.nunito_extrabold, FontWeight.ExtraBold),
    Font(R.font.nunito_black, FontWeight.Black),
)

private fun TextStyle.n() = copy(fontFamily = Nunito)
private val base = Typography()
private val tipi = Typography(
    displayLarge = base.displayLarge.n(), displayMedium = base.displayMedium.n(), displaySmall = base.displaySmall.n(),
    headlineLarge = base.headlineLarge.n(), headlineMedium = base.headlineMedium.n(), headlineSmall = base.headlineSmall.n(),
    titleLarge = base.titleLarge.n(), titleMedium = base.titleMedium.n(), titleSmall = base.titleSmall.n(),
    bodyLarge = base.bodyLarge.n().copy(fontWeight = FontWeight.Bold), bodyMedium = base.bodyMedium.n().copy(fontWeight = FontWeight.Bold),
    bodySmall = base.bodySmall.n(), labelLarge = base.labelLarge.n().copy(fontWeight = FontWeight.Black),
    labelMedium = base.labelMedium.n(), labelSmall = base.labelSmall.n(),
)

@Composable
fun DueCaseTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = lightColorScheme(
            primary = Ink, onPrimary = Color.White, secondary = Papa, onSecondary = Color.White,
            background = Fondo, onBackground = Ink, surface = Color.White, onSurface = Ink,
            surfaceVariant = Sabbia, onSurfaceVariant = Grigio2, outline = Bordo2, error = Color(0xFFC0392B),
            surfaceContainer = Color.White, surfaceContainerHigh = Color.White, surfaceContainerHighest = Fondo,
        ),
        typography = tipi,
        content = content,
    )
}

fun coloreChi(c: String): Color = when (c) {
    "A" -> Papa
    "B" -> Mamma
    "X" -> Altro
    "S" -> Ink
    "I" -> Sole
    else -> Bordo2
}
