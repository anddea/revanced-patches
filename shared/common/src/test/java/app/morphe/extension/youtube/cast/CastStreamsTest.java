package app.morphe.extension.youtube.cast;

import app.morphe.extension.shared.innertube.PlayerResponseOuterClass.*;
import java.lang.reflect.Constructor;
import java.util.*;
import javax.xml.parsers.DocumentBuilderFactory;
import java.io.ByteArrayInputStream;
import java.nio.charset.StandardCharsets;
import org.junit.Test;
import static org.junit.Assert.*;

public class CastStreamsTest {
    private static CastStreams.Stream stream(int id,String mime,int width,int height) throws Exception {
        Constructor<CastStreams.Stream> c=CastStreams.Stream.class.getDeclaredConstructor(Format.class);c.setAccessible(true);
        return c.newInstance(Format.newBuilder().setItag(id).setMimeType(mime).setUrl("https://example.invalid/"+id)
            .setWidth(width).setHeight(height).setBitrate(1000000).setContentLength(10000)
            .setInitRange(ByteRange.newBuilder().setStart(0).setEnd(99))
            .setIndexRange(ByteRange.newBuilder().setStart(100).setEnd(199)).build());
    }
    private static CastStreams streams() throws Exception {
        Constructor<CastStreams> c=CastStreams.class.getDeclaredConstructor(String.class,String.class,double.class,String.class,List.class,List.class);c.setAccessible(true);
        return c.newInstance("id","Title",60.5,"agent",List.of(
            stream(401,"video/mp4; codecs=\"av01.0.12M.08\"",7680,4320),
            stream(337,"video/webm; codecs=\"vp09.02.51.10\"",3840,2160),
            stream(271,"video/webm; codecs=\"vp09.00.51.08\"",2560,1440),
            stream(248,"video/webm; codecs=\"vp09.00.40.08\"",1920,1080),
            stream(137,"video/mp4; codecs=\"avc1.640028\"",1920,1080),
            stream(140,"audio/mp4; codecs=\"mp4a.40.2\"",0,0)),List.of());
    }
    private static Set<String> representations(String mpd) throws Exception {
        var doc=DocumentBuilderFactory.newInstance().newDocumentBuilder().parse(new ByteArrayInputStream(mpd.getBytes(StandardCharsets.UTF_8)));
        var nodes=doc.getElementsByTagName("Representation");Set<String> ids=new HashSet<>();
        for(int i=0;i<nodes.getLength();i++)ids.add(nodes.item(i).getAttributes().getNamedItem("id").getNodeValue());
        return ids;
    }
    @Test public void highestAllowedSdrCodecFamilyIsUsedWithoutMixing() throws Exception {
        CastStreams streams=streams();
        assertEquals(Set.of("271","248","140"),representations(streams.dashManifest(2160,CastCodecs.VP9)));
        assertEquals(Set.of("137","140"),representations(streams.dashManifest(1080,CastCodecs.VP9)));
        assertEquals(Set.of("137","140"),representations(streams.dashManifest(4320,CastCodecs.H264)));
        assertEquals(Set.of("401","140"),representations(streams.dashManifest(4320,CastCodecs.AV1)));
    }
    @Test public void singleFileFallbackUsesH264AndAacWithReceiverLimit() throws Exception {
        CastStreams streams=streams();assertEquals(137,streams.progressiveVideo(4320).itag);assertEquals(140,streams.progressiveAudio().itag);
        assertNull(streams.progressiveVideo(720));
        String mpd=streams.dashManifest(1080,CastCodecs.H264);
        assertTrue(mpd.contains("indexRange=\"100-199\""));assertTrue(mpd.contains("range=\"0-99\""));assertTrue(mpd.contains("PT60.500S"));
    }
}
