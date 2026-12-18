package app.morphe.extension.youtube.patches.utils;

import android.app.ActivityManager;
import android.app.Application;
import android.content.Context;
import android.os.Build;
import android.os.Process;

import app.morphe.extension.shared.utils.Logger;
import app.morphe.extension.youtube.settings.MiscellaneousSettings;
import app.reseam.runtime.Export;

import java.io.File;
import java.io.IOException;
import java.nio.file.FileVisitResult;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.SimpleFileVisitor;
import java.nio.file.attribute.BasicFileAttributes;
import java.util.List;
import java.util.concurrent.atomic.AtomicBoolean;

/** Clears temporary files before YouTube initializes its caches. */
public final class StartupCachePatch {
    private static final AtomicBoolean initialized = new AtomicBoolean();

    private StartupCachePatch() { }

    @Export
    public static void initialize(Context context) {
        // Consume the first call even when disabled: toggling the setting must wait for a cold start.
        if (!initialized.compareAndSet(false, true)) return;
        try {
            // Application.onCreate also runs in secondary processes. Never clear their live caches.
            if (!context.getApplicationInfo().processName.equals(processName(context))
                    || !MiscellaneousSettings.clearCacheOnStartup.getValue()) return;

            // Synchronous by design: finish before YouTube's Application.onCreate continues.
            clearDirectory(context.getCacheDir());
            File[] externalCaches = context.getExternalCacheDirs();
            if (externalCaches != null) {
                for (File directory : externalCaches) clearDirectory(directory);
            }
        } catch (Exception ex) {
            Logger.printException(() -> "Could not clear startup cache", ex);
        }
    }

    private static String processName(Context context) {
        if (Build.VERSION.SDK_INT >= 28) return Application.getProcessName();
        ActivityManager manager = (ActivityManager) context.getSystemService(Context.ACTIVITY_SERVICE);
        if (manager != null) {
            List<ActivityManager.RunningAppProcessInfo> processes = manager.getRunningAppProcesses();
            if (processes != null) {
                for (ActivityManager.RunningAppProcessInfo process : processes) {
                    if (process.pid == Process.myPid()) return process.processName;
                }
            }
        }
        return null; // Skip deletion if the main process cannot be identified.
    }

    private static void clearDirectory(File directory) {
        if (directory == null) return;
        Path root = directory.toPath();
        try {
            // No FOLLOW_LINKS: a symlink inside cache must never lead deletion outside cache.
            Files.walkFileTree(root, new SimpleFileVisitor<Path>() {
                private void delete(Path path) {
                    try {
                        Files.deleteIfExists(path);
                    } catch (IOException ex) {
                        Logger.printException(() -> "Could not delete cache entry: " + path, ex);
                    }
                }

                @Override
                public FileVisitResult visitFile(Path file, BasicFileAttributes attributes) {
                    delete(file);
                    return FileVisitResult.CONTINUE;
                }

                @Override
                public FileVisitResult visitFileFailed(Path file, IOException ex) {
                    Logger.printException(() -> "Could not visit cache entry: " + file, ex);
                    return FileVisitResult.CONTINUE;
                }

                @Override
                public FileVisitResult postVisitDirectory(Path dir, IOException ex) {
                    if (!dir.equals(root)) delete(dir); // Keep the cache root itself.
                    return FileVisitResult.CONTINUE;
                }
            });
        } catch (IOException ex) {
            Logger.printException(() -> "Could not clear cache directory: " + directory, ex);
        }
    }
}
