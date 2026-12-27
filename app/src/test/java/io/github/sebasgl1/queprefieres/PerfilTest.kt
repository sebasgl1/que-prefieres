package io.github.sebasgl1.queprefieres

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File
import kotlin.random.Random

class PerfilTest {
    private val bank = Store.bank(File("src/main/assets/perfil.json").readText(Charsets.UTF_8))
    private fun group(vararg n: String) = Group("g", "Parche", n.mapIndexed { i, x -> Member("m$i", x, i) })
    private fun tally(vararg hi: Boolean) = Trait.entries.fold(Tally()) { t, r -> t.add(PQuestion("x", r, "a", "b"), hi[r.ordinal]) }

    /** Juega una partida completa; [say] decide qué responde cada jugador. */
    private fun play(m0: PMatch, pick: (Int, Int) -> Int = { _, _ -> 0 }, say: (Int, PQuestion) -> Boolean): PMatch {
        var m = m0
        for (p in m.players.indices) m = m.bet(m.bets.indices.map { pick(p, it) })
        while (true) {
            while (!m.complete) m = m.answer(say(m.turn!!, m.question))
            if (m.last) return m
            m = m.next()
        }
    }

    @Test fun bancoParejoYSinRepetidas() {
        Trait.entries.forEach { t -> assertEquals(9, bank.count { it.trait == t }) }
        assertEquals(45, bank.map { it.id }.toSet().size)
        assertEquals(90, bank.flatMap { listOf(it.a, it.b) }.toSet().size)
        bank.forEach { assertTrue("${it.id} muy larga", it.a.length <= 60 && it.b.length <= 60) }
        Value.entries.forEach { v -> assertTrue(bank.count { it.va == v || it.vb == v } >= 8) }
    }

    @Test fun letrasDelTipo() {
        assertEquals("ENFP", tally(true, true, true, false, false).type)
        assertEquals("ISTJ", tally(false, false, false, true, true).type)
        assertEquals(16, Types.keys.size)
        for (e in "EI") for (n in "NS") for (f in "FT") for (j in "JP") assertTrue("$e$n$f$j" in Types.keys)
    }

    @Test fun elSignoSaleDeLosRasgos() {
        assertEquals(Sign.SAGITARIO, tally(true, true, true, false, false).sign)
        assertEquals(Sign.CANCER, tally(false, false, true, true, true).sign)
    }

    @Test fun salenTodosLosSignosYNingunoDomina() {
        val rnd = Random(4)
        val c = mutableMapOf<Sign, Int>()
        repeat(20000) {
            var t = Tally()
            val lean = List(5) { rnd.nextDouble(0.15, 0.85) }
            bank.groupBy { it.trait }.forEach { (r, qs) -> qs.take(3).forEach { t = t.add(it, rnd.nextDouble() < lean[r.ordinal]) } }
            c[t.sign] = (c[t.sign] ?: 0) + 1
        }
        assertEquals(12, c.size)
        c.forEach { (s, n) -> assertTrue("$s sale ${n / 200.0} %", n in 800..2600) }
    }

    @Test fun empateSeInclinaALaUltimaRespuesta() {
        val q = PQuestion("x", Trait.E, "a", "b")
        assertTrue(Tally().add(q, false).add(q, true).high(Trait.E))
        assertFalse(Tally().add(q, true).add(q, false).high(Trait.E))
    }

    @Test fun loQueMueve() {
        val q = PQuestion("x", Trait.O, "a", "b", Value.NOVEDAD, Value.SEGURIDAD)
        assertEquals(null, Tally().value)
        assertEquals(Value.SEGURIDAD, Tally().add(q, false).add(q, false).value)
    }

    @Test fun preguntasSinRepetirPorTresPartidas() {
        var g = group("Ana", "Luis", "Caro")
        val seen = mutableSetOf<String>()
        repeat(3) { i ->
            val m = PMatch.create(g, bank, PMatch.FULL, Random(i))
            assertEquals(15, m.questions.size)
            m.questions.zipWithNext().forEach { (a, b) -> assertNotEquals(a.trait, b.trait) }
            m.questions.forEach { assertTrue(seen.add(it.id)) }
            g = play(m) { _, _ -> true }.applyTo(g)
        }
        assertEquals(45, seen.size)
        assertEquals(3, g.games)
        // En la cuarta vuelven las de la primera
        PMatch.create(g, bank, PMatch.SHORT, Random(9)).questions.forEach { assertEquals(1, g.seen[it.id]) }
    }

    @Test fun turnosYDeshacer() {
        var m = PMatch.create(group("Ana", "Luis", "Caro"), bank, PMatch.SHORT, Random(1))
        repeat(3) { m = m.bet(List(5) { 0 }) }
        assertFalse(m.betting)
        assertEquals(0, m.turn)
        m = m.answer(true)
        assertEquals(1, m.turn)
        m = m.undo()
        assertEquals(0, m.turn)
        assertFalse(m.canUndo)
        m = m.answer(false).answer(true).answer(true)
        assertEquals(null, m.turn)
        assertEquals(listOf(false, true, true), m.players.indices.map { m.said(0, it) })
        assertFalse(m.canUndo)
        m = m.next()
        assertEquals("la segunda la empieza otra persona", 1, m.turn)
        m = m.answer(true).answer(false).answer(false)
        assertEquals(listOf(false, true, false), m.players.indices.map { m.said(1, it) })
    }

    @Test fun apuestas() {
        val g = group("Ana", "Luis", "Caro")
        // Ana siempre va al lado alto, los demás al bajo. Luis apuesta por Ana en todo; los otros, por Caro
        val m = play(PMatch.create(g, bank, PMatch.FULL, Random(2)), pick = { p, _ -> if (p == 1) 0 else 2 }) { p, _ -> p == 0 }
        m.bets.forEach { b -> assertEquals(if (b.high) listOf(0) else listOf(1, 2), m.winners(b)) }
        val highs = m.bets.count { it.high }
        assertEquals(highs, m.right(1))
        assertEquals(5 - highs, m.right(0))
        val after = m.applyTo(g)
        assertEquals(5, after.members[1].bets)
        assertEquals(highs, after.members[1].betsRight)
        assertEquals("el voto por uno mismo no cuenta como opinión del grupo", 5, after.members[2].seenHi.sum() + after.members[2].seenLo.sum())
        assertEquals(1 to 2, m.twins())
        assertEquals(15, after.pairs.getValue("m1|m2").same)
        assertEquals(0, after.pairs.getValue("m0|m1").same)
    }

    @Test fun siTodosRespondenIgualNoHayGanador() {
        val g = group("Ana", "Luis", "Caro")
        val m = play(PMatch.create(g, bank, PMatch.SHORT, Random(3))) { _, _ -> true }
        assertTrue(m.valid.isEmpty())
        assertTrue(m.bestReaders().isEmpty())
        assertEquals(0, m.applyTo(g).members[0].bets)
    }

    @Test fun quienNoJuegaNoCambia() {
        val g = group("Ana", "Luis", "Caro", "Santi").let { it.copy(members = it.members.map { m -> if (m.name == "Santi") m.copy(on = false, games = 7) else m }) }
        val m = PMatch.create(g, bank, PMatch.FULL, Random(5))
        assertEquals(3, m.size)
        val after = play(m) { p, _ -> p == 1 }.applyTo(g)
        assertEquals(g.members[3], after.members[3])
        assertEquals(1, after.members[0].games)
        assertEquals(List(5) { 3 }, after.members[0].tally.n)
    }

    @Test fun guardarYCargar() {
        val g0 = group("Ana", "Luis", "Caro").let { it.copy(members = it.members.map { m -> if (m.name == "Ana") m.copy(born = Sign.VIRGO) else m }) }
        val done = play(PMatch.create(g0, bank, PMatch.FULL, Random(6)), pick = { p, b -> (p + b) % 3 }) { p, q -> (p + q.id.hashCode()) % 2 == 0 }
        val g = done.applyTo(g0)
        assertEquals(listOf(g), Store.groups(Store.groups(listOf(g))))
        assertEquals(done, Store.match(Store.match(done), bank))
        val half = PMatch.create(g, bank, PMatch.SHORT, Random(7)).bet(List(5) { 1 })
        assertEquals(half, Store.match(Store.match(half), bank))
    }

    @Test fun coloresYNombres() {
        val g = group("Ana", "Luis")
        assertEquals(2, g.freeColor())
        assertTrue(g.hasName(" ana "))
        assertFalse(g.hasName("ana", except = "m0"))
        assertEquals("Ana, Luis e Inés", joinNames(listOf("Ana", "Luis", "Inés")))
        assertEquals(listOf("An", "Ad", "L"), badgeLabels(listOf("Ana", "Andrés", "Luis")))
    }
}
