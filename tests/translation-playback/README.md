# Translation playback regression and mutation tests

Requires Python 3 and JDK 21. The runner verifies the checksums of dependencies from its local directory or Gradle's module cache. It downloads missing JUnit, Kotlin and PIT dependencies from Maven Central. On Reseam, the controller also needs the annotation in `reseam-app-runtime` 1.4.1. If the Reseam registry rejects the standalone download, build the project with Gradle first to populate the cache.

```sh
python3 tests/translation-playback/run.py --java-home "$JAVA_HOME"
python3 tests/translation-playback/run.py --java-home "$JAVA_HOME" --mutation
```

The Gradle unit suite also runs `TranslationPlaybackStateTest` and the Edge protocol tests through `:shared:common:test`.

Run `python3 tests/translation-playback/run.py --audio` for Yandex,
Google and shared speech playback, or use `--yandex-audio` for Yandex alone.
These focused checks require only the JUnit dependencies and a JDK.
Use `--compile-only` to validate the full Java and Kotlin fixtures without running tests.

## Scope

The focused audio checks exercise Yandex clock drift after buffering, stale
position samples, pause and seek races, delayed Google synthesis, caption
boundaries and completion of the shared speech player. They use a simulated
clock and player. They cannot measure latency in a real decoder or the timing
of words in a translated recording.

Both audio commands compile the production `VotCbrAudio` class. The tests
exercise MP3 Info detection, fractional frame sizes, byte ranges, cache boundaries,
cancellation and fallback on unsupported input. The playback fixtures also delay
range reads, move the video clock during a seek and interrupt the correction
with a manual pause. The source tests use a local file and a
simulated HTTP connection. Verify the actual MP3 frames separately on Android.
The extractor can return the requested timestamp even when the audio starts
several seconds earlier.

The Google tests cover caption timers, stale callbacks, the configured rate limit
and the start of a cached line inside a preceding caption gap. The Gradle
`TranscriptFetcherTest` separately checks the JSON3 parser before translation.
A gap in captions alone cannot prove acoustic silence.

The full suite also covers the controller, provider changes and settings callbacks.

- Compile the actual `TranslationPlaybackState` and `TranslationPlaybackController` sources against deterministic Android/player/provider boundaries.
- Extract the actual Yandex and Google pause-related method bodies from the current checkout on every run. The generated classes change only the enclosing class and private method visibility; the bodies are not maintained as test copies.
- Extract both Yandex prepared-audio callbacks, the native playback-state reader, and the shared Google audio player's start/resume/speed methods. Model an accepted play command that leaves the video idle, delayed speech preparation, stale callbacks, and Android's implicit start when playback parameters change. Voice previews remain independent of video playback.
- Extract Yandex synchronization, speed updates, completion listeners and replay/resume methods. Model Android restarting completed audio when nonzero playback parameters are applied, including completion between state checks, delayed resume ticks, shorter/longer translation tracks, replay, backward seeks and replacement players. Verify completion-listener registration in both Yandex paths and the shared native/Edge TTS player.
- Extract the Yandex request/poll/failure paths with a deterministic service boundary, and compile the actual Kotlin click, activation and accessibility methods. Test cancellation during loading, preparation and recreation, error recovery, stale failures after retry, per-video suppression, and automatic translation on the next video.
- Exercise automatic-only startup holds, unselected manual playback, manual-request recreation, pre-request settings changes, suppressed autoplay recovery on a new manual-mode video, metadata ownership, manual play/pause, completion during player recreation, duplicate metadata, provider switching, cancellation/failure, automatic dispatch, watch-page loading, both Google speech engines, voice changes, transcript replacement, native synthesis completion, stale audio reads, and same/new-video transitions.
- On Reseam, call the controller with typed setting fixtures. This covers the controller's response to a change. It does not test dispatch from the settings UI. The 11 tests and two seeded mutations for the old SharedPreferences listener apply only to the Morphe sources that include that listener.
- Check that Edge requests prioritize the line at the seek position, that failures only release their own startup hold and that a long clip cannot postpone the next caption. Simulate repeated buffering and pauses over an hour of video time.
- Mutate all compiled pause methods with PIT's `ALL` operators. Include generated request-handler and accessibility classes. Exclude test classes, deterministic boundary implementations, harness entry points and the logging filters listed explicitly in `run.py`. Kotlin methods are mutated as JVM bytecode; this does not use a Kotlin-specific mutation plugin.

The fixtures control scheduling, synthesis completion, cached audio, player state and request generations. They do not test Android services, network requests, binary patch injection, or real speech playback. Those require device validation. Native and Edge engines share the Google pause logic but follow separate readiness branches in these tests.

## Reseam results

424 regression tests passed. PIT 1.30.0 generated 3,445 mutations using the ALL operators. Tests killed 3,192. Another 250 survived and three had no coverage. The uncovered mutations affect a diagnostic string for a failed system speech read and exception constructors for stalled input and a nondecreasing compression pass.

The harness runs the production mixer with a simulated 48 kHz stereo track. It checks object identity after a partial write across pause, activation, deactivation and reactivation. The sink can retry a buffer it accepted before a voice was selected. Replacing that buffer while paused can restart playback. A gated source simulates a slow range, a failed request after a seek and a hung worker. The mixer worker is exercised by regression tests and is outside the PIT target list.

The PCM tests inject impulses at known media timestamps across sample rates and second boundaries. They check pause and seek offsets, clipping, the final sample of a line and silence after its deadline. When a line would run long, a free interval before the line can cover part or all of the excess. The Gradle suite also checks system voice WAV conversion, fragmented Edge messages and incomplete MP3 frames.

PIT covers the PCM helpers and the classes listed in `run.py`. It does not exercise Android's audio sink, the MP3 decoder, network latency or the timing of spoken words within a recording. On a device, compare the buffers selected at the sink with independent decoding at the same presentation timestamps. Check the first buffer after starting playback, resuming and seeking into uncached audio. A stopped player alone cannot prove that speech finished.

## Previous Reseam baseline

409 tests passed. PIT 1.30.0 generated 3,049 mutations with the `ALL` operators. Tests killed 2,894. Of the rest, 154 survived and one lacked coverage. The runner reads `mutation-report/mutations.xml` under the output directory and fails if a worker error or timeout left the run incomplete, even when the PIT process exited successfully.

The source reader accounts for 50 survivors in header parsing, range checks, caching and cancellation. The uncovered mutation removes the exception constructor in the guard against a read that makes no progress. The tests did not reach that branch with a valid range response.

The Yandex audio and pause fixtures account for 60 other survivors, Google pause, speech and shared playback for 30, and the remaining targets for 14. These include guards that are also checked by the caller, diagnostics, state resets and exact timing boundaries. The result does not establish that every survivor is equivalent. Review the report after changing the player or fixtures.

## Earlier Morphe baseline

329 tests passed. Two additional seeded preference-integration mutations (missing playback dispatch and stale setting cache) are killed by assertions. PIT generated 1,839 mutations: 1,804 killed, 35 survived, none uncovered. Reports are generated at `build/translation-playback-tests/mutation-report/`.

The surviving mutations were reviewed, not hidden by a percentage threshold:

| Area | Count | Why the behavior tests do not distinguish them |
| --- | ---: | --- |
| State clears / guards | 7 | `resume` is not observable when `waiting` is false; clearing or gating that dormant value does not change playback, and selection/new-video logic overwrites it before another hold. The deferred-resume waiting check is defensive because every path that arms a hold clears the deferred value. |
| Controller guards | 2 | Retired directors are checked again inside the queued callback. The Google provider check in `pauseEnabled` is defensive for the valid ownership states exercised here; `NONE` cannot own a hold. |
| Google null checks | 5 | The receiver is already required by a preceding access or null guard. A missing duration still reaches the same caught failure when the explicit null check is removed. |
| Google error logging | 2 | Removing the log does not change the failed-request release. |
| Native/audio null guards | 6 | Removing the guard reaches an access inside an existing exception handler and leaves playback stopped. The native reader still returns false. |
| Audio error logging | 3 | Removing a diagnostic does not change the handling of a released audio player. |
| Automatic Yandex duplicate guard | 2 | `startTranslationRequest` still rejects the same in-flight request with `compareAndSet`; the request and hold are unchanged. |
| Yandex null-response/audio guards | 2 | Dereferencing the null response or audio URL reaches the existing catch block, which queues the same generation-checked failure. |
| Yandex audio controls | 3 | Removing a null guard reaches an access inside an existing exception handler and leaves playback stopped. |
| Yandex speed clamp boundaries | 2 | Clamping a value already equal to the limit assigns the same value. |
| Kotlin generated null check | 1 | `Class.getName()` cannot return null; removing the compiler-inserted check leaves the same accessibility class name. |

A surviving mutation is not proof of correctness. Keep these limits visible, and re-review the XML report when the implementation or fixtures change.
