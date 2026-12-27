package io.github.sebasgl1.queprefieres

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

fun plural(n: Int, one: String, many: String) = "$n ${if (n == 1) one else many}"

@Composable
fun HomeScreen(game: Game) {
    Column(Modifier.fillMaxSize().padding(horizontal = 18.dp, vertical = 12.dp)) {
        Halves("¿Qué", "prefieres?", Modifier.weight(1f).fillMaxWidth())
        Soft("Respondan, apuesten y descubran cómo es cada uno de verdad.", Modifier.fillMaxWidth().padding(vertical = 14.dp), TextAlign.Center, 16)
        if (game.canResume) {
            BigButton(if (game.match?.applied == true) "Ver los resultados" else "Seguir la partida", "resume", color = ColorA, content = DeepInk) { game.resumeProfiles() }
            Spacer(Modifier.height(10.dp))
        }
        BigButton("Perfiles del parche", "profiles") { game.screen = if (game.group == null) Screen.GROUPS else Screen.GROUP }
        Spacer(Modifier.height(10.dp))
        GhostButton("Modo rápido", "quick") { game.screen = Screen.QUICK }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.Center) {
            TextButton(onClick = { game.screen = Screen.HOWTO }, modifier = Modifier.testTag("howto")) { Text("Cómo se juega", color = InkSoft) }
            TextButton(onClick = { game.screen = Screen.SETTINGS }, modifier = Modifier.testTag("settings")) { Text("Ajustes", color = InkSoft) }
        }
        Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) { UpdateButton() }
    }
}

@Composable
fun HowToScreen(game: Game) {
    Page("Cómo se juega", { game.screen = Screen.HOME }) {
        listOf(
            "1. Armen el grupo" to "Se queda guardado para la próxima. Si alguien no vino hoy, apáguenlo: su perfil lo espera. Mínimo 3 jugando.",
            "2. Apuesten" to "Antes de empezar, cada uno dice en secreto quién va a sacar más aventura, más corazón, más relajo…",
            "3. Respondan" to "Uno lee la pregunta en voz alta y el celular va pasando. Cada uno toca su lado sin mostrar. Si se equivocan, la flecha de arriba deshace.",
            "4. Miren quién es quién" to "Al final se ve quién sacó más de cada cosa, quién acertó sus apuestas y la ficha de cada persona.",
            "La ficha" to "Cinco rasgos, un tipo de cuatro letras, un signo que sale de las respuestas (no de la fecha de nacimiento) y lo que más mueve a esa persona. Con cada partida se afina; antes de la tercera es provisional.",
            "¿Y esto es en serio?" to "Es un juego. Se inspira en ideas de la psicología, como los cinco grandes rasgos, pero no es un test ni sirve para diagnosticar a nadie. Lo del signo es pura diversión.",
            "Modo rápido" to "Sin perfiles. \"Votación\" muestra cómo se divide el grupo. En \"¿Qué elegiría…?\" uno escoge en secreto y los demás adivinan.",
        ).forEach { (t, d) ->
            Card(Modifier.padding(bottom = 10.dp)) {
                Text(t, fontSize = 18.sp, fontFamily = Display)
                Soft(d, Modifier.padding(top = 4.dp))
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SettingsScreen(game: Game) {
    Page("Ajustes", { game.screen = Screen.HOME }) {
        SectionTitle("Pantalla")
        FlowRow {
            listOf(LookMode.AUTO to "Como el celular", LookMode.DIA to "Día", LookMode.NOCHE to "Noche").forEach { (l, label) ->
                Chip(label, game.look == l, "pantalla-$l") { game.changeLook(l) }
            }
        }
        Spacer(Modifier.height(8.dp))
        SwitchRow("Letra grande", "Textos más grandes en toda la app", game.bigText, "big-text", R.drawable.i_libro) { game.changeBigText(it) }
        SwitchRow("Sonidos", "", game.sound, "sonido", R.drawable.i_sonido) { game.changeSound(it) }
        Soft("Los grupos y los perfiles se guardan solo en este celular.", Modifier.padding(top = 14.dp))
    }
}

// ---------- Grupos ----------

@Composable
fun GroupsScreen(game: Game) {
    HideKeyboardOnExit()
    var name by remember { mutableStateOf("") }
    fun add() { if (game.addGroup(name)) { name = ""; game.screen = Screen.GROUP } }
    Page("Mis grupos", { game.screen = if (game.group == null) Screen.HOME else Screen.GROUP }) {
        game.groups.forEach { g ->
            Row(
                Modifier.fillMaxWidth().padding(bottom = 8.dp).clip(RoundedCornerShape(18.dp)).background(Paper)
                    .clickable { game.select(g.id); game.screen = Screen.GROUP }.testTag("grupo-${g.name}").padding(16.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icono(R.drawable.i_parche, size = 28)
                Column(Modifier.weight(1f).padding(start = 14.dp)) {
                    Text(g.name, fontSize = 20.sp, fontFamily = Display)
                    Soft("${plural(g.members.size, "persona", "personas")}, ${plural(g.games, "partida", "partidas")}")
                }
            }
        }
        SectionTitle(if (game.groups.isEmpty()) "Pónganle nombre a su grupo" else "Grupo nuevo")
        Field(name, "Los del colegio", "nombre-grupo", Modifier.fillMaxWidth(), 24, onDone = { add() }) { name = it }
        Spacer(Modifier.height(10.dp))
        BigButton("Crear grupo", "crear-grupo", enabled = name.isNotBlank()) { add() }
    }
}

@Composable
fun GroupScreen(game: Game) {
    val g = game.group ?: return
    HideKeyboardOnExit()
    var name by remember { mutableStateOf("") }
    var perTrait by remember { mutableIntStateOf(PMatch.FULL) }
    var editing by remember { mutableStateOf(false) }
    var replacing by remember { mutableStateOf(false) }
    fun add() { if (game.addMember(name)) name = "" }
    val on = g.active.size
    val pending = if (game.canAdd(name)) 1 else 0   // un nombre escrito cuenta aunque no hayan tocado "Agregar"
    val missing = PMatch.MIN - on - pending
    fun start() { if (pending == 1) add(); game.startProfiles(perTrait) }

    Page(g.name, { game.screen = Screen.HOME }, bottom = {
        if (missing > 0) Soft(if (missing == 1) "Falta 1 persona para empezar." else "Faltan $missing personas para empezar.", Modifier.fillMaxWidth().padding(bottom = 8.dp), TextAlign.Center)
        Row {
            Chip("15 preguntas", perTrait == PMatch.FULL, "larga", Modifier.weight(1f)) { perTrait = PMatch.FULL }
            Chip("10 preguntas", perTrait == PMatch.SHORT, "corta", Modifier.weight(1f)) { perTrait = PMatch.SHORT }
        }
        BigButton(if (missing > 0) "Jugar" else "Jugar con ${on + pending}", "start", enabled = missing <= 0) {
            if (game.match?.applied == false) replacing = true else start()
        }
    }) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            GhostButton("Cambiar de grupo", "grupos", Modifier.weight(1f)) { game.screen = Screen.GROUPS }
            GhostButton("Editar", "editar-grupo", Modifier.weight(0.6f)) { editing = true }
        }
        SectionTitle("¿Quién juega hoy?")
        val badges = badgeLabels(g.members.map { it.name })
        if (g.members.isNotEmpty()) Column(Modifier.fillMaxWidth().background(Paper, RoundedCornerShape(18.dp)).padding(vertical = 4.dp)) {
            g.members.forEachIndexed { i, m ->
                Row(
                    Modifier.fillMaxWidth().clickable { game.openCard(m.id, Screen.GROUP) }.testTag("persona-${m.name}").padding(start = 12.dp, end = 12.dp, top = 5.dp, bottom = 5.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Badge(badges[i], m.color, 38)
                    Column(Modifier.weight(1f).padding(horizontal = 12.dp)) {
                        Text(m.name, fontSize = 17.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis, color = if (m.on) Ink else InkSoft)
                        Soft(if (m.games == 0) "Sin perfil" else "${m.tally.type}, ${m.tally.sign.title}", size = 13)
                    }
                    IconAction(R.drawable.i_subir, "Subir a ${m.name}", "subir-$i", enabled = i > 0) { game.moveUp(m.id) }
                    Switch(m.on, { game.toggleMember(m.id) }, Modifier.semantics { contentDescription = "${m.name} juega hoy" }.testTag("juega-${m.name}"))
                }
            }
        }
        Row(Modifier.padding(top = 10.dp), verticalAlignment = Alignment.CenterVertically) {
            Field(name, "Nombre", "nombre", Modifier.weight(1f), 14, onDone = { add() }) { name = it }
            TextButton(onClick = { add() }, enabled = game.canAdd(name), modifier = Modifier.testTag("agregar")) { Text("Agregar", fontSize = 16.sp, fontWeight = FontWeight.Bold) }
        }
        if (name.isNotBlank() && g.hasName(name)) Text("Ya hay alguien con ese nombre.", Modifier.padding(top = 6.dp), color = Danger, fontWeight = FontWeight.Bold)
        if (g.members.isNotEmpty()) Soft("Toquen un nombre para ver su ficha. Con la flecha, pónganlos en el orden en que están sentados.", Modifier.padding(top = 8.dp), size = 14)
        GroupStats(g)
    }

    if (editing) EditGroup(game, g) { editing = false }
    if (replacing) AlertDialog(
        onDismissRequest = { replacing = false },
        title = { Text("Hay una partida a medias") },
        text = { Text("Si empiezan otra, esa se pierde y no suma a los perfiles.") },
        confirmButton = { TextButton(onClick = { replacing = false; start() }, modifier = Modifier.testTag("reemplazar")) { Text("Empezar otra") } },
        dismissButton = { TextButton(onClick = { replacing = false; game.resumeProfiles() }) { Text("Seguir la que está") } },
    )
}

/** Lo que se va sabiendo del grupo con las partidas. */
@Composable
private fun GroupStats(g: Group) {
    if (g.games == 0) return
    fun name(id: String) = g.members.firstOrNull { it.id == id }?.name
    val couples = g.pairs.entries.mapNotNull { (k, v) ->
        val (a, b) = k.split("|"); val x = name(a); val y = name(b)
        if (x == null || y == null) null else joinNames(listOf(x, y)) to v.pct
    }.sortedByDescending { it.second }
    val readers = g.readers()
    SectionTitle("Lo que ya sabemos")
    Card {
        readers.firstOrNull()?.takeIf { it.betsRight > 0 }?.let { Fact(R.drawable.i_premio, "Quien mejor conoce al grupo", it.name, "Acertó ${it.betsRight} de ${it.bets} apuestas") }
        couples.firstOrNull()?.let { Fact(R.drawable.i_combo, "Almas gemelas", it.first, "Responden igual el ${it.second} % de las veces") }
        if (couples.size > 1) couples.last().let { Fact(R.drawable.i_golpe, "Polos opuestos", it.first, "Coinciden solo el ${it.second} %") }
        Soft(plural(g.games, "partida jugada", "partidas jugadas"), Modifier.padding(top = 4.dp), size = 13)
    }
}

@Composable
fun Fact(icon: Int, title: String, who: String, detail: String) {
    Row(Modifier.fillMaxWidth().padding(vertical = 7.dp), verticalAlignment = Alignment.CenterVertically) {
        Icono(icon, size = 30)
        Column(Modifier.padding(start = 14.dp)) {
            Soft(title, size = 14)
            Text(who, fontSize = 19.sp, lineHeight = 23.sp, fontFamily = Display)
            Soft(detail, size = 14)
        }
    }
}

@Composable
private fun EditGroup(game: Game, g: Group, close: () -> Unit) {
    var name by remember { mutableStateOf(g.name) }
    var sure by remember { mutableStateOf(false) }
    AlertDialog(
        onDismissRequest = close,
        title = { Text(if (sure) "¿Borrar \"${g.name}\"?" else "Editar grupo") },
        text = {
            if (sure) Text("Se borran sus personas, sus perfiles y su historial. No se puede deshacer.")
            else Field(name, "Nombre", "renombrar-grupo", Modifier.fillMaxWidth(), 24) { name = it }
        },
        confirmButton = {
            if (sure) TextButton(onClick = { close(); game.removeGroup(g.id); game.screen = if (game.group == null) Screen.HOME else Screen.GROUPS }) { Text("Borrar", color = Danger) }
            else TextButton(onClick = { game.renameGroup(name); close() }) { Text("Guardar") }
        },
        dismissButton = {
            if (sure) TextButton(onClick = close) { Text("Cancelar") }
            else TextButton(onClick = { sure = true }) { Text("Borrar grupo", color = Danger) }
        },
    )
}

// ---------- Ficha ----------

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun CardScreen(game: Game) {
    val id = remember { game.cardOf }
    val from = remember { game.cardFrom }
    val g = game.group ?: return
    val i = g.members.indexOfFirst { it.id == id }
    if (i < 0) return
    val m = g.members[i]
    val t = m.tally
    val ctx = LocalContext.current
    var pickSign by remember { mutableStateOf(false) }
    var renaming by remember { mutableStateOf(false) }
    val share: (@Composable ColumnScope.() -> Unit)? = if (t.empty) null else {
        { BigButton("Compartir la ficha", "compartir-ficha") { runCatching { shareCard(ctx, m) } } }
    }
    Page(m.name, { game.screen = from }, bottom = share) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Badge(badgeLabels(g.members.map { it.name })[i], m.color, 64)
            Column(Modifier.padding(start = 14.dp)) {
                if (t.empty) Text("Todavía no tiene perfil", fontSize = 24.sp, lineHeight = 28.sp, fontFamily = Display)
                else Text(Types.title(t.type), fontSize = 26.sp, lineHeight = 30.sp, fontFamily = Display, modifier = Modifier.testTag("titulo-tipo"))
                Soft(if (t.empty) "Sale después de la primera partida." else if (m.provisional) "Provisional: se afina a la tercera partida (va en la ${m.games})" else plural(m.games, "partida", "partidas"), size = 14)
            }
        }
        if (!t.empty) {
            Soft(Types.text(t.type), Modifier.padding(top = 12.dp), size = 17)
            Row(Modifier.fillMaxWidth().padding(top = 14.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Column(Modifier.weight(1f).background(ColorA, RoundedCornerShape(18.dp)).padding(14.dp)) {
                    Text("Su tipo", color = DeepInk, fontSize = 14.sp)
                    Text(t.type, color = DeepInk, fontSize = 36.sp, fontFamily = Display)
                }
                Column(Modifier.weight(1.2f).background(ColorB, RoundedCornerShape(18.dp)).padding(14.dp)) {
                    Text("Responde como", color = DeepInk, fontSize = 14.sp)
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(t.sign.title, Modifier.weight(1f), color = DeepInk, fontSize = if (t.sign.title.length > 9) 20.sp else 25.sp, lineHeight = 42.sp, fontFamily = Display, maxLines = 1)
                        Icono(signIcon(t.sign), DeepInk, 26)
                    }
                }
            }
            Card(Modifier.padding(top = 10.dp)) { Trait.entries.forEach { TraitBar(it, t.level(it)) } }
            Card(Modifier.padding(top = 10.dp)) {
                Fact(signIcon(t.sign), bornLine(m), t.sign.title, t.sign.text)
                t.value?.let { Fact(R.drawable.i_corazon, "Lo que mueve a ${m.name}", it.title, "Lo que más escoge cuando le toca elegir") }
                m.seenAs()?.let { (tr, high, n) ->
                    val agrees = t.high(tr) == high
                    Fact(R.drawable.i_parche, "Cómo ve el grupo a ${m.name}", "Más ${tr.name(high).lowercase()}",
                        "Apostaron así ${plural(n, "vez", "veces")}. " + if (agrees) "Y sí, por ahí va." else "Pero responde con más ${tr.name(!high).lowercase()}.")
                }
                if (m.bets > 0) Fact(R.drawable.i_premio, "Qué tanto conoce al grupo", "${m.betsRight} de ${m.bets}", "Apuestas acertadas")
            }
        }
        SectionTitle("Signo de nacimiento")
        if (!pickSign) GhostButton(m.born?.let { "Nació ${it.title}. Cambiar" } ?: "Escoger (opcional)", "signo") { pickSign = true }
        else FlowRow {
            Sign.entries.forEach { s -> Chip(s.title, m.born == s, "signo-${s.name}", icon = signIcon(s)) { game.setBorn(id, s); pickSign = false } }
            if (m.born != null) Chip("Quitar", false, "signo-quitar") { game.setBorn(id, null); pickSign = false }
        }
        if (from == Screen.GROUP) {
            Spacer(Modifier.height(10.dp))
            GhostButton("Cambiar el nombre o borrar", "editar-persona") { renaming = true }
        }
    }
    if (renaming) EditMember(game, m) { renaming = false }
}

fun bornLine(m: Member): String = when (m.born) {
    null -> "Responde al estilo"
    m.tally.sign -> "Nació ${m.tally.sign.title} y responde como"
    else -> "Nació ${m.born?.title}, pero responde como"
}

@Composable
private fun EditMember(game: Game, m: Member, close: () -> Unit) {
    var name by remember { mutableStateOf(m.name) }
    var sure by remember { mutableStateOf(false) }
    val busy = game.match?.let { x -> !x.applied && x.players.any { it.id == m.id } } == true
    AlertDialog(
        onDismissRequest = close,
        title = { Text(if (sure) "¿Borrar a ${m.name}?" else "Editar a ${m.name}") },
        text = {
            Box(Modifier.fillMaxWidth()) {
                if (sure) Text("Se pierde su perfil." + if (busy) " Está en la partida a medias: podrán terminarla, pero ya no le suma." else " Si solo no vino hoy, es mejor apagarlo.")
                else Field(name, "Nombre", "renombrar", Modifier.fillMaxWidth(), 14) { name = it }
            }
        },
        confirmButton = {
            if (sure) TextButton(onClick = { close(); game.screen = Screen.GROUP; game.removeMember(m.id) }) { Text("Borrar", color = Danger) }
            else TextButton(onClick = { if (game.renameMember(m.id, name)) close() }) { Text("Guardar") }
        },
        dismissButton = {
            if (sure) TextButton(onClick = close) { Text("Cancelar") }
            else TextButton(onClick = { sure = true }) { Text("Borrar", color = Danger) }
        },
    )
}
