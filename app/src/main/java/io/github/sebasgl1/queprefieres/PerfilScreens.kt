package io.github.sebasgl1.queprefieres

import android.view.HapticFeedbackConstants
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay

/** Encabezado de la partida: salir, en qué van y, si se puede, deshacer. */
@Composable
fun PlayHeader(text: String, onQuit: () -> Unit, undo: (() -> Unit)? = null) {
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        IconAction(R.drawable.i_quitar, "Salir de la partida", "salir-partida", onClick = onQuit)
        Text(text, Modifier.weight(1f), fontSize = 16.sp, fontWeight = FontWeight.SemiBold, textAlign = TextAlign.Center)
        if (undo != null) IconAction(R.drawable.i_deshacer, "Deshacer la última respuesta", "deshacer", onClick = undo)
        else Spacer(Modifier.size(44.dp))
    }
}

/** Las palabras largas (Improvisación) van más pequeñas para que no se partan, ni con letra grande. */
private fun traitSize(t: String) = if (t.length > 10) 28 else 42

/** Quién tiene el celular. */
@Composable
fun TurnBanner(label: String, color: Int, text: String) {
    Row(Modifier.fillMaxWidth().padding(vertical = 8.dp), horizontalArrangement = Arrangement.Center, verticalAlignment = Alignment.CenterVertically) {
        Badge(label, color, 40)
        Text(text, Modifier.padding(start = 12.dp).testTag("turno"), fontSize = 24.sp, lineHeight = 28.sp, fontFamily = Display)
    }
}

// ---------- Apuestas ----------

@Composable
fun BetsScreen(game: Game) {
    val m = game.match ?: return
    if (!m.betting) return   // mientras se desvanece al cambiar de pantalla
    key(m.picks.size) { BetTurn(game, m) }
}

@Composable
private fun BetTurn(game: Game, m: PMatch) {
    val p = m.players[m.picks.size]
    val badges = badgeLabels(m.players.map { it.name })
    var ready by remember { mutableStateOf(false) }
    var picks by remember { mutableStateOf(listOf<Int>()) }
    if (!ready) {
        Page(bottom = { BigButton("Soy ${p.name}", "soy") { ready = true } }) {
            PlayHeader("Las apuestas", { game.askQuit = true })
            Spacer(Modifier.height(30.dp))
            Badge(badges[m.picks.size], p.color, 100)
            Text(if (m.picks.isEmpty()) "Empieza ${p.name}" else "Pásenle el celular a ${p.name}", Modifier.padding(top = 18.dp), fontSize = 38.sp, lineHeight = 43.sp, fontFamily = Display)
            Soft("Va a apostar en secreto cómo va a salir cada uno. Son ${m.bets.size} apuestas rápidas y los demás no miran.", Modifier.padding(top = 10.dp), size = 17)
        }
        return
    }
    val b = m.bets[picks.size.coerceAtMost(m.bets.size - 1)]
    Page {
        PlayHeader("Apuesta ${minOf(picks.size + 1, m.bets.size)} de ${m.bets.size}", { game.askQuit = true }, if (picks.isEmpty()) null else ({ picks = picks.dropLast(1) }))
        Column(Modifier.fillMaxWidth().padding(top = 8.dp).background(if (b.high) ColorA else ColorB, RoundedCornerShape(24.dp)).padding(20.dp)) {
            Text("¿Quién va a sacar más", fontSize = 18.sp, color = DeepInk)
            Text("${b.title.lowercase()}?", fontSize = traitSize(b.title).sp, lineHeight = (traitSize(b.title) + 4).sp, fontFamily = Display, color = DeepInk, modifier = Modifier.testTag("apuesta"))
            Text(b.trait.help(b.high), fontSize = 16.sp, color = DeepInk, modifier = Modifier.padding(top = 4.dp))
        }
        Spacer(Modifier.height(12.dp))
        m.players.forEachIndexed { i, x ->
            Row(
                Modifier.fillMaxWidth().padding(bottom = 8.dp).clip(RoundedCornerShape(16.dp)).background(Paper).clickable {
                    val n = picks + i
                    if (n.size >= m.bets.size) game.placeBets(n) else picks = n
                }.testTag("apostar-$i").padding(horizontal = 14.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Badge(badges[i], x.color, 40)
                Text(if (i == m.picks.size) "${x.name} (yo)" else x.name, Modifier.padding(start = 14.dp), fontSize = 19.sp, fontWeight = FontWeight.SemiBold)
            }
        }
    }
}

// ---------- Respuestas ----------

@Composable
fun AnswerScreen(game: Game) {
    val m = game.match ?: return
    val badges = remember { badgeLabels(m.players.map { it.name }) }
    val view = LocalView.current
    val fx = LocalFx.current
    // Tapa la pantalla un momento entre una persona y otra, para que nadie toque por la siguiente
    var cover by remember { mutableStateOf<Int?>(null) }
    LaunchedEffect(cover) { if (cover != null) { delay(950); cover = null } }
    val q = m.question
    val flip = m.swapped[m.index]
    val turn = m.turn
    fun tap(top: Boolean) {
        if (cover != null || turn == null) return
        view.performHapticFeedback(HapticFeedbackConstants.VIRTUAL_KEY)
        fx?.play(Fx.BLOQUEAR, 0.6f)
        val left = m.size - m.current.size - 1
        if (left > 0) cover = m.playerAt(m.index, m.current.size + 1)
        game.answer(top != flip)
    }
    Box {
        Column(Modifier.fillMaxSize().padding(horizontal = 14.dp, vertical = 8.dp)) {
            PlayHeader("Pregunta ${m.index + 1} de ${m.questions.size}", { game.askQuit = true }, if (m.canUndo) ({ cover = null; game.undoAnswer() }) else null)
            val p = turn?.let { m.players[it] }
            TurnBanner(if (turn == null) "" else badges[turn], p?.color ?: 0, if (p == null) "Listo" else "${p.name}, ¿qué prefieres?")
            Halves(if (flip) q.b else q.a, if (flip) q.a else q.b, Modifier.weight(1f).fillMaxWidth(), { tap(true) }, { tap(false) })
            Soft(if (m.current.isEmpty()) "Léanla en voz alta. Cada uno toca su lado sin mostrar." else "Van ${m.current.size} de ${m.size}", Modifier.fillMaxWidth().padding(vertical = 8.dp), TextAlign.Center)
        }
        cover?.let { PassCover(m.players[it].name, badges[it], m.players[it].color) }
    }
}

/** Quién escogió qué: las fichas caen una por una en su lado. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun RevealScreen(game: Game) {
    val m = remember { game.match } ?: return
    if (!m.complete) return
    val badges = remember { badgeLabels(m.players.map { it.name }) }
    val fx = LocalFx.current
    val view = LocalView.current
    val order = remember { m.players.indices.shuffled() }
    var shown by remember { mutableIntStateOf(0) }
    val flip = m.swapped[m.index]
    fun isTop(p: Int) = m.said(m.index, p) != flip
    val tops = m.players.indices.count { isTop(it) }
    val done = shown >= m.size
    LaunchedEffect(Unit) {
        delay(500)
        while (shown < m.size) {
            shown++
            view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
            delay(if (m.size > 6) 220 else 380)
        }
        fx?.play(if (tops == 0 || tops == m.size) Fx.DIANA else Fx.BIEN, 0.7f)
    }
    val q = m.question
    Column(Modifier.fillMaxSize().padding(horizontal = 14.dp, vertical = 8.dp)) {
        PlayHeader("Pregunta ${m.index + 1} de ${m.questions.size}", { game.askQuit = true })
        Spacer(Modifier.height(6.dp))
        Halves(
            if (flip) q.b else q.a, if (flip) q.a else q.b,
            Modifier.weight(1f).fillMaxWidth().clickable(enabled = !done) { shown = m.size },
            look = if (!done || tops * 2 == m.size) null else if (tops * 2 > m.size) -1f else 1f, wow = done && (tops == 0 || tops == m.size), small = true,
        ) { side ->
            val here = order.take(shown).filter { isTop(it) == (side == 'A') }
            Text("${here.size}", fontSize = (if (m.size > 6) 38 else 56).sp, lineHeight = (if (m.size > 6) 42 else 60).sp, fontFamily = Display, color = DeepInk, modifier = Modifier.testTag("van-$side"))
            FlowRow(horizontalArrangement = Arrangement.spacedBy(4.dp, Alignment.CenterHorizontally), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                here.forEach { Badge(badges[it], m.players[it].color, if (m.size > 6) 30 else 38) }
            }
        }
        val lone = m.players.indices.filter { isTop(it) == (tops == 1) }
        Text(
            when {
                !done -> ""
                tops == 0 || tops == m.size -> "¡Todos iguales!"
                tops == 1 || tops == m.size - 1 -> "${m.players[lone.single()].name} contra todos"
                tops * 2 == m.size -> "Mitad y mitad"
                else -> "¿Quién lo explica?"
            },
            Modifier.fillMaxWidth().height(46.dp).padding(top = 8.dp), fontSize = 23.sp, fontFamily = Display, textAlign = TextAlign.Center, maxLines = 1, overflow = TextOverflow.Ellipsis,
        )
        BigButton(if (m.last) "Ver quién es quién" else "Siguiente", "siguiente", enabled = done) { game.nextQuestion() }
        Spacer(Modifier.height(6.dp))
    }
}


// ---------- Quién sacó más de cada cosa ----------

@Composable
fun AwardsScreen(game: Game) {
    val m = game.match ?: return
    val n = game.award
    if (n !in m.valid.indices) return
    key(n) { AwardPage(game, m, n) }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun AwardPage(game: Game, m: PMatch, n: Int) {
    val i = m.valid[n]
    val b = m.bets[i]
    val badges = remember { badgeLabels(m.players.map { it.name }) }
    val winners = remember { m.winners(b) }
    val right = remember { m.players.indices.filter { m.picks[it][i] in winners } }
    val fx = LocalFx.current
    var open by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) {
        fx?.play(Fx.REVELAR, 0.7f)
        delay(1700)
        open = true
        fx?.play(if (right.isEmpty()) Fx.CERO else Fx.DIANA, 0.8f)
    }
    Column(Modifier.fillMaxSize().padding(14.dp)) {
        PlayHeader("${n + 1} de ${m.valid.size}", { game.askQuit = true })
        Column(
            Modifier.weight(1f).fillMaxWidth().padding(vertical = 8.dp).background(if (b.high) ColorA else ColorB, RoundedCornerShape(26.dp))
                .clickable(enabled = !open) { open = true }.verticalScroll(rememberScrollState()).padding(22.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text("¿Quién sacó más", fontSize = 19.sp, color = DeepInk)
            Text("${b.title.lowercase()}?", fontSize = traitSize(b.title).sp, lineHeight = (traitSize(b.title) + 4).sp, fontFamily = Display, color = DeepInk, textAlign = TextAlign.Center)
            Text(b.trait.help(b.high), fontSize = 16.sp, color = DeepInk, textAlign = TextAlign.Center)
            Spacer(Modifier.height(26.dp))
            if (!open) Duda(Modifier.size(130.dp))
            else {
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    winners.forEach { Badge(badges[it], m.players[it].color, if (winners.size > 3) 64 else 96) }
                }
                Text(joinNames(winners.map { m.players[it].name }), Modifier.padding(top = 12.dp).testTag("gano"), fontSize = if (winners.size > 2) 30.sp else 42.sp, lineHeight = if (winners.size > 2) 35.sp else 47.sp,
                    fontFamily = Display, color = DeepInk, textAlign = TextAlign.Center)
                val asked = m.questions.indices.filter { m.questions[it].trait == b.trait }
                val said = asked.count { m.said(it, winners.first()) == b.high }
                Text(if (winners.size == 1) "Respondió así $said de ${asked.size}" else "Respondieron así $said de ${asked.size}", fontSize = 16.sp, color = DeepInk)
            }
        }
        Text(
            if (!open) "" else if (right.isEmpty()) "Nadie lo vio venir" else (if (right.size == 1) "Acertó " else "Acertaron ") + joinNames(right.map { m.players[it].name }),
            Modifier.fillMaxWidth().padding(vertical = 10.dp).testTag("acertaron"), fontSize = 21.sp, lineHeight = 25.sp, fontFamily = Display, textAlign = TextAlign.Center,
        )
        BigButton(if (n == m.valid.size - 1) "Ver las fichas" else "Siguiente", "siguiente-premio", enabled = open) { game.nextAward() }
    }
}

// ---------- Final ----------

@Composable
fun EndScreen(game: Game) {
    val m = remember { game.match } ?: return
    val g = game.group ?: return
    val badges = remember { badgeLabels(m.players.map { it.name }) }
    val fx = LocalFx.current
    LaunchedEffect(Unit) { fx?.play(Fx.VICTORIA, 0.7f) }
    Box {
        Page(bottom = {
            BigButton("Otra partida", "otra") { game.quitProfiles(); game.screen = Screen.GROUP }
            Spacer(Modifier.height(8.dp))
            GhostButton("Inicio", "inicio") { game.quitProfiles() }
        }) {
            Text("Así quedó el parche", fontSize = 36.sp, lineHeight = 40.sp, fontFamily = Display, modifier = Modifier.testTag("final"))
            Soft("Toquen a cada persona para ver su ficha completa.", Modifier.padding(top = 4.dp, bottom = 12.dp))
            m.players.forEachIndexed { i, p ->
                val x = g.members.firstOrNull { it.id == p.id } ?: return@forEachIndexed
                Row(
                    Modifier.fillMaxWidth().padding(bottom = 8.dp).clip(RoundedCornerShape(18.dp)).background(Paper).clickable { game.openCard(p.id, Screen.END) }
                        .testTag("ficha-$i").padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Badge(badges[i], p.color, 46)
                    Column(Modifier.weight(1f).padding(horizontal = 12.dp)) {
                        Text(p.name, fontSize = 16.sp, fontWeight = FontWeight.SemiBold)
                        Text(Types.title(x.tally.type), fontSize = 19.sp, lineHeight = 22.sp, fontFamily = Display)
                        Soft("${x.tally.type}, estilo ${x.tally.sign.title}", size = 14)
                    }
                    Icono(signIcon(x.tally.sign), size = 28)
                }
            }
            SectionTitle("De esta partida")
            Card {
                fun names(p: Pair<Int, Int>) = joinNames(listOf(m.players[p.first].name, m.players[p.second].name))
                val best = m.bestReaders()
                if (best.isNotEmpty() && best.size < m.size) Fact(R.drawable.i_premio, "Mejor ojo para la gente", joinNames(best.map { m.players[it].name }), "Acertó ${m.right(best.first())} de ${m.valid.size} apuestas")
                val t = m.twins()
                Fact(R.drawable.i_combo, "Los más parecidos", names(t), "Coincidieron en ${m.same(t.first, t.second)} de ${m.questions.size}")
                val o = m.opposites()
                if (o != t) Fact(R.drawable.i_golpe, "Los más distintos", names(o), "Coincidieron en ${m.same(o.first, o.second)} de ${m.questions.size}")
            }
        }
        Confetti()
    }
}
