package app.morphe.extension.music.patches.casting;

import android.media.AudioFormat;
import java.nio.*;
import org.junit.Test;
import static org.junit.Assert.*;

public class PcmConverterTest {
    @Test public void stereo48kIsBitExactAndConsumesOnlyRemainingBytes() {
        byte[] data = {99, 99, 1, 2, 3, 4, 5, 6, 7, 8, 99};
        ByteBuffer input = ByteBuffer.wrap(data); input.position(2); input.limit(10);
        assertArrayEquals(new byte[]{1,2,3,4,5,6,7,8}, new PcmConverter().convert(input, AudioFormat.ENCODING_PCM_16BIT, 2, 48000));
        assertEquals(10, input.position());
    }
    @Test public void monoIsDuplicatedToBothChannelsAndClipped() {
        ByteBuffer input = ByteBuffer.allocate(16).order(ByteOrder.LITTLE_ENDIAN);
        input.putFloat(-2f).putFloat(0f).putFloat(2f).putFloat(0f).flip();
        byte[] converted = new PcmConverter().convert(input, AudioFormat.ENCODING_PCM_FLOAT, 1, 48000);
        ByteBuffer output = ByteBuffer.wrap(converted).order(ByteOrder.LITTLE_ENDIAN);
        assertEquals(12, converted.length);
        for (int i=0;i<3;i++) { short left=output.getShort(), right=output.getShort(); assertTrue(Math.abs(left-right)<=1); if(i==0) assertEquals(Short.MIN_VALUE,left); if(i==2) assertEquals(Short.MAX_VALUE,left); }
    }
    @Test public void resamplingIsContinuousAcrossBuffers() {
        byte[] samples = new byte[400]; ByteBuffer all = ByteBuffer.wrap(samples).order(ByteOrder.LITTLE_ENDIAN);
        for(int i=0;i<200;i++) all.putShort((short)(i*100));
        PcmConverter full=new PcmConverter(), chunks=new PcmConverter();
        byte[] expected=full.convert(ByteBuffer.wrap(samples),AudioFormat.ENCODING_PCM_16BIT,1,24000);
        byte[] a=chunks.convert(ByteBuffer.wrap(samples,0,200),AudioFormat.ENCODING_PCM_16BIT,1,24000);
        byte[] b=chunks.convert(ByteBuffer.wrap(samples,200,200),AudioFormat.ENCODING_PCM_16BIT,1,24000);
        byte[] joined=new byte[a.length+b.length]; System.arraycopy(a,0,joined,0,a.length); System.arraycopy(b,0,joined,a.length,b.length);
        assertArrayEquals(expected,joined);
    }
    @Test public void unsupportedFormatsDoNotConsumeInput() {
        ByteBuffer input=ByteBuffer.allocate(8);
        PcmConverter converter=new PcmConverter();
        assertNull(converter.convert(input,AudioFormat.ENCODING_AC3,2,48000));
        assertNull(converter.convert(input,AudioFormat.ENCODING_PCM_16BIT,6,48000));
        assertNull(converter.convert(input,AudioFormat.ENCODING_PCM_16BIT,2,0));
        assertEquals(0,input.position());
    }
}
