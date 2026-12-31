package dev.jkcarino.adobo.patches.imdb.misc.forcedupdate

import app.morphe.patcher.patch.patch
import app.morphe.patcher.util.returnEarly
import dev.jkcarino.adobo.patches.imdb.shared.COMPATIBILITY_IMDB

@Suppress("unused")
val disableForcedUpdatePatch = patch(
    name = "Disable forced update dialog",
    description = "Disables the forced update dialog on an outdated app version.",
    default = false
) {
    compatibleWith(COMPATIBILITY_IMDB)

    execute {
        ProcessDialogFingerprint.method.returnEarly()
    }
}
