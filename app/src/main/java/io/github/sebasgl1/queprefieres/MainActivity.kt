package io.github.sebasgl1.queprefieres

import android.app.Activity
import android.graphics.Color as AColor
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.systemBarsIgnoringVisibility
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.Density
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat

class MainActivity : ComponentActivity() {
    private lateinit var game: Game
    private lateinit var fx: SoundFx

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val bars = SystemBarStyle.light(AColor.TRANSPARENT, AColor.TRANSPARENT)
        enableEdgeToEdge(bars, bars)
        game = Game(applicationContext)
        fx = SoundFx(applicationContext)
        setContent { QueTheme(game.look) { App(game, fx) } }
    }

    // Guarda la partida por si Android cierra la app en segundo plano
    override fun onStop() {
        super.onStop()
        game.saveState()
    }

    override fun onDestroy() {
        super.onDestroy()
        fx.release()
    }
}

val LocalFx = staticCompositionLocalOf<SoundFx?> { null }

/** Durante la partida: oculta los botones de Android y mantiene la pantalla encendida. */
@Composable
private fun GameMode(active: Boolean) {
    val view = LocalView.current
    LaunchedEffect(active) {
        val window = (view.context as? Activity)?.window ?: return@LaunchedEffect
        val bars = WindowCompat.getInsetsController(window, view)
        if (active) {
            bars.systemBarsBehavior = WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
            bars.hide(WindowInsetsCompat.Type.systemBars())
        } else {
            bars.show(WindowInsetsCompat.Type.systemBars())
        }
        view.keepScreenOn = active
    }
    // Íconos de la barra de Android oscuros de día y claros de noche
    val night = Look.night
    LaunchedEffect(night) {
        val window = (view.context as? Activity)?.window ?: return@LaunchedEffect
        val bars = WindowCompat.getInsetsController(window, view)
        bars.isAppearanceLightStatusBars = !night
        bars.isAppearanceLightNavigationBars = !night
    }
}

@OptIn(ExperimentalLayoutApi::class)
private val stableInsets: WindowInsets
    @Composable get() = WindowInsets.systemBarsIgnoringVisibility.union(WindowInsets.displayCutout).union(WindowInsets.ime)

@Composable
fun App(game: Game, fx: SoundFx) {
    val s = game.screen
    GameMode(active = s.playing)
    LaunchedEffect(game.sound) { fx.enabled = game.sound }
    BackHandler(enabled = s != Screen.HOME) {
        when (s) {
            Screen.PLAY, Screen.BETS, Screen.ANSWER, Screen.REVEAL, Screen.AWARDS -> game.askQuit = true
            Screen.END -> game.quitProfiles()
            Screen.SUMMARY -> game.screen = Screen.PLAY
            Screen.CARD -> game.screen = game.cardFrom
            Screen.GROUPS -> game.screen = if (game.group == null) Screen.HOME else Screen.GROUP
            Screen.CUSTOM, Screen.INSIGHTS -> game.screen = Screen.QUICK
            else -> game.screen = Screen.HOME
        }
    }
    // Letra grande: agranda todos los textos sobre el tamaño que ya tenga el celular
    val density = LocalDensity.current
    CompositionLocalProvider(LocalFx provides fx, LocalDensity provides Density(density.density, density.fontScale * if (game.bigText) 1.2f else 1f)) {
        // Márgenes fijos de las barras de Android: así la pantalla no salta cuando se ocultan en el modo juego
        Box(Modifier.fillMaxSize().background(Back).windowInsetsPadding(stableInsets)) {
            AnimatedContent(targetState = s, transitionSpec = { fadeIn() togetherWith fadeOut() }, label = "pantalla") { screen ->
                when (screen) {
                    Screen.HOME -> HomeScreen(game)
                    Screen.HOWTO -> HowToScreen(game)
                    Screen.SETTINGS -> SettingsScreen(game)
                    Screen.GROUPS -> GroupsScreen(game)
                    Screen.GROUP -> GroupScreen(game)
                    Screen.CARD -> CardScreen(game)
                    Screen.QUICK -> QuickScreen(game)
                    Screen.CUSTOM -> CustomScreen(game)
                    Screen.INSIGHTS -> InsightsScreen(game)
                    Screen.PLAY -> if (game.mode == Mode.ADIVINA) GuessScreen(game) else PlayScreen(game)
                    Screen.SUMMARY -> SummaryScreen(game)
                    Screen.BETS -> BetsScreen(game)
                    Screen.ANSWER -> AnswerScreen(game)
                    Screen.REVEAL -> RevealScreen(game)
                    Screen.AWARDS -> AwardsScreen(game)
                    Screen.END -> EndScreen(game)
                }
            }
        }
    }
    if (game.askQuit) {
        val profiles = s >= Screen.BETS
        val saved = game.match?.applied == true
        AlertDialog(
            onDismissRequest = { game.askQuit = false },
            title = { Text("¿Salir de la partida?") },
            text = {
                Text(when {
                    saved -> "Los perfiles ya quedaron guardados. Pueden volver a ver los resultados desde el inicio."
                    profiles -> "Pueden guardarla y seguir después desde el inicio, o abandonarla. Si la abandonan, no suma a los perfiles."
                    else -> "Se pierden las estadísticas de esta partida. Con \"Fin\" pueden ver el resumen sin salir."
                })
            },
            confirmButton = { TextButton(onClick = { game.askQuit = false }, modifier = Modifier.testTag("seguir")) { Text("Seguir jugando") } },
            dismissButton = {
                if (!saved || !profiles) TextButton(onClick = { if (profiles) game.quitProfiles() else game.quit() }, modifier = Modifier.testTag("salir")) { Text(if (profiles) "Abandonar" else "Salir", color = Danger) }
                if (profiles) TextButton(onClick = { game.pauseProfiles() }, modifier = Modifier.testTag("guardar-salir")) { Text(if (saved) "Salir" else "Guardar y salir") }
            },
        )
    }
}
