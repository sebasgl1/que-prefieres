package io.github.sebasgl1.queprefieres

import android.content.Context
import android.graphics.Bitmap
import android.util.Base64
import android.util.Log
import android.view.KeyEvent
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isEnabled
import androidx.compose.ui.test.junit4.createEmptyComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextInput
import androidx.test.core.app.ActivityScenario
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import java.io.ByteArrayOutputStream

/** Toca la app como lo haría un grupo, de principio a fin. */
@RunWith(AndroidJUnit4::class)
class FlowTest {
    @get:Rule val rule = createEmptyComposeRule()
    private val ctx get() = InstrumentationRegistry.getInstrumentation().targetContext
    private val prefs get() = ctx.getSharedPreferences("queprefieres", Context.MODE_PRIVATE)

    @Before fun setUp() { prefs.edit().clear().putBoolean("sound", false).commit() }

    private fun has(tag: String) = rule.onAllNodes(hasTestTag(tag)).fetchSemanticsNodes().isNotEmpty()
    private fun wait(tag: String) = rule.waitUntil(10000) { has(tag) }
    private fun gone(tag: String) = rule.waitUntil(10000) { !has(tag) }
    private fun ready(tag: String) = rule.waitUntil(15000) { rule.onAllNodes(hasTestTag(tag) and isEnabled()).fetchSemanticsNodes().isNotEmpty() }

    private fun tap(tag: String) {
        ready(tag)
        runCatching { rule.onNodeWithTag(tag).performScrollTo() }
        rule.onNodeWithTag(tag).performClick()
        rule.waitForIdle()
    }

    /** Deja una foto en el registro (etiqueta FOTO), para revisar el diseño sin guardar archivos. */
    private fun log(name: String, full: Bitmap) {
        val small = Bitmap.createScaledBitmap(full.copy(Bitmap.Config.ARGB_8888, false), 400, 400 * full.height / full.width, true)
        val out = ByteArrayOutputStream()
        small.compress(Bitmap.CompressFormat.JPEG, 72, out)
        Base64.encodeToString(out.toByteArray(), Base64.NO_WRAP).chunked(3000).forEachIndexed { i, c -> Log.i("FOTO", "$name|$i|$c") }
    }

    private fun photo(name: String) {
        rule.waitForIdle()
        Thread.sleep(400)
        log(name, InstrumentationRegistry.getInstrumentation().uiAutomation.takeScreenshot() ?: return)
    }

    private fun back() = InstrumentationRegistry.getInstrumentation().sendKeyDownUpSync(KeyEvent.KEYCODE_BACK)

    private fun makeGroup(vararg names: String) {
        tap("profiles")
        wait("nombre-grupo")
        rule.onNodeWithTag("nombre-grupo").performTextInput("Los del colegio")
        tap("crear-grupo")
        names.forEachIndexed { i, n ->
            wait("nombre")
            runCatching { rule.onNodeWithTag("nombre").performScrollTo() }
            rule.onNodeWithTag("nombre").performTextInput(n)
            if (i < names.size - 1) tap("agregar")   // el último queda escrito: "Jugar" lo incluye
        }
    }

    private fun bets(n: Int, photos: Boolean = false) = repeat(n) { p ->
        if (photos && p == 0) { wait("soy"); photo("03-pasar") }
        tap("soy")
        repeat(5) { b ->
            wait("apuesta")
            if (photos && p == 0 && b == 0) photo("04-apuesta")
            tap("apostar-${(p + b) % n}")
        }
    }

    @Test fun perfilesDePrincipioAFin() {
        ActivityScenario.launch(MainActivity::class.java).use {
            wait("profiles"); photo("01-inicio")
            makeGroup("Ana", "Andrés", "Maximiliano", "Sofía")
            tap("juega-Andrés"); tap("juega-Andrés")
            photo("02-grupo")
            tap("start")
            bets(4, photos = true)
            repeat(15) { q ->
                repeat(4) { t ->
                    gone("tapa"); wait("card-A")
                    if (q == 0 && t == 0) photo("05-pregunta")
                    if (q == 1 && t == 1) { tap("deshacer"); tap("card-A"); gone("tapa") }
                    tap(if ((q * 3 + t * (q + 1)) % 5 < 2) "card-A" else "card-B")
                    if (q == 0 && t == 0) { rule.mainClock.advanceTimeByFrame(); photo("06-tapa") }
                }
                ready("siguiente")
                if (q == 0) photo("07-resultado")
                if (q == 3) {   // guardar, salir y volver
                    back(); wait("guardar-salir"); photo("07-salir")
                    tap("guardar-salir"); photo("01-inicio-con-partida"); tap("resume")
                }
                tap("siguiente")
            }
            var n = 0
            while (true) {
                rule.waitUntil(15000) { has("siguiente-premio") || has("final") }
                if (has("final") && !has("siguiente-premio")) break
                ready("siguiente-premio")
                if (n < 2) photo("08-premio-$n")
                n++
                tap("siguiente-premio")
                Thread.sleep(500); rule.waitForIdle()
            }
            wait("final"); Thread.sleep(2300); photo("09-final")
            tap("ficha-2"); wait("titulo-tipo"); Thread.sleep(900); photo("10-ficha")
            tap("signo"); photo("11-signos"); tap("signo-VIRGO"); photo("12-ficha-abajo")
            val g = Store.groups(prefs.getString("groups", "")!!).single()
            assertEquals(1, g.games)
            assertEquals(Sign.VIRGO, g.members[2].born)
            g.members.forEach { m -> assertEquals(List(5) { 3 }, m.tally.n) }
            log("13-compartir", cardImage(ctx, g.members[2]))
            tap("volver"); tap("otra"); wait("start"); photo("14-grupo-con-perfiles")
        }
    }

    @Test fun nocheLetraGrandeYPartidaCorta() {
        ActivityScenario.launch(MainActivity::class.java).use {
            tap("settings"); tap("pantalla-NOCHE"); tap("big-text"); photo("20-ajustes-noche"); tap("volver")
            photo("20-inicio-noche")
            makeGroup("Ana", "Luis", "Caro")
            tap("corta"); photo("21-grupo-noche"); tap("start")
            bets(3)
            repeat(10) { q ->
                repeat(3) { gone("tapa"); if (q == 0 && it == 0) photo("22-pregunta-noche"); tap("card-A") }
                if (q == 0) { ready("siguiente"); photo("23-iguales-noche") }
                tap("siguiente")
            }
            rule.waitUntil(15000) { has("final") || has("siguiente-premio") }
            photo("24-despues-noche")
        }
    }

    @Test fun votacionAnonima() {
        ActivityScenario.launch(MainActivity::class.java).use {
            tap("quick"); photo("30-rapido")
            tap("votacion")
            tap("card-A"); tap("card-A"); tap("card-B")
            photo("31-votacion")
            tap("ver")
            rule.onNodeWithText("67 %").assertExists()
            rule.onNodeWithText("33 %").assertExists()
            photo("32-votacion-resultado")
            tap("siguiente")
            rule.onNodeWithText("Cada uno toca la opción que prefiere").assertExists()
            tap("favorita")
            back(); tap("salir"); wait("profiles")
        }
    }

    /** Quien actualiza conserva sus jugadores, ahora como un grupo. */
    @Test fun jugadoresViejosSeVuelvenGrupoYVotanConNombre() {
        prefs.edit().putString("players", "Ana\nBeto\nCaro").commit()
        ActivityScenario.launch(MainActivity::class.java).use {
            tap("quick"); rule.onNodeWithText("Mi parche").assertExists()
            tap("votacion")
            tap("card-A"); tap("pick-Ana"); tap("card-B"); tap("pick-Beto")
            tap("ver"); photo("33-votacion-nombres")
            tap("fin"); wait("seguir-jugando"); photo("34-resumen"); tap("inicio")
        }
    }

    /** El botón responde de verdad: hay internet en el emulador y ya existen versiones publicadas. */
    @Test fun buscarActualizacion() {
        ActivityScenario.launch(MainActivity::class.java).use {
            tap("update-check")
            rule.waitUntil(40000) { listOf("Estás al día", "Algo falló").any { t -> rule.onAllNodes(hasText(t)).fetchSemanticsNodes().isNotEmpty() } }
            photo("40-actualizar")
        }
    }

    @Test fun queElegiria() {
        prefs.edit().putString("players", "Ana\nBeto\nCaro").commit()
        ActivityScenario.launch(MainActivity::class.java).use {
            tap("quick"); tap("adivina")
            repeat(2) { r ->
                tap("soy")
                tap("card-A")          // escoge en secreto
                gone("tapa"); if (r == 0) photo("35-adivina")
                tap("card-B"); gone("tapa"); tap("card-A")
                wait("resultado"); if (r == 0) photo("36-adivina-resultado")
                rule.onNode(hasText("Acertó 1 persona")).assertExists()
                tap("siguiente")
            }
            tap("fin"); wait("seguir-jugando"); photo("37-resumen-adivina")
        }
    }
}
