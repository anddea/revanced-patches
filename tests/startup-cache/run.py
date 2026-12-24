#!/usr/bin/env python3
"""Run the production startup hook against real temporary cache trees in fresh JVMs."""
from pathlib import Path
import subprocess
import tempfile

ROOT = Path(__file__).resolve().parents[2]
FILES = {
    'app/reseam/runtime/Export.java': 'package app.reseam.runtime; public @interface Export {}',
    'app/morphe/extension/shared/utils/Logger.java': 'package app.morphe.extension.shared.utils; public class Logger { public static void printException(java.util.function.Supplier<String> s, Exception e) {} }',
    'app/morphe/extension/youtube/settings/MiscellaneousSettings.java': 'package app.morphe.extension.youtube.settings; public class MiscellaneousSettings { public static final Value clearCacheOnStartup = new Value(); public static class Value { public boolean enabled; public boolean getValue() { return enabled; } } }',
    'android/os/Build.java': 'package android.os; public class Build { public static class VERSION { public static int SDK_INT = 28; } }',
    'android/os/Process.java': 'package android.os; public class Process { public static int myPid() { return 42; } }',
    'android/app/Application.java': 'package android.app; public class Application { public static String name = "youtube"; public static String getProcessName() { return name; } }',
    'android/app/ActivityManager.java': '''package android.app; public class ActivityManager {
        public static class RunningAppProcessInfo { public int pid = 42; public String processName = Application.name; }
        public java.util.List<RunningAppProcessInfo> getRunningAppProcesses() { return java.util.List.of(new RunningAppProcessInfo()); }
    }''',
    'android/content/pm/ApplicationInfo.java': 'package android.content.pm; public class ApplicationInfo { public String processName = "youtube"; }',
    'android/content/Context.java': '''package android.content; public class Context {
        public static final String ACTIVITY_SERVICE = "activity";
        public java.io.File internal; public java.io.File external;
        public Object getSystemService(String name) { return new android.app.ActivityManager(); }
        public android.content.pm.ApplicationInfo getApplicationInfo() { return new android.content.pm.ApplicationInfo(); }
        public java.io.File getCacheDir() { return internal; }
        public java.io.File[] getExternalCacheDirs() { return new java.io.File[]{null, external}; }
    }''',
    'StartupCacheTest.java': '''
import java.nio.file.*;
import app.morphe.extension.youtube.patches.utils.StartupCachePatch;
import app.morphe.extension.youtube.settings.MiscellaneousSettings;
public class StartupCacheTest {
    static void check(boolean condition, String message) { if (!condition) throw new AssertionError(message); }
    public static void main(String[] args) throws Exception {
        String mode = args[0];
        Path base = Path.of(args[1]);
        Path cache = Files.createDirectories(base.resolve("cache/nested"));
        Path internal = cache.getParent();
        Path external = Files.createDirectory(base.resolve("external"));
        Path outside = Files.writeString(base.resolve("preferences"), "keep");
        Files.writeString(cache.resolve("video"), "cached");
        Files.writeString(external.resolve("image"), "cached");
        Files.createSymbolicLink(internal.resolve("link"), base);
        android.content.Context context = new android.content.Context();
        context.internal = internal.toFile(); context.external = external.toFile();
        MiscellaneousSettings.clearCacheOnStartup.enabled = !mode.equals("disabled");
        if (mode.equals("secondary")) android.app.Application.name = "youtube:service";
        if (mode.equals("legacy")) android.os.Build.VERSION.SDK_INT = 26;
        if (mode.equals("unknown")) android.app.Application.name = null;
        if (mode.equals("concurrent")) {
            Thread[] firstCalls = new Thread[20];
            for (int i = 0; i < firstCalls.length; i++) {
                firstCalls[i] = new Thread(() -> StartupCachePatch.initialize(context));
                firstCalls[i].start();
            }
            for (Thread thread : firstCalls) thread.join();
        } else {
            StartupCachePatch.initialize(context);
        }
        boolean clear = mode.equals("enabled") || mode.equals("legacy") || mode.equals("concurrent");
        check(Files.exists(cache.resolve("video")) != clear, "internal cache behavior");
        check(Files.exists(external.resolve("image")) != clear, "external cache behavior");
        check(Files.exists(internal) && Files.exists(external), "cache roots preserved");
        check(Files.readString(outside).equals("keep"), "files outside cache preserved through symlink");
        Path sentinel = Files.writeString(internal.resolve("new-cache"), "keep");
        MiscellaneousSettings.clearCacheOnStartup.enabled = true;
        Thread[] threads = new Thread[20];
        for (int i = 0; i < threads.length; i++) { threads[i] = new Thread(() -> StartupCachePatch.initialize(context)); threads[i].start(); }
        for (Thread thread : threads) thread.join();
        check(Files.exists(sentinel), "repeat/concurrent calls and mid-process enabling never clear again");
        System.out.println("PASS: " + mode);
    }
}''',
}
with tempfile.TemporaryDirectory() as temp:
    work = Path(temp)
    sources = [str(ROOT / 'shared/common/src/main/java/app/morphe/extension/youtube/patches/utils/StartupCachePatch.java')]
    for name, content in FILES.items():
        target = work / name
        target.parent.mkdir(parents=True, exist_ok=True)
        target.write_text(content)
        sources.append(str(target))
    subprocess.run(['javac', '-d', str(work), *sources], check=True)
    for mode in ['disabled', 'enabled', 'concurrent', 'secondary', 'legacy', 'unknown']:
        directory = work / mode
        directory.mkdir()
        subprocess.run(['java', '-cp', str(work), 'StartupCacheTest', mode, str(directory)], check=True)
