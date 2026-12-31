package dev.jkcarino.adobo.patches.google.gboard.incognito.clipboard

import app.morphe.patcher.extensions.InstructionExtensions.addInstruction
import app.morphe.patcher.patch.patch
import com.android.tools.smali.dexlib2.iface.instruction.OneRegisterInstruction
import dev.jkcarino.adobo.patches.google.gboard.detection.signature.bypassSignaturePatch
import dev.jkcarino.adobo.patches.google.gboard.shared.COMPATIBILITY_GBOARD

@Suppress("unused")
val enableClipboardPatch = patch(
    name = "Enable clipboard in incognito",
    description = "Enables clipboard support in incognito mode."
) {
    compatibleWith(COMPATIBILITY_GBOARD)

    dependsOn(bypassSignaturePatch)

    execute {
        OnPrimaryClipChangedFingerprint.method.apply {
            val branch = OnPrimaryClipChangedFingerprint.instructionMatches[2]
            val isIncognitoModeRegister =
                branch.getInstruction<OneRegisterInstruction>().registerA

            addInstruction(
                index = branch.index,
                smaliInstructions = "const/4 v$isIncognitoModeRegister, 0x0"
            )
        }
    }
}
