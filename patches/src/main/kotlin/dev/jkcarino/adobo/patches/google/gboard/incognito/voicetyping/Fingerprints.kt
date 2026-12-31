package dev.jkcarino.adobo.patches.google.gboard.incognito.voicetyping

import app.morphe.patcher.Fingerprint
import app.morphe.patcher.InstructionLocation.MatchAfterImmediately
import app.morphe.patcher.fieldAccess
import app.morphe.patcher.methodCall
import app.morphe.patcher.opcode
import com.android.tools.smali.dexlib2.Opcode

internal object EnableVoiceTypingFingerprint : Fingerprint(
    returnType = "Z",
    parameters = listOf(
        "Landroid/content/Context;",
        "Landroid/view/inputmethod/EditorInfo;",
        "Z",
    ),
    filters = listOf(
        fieldAccess(),
        methodCall(
            returnType = "Z",
            location = MatchAfterImmediately()
        ),
        opcode(Opcode.IF_NEZ),
        opcode(Opcode.IF_EQZ)
    )
)
