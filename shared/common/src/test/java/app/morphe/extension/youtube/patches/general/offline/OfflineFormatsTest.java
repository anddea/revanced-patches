package app.morphe.extension.youtube.patches.general.offline;

import static org.junit.Assert.*;

import java.util.List;
import java.util.Set;

import org.junit.Test;

import app.morphe.extension.youtube.patches.general.offline.OfflineFormats.Candidate;

public class OfflineFormatsTest {
    private final Candidate hd = new Candidate(null, null, 720);
    private final Candidate fullHd = new Candidate(null, null, 1080);

    @Test
    public void higherQualityWinsRegardlessOfClientOrder() {
        assertSame(fullHd, OfflineFormats.choose(2, Set.of(), 4320, List.of(hd, fullHd)::get));
        assertSame(fullHd, OfflineFormats.choose(2, Set.of(), 4320, List.of(fullHd, hd)::get));
        assertSame(hd, OfflineFormats.choose(2, Set.of(), 4320, i -> i == 0 ? hd : new Candidate(null, null, 720)));
    }

    @Test
    public void configuredLimitAvoidsExtraRequests() {
        assertSame(hd, OfflineFormats.choose(2, Set.of(), 720, i -> {
            assertEquals(0, i);
            return hd;
        }));
    }

    @Test
    public void fallbackCanReturnToAnEarlierClientAndRejectsMismatchedStreams() {
        assertSame(hd, OfflineFormats.choose(2, Set.of(1), 4320, List.of(hd, fullHd)::get));
        assertNull(OfflineFormats.choose(2, Set.of(), 1, i -> i == 0 ? null : new Candidate(null, null, -1)));
    }
}
