package com.udyne.browser

import java.io.File
import org.junit.Assert.assertTrue
import org.junit.Test

/** Gradle menjalankan tes dari folder app/. */
class StringsTest {
    private val entry = Regex("""<string name="(\w+)">(.*?)</string>""")

    private fun read(folder: String): Map<String, String> {
        val text = File("src/main/res/$folder/strings.xml").readText()
        return entry.findAll(text).associate { it.groupValues[1] to it.groupValues[2] }
    }

    private fun arguments(value: String) =
        Regex("""%\d+\$[sd]""").findAll(value).map { it.value }.sorted().toList()

    @Test
    fun everyKeyIsTranslated() = assertTrue(read("values").keys == read("values-en").keys)

    @Test
    fun formatArgumentsMatch() {
        val english = read("values-en")
        read("values").forEach { (key, value) ->
            assertTrue(arguments(value) == arguments(english[key].orEmpty()))
        }
    }
}
