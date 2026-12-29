package dev.jkcarino.adobo.patches.ninegag.misc.relatedposts

import app.morphe.patcher.extensions.InstructionExtensions.addInstructions
import app.morphe.patcher.extensions.InstructionExtensions.getInstruction
import app.morphe.patcher.patch.classDefBy
import app.morphe.patcher.patch.patch
import app.morphe.patcher.util.returnEarly
import app.morphe.patcher.util.smali.ExternalLabel
import dev.jkcarino.adobo.patches.ninegag.shared.COMPATIBILITY_NINEGAG

@Suppress("unused")
val hideRelatedPostsPatch = patch(
    name = "Hide related posts",
    description = "Hides the \"You May Also Like\" section below comments."
) {
    compatibleWith(COMPATIBILITY_NINEGAG)

    execute {
        val titleResourceField = RelatedPostTitleResourceFingerprint
            .instructionMatches
            .last()
            .fieldReference
        val headerAdapterType = relatedPostHeaderAdapterFingerprint(titleResourceField)
            .originalClassDef
            .type
        val baseAdapterType = classDefBy(headerAdapterType).superclass!!
        val headerVisibilityField = relatedPostHeaderVisibilityFingerprint(baseAdapterType)
            .instructionMatches
            .first()
            .fieldReference

        val toggleMethod =
            relatedPostVisibilityToggleFingerprint(
                baseAdapterType = baseAdapterType,
                headerVisibilityField = headerVisibilityField
            ).method

        toggleMethod.addInstructions(
            index = 0,
            smaliInstructions = """
                instance-of t0, p0, $headerAdapterType
                if-eqz t0, :continue_toggle
                return-void
            """,
            ExternalLabel(
                name = "continue_toggle",
                instruction = toggleMethod.getInstruction(0)
            )
        )

        val relatedAdapterType =
            RelatedPostAdapterFingerprint.originalMethod.returnType

        relatedPostAdapterItemCountFingerprint(relatedAdapterType)
            .method
            .returnEarly(0)
    }
}
