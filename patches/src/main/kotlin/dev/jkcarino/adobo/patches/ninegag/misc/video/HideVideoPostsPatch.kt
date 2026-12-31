package dev.jkcarino.adobo.patches.ninegag.misc.video

import app.morphe.patcher.extensions.InstructionExtensions.addInstructions
import app.morphe.patcher.extensions.InstructionExtensions.getInstruction
import app.morphe.patcher.patch.booleanOption
import app.morphe.patcher.patch.patch
import app.morphe.patcher.util.smali.ExternalLabel
import com.android.tools.smali.dexlib2.iface.instruction.OneRegisterInstruction
import dev.jkcarino.adobo.patches.ninegag.shared.COMPATIBILITY_NINEGAG
import java.util.logging.Logger

@Suppress("unused")
val hideVideoPostsPatch = patch(
    name = "Hide video posts",
    description = "Hides video and GIF posts from the feed."
) {
    compatibleWith(COMPATIBILITY_NINEGAG)

    val hideVideoPosts by booleanOption(
        key = "hideVideoPosts",
        default = true,
        title = "Hide video posts"
    )

    val hideGifPosts by booleanOption(
        key = "hideGifPosts",
        default = true,
        title = "Hide GIF posts"
    )

    execute {
        if (hideVideoPosts != true && hideGifPosts != true) {
            return@execute Logger
                .getLogger(this::class.java.name)
                .info("Both hide options are disabled. No changes applied.")
        }

        val isVideoPostMethod = IsVideoPostFingerprint.originalMethod
        val wrapperType = isVideoPostMethod.definingClass

        val feedFingerprint =
            videoFeedTransformFingerprint(VideoPostWrapperFactoryFingerprint)

        feedFingerprint.method.apply {
            val matches = feedFingerprint.instructionMatches
            val moveResultMatch = matches[2]
            val loopIncrementMatch = matches[3]

            val wrapperRegister =
                getInstruction<OneRegisterInstruction>(moveResultMatch.index)
                    .registerA

            val skipGifInstructions =
                if (hideGifPosts == true) {
                    val isGifMethod = IsAnimatedPostFingerprint.originalMethod
                    """
                        invoke-virtual { v$wrapperRegister }, $wrapperType->${isGifMethod.name}()${isGifMethod.returnType}
                        move-result t0
                        if-nez t0, :skip_video
                    """
                } else ""

            val skipVideoInstructions =
                if (hideVideoPosts == true) {
                    val isAnimatedWithAudioMethod = IsAnimatedWithAudioFingerprint.originalMethod
                    """
                        invoke-virtual { v$wrapperRegister }, $wrapperType->${isVideoPostMethod.name}()${isVideoPostMethod.returnType}
                        move-result t0
                        if-nez t0, :skip_video
                        invoke-virtual { v$wrapperRegister }, $wrapperType->${isAnimatedWithAudioMethod.name}()${isAnimatedWithAudioMethod.returnType}
                        move-result t0
                        if-nez t0, :skip_video
                        $skipGifInstructions
                    """
                } else {
                    skipGifInstructions
                }

            addInstructions(
                index = moveResultMatch.index + 1,
                smaliInstructions = skipVideoInstructions,
                ExternalLabel(
                    name = "skip_video",
                    instruction = getInstruction(loopIncrementMatch.index)
                )
            )
        }
    }
}
