package dev.jkcarino.adobo.patches.reddit.layout.moderation.autoenforcebanner

import app.morphe.patcher.Fingerprint
import app.morphe.patcher.InstructionLocation.MatchAfterWithin
import app.morphe.patcher.anyInstruction
import app.morphe.patcher.literal
import app.morphe.patcher.methodCall
import app.morphe.patcher.newInstance
import app.morphe.patcher.opcode
import com.android.tools.smali.dexlib2.Opcode

internal object AutoEnforceBannerFingerprint : Fingerprint(
    name = "invoke",
    returnType = "Ljava/lang/Object;",
    parameters = listOf("Ljava/lang/Object;"),
    filters = listOf(
        opcode(Opcode.PACKED_SWITCH),
        opcode(Opcode.CHECK_CAST),
        opcode(Opcode.NEW_INSTANCE, MatchAfterWithin(1)),
        methodCall(
            opcode = Opcode.INVOKE_DIRECT,
            name = "<init>",
            parameters = listOf("I"),
            returnType = "V",
            location = MatchAfterWithin(1)
        ),
        newInstance(
            type = "Landroidx/compose/runtime/internal/",
            location = MatchAfterWithin(1)
        ),
        anyInstruction(
            literal(-0x2bf1aabf), // 2026.47.0+
            literal(-0x5294d540), // 2026.46.0 and lower
            location = MatchAfterWithin(1)
        )
    )
)
