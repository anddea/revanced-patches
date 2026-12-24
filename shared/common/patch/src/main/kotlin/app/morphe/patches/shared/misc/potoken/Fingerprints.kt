/*
 * Copyright 2026 Morphe.
 * https://github.com/MorpheApp/morphe-patches/pull/2618
 *
 * Portions of this file are modified by anddea:
 * Copyright (C) 2026 anddea
 * https://github.com/anddea/revanced-patches
 *
 * See the included NOTICE file for GPLv3 Section 7 terms that apply to this code.
 */

package app.morphe.patches.shared.misc.potoken

import app.reseam.patch.MethodRefMatch
import app.reseam.patch.method
import app.reseam.patch.methods
import app.reseam.patch.point

private val bundlePutString: MethodRefMatch.() -> Unit = {
    owner("Landroid/os/Bundle;")
    name("putString")
    params("Ljava/lang/String;", "Ljava/lang/String;")
    returns("V")
}

internal val acquireUnstableContentProviderClient: MethodRefMatch.() -> Unit = {
    owner("Landroid/content/ContentResolver;")
    name("acquireUnstableContentProviderClient")
    params("Landroid/net/Uri;")
    returns("Landroid/content/ContentProviderClient;")
}

private val contentResolverCall: MethodRefMatch.() -> Unit = {
    owner("Landroid/content/ContentResolver;")
    name("call")
    params("Landroid/net/Uri;", "Ljava/lang/String;", "Ljava/lang/String;", "Landroid/os/Bundle;")
    returns("Landroid/os/Bundle;")
}

internal val ServiceBindIntentUtilsFingerprint = methods("ServiceBindIntentUtilsFingerprint") {
    strings("serviceActionBundleKey")
    calls(bundlePutString)
    calls(acquireUnstableContentProviderClient)
}

internal val ServiceBindIntentUtilsFingerprintMatch1 = ServiceBindIntentUtilsFingerprint.single().point {
    string("serviceActionBundleKey")
    then(within = 6) { invokeVirtual(bundlePutString) }
}

internal val LegacyServiceBindIntentUtilsFingerprint = method("LegacyServiceBindIntentUtilsFingerprint") {
    strings("serviceActionBundleKey")
    calls(bundlePutString)
    calls(contentResolverCall)
}

internal val LegacyServiceBindIntentUtilsFingerprintMatch1 = LegacyServiceBindIntentUtilsFingerprint.point {
    string("serviceActionBundleKey")
    then(within = 6) { invokeVirtual(bundlePutString) }
}

internal val LegacyServiceBindIntentUtilsFingerprintMatch2 = LegacyServiceBindIntentUtilsFingerprint.point {
    string("serviceActionBundleKey")
    then(within = 6) { invokeVirtual(bundlePutString) }
    then(within = 11) { invokeVirtual(contentResolverCall) }
}
