package dev.jkcarino.adobo.patches.ninegag.misc.video

import app.morphe.patcher.Fingerprint
import app.morphe.patcher.InstructionLocation.MatchAfterImmediately
import app.morphe.patcher.fieldAccess
import app.morphe.patcher.methodCall
import app.morphe.patcher.newInstance
import app.morphe.patcher.opcode
import app.morphe.patcher.string
import com.android.tools.smali.dexlib2.Opcode

internal object IsVideoPostFingerprint : Fingerprint(
    returnType = "Z",
    parameters = emptyList(),
    filters = listOf(
        methodCall(
            name = "getUnderlyingObject",
            parameters = emptyList(),
            returnType = "Ljava/lang/Object;"
        ),
        string("Video")
    )
)

internal object IsAnimatedPostFingerprint : Fingerprint(
    classFingerprint = IsVideoPostFingerprint,
    returnType = "Z",
    parameters = emptyList(),
    filters = listOf(
        methodCall(
            name = "getUnderlyingObject",
            parameters = emptyList(),
            returnType = "Ljava/lang/Object;"
        ),
        string("Animated")
    )
)

internal object IsAnimatedWithAudioFingerprint : Fingerprint(
    classFingerprint = IsVideoPostFingerprint,
    returnType = "Z",
    parameters = emptyList(),
    filters = listOf(
        methodCall(
            name = "getUnderlyingObject",
            parameters = emptyList(),
            returnType = "Ljava/lang/Object;"
        ),
        fieldAccess(name = "image460sv"),
        fieldAccess(name = "hasAudio"),
        methodCall(
            definingClass = "Ljava/lang/Integer;",
            name = "intValue",
            parameters = emptyList(),
            returnType = "I"
        ),
        opcode(Opcode.MOVE_RESULT, MatchAfterImmediately()),
        opcode(Opcode.IF_EQZ, MatchAfterImmediately())
    )
)

internal object VideoPostWrapperFactoryFingerprint : Fingerprint(
    classFingerprint = IsVideoPostFingerprint,
    filters = listOf(
        newInstance("Ljava/lang/ref/WeakReference;"),
        methodCall(
            definingClass = "Ljava/lang/ref/WeakReference;",
            name = "<init>",
            parameters = listOf("Ljava/lang/Object;"),
            returnType = "V"
        )
    )
)

internal fun videoFeedTransformFingerprint(
    factoryFingerprint: Fingerprint,
) = Fingerprint(
    returnType = "Ljava/util/ArrayList;",
    parameters = listOf("Ljava/util/List;"),
    filters = listOf(
        string("transformFromBaseListItemModel() is run, thread="),
        methodCall(
            definingClass = { factoryFingerprint.originalClassDef.type },
            name = factoryFingerprint.originalMethod.name,
            parameters = listOf("L"),
            returnType = "L"
        ),
        opcode(Opcode.MOVE_RESULT_OBJECT, MatchAfterImmediately()),
        opcode(Opcode.ADD_INT_LIT8),
        opcode(Opcode.MOVE, MatchAfterImmediately()),
        opcode(Opcode.CONST_4, MatchAfterImmediately()),
        opcode(Opcode.GOTO_16, MatchAfterImmediately())
    )
)
