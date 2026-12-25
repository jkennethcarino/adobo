package dev.jkcarino.adobo.patches.imdb.misc.ratetitles

import app.morphe.patcher.Fingerprint

internal object ShouldShowFingerprint : Fingerprint(
    definingClass = "/ratetitles/RateFeaturePromptPersistence;",
    name = "shouldShow",
    returnType = "Z"
)

internal object ShouldAlwaysShowFingerprint : Fingerprint(
    definingClass = "/ratetitles/RateFeaturePromptPersistence;",
    name = "shouldAlwaysShow",
    returnType = "Z"
)
