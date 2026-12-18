"""Compile the patch's drawable replacement loop with a fake resource table."""
import os
import subprocess
import tempfile
from pathlib import Path

root = Path(__file__).resolve().parents[2]
patch = root / "apps/youtube/patch/src/main"
source = (patch / "kotlin/app/morphe/patches/youtube/layout/actionbuttons/ShortsActionButtonsPatch.kt").read_text()
gradle = Path(os.environ.get("GRADLE_USER_HOME", Path.home() / ".gradle"))
lib = next((gradle / "wrapper/dists").glob("gradle-9.9.4-bin/*/gradle-*/lib"))
stdlib = next(lib.glob("kotlin-stdlib-*.jar"))
fixture = """
import java.io.File

data class Entry(val path: String, val qualifiers: String)
class PatchRuntime {
    val resources = this
    val files = this
    val written = mutableMapOf<String, ByteArray>()
    fun exists(type: String, name: String) = name.startsWith("youtube_shorts_")
    fun files(type: String, name: String): List<Entry> {
        if (name == "youtube_shorts_alias") {
            error("invalid resource entry: drawable/$name is not file-backed: its value is of kind 0x01, not a string")
        }
        if (name == "youtube_shorts_error") error("read failure")
        return listOf(Entry("$name.webp", "xhdpi-v4"), Entry("$name.xml", "xhdpi"))
    }
    fun write(path: String, bytes: ByteArray) { written[path] = bytes }
}
fun bundledResourceOrNull(dir: String, file: String) =
    File("$dir/$file").takeIf { it.isFile }?.readBytes()
"""
fixture += source[source.index("private val sizeArray"):source.index("/** Adds each alias")]
fixture += source[source.index("private fun PatchRuntime.replaceWebp"):source.index('@Suppress("unused")')]
fixture += source[source.index("internal enum class ShortsActionButtons"):]
fixture += """
fun main() {
    val iconType = "round"
    val is_19_36_or_greater = true
    with(PatchRuntime()) {
"""
fixture += source[source.index("        val sourceResourceDirectory"):source.index("        resources.copyResources(")]
fixture += """
        val expected = mapOf(
            "thumbs_up_outline" to "like_off", "thumbs_up_fill" to "like_on",
            "thumbs_down_outline" to "dislike_off", "thumbs_down_fill" to "dislike_on",
            "comment_outline" to "comment", "share_outline" to "share", "remix_outline" to "remix"
        )
        for ((compact, old) in expected) {
            val name = "youtube_shorts_${compact}_28dp.webp"
            val file = if (old == "remix") "ic_remix_filled_white" else "ic_right_$old"
            val bytes = File("$sourceResourceDirectory/drawable-xhdpi/${file}_shadowed.webp").readBytes()
            check(written[name]?.contentEquals(bytes) == true) { "Missed $name" }
        }
        check(written.keys.count { it.endsWith("_32dp.webp") } == 7)
        replaceWebp("youtube_shorts_alias", emptyMap())
        check(runCatching { replaceWebp("youtube_shorts_error", emptyMap()) }.exceptionOrNull()?.message == "read failure")
        check(written.size == 14)
    }
}
"""
with tempfile.TemporaryDirectory() as directory:
    kt = Path(directory) / "Icons.kt"
    kt.write_text(fixture)
    subprocess.run(["java", "-cp", str(lib / "*"), "org.jetbrains.kotlin.cli.jvm.K2JVMCompiler",
                    "-no-reflect", "-no-stdlib", "-classpath", str(stdlib), "-d", directory, kt], check=True)
    subprocess.run(["java", "-cp", os.pathsep.join([directory, str(stdlib)]), "IconsKt"],
                   cwd=patch / "resources", check=True)
