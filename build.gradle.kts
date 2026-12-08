import java.net.URI
import java.security.MessageDigest

tasks.named("kotlinStdlib") {
    // R8 can strip this marker from its own output, but the separately dexed
    // extensions retain it on classes such as okhttp3.Headers.
    withGroovyBuilder {
        @Suppress("UNCHECKED_CAST")
        val rules = getProperty("rules") as Property<String>
        rules.set(rules.get() + "\n-keep interface app.reseam.kotlin.rvx_patches.jvm.internal.markers.KMappedMarker")
    }
}

fun downloadTask(name: String, url: String, sha256: String, output: Provider<RegularFile>) =
    tasks.register(name) {
        inputs.property("url", url)
        inputs.property("sha256", sha256)
        outputs.file(output)
        doLast {
            val bytes = URI(url).toURL().readBytes()
            val digest = MessageDigest.getInstance("SHA-256").digest(bytes).joinToString("") { "%02x".format(it) }
            check(digest == sha256) { "$url has SHA-256 $digest, expected $sha256" }
            output.get().asFile.writeBytes(bytes)
        }
    }

val keyringVersion = "1.2.0"
val keyringSha256 = "c5bf480cfb0dce1405c27ed7b3c62da8be5e97b23e07131c272a1279e46b8675"
val localKeyring = providers.gradleProperty("reseam.keyringApk")
val keyringApk =
    if (localKeyring.isPresent)
        tasks.register<Copy>("localKeyring") {
            from(localKeyring)
            rename { "keyring.apk" }
            into(layout.buildDirectory.dir("keyring"))
        }
    else
        downloadTask(
            "downloadKeyring",
            "https://cdn.reseam.app/keyring/v$keyringVersion/reseam-keyring.apk",
            keyringSha256,
            layout.buildDirectory.file("keyring/keyring.apk"),
        )

reseamBundle {
    resources.from(keyringApk)
}
