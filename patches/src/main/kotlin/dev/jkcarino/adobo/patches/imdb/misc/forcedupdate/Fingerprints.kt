package dev.jkcarino.adobo.patches.imdb.misc.forcedupdate

import app.morphe.patcher.Fingerprint

internal object ProcessDialogFingerprint : Fingerprint(
    definingClass = "/ForcedAppUpdateHandler;",
    name = "processDialog",
    returnType = "V"
)
