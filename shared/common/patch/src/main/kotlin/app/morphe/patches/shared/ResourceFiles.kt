package app.morphe.patches.shared

import app.reseam.patch.PatchRuntime
import app.reseam.patch.ResourceScope

private object BundledResources

/** Adds the ids [xml] declares with `@+id/`, and returns it with the plain `@id/` references compiled XML resolves. */
fun ResourceScope.declareIds(xml: String): String {
    Regex("@\\+id/(\\w+)").findAll(xml).forEach { addId(it.groupValues[1]) }
    return xml.replace("@+id/", "@id/")
}

/** A file the bundle ships under `/<sourceDirectory>/<path>`, or null when it ships none. */
fun bundledResourceOrNull(sourceDirectory: String, path: String): ByteArray? =
    BundledResources::class.java.getResource("/$sourceDirectory/$path")?.readBytes()

/** A file the bundle ships under `/<sourceDirectory>/<path>`. */
fun bundledResource(sourceDirectory: String, path: String): ByteArray =
    bundledResourceOrNull(sourceDirectory, path) ?: error("$sourceDirectory/$path is missing")

/**
 * Morphe's `copyResources`: adds each bundled file `/<sourceDirectory>/<directory>/<file>` as a resource,
 * typed and qualified by its directory, such as `drawable-xxhdpi`. Like Morphe, it skips a file the bundle
 * does not ship, since icon sets list files only some of their densities have.
 */
fun ResourceScope.copyResources(sourceDirectory: String, directory: String, vararg files: String) =
    files.forEach { file ->
        val path = "$directory/$file"
        val data = (bundledResourceOrNull(sourceDirectory, path) ?: return@forEach).let {
            if (file.endsWith(".xml")) declareIds(it.decodeToString()).encodeToByteArray() else it
        }
        addFile(
            directory.substringBefore('-'),
            file.substringBeforeLast('.'),
            "res/$path",
            data,
            directory.substringAfter('-', ""),
        )
    }

/** Adds resource [copy] of [type] with the compiled file of [source]. */
fun PatchRuntime.copyResourceFile(type: String, source: String, copy: String) {
    val path = "res/$type/$copy.xml"
    files.write(path, requireNotNull(files.read(resources.path(type, source))))
    resources.addFile(type, copy, path)
}
