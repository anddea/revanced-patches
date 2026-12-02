/*
 * Copyright 2026 Morphe.
 * https://github.com/MorpheApp/morphe-patches/pull/4725
 *
 * See the included NOTICE file for GPLv3 Section 7 terms that apply to this code.
 */

package app.morphe.patches.music.utils.gms

import app.morphe.extension.music.patches.bindings.DeviceFilesSearchPatch
import app.reseam.patch.before

/**
 * Device files search queries the Play Services app search index, which GmsCore does not have,
 * so it never finds anything. The media provider is searched instead, on the same executor.
 * The app still turns the returned content uris into the search results.
 */
internal fun searchDeviceFilesWithMediaProvider() {
    val executorField = DeviceFilesSearchFingerprintMatch1.field()

    DeviceFilesSearchFingerprint.before {
        val search = DeviceFilesSearchPatch.search(param(0), param(1))
        val executor = thisObject.field(executorField).cast("Ljava/util/concurrent/Executor;")
        returnValue(call(FuturesSubmitFingerprint, search, executor))
    }
}
