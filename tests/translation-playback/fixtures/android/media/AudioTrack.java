package android.media;

public final class AudioTrack {
    public static final int STATE_INITIALIZED = 1;
    public int rate = 48000, channels = 2, format = AudioFormat.ENCODING_PCM_16BIT;
    public int state = STATE_INITIALIZED;
    public int getState() { return state; }
    public int getAudioFormat() { return format; }
    public int getSampleRate() { return rate; }
    public int getChannelCount() { return channels; }
}
