package com.jacqulin.core.tendo.speech

import org.junit.Assert.assertEquals
import org.junit.Test

class TranscriptTest {
    private val transcript = Transcript()

    private fun accept(events: String) = transcript.accept(events.encodeToByteArray())

    @Test
    fun replacesHypothesesAndKeepsCommittedTextAtFinish() {
        assertEquals("Купи", accept("""[{"type":"partial","open":[],"tail":[{"text":"Купи"}]}]"""))
        assertEquals(
            "Купить хлеб",
            accept("""[{"type":"partial","open":[{"text":"Купить"}],"tail":[{"text":"хлеб"}]}]"""),
        )
        accept("""[{"type":"commit","words":[{"text":"Купить"},{"text":"хлеб."}]}]""")
        accept("""[{"type":"eou"},{"type":"partial","open":[],"tail":[]}]""")
        accept("""[{"type":"commit","words":[{"text":"И"},{"text":"молоко."}]}]""")
        assertEquals("Купить хлеб. И молоко.", accept("[]"))
    }

    @Test
    fun respectsJoinAndReplacement() {
        accept("""[{"type":"commit","words":[{"text":"Today"}]}]""")
        assertEquals(
            "Today!",
            accept("""[{"type":"partial","open":[{"text":"!","join":true}],"tail":[]}]"""),
        )
        assertEquals(
            "Tomorrow.",
            accept("""[{"type":"replace","words":[{"text":"Tomorrow"},{"text":"."}]}]"""),
        )
    }

    @Test
    fun silenceDoesNotProduceText() {
        assertEquals("", accept("""[{"type":"partial","open":[],"tail":[]}]"""))
        assertEquals("", accept("[]"))
    }
}
