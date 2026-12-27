package io.github.sebasgl1.queprefieres

import kotlin.math.abs
import kotlin.math.sqrt
import kotlin.random.Random

// Lógica de "Perfiles del parche", sin nada de Android, para poder probarla en cada compilación.

/**
 * Los cinco rasgos (Big Five) en palabras del juego. [hi] es el lado de la opción "a" de cada pregunta y [lo]
 * el de la "b". Los nombres son sustantivos para que sirvan igual para hombres y mujeres.
 */
enum class Trait(val hi: String, val lo: String, val hiHelp: String, val loHelp: String) {
    E("Fiesta", "Bajo perfil", "Se lanza y le habla a todo el mundo", "Prefiere poquitos y buenos"),
    O("Aventura", "A la segura", "Se le mide a lo desconocido", "Se queda con lo que ya funciona"),
    A("Corazón", "Cabeza", "Decide pensando en los demás", "Decide con argumentos"),
    C("Plan", "Improvisación", "Tiene todo organizado", "Resuelve sobre la marcha"),
    N("Intensidad", "Relajo", "Siente todo al doble", "Deja que las cosas pasen");

    fun name(high: Boolean) = if (high) hi else lo
    fun help(high: Boolean) = if (high) hiHelp else loHelp
}

/** Los cuatro grupos de valores de Schwartz, en sencillo: "Lo que te mueve". */
enum class Value(val title: String) {
    NOVEDAD("La novedad"), SEGURIDAD("La tranquilidad"), LOGRO("Lograr cosas"), GENTE("Tu gente")
}

/** Pregunta de perfil: [a] suma al lado alto del rasgo y [b] al bajo. */
data class PQuestion(val id: String, val trait: Trait, val a: String, val b: String, val va: Value? = null, val vb: Value? = null)

/** Lo acumulado por una persona en todas sus partidas. Las listas van en el orden de [Trait] y de [Value]. */
data class Tally(
    val hi: List<Int> = List(5) { 0 },
    val n: List<Int> = List(5) { 0 },
    /** Última respuesta en cada rasgo: desempata cuando va mitad y mitad. */
    val last: List<Boolean> = List(5) { true },
    val picked: List<Int> = List(4) { 0 },
    val offered: List<Int> = List(4) { 0 },
) {
    fun add(q: PQuestion, high: Boolean): Tally {
        val t = q.trait.ordinal
        val chosen = if (high) q.va else q.vb
        return copy(
            hi = hi.mapIndexed { i, v -> if (i == t && high) v + 1 else v },
            n = n.mapIndexed { i, v -> if (i == t) v + 1 else v },
            last = last.mapIndexed { i, v -> if (i == t) high else v },
            picked = picked.mapIndexed { i, v -> if (chosen?.ordinal == i) v + 1 else v },
            offered = offered.mapIndexed { i, v -> if (q.va?.ordinal == i || q.vb?.ordinal == i) v + 1 else v },
        )
    }

    val empty get() = n.all { it == 0 }

    /** De -1 (todo al lado bajo) a 1 (todo al alto). Un empate se inclina apenas hacia la última respuesta. */
    fun level(t: Trait): Double {
        val i = t.ordinal
        if (n[i] == 0) return 0.0
        val v = 2.0 * hi[i] / n[i] - 1
        return if (abs(v) < 1e-9) (if (last[i]) 0.01 else -0.01) else v
    }

    fun high(t: Trait) = level(t) > 0
    val vector get() = Trait.entries.map { level(it) }

    /** Las cuatro letras: E/I, N/S, F/T, J/P. La intensidad no tiene letra en ese sistema. */
    val type: String get() = (if (high(Trait.E)) "E" else "I") + (if (high(Trait.O)) "N" else "S") +
        (if (high(Trait.A)) "F" else "T") + (if (high(Trait.C)) "J" else "P")

    val sign: Sign get() = Sign.closest(vector)

    /** Lo que más escoge de lo que le han ofrecido; null si todavía no hay datos. */
    val value: Value? get() = Value.entries.filter { offered[it.ordinal] > 0 }
        .maxByOrNull { (picked[it.ordinal] + 0.5) / (offered[it.ordinal] + 1) }
}

/** Los signos por su fama, no por la fecha: cada uno es una combinación de los cinco rasgos (E, O, A, C, N). */
enum class Sign(val title: String, val text: String, private val v: List<Double>) {
    ARIES("Aries", "Arranca primero y averigua después.", listOf(1.0, .5, -.7, -.6, .3)),
    TAURO("Tauro", "De su cama, su comida y sus costumbres no se mueve.", listOf(-.5, -1.0, .4, .4, -.7)),
    GEMINIS("Géminis", "Empezó tres conversaciones y las lleva todas al tiempo.", listOf(.8, .7, -.3, -.7, .6)),
    CANCER("Cáncer", "Cuida a todo el mundo y guarda el pantallazo.", listOf(-.5, -.7, 1.0, .2, .8)),
    LEO("Leo", "No entra a un lugar: hace su aparición.", listOf(1.0, .2, .4, .4, -.3)),
    VIRGO("Virgo", "Ya vio el error, lo corrigió y te mandó la lista.", listOf(-.5, -.3, -.3, 1.0, .7)),
    LIBRA("Libra", "Quiere que todos queden contentos. Lleva una hora escogiendo dónde comer.", listOf(.7, -.4, 1.0, -.3, -.4)),
    ESCORPIO("Escorpio", "Dice que no pasa nada. Pasa todo, y tiene pruebas.", listOf(-.7, .3, -.6, .1, 1.0)),
    SAGITARIO("Sagitario", "Ya va por el pasaporte y todavía no le han dicho para dónde.", listOf(.8, 1.0, .1, -.8, -.7)),
    CAPRICORNIO("Capricornio", "Descansa el domingo, pero adelantando lo del lunes.", listOf(-.3, -.5, -.8, 1.0, -.6)),
    ACUARIO("Acuario", "Tiene una teoría sobre eso, y no es la que esperabas.", listOf(-.4, 1.0, -.8, .0, -.5)),
    PISCIS("Piscis", "Estaba en la reunión, pero en otra dimensión.", listOf(-.7, .9, .8, -.8, .5));

    private fun likeness(o: List<Double>): Double {
        val norm = sqrt(v.sumOf { it * it }) * sqrt(o.sumOf { it * it })
        return if (norm == 0.0) 0.0 else v.indices.sumOf { v[it] * o[it] } / norm
    }

    companion object {
        /** El signo cuya combinación se parece más a [o]. */
        fun closest(o: List<Double>): Sign = entries.maxBy { it.likeness(o) }
    }
}

/** Título y descripción de cada tipo de cuatro letras. Textos propios del juego. */
object Types {
    private val all = mapOf(
        "INTJ" to ("Cerebro del plan maestro" to "Ya pensó en lo que puede salir mal y tiene plan C. No lo va a decir hasta que pase."),
        "INTP" to ("Enciclopedia sin índice" to "Se hace preguntas a las 3 de la mañana y se le olvida contestar los mensajes."),
        "ENTJ" to ("Gerencia general del parche" to "Convierte un asado en un proyecto con metas. Y lo peor es que sale bien."),
        "ENTP" to ("Abogacía del diablo" to "Discute por deporte. Si ya ganó, cambia de lado para poder seguir."),
        "INFJ" to ("Consejería de medianoche" to "Habla poco y entiende todo. Sabe tu secreto y sabe que sabes que sabe."),
        "INFP" to ("Novela por dentro" to "Por fuera, normal. Por dentro va en la tercera temporada y ya lloró dos veces."),
        "ENFJ" to ("Central de abrazos" to "Nota quién está callado, reparte la comida y de paso te organiza la vida."),
        "ENFP" to ("Chispa de paseo improvisado" to "Dijo \"¿y si nos vamos?\" y ya está comprando el tiquete."),
        "ISTJ" to ("Reloj suizo con tinto" to "Llegó diez minutos antes y ya leyó las instrucciones."),
        "ISFJ" to ("Botiquín del parche" to "Carga curitas, cargador, sombrilla y paciencia para todos."),
        "ESTJ" to ("Tesorería del asado" to "Lleva la cuenta de quién no ha pagado. Y sí, ahí está tu nombre."),
        "ESFJ" to ("Comité de bienvenida" to "De su casa nadie sale sin comer, ni sin que le pregunten por la mamá."),
        "ISTP" to ("Manos que todo lo arreglan" to "No dice nada, abre la caja de herramientas y a los diez minutos ya funciona."),
        "ISFP" to ("Buen gusto en silencio" to "No da discursos: pone la canción perfecta y se hace al lado de la ventana."),
        "ESTP" to ("Acelerador sin freno" to "Primero salta y después pregunta qué tan hondo era."),
        "ESFP" to ("Alma de la fiesta" to "Ya saludó a todos, prendió el parlante y todavía no son las ocho."),
    )
    val keys get() = all.keys
    fun title(t: String) = all.getValue(t).first
    fun text(t: String) = all.getValue(t).second
}

/** Alguien de un grupo. [on] = juega hoy; si está apagado, su perfil se queda quieto. */
data class Member(
    val id: String,
    val name: String,
    val color: Int = 0,
    val on: Boolean = true,
    /** Signo de nacimiento, si lo quiso poner. */
    val born: Sign? = null,
    val games: Int = 0,
    val tally: Tally = Tally(),
    /** Veces que el grupo apostó por esta persona para el lado alto y el bajo de cada rasgo. */
    val seenHi: List<Int> = List(5) { 0 },
    val seenLo: List<Int> = List(5) { 0 },
    val betsRight: Int = 0,
    val bets: Int = 0,
) {
    /** Con menos de tres partidas el perfil todavía cambia mucho. */
    val provisional get() = games < SOLID

    /** Cómo lo ve el grupo: el lado por el que más han apostado, y cuántas veces. Null si no hay apuestas. */
    fun seenAs(): Triple<Trait, Boolean, Int>? = Trait.entries.flatMap { t ->
        listOf(Triple(t, true, seenHi[t.ordinal]), Triple(t, false, seenLo[t.ordinal]))
    }.filter { it.third > 0 }.maxByOrNull { it.third }

    companion object { const val SOLID = 3 }
}

data class Pair2(val same: Int, val total: Int) { val pct get() = if (total == 0) 0 else Math.round(same * 100f / total) }

data class Group(
    val id: String,
    val name: String,
    val members: List<Member> = emptyList(),
    val games: Int = 0,
    /** En qué partida del grupo salió por última vez cada pregunta. */
    val seen: Map<String, Int> = emptyMap(),
    /** Coincidencias de cada pareja en todas las partidas; la llave es "idA|idB" en orden. */
    val pairs: Map<String, Pair2> = emptyMap(),
) {
    val active get() = members.filter { it.on }
    fun hasName(n: String, except: String? = null) = members.any { it.id != except && it.name.equals(n.trim(), ignoreCase = true) }
    fun freeColor(): Int = (0 until MAX).firstOrNull { c -> members.none { it.color == c } } ?: 0

    companion object {
        const val MAX = 12
        fun key(a: String, b: String) = if (a < b) "$a|$b" else "$b|$a"
    }
}

/** Apuesta: ¿quién va a sacar más [Trait.name]? */
data class Bet(val trait: Trait, val high: Boolean) { val title get() = trait.name(high) }

data class PPlayer(val id: String, val name: String, val color: Int)

/** Una partida de perfiles. Cada cambio devuelve una copia. */
data class PMatch(
    val groupId: String,
    val players: List<PPlayer>,
    val questions: List<PQuestion>,
    /** Si la opción "a" se muestra abajo, para que no se note cuál lado es cuál. */
    val swapped: List<Boolean>,
    val bets: List<Bet>,
    /** Por jugador, a quién escogió en cada apuesta. */
    val picks: List<List<Int>> = emptyList(),
    /** Respuestas de las preguntas ya vistas, en orden de turno; true = opción "a". */
    val answers: List<List<Boolean>> = List(questions.size) { emptyList() },
    /** La pregunta que está en pantalla. */
    val index: Int = 0,
    /** Ya se sumó a los perfiles del grupo. */
    val applied: Boolean = false,
) {
    val size get() = players.size
    val betting get() = picks.size < size
    val question get() = questions[index.coerceIn(questions.indices)]
    val current get() = answers[index.coerceIn(questions.indices)]
    val complete get() = current.size == size
    val over get() = answers.all { it.size == size }
    val last get() = index == questions.size - 1

    /** Cada pregunta la empieza una persona distinta. */
    fun playerAt(q: Int, turn: Int) = (q + turn) % size
    /** A quién le toca responder; null si ya respondieron todos. */
    val turn: Int? get() = if (complete) null else playerAt(index, current.size)

    fun bet(p: List<Int>) = if (betting && p.size == bets.size && p.all { it in players.indices }) copy(picks = picks + listOf(p)) else this

    fun answer(high: Boolean) = if (complete) this else
        copy(answers = answers.mapIndexed { i, a -> if (i == index) a + high else a })

    val canUndo get() = !complete && current.isNotEmpty()
    fun undo() = if (!canUndo) this else copy(answers = answers.mapIndexed { i, a -> if (i == index) a.dropLast(1) else a })

    fun next() = if (complete && !last) copy(index = index + 1) else this

    /** Lo que respondió el jugador [p] en la pregunta [q]. */
    fun said(q: Int, p: Int): Boolean = answers[q][Math.floorMod(p - q, size)]

    /**
     * Qué tanto sacó [p] de un lado de un rasgo en esta partida. Cuentan las respuestas y, para desempatar,
     * qué tan raras fueron: pesa más responder así cuando casi nadie más lo hizo.
     */
    fun score(p: Int, b: Bet): Double = questions.indices.filter { questions[it].trait == b.trait && said(it, p) == b.high }
        .sumOf { q -> 1.0 + 0.01 * players.indices.count { said(q, it) != b.high } / size }

    /** Quiénes sacaron más de eso. Vacío si todos quedaron iguales. */
    fun winners(b: Bet): List<Int> {
        val s = players.indices.map { score(it, b) }
        if (s.max() - s.min() < 1e-9) return emptyList()
        return players.indices.filter { s.max() - s[it] < 1e-9 }
    }

    /** Las apuestas que se pueden calificar (en las otras quedaron todos iguales). */
    val valid get() = bets.indices.filter { winners(bets[it]).isNotEmpty() }
    fun right(p: Int) = valid.count { picks[p][it] in winners(bets[it]) }

    /** Los que más acertaron apostando; vacío si nadie acertó ninguna. */
    fun bestReaders(): List<Int> {
        val r = players.indices.map { right(it) }
        return if (r.max() == 0) emptyList() else players.indices.filter { r[it] == r.max() }
    }

    fun same(a: Int, b: Int) = questions.indices.count { said(it, a) == said(it, b) }
    private fun couples() = players.indices.flatMap { a -> (a + 1 until size).map { a to it } }
    /** La pareja que más coincidió y la que menos. */
    fun twins() = couples().maxBy { same(it.first, it.second) }
    fun opposites() = couples().minBy { same(it.first, it.second) }

    /** Suma la partida a los perfiles del grupo. Quien ya no esté en el grupo se ignora. */
    fun applyTo(g: Group): Group {
        if (!over || betting) return g
        val scored = valid
        val members = g.members.map { m ->
            val p = players.indexOfFirst { it.id == m.id }
            if (p < 0) return@map m
            var t = m.tally
            questions.forEachIndexed { q, x -> t = t.add(x, said(q, p)) }
            fun votes(high: Boolean, old: List<Int>) = old.mapIndexed { i, v ->
                v + bets.indices.filter { bets[it].trait.ordinal == i && bets[it].high == high }
                    .sumOf { b -> picks.indices.count { it != p && picks[it][b] == p } }
            }
            m.copy(tally = t, games = m.games + 1, seenHi = votes(true, m.seenHi), seenLo = votes(false, m.seenLo),
                betsRight = m.betsRight + right(p), bets = m.bets + scored.size)
        }
        val pairs = g.pairs.toMutableMap()
        couples().forEach { (a, b) ->
            val k = Group.key(players[a].id, players[b].id)
            val old = pairs[k] ?: Pair2(0, 0)
            pairs[k] = Pair2(old.same + same(a, b), old.total + questions.size)
        }
        return g.copy(members = members, games = g.games + 1, pairs = pairs, seen = g.seen + questions.associate { it.id to g.games + 1 })
    }

    companion object {
        const val MIN = 3
        /** Preguntas por rasgo: partida corta (10) y normal (15). */
        const val SHORT = 2
        const val FULL = 3

        fun create(g: Group, bank: List<PQuestion>, perTrait: Int, rnd: Random = Random.Default): PMatch {
            val qs = pick(bank, g.seen, perTrait, rnd)
            return PMatch(
                g.id, g.active.map { PPlayer(it.id, it.name, it.color) }, qs, qs.map { rnd.nextBoolean() },
                Trait.entries.shuffled(rnd).map { Bet(it, rnd.nextBoolean()) },
            )
        }

        /** Primero las que el grupo no ha visto y luego las más viejas; nunca dos seguidas del mismo rasgo. */
        fun pick(bank: List<PQuestion>, seen: Map<String, Int>, perTrait: Int, rnd: Random = Random.Default): List<PQuestion> {
            val by = Trait.entries.associateWith { t -> bank.filter { it.trait == t }.shuffled(rnd).sortedBy { seen[it.id] ?: 0 }.take(perTrait) }
            val out = mutableListOf<PQuestion>()
            for (r in 0 until perTrait) {
                var order = Trait.entries.shuffled(rnd)
                if (order.first() == out.lastOrNull()?.trait) order = order.drop(1) + order.first()
                order.forEach { t -> by.getValue(t).getOrNull(r)?.let { out += it } }
            }
            return out
        }
    }
}

/** Quién conoce mejor al grupo, sumando todas las partidas (mínimo 5 apuestas). */
fun Group.readers(): List<Member> = members.filter { it.bets >= 5 }.sortedByDescending { it.betsRight.toDouble() / it.bets }

/** "Ana", "Ana y Luis", "Ana, Luis e Inés". */
fun joinNames(n: List<String>): String {
    if (n.size < 2) return n.firstOrNull() ?: ""
    val y = if (Regex("^(i|í|hi|hí)(?![aeo])", RegexOption.IGNORE_CASE).containsMatchIn(n.last())) "e" else "y"
    return n.dropLast(1).joinToString(", ") + " $y " + n.last()
}

/** Inicial de cada jugador, o dos letras si varios la comparten (Ana y Andrés quedan "An" y "Ad"). */
fun badgeLabels(names: List<String>): List<String> {
    val first = names.map { it.trim().take(1).uppercase() }
    val used = mutableSetOf<String>()
    return names.mapIndexed { i, n ->
        val label = if (first.count { it == first[i] } == 1) first[i]
        else n.trim().drop(1).filter { it.isLetterOrDigit() }.map { first[i] + it.lowercase() }.firstOrNull { it !in used } ?: "${first[i]}${i + 1}"
        used += label
        label
    }
}
