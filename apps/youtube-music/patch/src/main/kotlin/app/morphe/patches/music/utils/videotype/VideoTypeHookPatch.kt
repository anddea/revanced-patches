package app.morphe.patches.music.utils.videotype

import app.morphe.extension.music.patches.utils.bindings.VideoTypeHookPatch
import app.reseam.patch.before
import app.reseam.patch.dex.Opcode
import app.reseam.patch.dex.methodRef
import app.reseam.patch.patch

@Suppress("unused")
val videoTypeHookPatch = patch {
    execute {
        val enumClass = videoTypeGetEnum.instruction.methodRef!!.definingClass
        val defaultVideoType = videoTypeGetEnum.next {
            opcode(Opcode.SGET_OBJECT)
            field { type(enumClass) }
        }.field()

        videoTypeGetEnum.next { resultOf() }
            .captureAs("videoType")
            .next { opcode(Opcode.IF_NEZ) }
            .before {
                val videoType = capture("videoType")
                whenNull(videoType) { videoType.assign(staticField(defaultVideoType)) }
                VideoTypeHookPatch.setVideoType(videoType)
            }
    }
}
