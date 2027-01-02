package com.hdplayer.core.ai

import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class AiTest {
    private fun openAi(transport: HttpTransport) =
        AiClient(AiConfig(AiProvider.OPENAI, "sk-secret", "m"), transport)

    @Test
    fun translateSplitsBatchWhenLineCountIsWrong() = runBlocking {
        var calls = 0
        val client = openAi {
            calls++
            // First reply merges the two lines; the retries translate one line each.
            val content = if (calls == 1) "[\\\"ab\\\"]" else "[\\\"x$calls\\\"]"
            HttpResponse(200, """{"choices":[{"message":{"content":"$content"}}]}""")
        }
        assertEquals(listOf("x2", "x3"), AiFeatures.translate(client, listOf("a", "b"), "Hindi"))
    }

    @Test
    fun errorsNeverContainTheKey() = runBlocking {
        val client = openAi { HttpResponse(401, """{"error":{"message":"bad key sk-secret"}}""") }
        val error = runCatching { client.listModels() }.exceptionOrNull()
        assertTrue(error is AiException)
        assertTrue(!error!!.message!!.contains("sk-secret"))
    }

    @Test
    fun cleartextAddressIsRefused() = runBlocking {
        val client = AiClient(AiConfig(AiProvider.CUSTOM, "k", "m", "http://example.com/v1")) { error("must not be called") }
        assertTrue(runCatching { client.listModels() }.exceptionOrNull() is AiException)
    }

    @Test
    fun safeNameKeepsExtensionAndDropsPathCharacters() {
        assertEquals("My Movie 2024.mkv", AiFeatures.safeName("\"My/Movie: 2024.mkv\"", ".mkv"))
        assertEquals(null, AiFeatures.safeName("..", ".mp4"))
    }

    @Test
    fun geminiTimesWrittenAsClockTextAreRead() = runBlocking {
        val client = AiClient(AiConfig(AiProvider.GEMINI, "k", "m")) {
            HttpResponse(200, """{"candidates":[{"content":{"parts":[{"text":"[{\"start\":\"00:05\",\"end\":\"00:07,500\",\"text\":\"hi\"}]"}]}}]}""")
        }
        assertEquals(listOf(TimedText(5_000, 7_500, "hi")), client.transcribe(ByteArray(0), 60_000))
    }

    @Test
    fun srtTimesAreFormatted() {
        assertEquals("1\n01:01:01,005 --> 01:01:02,000\nhi\n\n", SrtWriter.write(listOf(TimedText(3_661_005, 3_662_000, "hi"))))
    }
}
