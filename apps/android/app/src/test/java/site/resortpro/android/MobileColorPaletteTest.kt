package site.resortpro.android

import androidx.compose.ui.graphics.Color
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Test
import site.resortpro.android.ui.theme.DarkExtendedColors
import site.resortpro.android.ui.theme.LightExtendedColors

class MobileColorPaletteTest {
    @Test
    fun brandAndSurfacesFollowApprovedThemes() {
        assertEquals(Color(0xFFF7F7F2), LightExtendedColors.canvas)
        assertEquals(Color(0xFF0B1420), DarkExtendedColors.canvas)
        assertEquals(Color(0xFF183153), LightExtendedColors.brandFill)
        assertEquals(Color(0xFFA9C7F0), DarkExtendedColors.brandFill)
        assertEquals(Color(0xFFF8FAFC), LightExtendedColors.onBrandFill)
        assertEquals(Color(0xFF0B1420), DarkExtendedColors.onBrandFill)
        assertEquals(Color(0xFF10243F), DarkExtendedColors.surface)
        assertNotEquals(LightExtendedColors.success, DarkExtendedColors.success)
        assertEquals(Color(0xFF8A6A28), LightExtendedColors.goldInk)
    }
}
