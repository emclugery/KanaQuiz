package fr.enssat.kanaquiz.agrosboi_eclugery.data.remote

import fr.enssat.kanaquiz.agrosboi_eclugery.data.remote.BattleProtocol.payloadAs
import kotlinx.serialization.json.int
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class BattleProtocolTest {

    @Test
    fun encodeSendQuestion_matchesSpecFieldNames() {
        val text = BattleProtocol.encode(
            "send_question", "player1", SendQuestionPayload.serializer(),
            SendQuestionPayload(WireQuestion("kanji", listOf("Eau", "Feu", "Arbre", "Montagne"), "水"), 0),
        )
        val obj = BattleProtocol.json.parseToJsonElement(text).jsonObject
        assertEquals(setOf("version", "kind", "payload", "timestamp", "user"), obj.keys)
        assertEquals(1, obj["version"]!!.jsonPrimitive.int)
        assertTrue(obj["timestamp"]!!.jsonPrimitive.content.matches(Regex("""\d{4}-\d\d-\d\dT\d\d:\d\d:\d\dZ""")))
        val payload = obj["payload"]!!.jsonObject
        assertEquals(setOf("question", "question_number"), payload.keys)
        assertEquals(setOf("kind", "answers", "enonce"), payload["question"]!!.jsonObject.keys)
    }

    @Test
    fun decodeSpecExample_endQuestion() {
        val text = """
            {"version":1,"kind":"end_question",
             "payload":{"question_number":0,"answer":"Eau","score_host":0,"score_client":1},
             "timestamp":"2026-11-30T10:30:12Z","user":"player1"}
        """
        val env = BattleProtocol.decode(text)!!
        val p = env.payloadAs(EndQuestionPayload.serializer())!!
        assertEquals(EndQuestionPayload(0, "Eau", 0, 1), p)
    }

    @Test
    fun decodeIsLenient_unknownFieldsAndNumericTimestamp() {
        val env = BattleProtocol.decode(
            """{"version":1,"kind":"ready","payload":{"extra":true},"timestamp":1764498602,"user":"p2","foo":1}"""
        )!!
        assertEquals("ready", env.kind)
        assertNull(BattleProtocol.decode("bonjour, simple message de chat"))
    }

    @Test
    fun decodeNormalizesKindVariants() {
        assertEquals("joinACK", BattleProtocol.decode("""{"version":1,"kind":"joinAck","payload":{}}""")!!.kind)
        assertEquals("start_game", BattleProtocol.decode("""{"version":1,"kind":"startGame","payload":{}}""")!!.kind)
        assertEquals("unknown_kind", BattleProtocol.decode("""{"version":1,"kind":"unknown_kind"}""")!!.kind)
    }
}
