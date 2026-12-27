package io.github.sebasgl1.queprefieres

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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay

// ---------- Ajustes del modo rápido ----------

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun QuickScreen(game: Game) {
    val names = game.quickNames
    Page("Modo rápido", { game.screen = Screen.HOME }, bottom = {
        if (game.poolSize() == 0) Soft("Con esas categorías no hay preguntas.", Modifier.fillMaxWidth().padding(bottom = 8.dp), TextAlign.Center)
        BigButton("Votación", "votacion", enabled = game.canStart(Mode.VOTACION), color = ColorA, content = DeepInk) { game.startPlaying(Mode.VOTACION) }
        Spacer(Modifier.height(8.dp))
        BigButton("¿Qué elegiría…?", "adivina", enabled = game.canStart(Mode.ADIVINA), color = ColorB, content = DeepInk) { game.startPlaying(Mode.ADIVINA) }
    }) {
        Soft("Sin perfiles. En la votación se ve cómo se divide el grupo. En \"¿Qué elegiría…?\" uno escoge en secreto y los demás adivinan.")
        val g = game.group
        Row(
            Modifier.fillMaxWidth().padding(top = 12.dp).clip(RoundedCornerShape(16.dp)).background(Paper)
                .clickable { game.screen = if (g == null) Screen.GROUPS else Screen.GROUP }.testTag("quick-grupo").padding(16.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icono(R.drawable.i_parche, size = 26)
            Column(Modifier.weight(1f).padding(start = 12.dp)) {
                Text(g?.name ?: "Armar un grupo", fontSize = 18.sp, fontFamily = Display)
                Soft(if (g == null) "Para votar con nombres y para \"¿Qué elegiría…?\"" else if (names.isEmpty()) "Nadie marcado para jugar hoy" else joinNames(names), size = 14)
            }
        }
        if (names.size < 3) Soft("\"¿Qué elegiría…?\" necesita mínimo 3 personas.", Modifier.padding(top = 6.dp), size = 14)
        SectionTitle("Categorías")
        FlowRow {
            game.categories.forEach { c ->
                Chip("$c (${game.countIn(c)})", c in game.enabled && !game.onlyFavs, "cat-$c", icon = categoryIcon(c)) { if (game.onlyFavs) game.changeOnlyFavs(false); game.toggle(c) }
            }
        }
        Spacer(Modifier.height(6.dp))
        SwitchRow("Solo favoritas", if (game.favs.isEmpty()) "Marquen preguntas con la estrella mientras juegan" else "${game.favs.size} guardadas, de cualquier categoría",
            game.onlyFavs, "solo-favs", R.drawable.i_estrella, enabled = game.favs.isNotEmpty()) { game.changeOnlyFavs(it) }
        SwitchRow("Contar votos", "Si lo apagan, solo salen las preguntas", game.voting, "contar", R.drawable.i_datos) { game.setVotingMode(it) }
        SwitchRow("Votar con nombres", "Al final se ve quién piensa parecido", game.withNames && names.size >= 2, "con-nombres", R.drawable.i_parche, enabled = names.size >= 2 && game.voting) { game.changeWithNames(it) }
        SwitchRow("Saltar las disparejas", "Las que casi todos responden igual. Van ${game.lopsidedCount()}", game.avoidLopsided, "disparejas", R.drawable.i_golpe) { game.changeAvoidLopsided(it) }
        Spacer(Modifier.height(10.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            GhostButton("Mis preguntas", "mias", Modifier.weight(1f)) { game.screen = Screen.CUSTOM }
            GhostButton("Las más reñidas", "renidas", Modifier.weight(1f)) { game.screen = Screen.INSIGHTS }
        }
    }
}

@Composable
fun CustomScreen(game: Game) {
    HideKeyboardOnExit()
    var a by remember { mutableStateOf("") }
    var b by remember { mutableStateOf("") }
    Page("Mis preguntas", { game.screen = Screen.QUICK }) {
        Text("¿Qué prefieres…", fontSize = 22.sp, fontFamily = Display, modifier = Modifier.padding(bottom = 8.dp))
        Field(a, "Una opción", "opcion-a", Modifier.fillMaxWidth(), 120, singleLine = false) { a = it }
        Text("o", Modifier.fillMaxWidth().padding(vertical = 4.dp), fontSize = 20.sp, fontFamily = Display, textAlign = TextAlign.Center)
        Field(b, "La otra", "opcion-b", Modifier.fillMaxWidth(), 120, singleLine = false) { b = it }
        Spacer(Modifier.height(10.dp))
        BigButton("Agregar", "agregar-mia", enabled = a.isNotBlank() && b.isNotBlank()) { if (game.addCustom(a, b)) { a = ""; b = "" } }
        Spacer(Modifier.height(16.dp))
        if (game.custom.isEmpty()) Soft("Todavía no han agregado preguntas. Salen en el modo rápido, en la categoría \"$MIAS\".")
        game.custom.reversed().forEach { q ->
            Row(Modifier.fillMaxWidth().padding(bottom = 8.dp).background(Paper, RoundedCornerShape(16.dp)).padding(start = 14.dp, top = 8.dp, bottom = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text(q.a, fontSize = 16.sp, fontWeight = FontWeight.SemiBold)
                    Soft("o ${q.b.replaceFirstChar { it.lowercase() }}")
                }
                IconAction(R.drawable.i_quitar, "Borrar esta pregunta", "borrar-${q.id}") { game.removeCustom(q) }
            }
        }
    }
}

// ---------- Piezas del juego ----------

@Composable
fun GameHeader(game: Game, onEnd: () -> Unit) {
    val q = game.current
    val ctx = LocalContext.current
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        IconAction(R.drawable.i_quitar, "Salir de la partida", "salir-partida") { game.askQuit = true }
        Row(Modifier.weight(1f).padding(horizontal = 4.dp), verticalAlignment = Alignment.CenterVertically) {
            if (q != null) {
                Icono(categoryIcon(q.categoria), size = 20)
                Text(q.categoria, Modifier.padding(start = 8.dp), fontSize = 15.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
        }
        IconAction(if (game.isFav()) R.drawable.i_estrella_llena else R.drawable.i_estrella, if (game.isFav()) "Quitar de favoritas" else "Marcar como favorita", "favorita") { game.toggleFav() }
        IconAction(R.drawable.i_compartir, "Compartir la pregunta", "compartir") { runCatching { shareQuestion(ctx, game) } }
        TextButton(onClick = onEnd, modifier = Modifier.testTag("fin")) { Text("Fin", color = Ink, fontWeight = FontWeight.Bold) }
    }
}

/** Fichas con los nombres. Con [hidden] solo se ve quién ya votó, no qué eligió. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun VoteChips(names: List<String>, votes: Map<String, Char>, hidden: Boolean, correct: Char? = null, onTap: (String) -> Unit) {
    FlowRow(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterHorizontally), verticalArrangement = Arrangement.spacedBy(6.dp)) {
        names.forEach { n ->
            val v = votes[n]
            val bg = if (v == null) Shade else if (hidden) Ink else if (v == 'A') ColorA else ColorB
            val fg = if (v == null) Ink else if (hidden) OnInk else DeepInk
            val mark = if (v == null || correct == null) "" else if (v == correct) ": acertó" else ": no"
            Text(n + mark, Modifier.clip(CircleShape).background(bg).clickable(enabled = hidden && v != null) { onTap(n) }.testTag("voto-$n").padding(horizontal = 14.dp, vertical = 9.dp),
                color = fg, fontWeight = if (v != null) FontWeight.Bold else FontWeight.Normal)
        }
    }
}

/** Después de tocar una opción: quién la eligió. */
@Composable
private fun NamePicker(option: String, names: List<String>, votes: Map<String, Char>, onPick: (String) -> Unit, onDismiss: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("¿Quién prefiere \"$option\"?", fontSize = 20.sp, lineHeight = 25.sp, fontFamily = Display) },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState())) {
                names.forEach { n ->
                    Row(
                        Modifier.fillMaxWidth().padding(vertical = 3.dp).clip(RoundedCornerShape(12.dp)).testTag("pick-$n").background(Shade).clickable { onPick(n) }
                            .padding(horizontal = 14.dp, vertical = 13.dp), verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(n, Modifier.weight(1f), fontSize = 17.sp)
                        if (n in votes) Soft("ya votó, cambiar", size = 13)
                    }
                }
            }
        },
        confirmButton = { TextButton(onClick = onDismiss) { Text("Cancelar") } },
    )
}

// ---------- Votación ----------

@Composable
fun PlayScreen(game: Game) {
    val fx = LocalFx.current
    val total = game.countA() + game.countB()
    val showResult = game.voting && game.revealed
    val named = game.voting && game.named
    val canVote = game.voting && !game.revealed
    var picking by remember { mutableStateOf<Char?>(null) }
    fun tap(side: Char) { if (named) picking = side else if (side == 'A') game.anonA += 1 else game.anonB += 1 }
    Column(Modifier.fillMaxSize().padding(horizontal = 14.dp, vertical = 8.dp)) {
        GameHeader(game) { if (game.named && game.roundsCount() > 0) game.screen = Screen.SUMMARY else game.quit() }
        Spacer(Modifier.height(6.dp))
        val a = game.countA(); val b = game.countB()
        Halves(
            game.optionA(), game.optionB(), Modifier.weight(1f).fillMaxWidth(),
            onA = if (canVote) ({ tap('A') }) else null, onB = if (canVote) ({ tap('B') }) else null,
            look = if (!showResult || a == b) null else if (a > b) -1f else 1f, wow = showResult && total > 1 && (a == 0 || b == 0), small = showResult || named,
            corner = if (!canVote || named) null else ({ side ->
                val n = if (side == 'A') game.anonA else game.anonB
                if (n > 0) Row(Modifier.padding(10.dp), verticalAlignment = Alignment.CenterVertically) {
                    TextButton(onClick = { if (side == 'A') game.anonA -= 1 else game.anonB -= 1 }, modifier = Modifier.testTag("menos-$side")) { Text("−1", color = DeepInk, fontWeight = FontWeight.Bold) }
                    Box(Modifier.size(40.dp).background(DeepInk, CircleShape), contentAlignment = Alignment.Center) { Text("$n", color = White, fontSize = 20.sp, fontFamily = Display) }
                }
            }),
            extra = if (!showResult) null else ({ side ->
                val n = if (side == 'A') a else b
                Text("${if (total == 0) 0 else Math.round(n * 100f / total)} %", fontSize = 48.sp, lineHeight = 54.sp, fontFamily = Display, color = DeepInk)
                // Con nombres ya se ve abajo quién votó por cada lado
                if (!named) Text(plural(n, "voto", "votos"), color = DeepInk)
            }),
        )
        Spacer(Modifier.height(10.dp))
        if (named) {
            VoteChips(game.players, game.votes, hidden = !game.revealed) { game.unvote(it) }
            Spacer(Modifier.height(8.dp))
        }
        if (showResult) {
            val minNames = game.votes.filter { it.value == (if (a < b) 'A' else 'B') }.keys.toList()
            Text(
                if (a == b) "Empate: que alguien de cada lado se explique" else if (a == 0 || b == 0) "¡Todos de acuerdo!"
                else if (minNames.isNotEmpty()) "¿Por qué, ${joinNames(minNames)}?" else "La minoría tiene la palabra",
                Modifier.fillMaxWidth(), fontSize = 20.sp, lineHeight = 24.sp, fontFamily = Display, textAlign = TextAlign.Center,
            )
            game.prevHist?.let { ph ->
                val ht = ph.first + ph.second
                val win = if (ph.first >= ph.second) "la de arriba" else "la de abajo"
                Soft("Antes, el ${Math.round(maxOf(ph.first, ph.second) * 100f / ht)} % prefirió $win ($ht votos)", Modifier.fillMaxWidth().padding(top = 2.dp), TextAlign.Center, 14)
            }
        } else if (game.voting) Soft(
            if (named) (if (total == 0) "Toca tu opción y luego tu nombre. Se ven al final." else "Van $total de ${game.players.size}. Toca un nombre para quitar su voto.")
            else if (total == 0) "Cada uno toca la opción que prefiere" else plural(total, "voto", "votos"),
            Modifier.fillMaxWidth(), TextAlign.Center,
        )
        Spacer(Modifier.height(10.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
            if (canVote) {
                GhostButton("Saltar", "saltar", Modifier.weight(1f)) { game.next() }
                BigButton("Ver resultado", "ver", Modifier.weight(1.5f), enabled = total > 0) { game.reveal(); fx?.play(if (a == 0 || b == 0) Fx.DIANA else Fx.BIEN, 0.7f) }
            } else {
                GhostButton("Anterior", "anterior", Modifier.weight(1f), enabled = game.canGoBack()) { game.previous() }
                BigButton("Siguiente", "siguiente", Modifier.weight(1.5f)) { game.next() }
            }
        }
        Spacer(Modifier.height(4.dp))
    }
    picking?.let { side ->
        NamePicker(if (side == 'A') game.optionA() else game.optionB(), game.players, game.votes, onPick = { game.vote(it, side); picking = null }, onDismiss = { picking = null })
    }
}

// ---------- ¿Qué elegiría…? ----------

@Composable
fun GuessScreen(game: Game) {
    val fx = LocalFx.current
    val names = game.players.toList()
    val badges = remember(names) { badgeLabels(names) }
    fun color(n: String) = game.group?.members?.firstOrNull { it.name == n }?.color ?: names.indexOf(n).coerceAtLeast(0)
    fun badge(n: String) = badges.getOrElse(names.indexOf(n)) { n.take(1) }
    var cover by remember { mutableStateOf<String?>(null) }
    LaunchedEffect(cover) { if (cover != null) { delay(950); cover = null } }
    Box {
        Column(Modifier.fillMaxSize().padding(horizontal = 14.dp, vertical = 8.dp)) {
            GameHeader(game) { game.screen = Screen.SUMMARY }
            when (game.phase) {
                Phase.PASS -> {
                    Column(Modifier.weight(1f).fillMaxWidth(), verticalArrangement = Arrangement.Center, horizontalAlignment = Alignment.CenterHorizontally) {
                        Badge(badge(game.chooser), color(game.chooser), 110)
                        Spacer(Modifier.height(16.dp))
                        Text("Pásenle el celular a", fontSize = 20.sp)
                        Text(game.chooser, fontSize = 46.sp, lineHeight = 52.sp, fontFamily = Display, textAlign = TextAlign.Center)
                        Soft("Va a escoger en secreto. Los demás, no miren.", Modifier.padding(top = 8.dp), TextAlign.Center)
                    }
                    BigButton("Soy ${game.chooser}", "soy") { game.phase = Phase.SECRET }
                }
                Phase.SECRET -> {
                    TurnBanner(badge(game.chooser), color(game.chooser), "${game.chooser}, ¿qué prefieres?")
                    fun choose(c: Char) { fx?.play(Fx.BLOQUEAR, 0.6f); game.chooseSecret(c); cover = game.guesser }
                    Halves(game.optionA(), game.optionB(), Modifier.weight(1f).fillMaxWidth(), { choose('A') }, { choose('B') })
                    Soft("Toca tu lado. Nadie más debe ver.", Modifier.fillMaxWidth().padding(vertical = 8.dp), TextAlign.Center)
                }
                Phase.GUESS -> {
                    val who = game.guesser ?: ""
                    TurnBanner(badge(who), color(who), "$who, ¿qué escogió ${game.chooser}?")
                    fun guess(c: Char) { if (cover != null) return; fx?.play(Fx.BLOQUEAR, 0.6f); game.guess(c); cover = game.guesser }
                    Halves(game.optionA(), game.optionB(), Modifier.weight(1f).fillMaxWidth(), { guess('A') }, { guess('B') })
                    Soft("Toca lo que crees que escogió. Van ${game.votes.size} de ${game.guessers().size}.", Modifier.fillMaxWidth().padding(vertical = 8.dp), TextAlign.Center)
                }
                Phase.REVEAL -> {
                    val s = game.secret ?: 'A'
                    val right = game.votes.count { it.value == s }
                    LaunchedEffect(Unit) { fx?.play(if (right == 0) Fx.CERO else Fx.DIANA, 0.7f) }
                    TurnBanner(badge(game.chooser), color(game.chooser), "${game.chooser} escogió")
                    Halves(game.optionA(), game.optionB(), Modifier.weight(1f).fillMaxWidth(), look = if (s == 'A') -1f else 1f, wow = right == 0, dim = if (s == 'A') 'B' else 'A', small = true)
                    Spacer(Modifier.height(10.dp))
                    VoteChips(game.guessers(), game.votes, hidden = false, correct = s) {}
                    Text(
                        if (right == 0) "Nadie conoce a ${game.chooser}" else if (right == game.votes.size) "¡Todos acertaron!" else if (right == 1) "Acertó 1 persona" else "Acertaron $right",
                        Modifier.fillMaxWidth().padding(vertical = 10.dp).testTag("resultado"), fontSize = 22.sp, fontFamily = Display, textAlign = TextAlign.Center,
                    )
                    BigButton("Siguiente", "siguiente") { game.next() }
                }
            }
            Spacer(Modifier.height(4.dp))
        }
        cover?.let { PassCover(it, badge(it), color(it)) }
    }
}

// ---------- Las más reñidas ----------

@Composable
fun InsightsScreen(game: Game) {
    val close = remember { game.closest() }
    val lop = remember { game.mostLopsided() }
    Page("Las más reñidas", { game.screen = Screen.QUICK }) {
        if (close.isEmpty()) Soft("Aún no hay suficientes votos. Jueguen Votación y aquí verán cuáles preguntas dividen más al grupo.")
        close.forEach { QuestionStatRow(it) }
        if (lop.isNotEmpty()) {
            SectionTitle("Casi todos escogen lo mismo")
            lop.forEach { QuestionStatRow(it) }
        }
    }
}

@Composable
private fun QuestionStatRow(st: QuestionStat) {
    val t = st.a + st.b
    val pa = if (t > 0) Math.round(st.a * 100f / t) else 0
    Card(Modifier.padding(bottom = 8.dp)) {
        listOf(Triple(st.q.a, pa, ColorA), Triple(st.q.b, 100 - pa, ColorB)).forEach { (text, pct, color) ->
            Row(Modifier.padding(vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                Text(text, Modifier.weight(1f).padding(end = 10.dp), fontSize = 16.sp)
                Text("$pct %", Modifier.background(color, RoundedCornerShape(10.dp)).padding(horizontal = 10.dp, vertical = 4.dp), color = DeepInk, fontFamily = Display)
            }
        }
        Soft(plural(t, "voto", "votos"), size = 13)
    }
}

// ---------- Resumen ----------

@Composable
fun SummaryScreen(game: Game) {
    Page("Resumen", { game.screen = Screen.PLAY }, bottom = {
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
            GhostButton("Inicio", "inicio", Modifier.weight(1f)) { game.quit() }
            BigButton("Seguir", "seguir-jugando", Modifier.weight(1.5f)) { game.screen = Screen.PLAY }
        }
    }) {
        if (game.mode == Mode.ADIVINA) {
            val hits = game.guessHits()
            if (hits.all { it.third == 0 }) Soft("Jueguen al menos una ronda para ver quién adivina mejor.")
            else {
                SectionTitle("Quién adivina mejor")
                Card { hits.forEach { (n, ok, all) -> StatRow(n, if (all == 0) "sin turno" else "$ok de $all") } }
            }
            val readers = game.bestReader()
            if (readers.isNotEmpty()) {
                SectionTitle("Quién conoce mejor a quién")
                Card { readers.take(5).forEach { StatRow("${it.p1} a ${it.p2}", "${it.pct} % de ${it.n}") } }
            }
        } else {
            Soft("${plural(game.roundsCount(), "pregunta", "preguntas")} con votos")
            val aff = game.affinity()
            val min = game.minority()
            if (aff.isEmpty()) Soft("Voten más preguntas con nombres para ver quién piensa parecido.", Modifier.padding(top = 10.dp))
            else Card(Modifier.padding(top = 10.dp)) {
                val best = aff.maxBy { it.pct }; val worst = aff.minBy { it.pct }
                Fact(R.drawable.i_combo, "Almas gemelas", joinNames(listOf(best.p1, best.p2)), "Votaron igual el ${best.pct} %")
                if (worst != best) Fact(R.drawable.i_golpe, "Polos opuestos", joinNames(listOf(worst.p1, worst.p2)), "Votaron igual el ${worst.pct} %")
                val rare = min.maxByOrNull { it.pct }
                if (rare != null && rare.pct > 0) Fact(R.drawable.i_estrella, "Contra la corriente", rare.name, "En la minoría el ${rare.pct} % de las veces")
            }
        }
    }
}

@Composable
private fun StatRow(left: String, right: String) {
    Row(Modifier.fillMaxWidth().padding(vertical = 6.dp)) {
        Text(left, Modifier.weight(1f), fontSize = 17.sp)
        Text(right, fontSize = 17.sp, fontFamily = Display)
    }
}
