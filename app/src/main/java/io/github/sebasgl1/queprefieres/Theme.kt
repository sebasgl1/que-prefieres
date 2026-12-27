package io.github.sebasgl1.queprefieres

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily

/** De día, de noche o lo que diga el celular. */
enum class LookMode { AUTO, DIA, NOCHE }

object Look { var night by mutableStateOf(false) }

private fun c(day: Long, night: Long) = Color(if (Look.night) night else day)

// Hermana de "Al ojo": misma letra gruesa e íconos de línea, con sus propios colores.
// La pantalla se parte en dos: coral arriba y azul abajo, sobre crema (o morado oscuro de noche).
val Back get() = c(0xFFFFF3DC, 0xFF17112F)
val Ink get() = c(0xFF1B1440, 0xFFFFF3DC)
val InkSoft get() = c(0xFF5A5178, 0xFFC4BCDD)
val Paper get() = c(0xFFFFFFFF, 0xFF261D49)
val Shade get() = c(0xFFF3DFB5, 0xFF382D66)
/** Lo que va encima de un fondo de tinta. */
val OnInk get() = c(0xFFFFF3DC, 0xFF17112F)
val Danger get() = c(0xFFB3261E, 0xFFFF8A7A)

/** Los dos lados: iguales de día y de noche, siempre con letra [DeepInk]. */
val ColorA = Color(0xFFFF7A66)
val ColorB = Color(0xFF45BDEB)
val DeepInk = Color(0xFF1B1440)
val White = Color(0xFFFFFFFF)

/** Lilita One (licencia OFL, en la carpeta licencias): títulos, opciones y números. */
val Display = FontFamily(Font(R.font.lilita_one))

/** Un color por persona (hasta 12); todos se leen con letra blanca. */
val PlayerColors = listOf(
    Color(0xFF1F4FD8), Color(0xFFC2187A), Color(0xFF0B7A50), Color(0xFF8A2BC2), Color(0xFFB8500A), Color(0xFF0B7189),
    Color(0xFF5B4636), Color(0xFF55700A), Color(0xFF3E4A59), Color(0xFFA8324A), Color(0xFF5A3FC0), Color(0xFF7A5B00),
)

@Composable
fun QueTheme(mode: LookMode, content: @Composable () -> Unit) {
    val night = when (mode) { LookMode.AUTO -> isSystemInDarkTheme(); LookMode.DIA -> false; LookMode.NOCHE -> true }
    if (Look.night != night) Look.night = night
    val scheme = lightColorScheme(
        primary = Ink, onPrimary = OnInk,
        secondaryContainer = Shade, onSecondaryContainer = Ink,
        background = Back, onBackground = Ink,
        surface = Paper, onSurface = Ink,
        surfaceVariant = Shade, onSurfaceVariant = InkSoft,
        surfaceContainerHigh = Paper, surfaceContainerHighest = Shade,
        error = Danger, onError = OnInk, outline = InkSoft,
    )
    MaterialTheme(colorScheme = scheme) {
        Surface(modifier = Modifier.fillMaxSize(), color = Back, contentColor = Ink, content = content)
    }
}
