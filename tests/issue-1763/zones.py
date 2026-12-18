"""Run the production fullscreen hit zones across watch-page layout changes."""
import os
import subprocess
import tempfile
from pathlib import Path

root = Path(__file__).resolve().parents[2]
swipe = root / 'shared/common/src/main/java/app/morphe/extension/youtube/swipecontrols'
src = (swipe / 'controller/SwipeZonesController.kt').read_text()
deps = root / 'build/translation-playback-tests/dependencies'
java = Path(os.environ['JAVA_HOME']) / 'bin/java'
bounds = src[src.index('    private val effectiveSwipeRect'):src.index('    private val horizontalInnerDeadZone')]
bounds = bounds[:bounds.rfind('/**')]
listeners = src[src.index('    private fun maybeAttachPlayerBoundsListener()'):] if 'fun maybeAttachPlayerBoundsListener' in src else '}'
fixture = """
import app.morphe.extension.youtube.swipecontrols.misc.Rectangle
import kotlin.math.*
class View(var width:Int, var height:Int, val x:Float=0f, val y:Float=0f, val shift:Int=0) {
    fun addOnLayoutChangeListener(listener:(View,Int,Int,Int,Int,Int,Int,Int,Int)->Unit) {}
    fun getLocationInWindow(out:IntArray) {out[0]=shift+x.toInt();out[1]=y.toInt()}
}
class Host(var overlay:View?) {
    @Suppress("UNCHECKED_CAST")
    fun <T> findViewById(id:Int):T? = overlay as T?
}
class Zones(val host:Host) {
    val sizeAdjustableOverlayId=1
    val locationInWindow=IntArray(2)
    val _20dp=20; val _40dp=40; val _80dp=80
    val config=this; var usesInlineGestures=false
    val verticalSwipeZoneSize=25
    var inlineSwipeRect:Rectangle?=null
    var offlineSwipeRect:Rectangle?=null
    var playerRect:Rectangle?=null
    val EMPTY_RECT=Rectangle(0,0,0,0)
    fun fallbackScreenRect()=Rectangle(0,0,2340,1080)
""" + bounds + listeners + """
fun main() {
    val host=Host(View(1080,500))
    val zones=Zones(host)
    check(zones.right.right==1080)
    host.overlay=View(2340,1080)
    println("after replace "+zones.right)
    check(zones.right.right==2340 && zones.left.bottom>900)
    host.overlay=View(0,0)
    check(zones.right.right==2340 && zones.left.height>0)
    host.overlay=View(1600,1080,shift=300)
    check(zones.left.left==320 && zones.right.right==1900)
    host.overlay=null
    check(zones.right.right==2340)
    zones.usesInlineGestures=true
    check(zones.right.height==0)
    zones.offlineSwipeRect=Rectangle(5,6,700,400)
    check(zones.right.right==705)
    println("OK fullscreen, rebind, zero size, panel, missing, inline, offline")
}
"""
with tempfile.TemporaryDirectory() as tmp:
    kt = Path(tmp) / 'Zones.kt'
    kt.write_text(fixture)
    cp = os.pathsep.join(map(str, deps.glob('*.jar')))
    subprocess.run([java, '-cp', cp, 'org.jetbrains.kotlin.cli.jvm.K2JVMCompiler', '-no-stdlib',
                    '-no-reflect', '-classpath', os.pathsep.join([str(next(deps.glob('kotlin-stdlib-*.jar'))),
                    str(Path(os.environ['ANDROID_HOME'])/'platforms/android-35/android.jar')]), '-d', tmp, kt, swipe/'misc/Rectangle.kt', swipe/'misc/Point.kt'], check=True)
    subprocess.run([java, '-cp', tmp + os.pathsep + cp, 'ZonesKt'], check=True)
