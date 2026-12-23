package dev.jkcarino.adobo.patches.imdb.misc.ratetitles

import app.morphe.patcher.patch.patch
import app.morphe.patcher.util.returnEarly
import dev.jkcarino.adobo.patches.imdb.shared.COMPATIBILITY_IMDB

@Suppress("unused")
val disableImproveSuggestionsPatch = patch(
    name = "Disable Improve your suggestions dialog",
    description = "Prevents the \"Improve your suggestions\" rating dialog from being shown.",
    default = true
) {
    compatibleWith(COMPATIBILITY_IMDB)

    execute {
        ShouldShowFingerprint.method.returnEarly(false)
        ShouldAlwaysShowFingerprint.method.returnEarly(false)
    }
}
