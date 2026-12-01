package app.morphe.patches.shared.drawable

import app.morphe.extension.music.patches.utils.bindings.DrawableColorPatch as MusicDrawableColorPatch
import app.morphe.extension.youtube.ambientlight.bindings.AmbientLightController
import app.morphe.extension.youtube.patches.general.bindings.SnackBarPatch
import app.morphe.extension.youtube.patches.player.bindings.SeekbarColorPatch
import app.morphe.extension.youtube.patches.utils.bindings.DrawableColorPatch as YouTubeDrawableColorPatch
import app.morphe.patches.shared.inMorpheOrder
import app.reseam.patch.ExtMethod
import app.reseam.patch.RunList
import app.reseam.patch.before
import app.reseam.patch.patch
import app.reseam.patch.points
import app.reseam.patch.reserveLocal

private class DrawableColorHook(val hook: ExtMethod, val passDrawable: Boolean)

private val drawableColorObservers = RunList<ExtMethod>()

private val drawableColorHooks = RunList<DrawableColorHook>()

private val morpheOrder = listOf(
    SnackBarPatch.getLithoColor,
    AmbientLightController.getLithoColor,
    SeekbarColorPatch.getLithoColor,
    YouTubeDrawableColorPatch.getLithoColor,
    MusicDrawableColorPatch.getLithoColor,
)

val drawableColorHookPatch = patch {
    afterDependents {
        val hooks = drawableColorHooks.values.inMorpheOrder(morpheOrder) { it.hook }

        val observers = drawableColorObservers.values

        // The method reuses the register of the drawable before it sets the color.
        val drawable = if (observers.isNotEmpty() || hooks.any { it.passDrawable }) {
            DrawableColorFingerprint.reserveLocal("drawable", "Landroid/graphics/drawable/Drawable;").also {
                DrawableColorFingerprint.before { local(it).assign(thisObject) }
            }
        } else null

        val setColor = DrawableColorFingerprint.points { invokeVirtual { name("setColor") } }.all.last()
        setColor.captureArgumentAs("color", 1).before {
            hooks.forEach {
                val color = capture("color")
                color.assign(
                    if (it.passDrawable) call(it.hook, local(drawable!!), color) else call(it.hook, color)
                )
            }
            observers.forEach { call(it, local(drawable!!), capture("color")) }
        }
    }
}

fun addDrawableColorHook(
    hook: ExtMethod,
    passDrawable: Boolean = false,
) = drawableColorHooks.add(DrawableColorHook(hook, passDrawable))

fun addDrawableColorObserver(observer: ExtMethod) = drawableColorObservers.add(observer)
