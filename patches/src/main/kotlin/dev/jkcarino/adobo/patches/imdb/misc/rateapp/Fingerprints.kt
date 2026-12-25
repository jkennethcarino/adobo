package dev.jkcarino.adobo.patches.imdb.misc.rateapp

import app.morphe.patcher.Fingerprint

internal object ShouldShowFingerprint : Fingerprint(
    definingClass = "/rateapp/RateAppPersistence;",
    name = "shouldShow",
    returnType = "Z"
)

internal object ShouldAlwaysShowFingerprint : Fingerprint(
    definingClass = "/rateapp/RateAppPersistence;",
    name = "shouldAlwaysShow",
    returnType = "Z"
)
