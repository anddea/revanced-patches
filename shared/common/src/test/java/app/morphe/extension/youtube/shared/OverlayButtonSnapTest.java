package app.morphe.extension.youtube.shared;

import static org.junit.Assert.assertEquals;

import org.junit.Test;

public class OverlayButtonSnapTest {
    private int snap(int scroll, int range, int... offsets) {
        return OverlayButtonSnap.INSTANCE.nearestOffset(scroll, range, offsets);
    }

    @Test
    public void keepsTheMajorityVisiblePartOfTheEdgeButton() {
        assertEquals(0, snap(23, 144, 0, 48, 96, 144, 192, 240));
        assertEquals(48, snap(25, 144, 0, 48, 96, 144, 192, 240));
        assertEquals(48, snap(71, 144, 0, 48, 96, 144, 192, 240));
        assertEquals(96, snap(73, 144, 0, 48, 96, 144, 192, 240));
    }

    @Test
    public void supportsWiderButtonsAndLargeFlingOffsets() {
        assertEquals(112, snap(130, 168, 0, 56, 112, 168, 224));
        assertEquals(168, snap(160, 168, 0, 56, 112, 168, 224));
    }

    @Test
    public void usesActualBoundariesAfterButtonsAreHiddenOrResized() {
        assertEquals(48, snap(65, 160, 0, 48, 128, 176));
        assertEquals(128, snap(115, 160, 0, 48, 128, 176));
        assertEquals(160, snap(155, 160, 0, 48, 128, 176));
    }

    @Test
    public void clampsOverscrollAndLayoutChangesToTheNewRange() {
        assertEquals(0, snap(-20, 96, 0, 48, 96));
        assertEquals(96, snap(220, 96, 0, 48, 96));
        assertEquals(0, snap(48, 0, 0, 48));
        assertEquals(0, snap(48, -1));
    }

    @Test
    public void alreadyAlignedPositionsAndExactTiesAreStable() {
        assertEquals(48, snap(48, 144, 0, 48, 96, 144));
        assertEquals(48, snap(72, 144, 0, 48, 96, 144));
        assertEquals(48, snap(72, 144, 144, 96, 48, 0));
    }
}
