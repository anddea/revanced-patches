/* SPDX-License-Identifier: GPL-3.0-only */
package app.morphe.extension.youtube.patches.voiceovertranslation;

import android.os.Bundle;
import android.speech.tts.TextToSpeech;
import app.morphe.extension.shared.utils.Utils;
import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.TimeUnit;

/** Silent synthesis. Only the mixer worker waits for a file, never the UI or sink. */
final class SystemSpeech implements GoogleSpeech.Synthesis {
    private static final ConcurrentHashMap<String, CompletableFuture<Boolean>> pending = new ConcurrentHashMap<>();
    private final TextToSpeech engine;
    private final int index;
    private final String text;
    private final byte[] prepared;

    SystemSpeech(TextToSpeech engine, int index, String text, byte[] prepared) {
        this.engine = engine;
        this.index = index;
        this.text = text;
        this.prepared = prepared;
    }

    static boolean complete(String id, boolean success) {
        if (id == null || !id.startsWith("pcm_")) return false;
        CompletableFuture<Boolean> job = pending.remove(id);
        if (job != null) job.complete(success);
        return true;
    }

    @Override public byte[] get(int number, TranscriptSegment line) throws Exception {
        if (prepared != null && index == number && text.equals(line.text)) return prepared;
        File file = File.createTempFile("vot_pcm_", ".wav", Utils.getContext().getCacheDir());
        String id = "pcm_" + file.getName();
        CompletableFuture<Boolean> job = new CompletableFuture<>();
        pending.put(id, job);
        try {
            if (engine.synthesizeToFile(line.text, new Bundle(), file, id) != TextToSpeech.SUCCESS
                    || !job.get(3, TimeUnit.SECONDS) || file.length() > 24000000)
                throw new IOException("System speech unavailable");
            return Files.readAllBytes(file.toPath());
        } finally {
            pending.remove(id);
            file.delete();
        }
    }
}
