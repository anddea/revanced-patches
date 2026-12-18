package app.morphe.extension.youtube.cast;
import org.junit.Test;
import static org.junit.Assert.*;

public class CastStreamServerTest {
    @Test public void receiverRangesSupportSeekAndEndIndexes() {
        assertArrayEquals(new long[]{12,34},CastStreamServer.parseRange("bytes=12-34",100));
        assertArrayEquals(new long[]{12,99},CastStreamServer.parseRange("bytes=12-",100));
        assertArrayEquals(new long[]{90,99},CastStreamServer.parseRange("bytes=-10",100));
        assertArrayEquals(new long[]{0,99},CastStreamServer.parseRange("bytes=-1000",100));
        assertArrayEquals(new long[]{90,99},CastStreamServer.parseRange("bytes=90-1000",100));
        assertArrayEquals(new long[]{1,2},CastStreamServer.parseRange("bytes=1-2,5-6",100));
    }
    @Test public void absentAndUnsatisfiableRangesUseWholeResponse() {
        assertNull(CastStreamServer.parseRange(null,100));
        assertNull(CastStreamServer.parseRange("items=1-2",100));
        assertNull(CastStreamServer.parseRange("bytes=100-",100));
        assertNull(CastStreamServer.parseRange("bytes=20-10",100));
        assertNull(CastStreamServer.parseRange("bytes=0-",0));
    }
}
