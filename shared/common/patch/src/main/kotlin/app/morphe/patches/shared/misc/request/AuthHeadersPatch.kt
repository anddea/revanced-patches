/*
 * Copyright (C) 2026 lavinhoque33
 * Licensed under the GNU General Public License v3.0.
 */
package app.morphe.patches.shared.misc.request

import app.morphe.extension.shared.innertube.utils.bindings.AuthUtils
import app.reseam.patch.patch

// Captures the app's own auth headers for requests made from the extension, e.g. fetching a whole playlist.
val authHeadersPatch = patch {
    dependsOn(buildRequestPatch)
    execute {
        hookBuildRequest(AuthUtils.setRequestHeaders)
    }
}
