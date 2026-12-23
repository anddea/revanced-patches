package app.morphe.patches.shared.layout.theme

import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Test

class ThemeColorsTest {
    @Test
    fun resolvesAliasesBeforePaletteReplacement() {
        val colors = mapOf("background" to "@color/yt_black3", "yt_black3" to "#80123456")
        assertEquals("#80123456", resolveColorAliases(" @color/background ", colors::getValue))
        assertEquals("@android:color/white", resolveColorAliases("@color/text") { "@android:color/white" })
        assertEquals("#abcdef", resolveColorAliases("#abcdef") { error("Unexpected lookup") })
    }

    @Test
    fun rejectsCyclicAliases() {
        val colors = mapOf("a" to "@color/b", "b" to "@color/a")
        assertThrows(IllegalArgumentException::class.java) {
            resolveColorAliases("@color/a", colors::getValue)
        }
    }
}
