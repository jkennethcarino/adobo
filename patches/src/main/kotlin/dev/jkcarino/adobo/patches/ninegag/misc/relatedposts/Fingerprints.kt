package dev.jkcarino.adobo.patches.ninegag.misc.relatedposts

import app.morphe.patcher.Fingerprint
import app.morphe.patcher.fieldAccess
import com.android.tools.smali.dexlib2.Opcode
import com.android.tools.smali.dexlib2.iface.reference.FieldReference

internal object RelatedPostTitleResourceFingerprint : Fingerprint(
    filters = listOf(
        fieldAccess(name = "post_page_related_post_section_title"),
        fieldAccess(opcode = Opcode.SPUT_OBJECT)
    )
)

internal fun relatedPostHeaderAdapterFingerprint(
    titleResourceField: FieldReference,
) = Fingerprint(
    filters = listOf(
        fieldAccess(
            reference = { titleResourceField },
            opcode = Opcode.SGET_OBJECT
        )
    )
)

internal fun relatedPostHeaderVisibilityFingerprint(
    baseAdapterType: String,
) = Fingerprint(
    definingClass = { baseAdapterType },
    name = "getItemCount",
    parameters = emptyList(),
    returnType = "I",
    filters = listOf(
        fieldAccess(opcode = Opcode.IGET_BOOLEAN)
    )
)

internal fun relatedPostVisibilityToggleFingerprint(
    baseAdapterType: String,
    headerVisibilityField: FieldReference,
) = Fingerprint(
    definingClass = { baseAdapterType },
    parameters = listOf("Z"),
    returnType = "V",
    filters = listOf(
        fieldAccess(
            reference = { headerVisibilityField },
            opcode = Opcode.IPUT_BOOLEAN
        )
    )
)

internal object RelatedPostAdapterFingerprint : Fingerprint(
    strings = listOf("relatedPostAdapter")
)

internal fun relatedPostAdapterItemCountFingerprint(
    relatedAdapterType: String,
) = Fingerprint(
    definingClass = { relatedAdapterType },
    name = "getItemCount",
    parameters = emptyList(),
    returnType = "I"
)
