package dev.jkcarino.adobo.patches.google.gboard.incognito.clipboard

import app.morphe.patcher.Fingerprint
import app.morphe.patcher.InstructionLocation.MatchAfterImmediately
import app.morphe.patcher.InstructionLocation.MatchAfterWithin
import app.morphe.patcher.anyInstruction
import app.morphe.patcher.methodCall
import app.morphe.patcher.opcode
import com.android.tools.smali.dexlib2.Opcode

internal object OnPrimaryClipChangedFingerprint : Fingerprint(
    name = "onPrimaryClipChanged",
    returnType = "V",
    parameters = listOf(),
    filters = listOf(
        methodCall(returnType = "Z"),
        opcode(Opcode.MOVE_RESULT, MatchAfterImmediately()),
        anyInstruction(
            opcode(Opcode.IF_EQZ),
            opcode(Opcode.IF_NEZ),
            location = MatchAfterImmediately()
        ),
        opcode(Opcode.RETURN_VOID, MatchAfterWithin(1))
    )
)
