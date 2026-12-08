package app.morphe.patches.youtube.video.quality

import app.morphe.extension.youtube.patches.playback.quality.bindings.PrioritizeVideoQualityPatch
import app.morphe.patches.shared.VideoStreamingDataToStringFingerprint
import app.morphe.patches.shared.exactFlags
import app.morphe.patches.shared.playbackStartParametersToStringFingerprint
import app.morphe.patches.youtube.utils.extension.sharedExtensionPatch
import app.morphe.patches.youtube.utils.settings.settingsPatch
import app.reseam.patch.ExtMethod
import app.reseam.patch.FieldTarget
import app.reseam.patch.after
import app.reseam.patch.before
import app.reseam.patch.classTarget
import app.reseam.patch.dex.AccessFlags
import app.reseam.patch.dex.Opcode
import app.reseam.patch.dex.fieldRef
import app.reseam.patch.dex.opcode
import app.reseam.patch.dex.typeRef
import app.reseam.patch.field
import app.reseam.patch.method
import app.reseam.patch.patch
import app.reseam.patch.point
import app.reseam.patch.reserveLocal

private const val STREAMING_DATA_CLASS =
    "Lcom/google/protos/youtube/api/innertube/StreamingDataOuterClass\$StreamingData;"

internal val VideoStreamingDataConstructorFingerprint = method("VideoStreamingDataConstructorFingerprint") {
    inClass(classTarget("VideoStreamingDataToStringFingerprint class") { VideoStreamingDataToStringFingerprint.method.classDef })
    exactFlags(AccessFlags.PUBLIC or AccessFlags.CONSTRUCTOR)
    returns("V")
    accesses { owner(STREAMING_DATA_CLASS) }
    custom {
        instructions.any {
            it.opcode == Opcode.IGET_OBJECT && it.fieldRef?.definingClass == STREAMING_DATA_CLASS
        } && instructions.any {
            it.opcode == Opcode.IGET_OBJECT && it.fieldRef?.let { field ->
                field.definingClass == owner && field.fieldType == "Ljava/lang/String;"
            } == true
        } && instructions.any {
            (it.opcode == Opcode.NEW_INSTANCE || it.opcode == Opcode.NEW_ARRAY) && it.typeRef == "Ljava/util/ArrayList;"
        }
    }
}

private val VideoStreamingDataConstructorFingerprintMatch0 = VideoStreamingDataConstructorFingerprint.point {
    opcode(Opcode.IGET_OBJECT)
    field { owner(STREAMING_DATA_CLASS) }
}

internal val VideoStreamingDataConstructorFingerprintMatch1 = VideoStreamingDataConstructorFingerprintMatch0.next {
    opcode(Opcode.IGET_OBJECT)
    field { owner(VideoStreamingDataConstructorFingerprint.owner); type("Ljava/lang/String;") }
}

private val VideoStreamingDataConstructorFingerprintMatch2 = VideoStreamingDataConstructorFingerprintMatch1.next {
    newInstance("Ljava/util/ArrayList;")
}

internal val VideoStreamingDataConstructorFingerprintMatch3 = VideoStreamingDataConstructorFingerprintMatch2.next {
    opcode(Opcode.IGET_OBJECT)
    field { owner(STREAMING_DATA_CLASS) }
}

internal fun getPlaybackStartParametersConstructorFingerprintMatch0(initialResolutionField: FieldTarget) =
    method("getPlaybackStartParametersConstructorFingerprint") {
        inClass(classTarget("playbackStartParametersToStringFingerprint class") { playbackStartParametersToStringFingerprint.method.classDef })
        name("<init>")
        accesses {
            owner(initialResolutionField.owner)
            name(initialResolutionField.name)
            type(initialResolutionField.type)
        }
    }.point {
        opcode(Opcode.IPUT_OBJECT)
        field {
            owner(initialResolutionField.owner)
            name(initialResolutionField.name)
            type(initialResolutionField.type)
        }
    }

internal val prioritizeVideoQualityPatch = patch {
    dependsOn(
        sharedExtensionPatch,
        settingsPatch,
    )

    execute {
        overrideAdaptiveFormats(PrioritizeVideoQualityPatch.prioritizeVideoQuality)
    }
}

/** Replaces the adaptive formats of every video streaming data with what [hook] returns for its video id. */
internal fun overrideAdaptiveFormats(hook: ExtMethod) {
    val videoIdField = VideoStreamingDataConstructorFingerprintMatch1.field("videoIdField")

    // The constructor reuses the register of its instance.
    val streamingData = VideoStreamingDataConstructorFingerprint.reserveLocal(
        "streamingData",
        VideoStreamingDataConstructorFingerprint.owner,
    )
    VideoStreamingDataConstructorFingerprint.before { local(streamingData).assign(thisObject) }

    VideoStreamingDataConstructorFingerprintMatch3.captureAs("adaptiveFormats").after {
        capture("adaptiveFormats").assign(call(hook, local(streamingData).field(videoIdField), capture("adaptiveFormats")))
    }
}
