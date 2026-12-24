package app.morphe.patches.youtube.utils.fix.contentprovider

import app.morphe.extension.youtube.patches.bindings.FixContentProviderPatch
import app.morphe.patches.youtube.utils.extension.sharedExtensionPatch
import app.reseam.patch.before
import app.reseam.patch.patch

/**
 * Injects a null content provider map value, so the ConcurrentMap crash can be reproduced reliably.
 */
val contentProviderNullMapEntryReproPatch = patch {
    dependsOn(
        sharedExtensionPatch
    )

    execute {
        UnstableContentProviderFingerprintMatch0.captureArgumentAs("map", 1).before {
            FixContentProviderPatch.addNullMapEntry(capture("map"))
        }
    }
}

/**
 * Fixes crashing for some users with a beta release where the YouTube content provider uses null map values.
 * It unknown if this crash can happen on stable releases.
 */
val fixContentProviderPatch = patch {
    dependsOn(
        sharedExtensionPatch,
        contentProviderNullMapEntryReproPatch,
    )

    execute {
        UnstableContentProviderFingerprintMatch0.captureArgumentAs("map", 1).before {
            FixContentProviderPatch.removeNullMapEntries(capture("map"))
        }
    }
}
