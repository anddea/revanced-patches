package app.morphe.extension.shared.settings

import org.junit.Assert.assertEquals
import org.junit.Test

class RvxWinterStyleTest {
    @Test
    fun winterLogoFollowsTheSettingsPageEvenWithoutALauncherOverride() {
        for (choice in listOf(null, "rvx_system", "rvx_newyear_system")) {
            assertEquals("rvx_newyear_white", RvxWinterStyle.logoChoice(choice, winter = true, dark = false))
            assertEquals("rvx_newyear_black", RvxWinterStyle.logoChoice(choice, winter = true, dark = true))
        }
    }

    @Test
    fun fixedColorsAndOtherBrandingSurviveThemeChanges() {
        for (dark in listOf(false, true)) {
            for (color in listOf("black", "white")) {
                val seasonal = "rvx_newyear_$color"
                assertEquals(seasonal, RvxWinterStyle.logoChoice("rvx_$color", true, dark))
                assertEquals(seasonal, RvxWinterStyle.logoChoice(seasonal, true, dark))
            }
            assertEquals("custom", RvxWinterStyle.logoChoice("custom", true, dark))
        }
    }

    @Test
    fun outsideWinterOnlyAnExplicitNewYearSelectionUsesSeasonalArt() {
        for (choice in listOf(null, "rvx_system", "rvx_white", "rvx_black", "rvx_newyear_white")) {
            assertEquals(choice, RvxWinterStyle.logoChoice(choice, winter = false, dark = true))
        }
        assertEquals("rvx_newyear_black", RvxWinterStyle.logoChoice("rvx_newyear_system", false, true))
    }
}
