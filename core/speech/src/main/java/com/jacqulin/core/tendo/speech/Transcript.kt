package com.jacqulin.core.tendo.speech

import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.booleanOrNull
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive

/** Committed phrases survive pauses. A partial event replaces only the provisional suffix. */
internal class Transcript {
    private val committed = StringBuilder()
    private var current = ""

    fun accept(json: ByteArray): String {
        if (json.size == 2 && json[0] == '['.code.toByte() && json[1] == ']'.code.toByte()) {
            return current
        }
        for (element in Json.parseToJsonElement(json.decodeToString()).jsonArray) {
            val event = element.jsonObject
            when (val type = event.getValue("type").jsonPrimitive.content) {
                "commit", "replace" -> {
                    if (type == "replace") committed.clear()
                    committed.appendWords(event, "words")
                    current = committed.toString()
                }
                "partial" -> current = buildString {
                    append(committed)
                    appendWords(event, "open")
                    appendWords(event, "tail")
                }
            }
        }
        return current
    }

    private fun StringBuilder.appendWords(event: JsonObject, key: String) {
        for (element in event.getValue(key).jsonArray) {
            val word = element.jsonObject
            val text = word.getValue("text").jsonPrimitive.content
            if (text.isEmpty()) continue
            val join = word["join"]?.jsonPrimitive?.booleanOrNull == true
            if (isNotEmpty() && !last().isWhitespace() && !join &&
                !text.first().isWhitespace() && text.first() !in ".,!?:;…"
            ) {
                append(' ')
            }
            append(text)
        }
    }
}
