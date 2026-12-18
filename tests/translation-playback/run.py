#!/usr/bin/env python3
"""Run deterministic playback tests and optional PIT mutations without an Android runtime."""
import argparse
import hashlib
import os
import re
import subprocess
import urllib.request
import xml.etree.ElementTree as ET
from collections import Counter
from pathlib import Path

HERE = Path(__file__).resolve().parent
ROOT = HERE.parents[1]
PACKAGE = 'app.morphe.extension.youtube.patches.voiceovertranslation'
RELATIVE_PACKAGE = Path(PACKAGE.replace('.', '/'))
MAIN = ROOT / 'shared/common/src/main/java'
TEST = ROOT / 'shared/common/src/test/java'
DEPENDENCIES = [
    ('junit/junit/4.13.2/junit-4.13.2.jar', '8e495b634469d64fb8acfa3495a065cbacc8a0fff55ce1e31007be4c16dc57d3'),
    ('org/hamcrest/hamcrest-core/1.3/hamcrest-core-1.3.jar', '66fdef91e9739348df7a096aa384a5685f4e875584cce89386a7a47251c4d8e9'),
    ('org/pitest/pitest/1.30.0/pitest-1.30.0.jar', '73f561066a9b681611356db417cc8e7bdb1deec8e564239ee3ce8720bab64cec'),
    ('org/pitest/pitest-entry/1.30.0/pitest-entry-1.30.0.jar', '1902c50bcdd6db79176ee59ad28c4d4c1a13805bdeaaba010cff97d5f0ea7b19'),
    ('org/pitest/pitest-command-line/1.30.0/pitest-command-line-1.30.0.jar', 'a7ee242c8da89be731cb2c32993500aa552049a68735af6928862ed258fed009'),
    ('org/apache/commons/commons-text/1.15.0/commons-text-1.15.0.jar', '58d2da30f058512a1e7f914e39241deca4dff5c27a085b4ed2faa9e7208067f6'),
    ('org/apache/commons/commons-lang3/3.20.0/commons-lang3-3.20.0.jar', '69e5c9fa35da7a51a5fd2099dfe56a2d8d32cf233e2f6d770e796146440263f4'),
]
KOTLIN_DEPENDENCIES = [
    ('org/jetbrains/kotlin/kotlin-compiler-embeddable/2.2.21/kotlin-compiler-embeddable-2.2.21.jar', '9588fa696ac5507af764fd5660df6894185e12704ec1bc3f5cb772af4987f295'),
    ('org/jetbrains/kotlin/kotlin-stdlib/2.2.21/kotlin-stdlib-2.2.21.jar', '6558a3d233da56a20934b32159f9db5f86ed5816ef098f78a2c223dc6abb79dd'),
    ('org/jetbrains/kotlin/kotlin-script-runtime/2.2.21/kotlin-script-runtime-2.2.21.jar', '2b1519b427b514d1536c1b425674b03fe914af637924028e9959c6625442df51'),
    ('org/jetbrains/kotlin/kotlin-daemon-embeddable/2.2.21/kotlin-daemon-embeddable-2.2.21.jar', '91c0673c22e44b054ae0314d323860ebe1f3aff3f0ebc74fff82c4733dde09be'),
    ('org/jetbrains/kotlin/kotlin-reflect/1.6.10/kotlin-reflect-1.6.10.jar', '3277ac102ae17aad10a55abec75ff5696c8d109790396434b496e75087854203'),
    ('org/jetbrains/kotlinx/kotlinx-coroutines-core-jvm/1.8.0/kotlinx-coroutines-core-jvm-1.8.0.jar', '9860906a1937490bf5f3b06d2f0e10ef451e65b95b269f22daf68a3d1f5065c5'),
    ('org/jetbrains/annotations/13.0/annotations-13.0.jar', 'ace2a10dc8e2d5fd34925ecac03e4988b2c0f851650c94b8cef49ba1bd111478'),
]
EXTRACTED = {
    'YandexAudioMethods': ('VoiceOverTranslationPatch', [
        'setVideoTime', 'pauseAudio', 'resumeAudio', 'startPlaybackAfterSeek', 'seekBeforeStart', 'cancelPendingSeekStart', 'resetAudioSync',
        'isCurrentTranslationRequest', 'isCurrentTranslationRequestGeneration',
        'shouldPlayTranslationAudio', 'applyPlaybackSpeedToPlayer', 'onAudioCompleted',
    ]),
    'GoogleAudioMethods': ('GoogleVoiceOverTranslationPatch', [
        'speechStartMs', 'scheduleSegmentCheck', 'cancelSegmentCheck', 'isCurrentSpeechWindow', 'resumeCurrentSpeech', 'finishSynthesis', 'calculateSpeechRate',
    ]),
    'YandexRequestMethods': ('VoiceOverTranslationPatch', ['requestTranslation', 'pollTranslation', 'handleAudioRequested']),
    'NativePlaybackMethods': ('../../shared/VideoInformation', ['isPlayerPlaying']),
    'TtsPlaybackMethods': ('TtsEngine', ['pause', 'resume', 'startPlayer', 'setPlaybackRate', 'startPreparedPlayback', 'onPlaybackCompleted']),
    'GooglePauseMethods': ('GoogleVoiceOverTranslationPatch', [
        'prepareEdgeVoices', 'startAutomaticTranslation', 'clearNativeStartupAudio', 'checkStartupReady',
        'cancelSegmentCheck', 'onPlaybackPaused', 'onVoiceChanged', 'reloadTranscript', 'suspendTranslation',
        'onEdgeStartupFailure', 'stopUnavailableEdge', 'nativeStartupFinished', 'newVideoLoaded', 'toggleTranslation', 'resetAfterSeek',
    ]),
    'YandexPauseMethods': ('VoiceOverTranslationPatch', [
        'newVideoStarted', 'clearPausedVideoState', 'invalidateTranslationRequest', 'isCurrentTranslationRequest',
        'isCurrentTranslationRequestGeneration', 'pauseVideoForTranslation',
        'resumeVideoAfterTranslationReady', 'startTranslationRequest',
        'shouldPlayTranslationAudio', 'startAutomaticTranslation',
        'startPlaybackAfterSeek', 'seekBeforeStart', 'cancelPendingSeekStart', 'resetAudioSync',
        'resumeAudio', 'pauseAudio', 'toggleTranslation', 'isTranslationRequested',
        'startTranslation', 'isOngoingLive', 'translationFailed', 'suspendTranslation',
    ]),
}
# Exclude deterministic stand-ins, harness entry points, and two logging lambdas.
# Production state, controller, provider and button methods use PIT's ALL mutator set.
BOUNDARY_METHODS = [
    'click', 'accessibility', 'refresh', 'showMenu', 'getMenus', 'setMenus', 'getInstance', 'setInstance',
    'ensureTts', 'stopTts', 'resetPlaybackState', 'notifyStateChanged',
    'updateTranslationActiveCache', 'resolveTargetLang', 'resolveVoice',
    'loadTranscript', 'updateTtsLanguage', 'logError', 'lambda$checkStartupReady*',
    'lambda$nativeStartupFinished$1',
    'clearTranslationRequestProgress', 'notifyTranslationStateChanged',
    'isTranslationActive', 'isTranslationRequestInProgress',
]


def extract_method(source, name):
    """Read the actual checked-out method on every run; never maintain a test copy."""
    match = re.search(r'    (?:public |private |protected |static )*(?:void|boolean|float|long|NextFetch) '
                      + re.escape(name) + r'\([^)]*\) \{', source)
    if match is None:
        raise ValueError(f'Production method not found: {name}')
    start = match.start()
    end = source.index('{', start) + 1
    depth = 1
    # These selected methods contain no braces inside string literals/comments.
    # Fail at extraction/compilation if their source shape changes.
    while depth:
        if source[end] == '{':
            depth += 1
        elif source[end] == '}':
            depth -= 1
        end += 1
    return source[start:end].replace('private static', 'static').replace('private void', 'void')


def check_mutations(report):
    # PIT may exit successfully even if a worker died before testing its mutants.
    counts = Counter(item.attrib['status'] for item in ET.parse(report).iter('mutation'))
    if not counts:
        raise RuntimeError('PIT reported no mutations')
    errors = {status: count for status, count in counts.items()
              if status not in {'KILLED', 'SURVIVED', 'NO_COVERAGE'}}
    if errors:
        raise RuntimeError(f'Incomplete PIT run: {errors}')
    print(f'PIT: {counts["KILLED"]} killed, {counts["SURVIVED"]} survived, '
          f'{counts["NO_COVERAGE"]} uncovered', flush=True)


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    scope = parser.add_mutually_exclusive_group()
    scope.add_argument('--yandex-audio', action='store_true', help='Run the Yandex audio synchronization tests only')
    scope.add_argument('--audio', action='store_true', help='Run Yandex, Google and shared TTS playback tests')
    scope.add_argument('--mutation', action='store_true')
    scope.add_argument('--compile-only', action='store_true', help='Check Java/Kotlin fixtures without running tests')
    parser.add_argument('--java-home', default=os.environ.get('JAVA_HOME'))
    parser.add_argument('--output', type=Path, default=ROOT / 'build/translation-playback-tests')
    args = parser.parse_args()
    audio_only = args.audio or args.yandex_audio
    reseam = 'id("app.reseam.workspace")' in (ROOT / 'settings.gradle.kts').read_text()
    java = str(Path(args.java_home) / 'bin/java') if args.java_home else 'java'
    javac = str(Path(args.java_home) / 'bin/javac') if args.java_home else 'javac'
    output = args.output.resolve()
    dependencies = output / 'dependencies'
    generated = output / 'generated'
    classes = output / 'classes'
    for directory in (dependencies, generated, classes):
        directory.mkdir(parents=True, exist_ok=True)
    jars = []
    required_jars = DEPENDENCIES[:None if args.mutation else 2]
    if not audio_only:
        required_jars += KOTLIN_DEPENDENCIES
        if reseam:
            required_jars.append(('app/reseam/reseam-app-runtime/1.4.1/reseam-app-runtime-1.4.1.jar',
                                  'd5e8ca4dbe6f4e8d4b3a68d05d95fe9f52d6d2838f27d21d4ccbf485222f9881'))
    for coordinate, expected_hash in required_jars:
        path = dependencies / Path(coordinate).name
        if not path.exists():
            # Reuse Gradle's resolved artifacts, including the Reseam runtime
            # when its package registry cannot be reached by the standalone JVM tests.
            group, artifact, version, filename = coordinate.rsplit('/', 3)
            gradle = Path(os.environ.get('GRADLE_USER_HOME', Path.home() / '.gradle'))
            cache = gradle / 'caches/modules-2/files-2.1' / group.replace('/', '.') / artifact / version
            cached = next((p for p in cache.glob(f'*/{filename}')
                           if hashlib.sha256(p.read_bytes()).hexdigest() == expected_hash), None)
            if cached is not None:
                jars.append(cached)
                continue
            repository = ('https://git.reseam.app/api/packages/reseam/maven/' if coordinate.startswith('app/reseam/')
                          else 'https://repo.maven.apache.org/maven2/')
            with urllib.request.urlopen(repository + coordinate, timeout=60) as response:
                data = response.read()
            if hashlib.sha256(data).hexdigest() != expected_hash:
                raise ValueError(f'Dependency checksum mismatch: {path.name}')
            path.write_bytes(data)
        elif hashlib.sha256(path.read_bytes()).hexdigest() != expected_hash:
            raise ValueError(f'Dependency checksum mismatch: {path.name}')
        jars.append(path)
    targets = EXTRACTED
    if args.audio:
        targets = ('YandexAudioMethods', 'GoogleAudioMethods', 'TtsPlaybackMethods')
    elif args.yandex_audio:
        targets = ('YandexAudioMethods',)
    for target in targets:
        origin, methods = EXTRACTED[target]
        source = (MAIN / RELATIVE_PACKAGE / f'{origin}.java').read_text()
        body = '\n'.join(extract_method(source, method) for method in methods)
        if target == 'YandexAudioMethods':
            fields = ('lastVideoTimeMs', 'lastAudioTimeMs', 'syncGeneration', 'lastCorrectionMs',
                      'SYNC_SAMPLE_JITTER_MS', 'SYNC_RETRY_INTERVAL_MS', 'USER_SEEK_JUMP_MS',
                      'PAUSE_DETECTION_TIMEOUT_MS')
            declarations = [re.search(r'^    private static [^;\n]*\b' + name + r'\b[^;\n]*;',
                                      source, re.MULTILINE).group().replace('private static', 'static')
                            for name in fields]
            body = '\n'.join([*declarations, body])
            for setup, method in (('fileCompletionSetup', 'playProxyFile'),
                                  ('directCompletionSetup', 'startAudioPlaybackDirect')):
                registration = re.search(r'mp\.setOnCompletionListener\([^;]+;', extract_method(source, method))
                if registration is None:
                    raise ValueError(f'Missing completion listener: {method}')
                body += '\n    static void ' + setup + '(MediaPlayer mp) { ' + registration.group().replace(origin + '::', target + '::') + ' }'
        if target == 'GooglePauseMethods':
            prefetch = (MAIN / RELATIVE_PACKAGE / 'TtsPrefetcher.java').read_text()
            record = re.search(r'    private record NextFetch\(.*?\) \{\}', prefetch).group()
            body += '\n' + record.replace('private record', 'record')
            body += '\n' + extract_method(prefetch, 'findNextToFetch')
        if target == 'GoogleAudioMethods':
            body = body.replace('GoogleVoiceOverTranslationPatch::', 'GoogleAudioMethods::')
            engine = (MAIN / RELATIVE_PACKAGE / 'TtsEngine.java').read_text()
            body += '\n' + extract_method(engine, 'mp3DurationMs')
            body = body.replace('TtsEngine.mp3DurationMs(', 'mp3DurationMs(')
            for name in ('MIN_SPEECH_RATE',):
                body += '\n' + re.search(rf'^    private static final \w+ {name} = .*?;', source, re.MULTILINE).group()
        if target == 'TtsPlaybackMethods':
            registration = re.search(r'mp\.setOnCompletionListener\([^;]+;', source)
            if registration is None:
                raise ValueError('Missing TTS completion listener')
            body += '\n    void completionSetup(MediaPlayer mp, CountDownLatch latch) { ' + registration.group() + ' }'
        if target == 'YandexPauseMethods':
            callbacks = re.findall(r'mp.setOnPreparedListener\(player -> Utils.runOnMainThread\(\(\) -> \{(.*?)\n            \}\)\);', source, re.DOTALL)
            if len(callbacks) != 2:
                raise ValueError('Expected both Yandex preparation callbacks')
            for name, callback in zip(('filePrepared', 'directPrepared'), callbacks):
                body += '\n    static void ' + name + '(MediaPlayer player, MediaPlayer mp, long requestId, String videoId) {' + callback + '\n    }'
        template = (HERE / f'{target}.java.in').read_text()
        (generated / f'{target}.java').write_text(template.replace('// PRODUCTION_METHODS', body))
    if audio_only:
        fixtures = HERE / 'fixtures' / RELATIVE_PACKAGE
        sources = [generated / f'{target}.java' for target in targets]
        sources += [fixtures / f'{target}Test.java' for target in targets]
        sources += [MAIN / RELATIVE_PACKAGE / 'VotCbrAudio.java', TEST / RELATIVE_PACKAGE / 'VotCbrAudioTest.java']
        sources.append(HERE / 'fixtures/app/morphe/extension/shared/utils/Utils.java')
        classpath = os.pathsep.join(map(str, [classes, *jars]))
        subprocess.run([javac, '-cp', classpath, '-d', str(classes), *map(str, sources)], check=True)
        subprocess.run([java, '-cp', classpath, 'org.junit.runner.JUnitCore',
                        f'{PACKAGE}.VotCbrAudioTest', *(f'{PACKAGE}.{target}Test' for target in targets)], check=True)
        return
    source_files = list((HERE / 'fixtures').rglob('*.java')) + [generated / f'{name}.java' for name in targets]
    if reseam:
        # The legacy SharedPreferences listener no longer exists on Reseam.
        source_files.remove(HERE / 'fixtures' / RELATIVE_PACKAGE / 'PreferenceChangeMethodsTest.java')
    else:
        preference = (MAIN / 'app/morphe/extension/shared/settings/preference/AbstractPreferenceFragment.java').read_text()
        listener = re.search(r'    private final SharedPreferences.OnSharedPreferenceChangeListener listener = .*?\n    };', preference, re.DOTALL)
        if listener is None:
            raise ValueError('Production preference listener not found')
        callback = extract_method((MAIN / 'app/morphe/extension/youtube/settings/preference/YouTubePreferenceFragment.java').read_text(), 'onSettingChanged')
        template = (HERE / 'PreferenceChangeMethods.java.in').read_text()
        (generated / 'PreferenceChangeMethods.java').write_text(template.replace('// PRODUCTION_LISTENER', listener.group()).replace('// PRODUCTION_CALLBACK', callback))
        source_files.append(generated / 'PreferenceChangeMethods.java')
    source_files += [MAIN / RELATIVE_PACKAGE / f'{name}.java' for name in
                     ('TranslationPlaybackState', 'TranslationPlaybackController', 'VotCbrAudio', 'SpeechPcm', 'OriginalAudio', 'SpeechAlignment', 'GoogleSpeech', 'PreparedSpeech', 'TranslationMixer', 'EdgeFetchQueue')]
    source_files.append(TEST / RELATIVE_PACKAGE / 'TranslationPlaybackStateTest.java')
    source_files.append(TEST / RELATIVE_PACKAGE / 'VotCbrAudioTest.java')
    source_files.append(TEST / RELATIVE_PACKAGE / 'SpeechPcmTest.java')
    source_files.append(TEST / RELATIVE_PACKAGE / 'OriginalAudioTest.java')
    source_files.append(TEST / RELATIVE_PACKAGE / 'SpeechAlignmentTest.java')
    source_files.append(TEST / RELATIVE_PACKAGE / 'GoogleSpeechTest.java')
    source_files.append(TEST / RELATIVE_PACKAGE / 'EdgeFetchQueueTest.java')
    classpath = os.pathsep.join(map(str, [classes, *jars]))
    button_test = HERE / 'fixtures' / RELATIVE_PACKAGE / 'YandexButtonMethodsTest.java'
    source_files.remove(button_test)
    subprocess.run([javac, '-g', '-cp', classpath, '-d', str(classes), *map(str, source_files)], check=True)
    button_source = (MAIN / RELATIVE_PACKAGE.parent / 'overlaybutton/VoiceOverTranslationButton.kt').read_text()
    bodies = []
    for name in ('onClick', 'setToggleAccessibilityDelegate', 'PlayerControlButton.setActivated'):
        match = re.search(r'    private fun ' + re.escape(name) + r'\([^)]*\) \{', button_source)
        if match is None:
            raise ValueError('Button method not found: ' + name)
        start = match.start()
        end = button_source.index('{', start) + 1
        depth = 1
        while depth:
            if button_source[end] == '{':
                depth += 1
            elif button_source[end] == '}':
                depth -= 1
            end += 1
        bodies.append(button_source[start:end])
    button_file = generated / 'YandexButtonMethods.kt'
    button_file.write_text((HERE / 'YandexButtonMethods.kt.in').read_text().replace('// PRODUCTION_METHODS', '\n'.join(bodies)))
    # Only the Java controller uses the Reseam runtime annotation. The button
    # depends on the fixtures and Kotlin standard library.
    button_classpath = os.pathsep.join(map(str, [classes, *(j for j in jars if j.name.startswith('kotlin-stdlib-'))]))
    subprocess.run([java, '-cp', classpath, 'org.jetbrains.kotlin.cli.jvm.K2JVMCompiler',
                    '-no-stdlib', '-no-reflect', '-classpath', button_classpath,
                    '-d', str(classes), str(button_file)], check=True)
    subprocess.run([javac, '-g', '-cp', classpath, '-d', str(classes), str(button_test)], check=True)
    if args.compile_only:
        return
    targets = ['TranslationPlaybackState', 'TranslationPlaybackController', 'VotCbrAudio', 'SpeechPcm', 'OriginalAudio', 'EdgeFetchQueue', *EXTRACTED]
    tests = [PACKAGE + '.' + target + 'Test' for target in [*targets, 'YandexButtonMethods', 'TranslationMixer', 'GoogleSpeech', 'GoogleWindow', 'SpeechAlignment',
            'AlignmentBoundary', 'AcousticWindow', 'OpeningLead', 'PhraseFit', 'RendererBoundary']]
    if not reseam:
        tests.append(PACKAGE + '.PreferenceChangeMethodsTest')
    subprocess.run([java, '-cp', classpath, 'org.junit.runner.JUnitCore', *tests], check=True)
    if args.mutation and not reseam:
        # Exercise the two integration seams that a controller-only mutant cannot cover.
        preference_source = generated / 'PreferenceChangeMethods.java'
        original = preference_source.read_text()
        mutations = {
            'missing-dispatch': ('if (!settingImportInProgress) onSettingChanged(setting);', ''),
            'stale-cache': ('Setting.privateSyncValueFromPreferences(setting);', ''),
        }
        try:
            for name, (before, after) in mutations.items():
                if original.count(before) != 1:
                    raise ValueError(f'Preference mutation no longer matches: {name}')
                preference_source.write_text(original.replace(before, after))
                subprocess.run([javac, '-g', '-cp', classpath, '-d', str(classes), str(preference_source)], check=True)
                result = subprocess.run([java, '-cp', classpath, 'org.junit.runner.JUnitCore', PACKAGE + '.PreferenceChangeMethodsTest'], check=False, capture_output=True, text=True)
                (output / f'preference-mutant-{name}.txt').write_text(result.stdout + result.stderr)
                if result.returncode == 0 or 'FAILURES!!!' not in result.stdout:
                    raise AssertionError(f'Preference mutant was not killed by assertions: {name}')
                print(f'Preference integration mutant killed: {name}', flush=True)
        finally:
            preference_source.write_text(original)
            subprocess.run([javac, '-g', '-cp', classpath, '-d', str(classes), str(preference_source)], check=True)
    if args.mutation:
        subprocess.run([
            java, '-cp', classpath, 'org.pitest.mutationtest.commandline.MutationCoverageReport',
            '--reportDir', str(output / 'mutation-report'),
            '--targetClasses', PACKAGE + '.YandexButtonMethods*,' + ','.join(PACKAGE + '.' + target + ('*' if target == 'YandexRequestMethods' else '') for target in targets),
            '--excludedClasses', '*Test',
            '--targetTests', ','.join(tests), '--sourceDirs', str(MAIN) + ',' + str(generated),
            '--mutators', 'ALL', '--threads', '4', '--outputFormats', 'XML,HTML',
            '--timestampedReports=false', '--avoidCallsTo', 'app.morphe.extension.shared.utils.Logger',
            '--excludedMethods', ','.join(BOUNDARY_METHODS),
        ], check=True)
        check_mutations(output / 'mutation-report/mutations.xml')


if __name__ == '__main__':
    main()
