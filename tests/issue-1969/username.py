#!/usr/bin/env python3
"""Compile the actual username hook against deterministic settings/network/span boundaries."""
import argparse
from pathlib import Path
import subprocess
import textwrap

ROOT = Path(__file__).resolve().parents[2]
parser = argparse.ArgumentParser(description=__doc__)
parser.add_argument('--java-home', type=Path, required=True)
args = parser.parse_args()
work = ROOT / 'build/issue1969/username-test'
sources = work / 'src'
classes = work / 'classes'
classes.mkdir(parents=True, exist_ok=True)


def write(name, source):
    p = sources / (name.replace('.', '/') + '.java')
    p.parent.mkdir(parents=True, exist_ok=True)
    p.write_text(textwrap.dedent(source))
    return p


for name in ['androidx.annotation.NonNull', 'androidx.annotation.Nullable', 'app.reseam.runtime.Export']:
    package, cls = name.rsplit('.', 1)
    write(name, f'package {package}; public @interface {cls} {{}}')
write('app.morphe.extension.shared.settings.BaseAppSettings', '''
    package app.morphe.extension.shared.settings;
    public class BaseAppSettings {
        public record Value<T>(T value) { public T getValue() { return value; } }
        public static final Value<String> returnYoutubeUsernameYoutubeDataApiV3DeveloperKey =
            new Value<>(System.getProperty("test.key", "test-key"));
        public static final Value<Boolean> returnYoutubeUsernameEnabled =
            new Value<>(Boolean.parseBoolean(System.getProperty("test.enabled", "true")));
        public static final Object returnYoutubeUsernameDisplayFormat = new Object();
    }
''')
write('app.morphe.extension.shared.settings.SettingValues', '''
    package app.morphe.extension.shared.settings;
    public class SettingValues {
        public static <T extends Enum<T>> T enumValue(Object value, Class<T> type) {
            return type.getEnumConstants()[0];
        }
    }
''')
write('app.morphe.extension.shared.utils.Utils', '''
    package app.morphe.extension.shared.utils;
    public class Utils {
        public static CharSequence newSpanUsingStylingOfAnotherSpan(CharSequence old, String value) {
            return value;
        }
    }
''')
write('app.morphe.extension.shared.utils.Logger', '''
    package app.morphe.extension.shared.utils;
    import java.util.function.Supplier;
    public class Logger {
        public static void printDebug(Supplier<String> message) { }
        public static void printException(Supplier<String> message, Exception error) {
            throw new AssertionError(message.get(), error);
        }
    }
''')
write('app.morphe.extension.shared.returnyoutubeusername.requests.ChannelRequest', '''
    package app.morphe.extension.shared.returnyoutubeusername.requests;
    import java.util.HashMap;
    import java.util.Map;
    public class ChannelRequest {
        private static final Map<String, ChannelRequest> cache = new HashMap<>();
        public static int requests;
        public static void fetchRequestIfNeeded(String handle, String key, Boolean format) {
            if (!cache.containsKey(handle)) {
                requests++;
                cache.put(handle, new ChannelRequest());
            }
        }
        public static ChannelRequest getRequestForHandle(String handle) { return cache.get(handle); }
        public String getStream() { return "Channel name"; }
    }
''')
write('UsernameRegression', '''
    import app.morphe.extension.shared.patches.ReturnYouTubeUsernamePatch;
    import app.morphe.extension.shared.returnyoutubeusername.requests.ChannelRequest;
    public class UsernameRegression {
        private static final String AUTHOR = "comment.e|author_badge.eml|";
        static void equal(Object expected, Object actual) {
            if (!expected.equals(actual.toString())) throw new AssertionError(expected + " != " + actual);
        }
        public static void main(String[] args) {
            if (args.length > 0) {
                equal("@plain", ReturnYouTubeUsernamePatch.onLithoTextLoaded(AUTHOR, "@plain"));
                equal("0", ChannelRequest.requests);
                return;
            }
            // No prefetch: this is how text with no style runs reaches the final text hook.
            equal("Channel name", ReturnYouTubeUsernamePatch.onLithoTextLoaded(AUTHOR, "@plain"));
            equal("1", ChannelRequest.requests);
            equal("Channel name", ReturnYouTubeUsernamePatch.onLithoTextLoaded(AUTHOR, "@plain"));
            equal("1", ChannelRequest.requests);
            // Styled text still prefetches without changing the original, then uses the cache.
            equal("@styled", ReturnYouTubeUsernamePatch.preFetchLithoText(AUTHOR, "@styled"));
            equal("Channel name", ReturnYouTubeUsernamePatch.onLithoTextLoaded(AUTHOR, "@styled"));
            equal("2", ChannelRequest.requests);
            // Only handles in the author badge may issue requests or change text.
            equal("@body", ReturnYouTubeUsernamePatch.onLithoTextLoaded("comment_body.e", "@body"));
            equal("Name", ReturnYouTubeUsernamePatch.onLithoTextLoaded(AUTHOR, "Name"));
            equal("@", ReturnYouTubeUsernamePatch.onLithoTextLoaded(AUTHOR, "@"));
            equal("@null", ReturnYouTubeUsernamePatch.onLithoTextLoaded(null, "@null"));
            equal("2", ChannelRequest.requests);
        }
    }
''')
production = ROOT / 'shared/common/src/main/java/app/morphe/extension/shared/patches/ReturnYouTubeUsernamePatch.java'
subprocess.run([str(args.java_home / 'bin/javac'), '--release', '21', '-d', str(classes),
                *map(str, sources.rglob('*.java')), str(production)], check=True)
for options in [[], ['-Dtest.key='], ['-Dtest.enabled=false']]:
    subprocess.run([str(args.java_home / 'bin/java'), *options, '-cp', str(classes),
                    'UsernameRegression', *(['disabled'] if options else [])], check=True)
print('PASS: unstyled/styled handles, caching, non-author text, missing key and disabled setting')
