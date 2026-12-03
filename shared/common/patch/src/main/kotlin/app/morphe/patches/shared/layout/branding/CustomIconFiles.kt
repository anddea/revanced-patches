/*
 * Copyright (C) 2026 anddea
 *
 * This file is part of the revanced-patches project:
 * https://github.com/anddea/revanced-patches
 *
 * Original author(s):
 * - anddea (https://github.com/anddea)
 * - COOLak (https://github.com/COOLak)
 *
 * Licensed under the GNU General Public License v3.0.
 *
 * ------------------------------------------------------------------------
 * GPLv3 Section 7 – Additional Terms & Attribution Requirements
 * ------------------------------------------------------------------------
 *
 * This file contains substantial original work by the author(s) listed above.
 *
 * In accordance with Section 7 of the GNU General Public License v3.0,
 * the following additional terms apply to this file:
 *
 * 1. Source Credit Preservation (Section 7(b)): This specific copyright notice
 *    and the list of original authors above must be preserved in any copy
 *    or derivative work. You may add your own copyright notice below it,
 *    but you may not remove the original one.
 *
 * 2. Origin & Modification Marking (Section 7(c)): Modified versions must be
 *    clearly marked as such (e.g., by adding a "Modified by" line or a new
 *    copyright notice) and must not be misrepresented as the original work.
 *
 * 3. Version Control Attribution (Section 7(b)): Any ports or substantial
 *    modifications must retain historical authorship credit in version control
 *    systems (e.g., Git), listing original author(s) appropriately and
 *    modifiers as committers or co-authors.
 *
 * 4. User Interface Attribution (Section 7(b)): Any works containing or
 *    derived from this material must maintain a visible credit or
 *    acknowledgment to the original author(s) within the application's
 *    user interface (e.g., in an "About" or "Credits" section).
 */

package app.morphe.patches.shared.layout.branding

import java.io.File
import java.nio.file.Files

internal enum class CustomIconRole { HEADER, SPLASH, LAUNCHER }

/**
 * Adapts the pre-Reseam recursive scan and filename matching to indexed OptionPath reads,
 * where requesting a missing file fails the patch invocation.
 */
internal class CustomIconFiles(root: File) {
    private val files: Map<String, String>
    val resourceDirectories: List<String>

    init {
        // Do not follow directory symlinks: a pack can contain cycles. Reads still go through
        // OptionPath, which enforces that the resolved source stays inside the selected folder.
        val candidates = Files.walk(root.toPath()).use { paths ->
            paths.iterator().asSequence()
                .filter { Files.isRegularFile(it) }
                .map { root.toPath().relativize(it).toFile().invariantSeparatorsPath }
                .sortedWith(compareBy<String> { it.count { char -> char == '/' } }.thenBy { it })
                .toList()
        }
        files = buildMap {
            candidates.forEach { relative ->
                val parts = relative.split('/')
                val directory = parts.getOrNull(parts.lastIndex - 1) ?: return@forEach
                if (directory != "drawable" && !directory.startsWith("drawable-") &&
                    directory != "mipmap" && !directory.startsWith("mipmap-")) return@forEach
                val resourcePath = "$directory/${parts.last()}"
                // Prefer a shallower resource, then the first path alphabetically.
                if (resourcePath !in this) put(resourcePath, relative)
            }
        }
        resourceDirectories = files.keys.map { it.substringBefore('/') }.distinct().sorted()
    }

    fun findFile(relativePath: String): String? = files[relativePath]

    fun findIcon(directory: String, resourceNames: List<String>): String? =
        findIcon(directory, resourceNames, extensions)

    private fun findIcon(directory: String, resourceNames: List<String>, extensions: List<String>): String? {
        val candidates = files.keys.filter { it.substringBefore('/') == directory }
        // Prefer a recognized full filename before accepting a normalized project alias.
        resourceNames.distinct().forEach { name ->
            extensions.forEach { extension ->
                candidates.firstOrNull { it.substringAfter('/').equals("$name.$extension", ignoreCase = true) }
                    ?.let { return files.getValue(it) }
            }
        }
        resourceNames.map(::normalizedKey).distinct().forEach { key ->
            extensions.forEach { extension ->
                candidates.firstOrNull {
                    val file = File(it)
                    file.extension.equals(extension, ignoreCase = true) && normalizedKey(file.nameWithoutExtension) == key
                }?.let { return files.getValue(it) }
            }
        }
        return null
    }

    fun findArtwork(
        directory: String,
        targetName: String,
        sourceName: String,
        role: CustomIconRole,
    ): String? = findByRole(directory, listOf(targetName, sourceName), role, listOf("png"), sourceName)

    fun findLauncher(directory: String, resourceNames: List<String>): String? =
        findByRole(directory, resourceNames, CustomIconRole.LAUNCHER, extensions)

    fun findSplashAnimation(directory: String, resourceNames: List<String>): String? =
        findByRole(directory, resourceNames, CustomIconRole.SPLASH, listOf("xml"))

    private fun findByRole(
        directory: String,
        resourceNames: List<String>,
        role: CustomIconRole,
        extensions: List<String>,
        variant: String = "",
    ): String? {
        // Preserve exact and normalized name priority before trying arbitrary pack filenames.
        findIcon(directory, resourceNames, extensions)?.let { return it }
        val keyword = role.name.lowercase()
        val expected = variant.lowercase()
        extensions.forEach { extension ->
            files.keys.firstOrNull { relative ->
                val file = File(relative)
                val name = file.nameWithoutExtension.lowercase()
                relative.substringBefore('/') == directory &&
                    file.extension.equals(extension, ignoreCase = true) && keyword in name &&
                    // A broad header match must still select the correct theme and wordmark.
                    (role != CustomIconRole.HEADER || headerVariants.all { (it in name) == (it in expected) })
            }?.let { return files.getValue(it) }
        }
        return null
    }

    private fun normalizedKey(name: String): String {
        val parts = name.lowercase().split('_').filter(String::isNotEmpty)
        var start = 0
        while (parts.getOrNull(start) in prefixes) start++
        val end = parts.size - if (parts.lastOrNull() == "custom") 1 else 0
        return if (start < end) parts.subList(start, end).joinToString("_") else ""
    }

    private companion object {
        val extensions = listOf("xml", "png")
        val headerVariants = listOf("premium", "light", "dark")
        val prefixes = setOf("morphe", "revanced", "rvx")
    }
}
