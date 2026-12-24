/* Copyright 2026 Morphe. Adapted from OfflineVideoExporter for Reseam RVX, 2026-12-10.
 * See NOTICE for GPLv3 Section 7 terms. */
package app.morphe.extension.shared.cast;
import android.media.*;
import android.os.ParcelFileDescriptor;
import java.nio.ByteBuffer;
import java.util.List;
import java.io.IOException;
public final class CastMuxer {
    private static final int SAMPLE_BUFFER_SIZE = 4 * 1024 * 1024;
    public interface SampleListener {
        /**
         * Called after each written sample. Throw to stop the mux, such as when it is canceled.
         */
        void onSample() throws IOException;
    }

    /**
     * Writes the samples of all streams in the order of their time, so the file is interleaved.
     * The streams are copied as they are, without decoding.
     */
    public static void mux(List<MediaExtractor> extractors, List<MediaFormat> formats,
                           ParcelFileDescriptor descriptor, int outputFormat,
                           SampleListener listener) throws IOException {
        MediaMuxer muxer = new MediaMuxer(descriptor.getFileDescriptor(), outputFormat);
        try {
            final int count = extractors.size();
            int[] tracks = new int[count];
            for (int i = 0; i < count; i++) {
                tracks[i] = muxer.addTrack(formats.get(i));
            }
            muxer.start();

            ByteBuffer buffer = ByteBuffer.allocate(SAMPLE_BUFFER_SIZE);
            MediaCodec.BufferInfo info = new MediaCodec.BufferInfo();
            while (true) {
                int next = -1;
                long nextTime = Long.MAX_VALUE;
                for (int i = 0; i < count; i++) {
                    final long time = extractors.get(i).getSampleTime();
                    if (time >= 0 && time < nextTime) {
                        next = i;
                        nextTime = time;
                    }
                }
                if (next < 0) {
                    break;
                }

                MediaExtractor extractor = extractors.get(next);
                final int size = extractor.readSampleData(buffer, 0);
                if (size < 0) {
                    break;
                }
                final boolean keyFrame = (extractor.getSampleFlags() & MediaExtractor.SAMPLE_FLAG_SYNC) != 0;
                info.set(0, size, nextTime, keyFrame ? MediaCodec.BUFFER_FLAG_KEY_FRAME : 0);
                muxer.writeSampleData(tracks[next], buffer, info);
                extractor.advance();
                listener.onSample();
            }

            muxer.stop();
        } finally {
            muxer.release();
        }
    }

}
