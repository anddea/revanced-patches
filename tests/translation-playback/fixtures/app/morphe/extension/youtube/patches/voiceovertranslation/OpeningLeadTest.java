/* SPDX-License-Identifier: GPL-3.0-only */
package app.morphe.extension.youtube.patches.voiceovertranslation;

import static org.junit.Assert.*;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.util.Arrays;
import org.junit.Test;

public class OpeningLeadTest {
    private SpeechPcm opening(boolean stream, boolean ongoing, int noise, int consonant) {
        OriginalAudio original = new OriginalAudio();
        ByteBuffer data = ByteBuffer.allocate(48000 * 4).order(ByteOrder.LITTLE_ENDIAN);
        for (int p = 65 * 48; p < (ongoing ? 2000 : 742) * 48; p++)
            data.putShort(2 * p, (short)1400);
        original.observe(data,0,48000,1);
        SpeechPcm a = new SpeechPcm(0,stream), b = new SpeechPcm(1,stream);
        Arrays.fill(a.spoken,true);
        Arrays.fill(a.samples,0,204 * 24,(short)noise);
        Arrays.fill(a.samples,82 * 24,83 * 24,(short)28);
        if (consonant != 0) Arrays.fill(a.samples,75 * 24,204 * 24,(short)consonant);
        Arrays.fill(a.samples,204 * 24,685 * 24,(short)714);
        a.samples[204 * 24] = 1731;
        a.samples[685 * 24 - 1] = -702;
        Arrays.fill(a.samples,919 * 24,24000,(short)555);
        SpeechAlignment clock = new SpeechAlignment();
        for (int ms=0; ms<250; ms+=20) clock.prepare(original,a,b,ms * 1000L,960,48000);
        return clock.first();
    }

    @Test public void preserveTheUnidentifiedPrefixOfAnIsolatedGreeting() {
        for (boolean stream : new boolean[]{false,true}) {
            SpeechPcm out = opening(stream,false,2,0);
            assertEquals(2,out.samples[65 * 24]);
            assertEquals(1731,out.samples[204 * 24]);
            assertEquals(-702,out.samples[685 * 24 - 1]);
            assertEquals(0,out.samples[685 * 24]);
            assertEquals(555,out.samples[919 * 24]);
        }
    }

    @Test public void neverIgnoreAQuietConsonantOrMoveAgainstContinuousAudio() {
        for (int level : new int[]{17,22,33,78}) {
            SpeechPcm out = opening(false,false,2,level);
            assertEquals(level,out.samples[75 * 24]);
            assertEquals(2, out.samples[65 * 24]);
            assertEquals(1731, out.samples[204 * 24]);
            assertEquals(-702, out.samples[685 * 24 - 1]);
        }
        assertEquals(1731,opening(false,true,2,0).samples[204 * 24]);
    }

    @Test public void firstWeakRunMustBeSustainedOrTouchTheAttack() throws Exception {
        for (int n : new int[]{1,4,5,6}) {
            for (boolean adjacent : new boolean[]{false,true}) {
                AlignmentBoundaryTest f = new AlignmentBoundaryTest();
                Arrays.fill(f.a.spoken,true);
                int end = adjacent ? 94 : 60;
                int start = end - n;
                Arrays.fill(f.a.samples,start * 24,end * 24,(short)17);
                assertEquals(adjacent || n >= 5 ? start : 94,f.call("softStart",0,94));
                Arrays.fill(f.a.samples,start * 24,end * 24,(short)16);
                assertEquals(94,f.call("softStart",0,94));
            }
        }
    }

    @Test public void measureNoiseBeforeTheFirstPossibleRiseFromAnyOffset() throws Exception {
        for (int from : new int[]{0, 27, 603}) {
            AlignmentBoundaryTest f = new AlignmentBoundaryTest();
            Arrays.fill(f.a.spoken, true);
            for (int level : new int[]{8, 9}) {
                for (int i = 0; i < 10 * 24; i++) {
                    int amplitude = i < 5 * 24 ? 4 : level;
                    f.a.samples[from * 24 + i] = (short) (i % 2 == 0 ? amplitude : -amplitude);
                }
                assertEquals(from + 1, f.call("softStart", from, from + 1));
                assertEquals(from + (level == 8 ? 11 : 5), f.call("softStart", from, from + 11));
            }
        }
    }

    @Test public void retainTheWeakPrefixOfAQuietFirstConsonant() throws Exception {
        AlignmentBoundaryTest f = new AlignmentBoundaryTest();
        Arrays.fill(f.a.spoken,true);
        Arrays.fill(f.a.samples,81 * 24,84 * 24,(short)17);
        f.dub[84] = OriginalAudio.LOW;
        Arrays.fill(f.a.samples,84 * 24,85 * 24,(short)60);
        assertEquals(81,f.call("softStart",0,101));
        f.dub[84] = OriginalAudio.QUIET;
        Arrays.fill(f.a.samples,(short)0);
        f.a.samples[84 * 24 + 23] = 92;
        Arrays.fill(f.a.samples,85 * 24,89 * 24,(short)17);
        assertEquals(84,f.call("softStart",0,101));
    }
}
