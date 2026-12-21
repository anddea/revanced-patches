package app.morphe.extension.shared.settings

import org.junit.Assert.assertEquals
import org.junit.Test
import java.util.Calendar

class RvxWinterStyleTest {
    @Test
    fun aboutLogoKeepsTheSelectedIcon() {
        for (dark in listOf(false, true)) {
            for (choice in listOf("original", "custom", "youtube_music", "rvx_system", "rvx_black", "rvx_white", "rvx_newyear_white", "rvx_newyear_black")) {
                assertEquals(choice, RvxWinterStyle.logoChoice(choice, dark))
            }
        }
        assertEquals("rvx_newyear_black", RvxWinterStyle.logoChoice("rvx_newyear_system", true))
        assertEquals("rvx_newyear_white", RvxWinterStyle.logoChoice("rvx_newyear_system", false))
    }

    @Test
    fun winterEffectsRequireBothTheToggleAndTheSeason() {
        for (month in Calendar.JANUARY..Calendar.DECEMBER) {
            assertEquals(false, RvxWinterStyle.winterEnabled(month, false))
            assertEquals(month in listOf(Calendar.DECEMBER, Calendar.JANUARY),
                RvxWinterStyle.winterEnabled(month, true))
        }
    }
}
