package app.morphe.extension.youtube.patches.player;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNull;

import org.junit.Test;

public class NativeMinimalTitleTest {
    private final NativeMinimalTitle.Display display = new NativeMinimalTitle.Display();
    private final NativeMinimalTitle first = new NativeMinimalTitle("a", "First");
    private final NativeMinimalTitle second = new NativeMinimalTitle("b", "Second");

    @Test
    public void repairsClearedTextAndPreservesRestoredTitles() {
        assertEquals("First", display.update("a", first, ""));
        assertNull(display.update("a", first, "Restored"));
        assertEquals("First", display.update("a", first, ""));
    }

    @Test
    public void clearsOnSwitchUntilMatchingMetadataArrives() {
        display.update("a", first, "");
        assertEquals("", display.update("b", first, "Restored"));
        assertNull(display.update("b", first, ""));
        assertEquals("", display.update("b", new NativeMinimalTitle("b", null), "First"));
        assertEquals("Second", display.update("b", second, ""));
    }

    @Test
    public void rejectsLateWritesAndDoesNotUsePrefetchedTitles() {
        display.update("a", first, "");
        assertNull(display.update("a", second, ""));
        assertEquals("Second", display.update("b", second, "First"));
        assertEquals("Second", display.update("b", second, "First"));
        assertNull(display.update("b", first, "Second"));
    }

    @Test
    public void identicalTitlesAreBoundToTheNewIdOnlyOnce() {
        display.update("a", first, "");
        NativeMinimalTitle same = new NativeMinimalTitle("b", "First");
        assertEquals("First", display.update("b", same, "First"));
        assertNull(display.update("b", same, "First"));
    }
}
