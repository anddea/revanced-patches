package app.morphe.patches.shared.misc.spoof

import app.morphe.patches.shared.spoof.useragent.replaceUserAgentPackageName
import app.reseam.patch.patch

fun userAgentClientSpoofPatch(originalPackageName: String) = patch {
    execute { replaceUserAgentPackageName(originalPackageName) }
}
