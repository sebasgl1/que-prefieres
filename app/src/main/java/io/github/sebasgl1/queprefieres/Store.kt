package io.github.sebasgl1.queprefieres

import org.json.JSONArray
import org.json.JSONObject

/** Convierte grupos y partidas a JSON y de vuelta. Todo queda guardado solo en el celular. */
object Store {
    private fun JSONArray.ints() = (0 until length()).map { getInt(it) }
    private fun JSONArray.bools() = (0 until length()).map { getBoolean(it) }
    private fun JSONArray.objects() = (0 until length()).map { getJSONObject(it) }
    private fun JSONArray.arrays() = (0 until length()).map { getJSONArray(it) }
    private fun <T> fit(l: List<T>, size: Int, fill: T) = List(size) { l.getOrElse(it) { fill } }

    fun bank(json: String): List<PQuestion> = JSONArray(json).objects().map { o ->
        fun v(k: String) = o.optString(k).takeIf { it.isNotEmpty() }?.let { Value.valueOf(it.uppercase()) }
        PQuestion(o.getString("id"), Trait.valueOf(o.getString("r")), o.getString("a"), o.getString("b"), v("va"), v("vb"))
    }

    // ---------- grupos ----------

    private fun member(m: Member) = JSONObject().put("id", m.id).put("name", m.name).put("color", m.color).put("on", m.on)
        .put("born", m.born?.name ?: "").put("games", m.games)
        .put("hi", JSONArray(m.tally.hi)).put("n", JSONArray(m.tally.n)).put("last", JSONArray(m.tally.last))
        .put("vp", JSONArray(m.tally.picked)).put("vo", JSONArray(m.tally.offered))
        .put("seenHi", JSONArray(m.seenHi)).put("seenLo", JSONArray(m.seenLo)).put("right", m.betsRight).put("bets", m.bets)

    private fun member(o: JSONObject): Member {
        fun ints(k: String, size: Int) = fit(o.optJSONArray(k)?.ints() ?: emptyList(), size, 0)
        return Member(
            o.getString("id"), o.getString("name"), o.optInt("color"), o.optBoolean("on", true),
            Sign.entries.firstOrNull { it.name == o.optString("born") }, o.optInt("games"),
            Tally(ints("hi", 5), ints("n", 5), fit(o.optJSONArray("last")?.bools() ?: emptyList(), 5, true), ints("vp", 4), ints("vo", 4)),
            ints("seenHi", 5), ints("seenLo", 5), o.optInt("right"), o.optInt("bets"),
        )
    }

    fun groups(l: List<Group>): String = JSONArray().apply {
        l.forEach { g ->
            val seen = JSONObject(); g.seen.forEach { (k, v) -> seen.put(k, v) }
            val pairs = JSONObject(); g.pairs.forEach { (k, v) -> pairs.put(k, JSONArray(listOf(v.same, v.total))) }
            put(JSONObject().put("id", g.id).put("name", g.name).put("games", g.games).put("seen", seen).put("pairs", pairs)
                .put("members", JSONArray().apply { g.members.forEach { put(member(it)) } }))
        }
    }.toString()

    fun groups(json: String): List<Group> = JSONArray(json).objects().map { o ->
        val seen = o.optJSONObject("seen") ?: JSONObject()
        val pairs = o.optJSONObject("pairs") ?: JSONObject()
        Group(
            o.getString("id"), o.getString("name"), o.getJSONArray("members").objects().map { member(it) }, o.optInt("games"),
            seen.keys().asSequence().associateWith { seen.getInt(it) },
            pairs.keys().asSequence().associateWith { k -> pairs.getJSONArray(k).ints().let { Pair2(it[0], it[1]) } },
        )
    }

    // ---------- partida ----------

    fun match(m: PMatch): String = JSONObject().put("group", m.groupId).put("index", m.index).put("applied", m.applied)
        .put("players", JSONArray().apply { m.players.forEach { put(JSONObject().put("id", it.id).put("name", it.name).put("color", it.color)) } })
        .put("qs", JSONArray(m.questions.map { it.id })).put("swapped", JSONArray(m.swapped))
        .put("bets", JSONArray().apply { m.bets.forEach { put(JSONObject().put("t", it.trait.name).put("hi", it.high)) } })
        .put("picks", JSONArray().apply { m.picks.forEach { put(JSONArray(it)) } })
        .put("answers", JSONArray().apply { m.answers.forEach { put(JSONArray(it)) } })
        .toString()

    /** Falla (y el que llama la descarta) si alguna pregunta ya no existe o los datos no cuadran. */
    fun match(json: String, bank: List<PQuestion>): PMatch {
        val o = JSONObject(json)
        val byId = bank.associateBy { it.id }
        val ids = o.getJSONArray("qs")
        val m = PMatch(
            o.getString("group"), o.getJSONArray("players").objects().map { PPlayer(it.getString("id"), it.getString("name"), it.getInt("color")) },
            (0 until ids.length()).map { byId.getValue(ids.getString(it)) }, o.getJSONArray("swapped").bools(),
            o.getJSONArray("bets").objects().map { Bet(Trait.valueOf(it.getString("t")), it.getBoolean("hi")) },
            o.getJSONArray("picks").arrays().map { it.ints() }, o.getJSONArray("answers").arrays().map { it.bools() },
            o.getInt("index"), o.optBoolean("applied"),
        )
        require(m.size >= PMatch.MIN && m.questions.isNotEmpty() && m.index in m.questions.indices)
        require(m.swapped.size == m.questions.size && m.answers.size == m.questions.size && m.answers.all { it.size <= m.size })
        require(m.picks.size <= m.size && m.picks.all { p -> p.size == m.bets.size && p.all { it in m.players.indices } })
        return m
    }
}
