package dev.jkcarino.adobo.patches.imdb.misc.rateapp

import app.morphe.patcher.patch.patch
import app.morphe.patcher.util.returnEarly
import dev.jkcarino.adobo.patches.imdb.shared.COMPATIBILITY_IMDB

@Suppress("unused")
val disableRateAppPatch = patch(
    name = "Disable app rating dialog",
    description = "Prevents the \"Like the IMDb app?\" rating dialog from being shown.",
    default = true
) {
    compatibleWith(COMPATIBILITY_IMDB)

    execute {
        ShouldShowFingerprint.method.returnEarly(false)
        ShouldAlwaysShowFingerprint.method.returnEarly(false)
    }
}
