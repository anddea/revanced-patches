package app.morphe.patches.shared.gms

import app.morphe.patches.shared.exactFlags
import app.morphe.patches.shared.paramsLike
import app.reseam.patch.dex.AccessFlags
import app.reseam.patch.dex.Opcode
import app.reseam.patch.dex.opcode
import app.reseam.patch.dex.stringValue
import app.reseam.patch.method
import app.reseam.patch.methods

internal val castContextFetchFingerprint = method("castContextFetchFingerprint") {
    strings("Error fetching CastContext.")
}

internal val droidGuardSignatureFingerprint = method("droidGuardSignatureFingerprint") {
    returns("Z")
    strings(
        "SHA-256",
        "Failed to verify signatures"
    )
}

internal val gmsServiceBrokerFingerprint = method("gmsServiceBrokerFingerprint") {
    returns("V")
    strings("mServiceBroker is null, client disconnected")
}

internal val googlePlayUtilityFingerprint = method("googlePlayUtilityFingerprint") {
    returns("I")
    exactFlags(AccessFlags.PUBLIC or AccessFlags.STATIC)
    paramsLike("L", "I")
    strings(
        "This should never happen.",
        "MetadataValueReader",
    )
}

internal val serviceCheckFingerprint = method("serviceCheckFingerprint") {
    returns("V")
    exactFlags(AccessFlags.PUBLIC or AccessFlags.STATIC)
    paramsLike("L", "I")
    strings("Google Play Services not available")
}

internal val sslGuardFingerprint = method("sslGuardFingerprint") {
    returns("V")
    exactFlags(AccessFlags.PUBLIC or AccessFlags.FINAL)
    strings("Cannot initialize SslGuardSocketFactory will null")
}

internal val eCatcherFingerprint = methods("eCatcherFingerprint") {
    returns("V")
    opcode(Opcode.NEW_ARRAY)
    strings("ECatcher disabled: level: %s, category: %s, message: %s")
    hasParam("Ljava/util/function/Function;")
}

internal val primesApiFingerprint = method("primesApiFingerprint") {
    returns("V")
    strings("PrimesApiImpl.java")
    name("<init>")
}

internal val primesBackgroundInitializationFingerprint = method("primesBackgroundInitializationFingerprint") {
    opcode(Opcode.NEW_INSTANCE)
    stringsStartingWith("Primes init triggered from background in package:")
    custom {
        instructions.any {
            it.opcode == Opcode.CONST_STRING &&
                    it.stringValue?.startsWith("Primes init triggered from background in package:") == true
        }
    }
}

internal val primesLifecycleEventFingerprint = method("primesLifecycleEventFingerprint") {
    exactFlags(AccessFlags.PRIVATE or AccessFlags.FINAL)
    returns("V")
    params()
    opcode(Opcode.NEW_INSTANCE)
    stringsStartingWith("Primes did not observe lifecycle events in the expected order.")
    custom {
        instructions.any {
            it.opcode == Opcode.CONST_STRING &&
                    it.stringValue?.startsWith("Primes did not observe lifecycle events in the expected order.") == true
        }
    }
}

internal val primeMethodFingerprint = methods("primeMethodFingerprint") {
    strings("com.google.android.GoogleCamera", "com.android.vending")
}
