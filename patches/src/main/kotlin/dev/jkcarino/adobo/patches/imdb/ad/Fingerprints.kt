package dev.jkcarino.adobo.patches.imdb.ad

import app.morphe.patcher.Fingerprint
import app.morphe.patcher.methodCall
import app.morphe.patcher.string

internal val multiSourceAdWidgetFingerprints =
    setOf(
        "inflateContents",
        "populate",
        "populateAd",
    ).map { methodName ->
        Fingerprint(
            definingClass = "/common/multisource/MultiSourceAdWidget",
            name = methodName,
            returnType = "V"
        )
    }

internal object AdvertisingMultiSourceAdWidgetFingerprint : Fingerprint(
    definingClass = "/advertising/multisource/MultiSourceAdWidget",
    name = "getAdOnRefresh",
    returnType = "V"
)

internal object InflateHtmlViewFingerprint : Fingerprint(
    definingClass = "/HtmlCardView;",
    returnType = "V",
    parameters = listOf("L", "L", "Ljava/lang/String;"),
    filters = listOf(
        string("getContext(...)"),
        string("getResources(...)")
    )
)

internal object PageFrameworkWidgetInflateHtmlViewFingerprint : Fingerprint(
    definingClass = "/PageFrameworkWidgetHtmlCardView;",
    returnType = "V",
    parameters = listOf("L", "L", "Ljava/lang/String;"),
    filters = listOf(
        string("HtmlCardView.inflateHtmlView"),
        string("getContext(...)"),
        string("getResources(...)")
    )
)

internal object HtmlViewLoadDataImplFingerprint : Fingerprint(
    definingClass = "/HtmlView;",
    returnType = "V",
    parameters = listOf(
        "Ljava/lang/String;",
        "Ljava/lang/String;",
        "L",
        "Z"
    ),
    filters = listOf(
        string("text/html"),
        methodCall(
            definingClass = "Landroid/webkit/WebView;",
            name = "loadDataWithBaseURL"
        )
    )
)

internal object IsBrazeAllowedFingerprint : Fingerprint(
    definingClass = "/user/privacy/UserPrivacy;",
    name = "isBrazeAllowed",
    returnType = "Z"
)

internal object ConfigureBrazeFingerprint : Fingerprint(
    definingClass = "/braze/BrazeDynamicConfig;",
    name = "configureBraze",
    returnType = "V"
)

internal object IsBrazeActiveFingerprint : Fingerprint(
    definingClass = "/braze/BrazeCoordinator;",
    name = "isBrazeActive",
    returnType = "Z"
)

internal object PrerollDirectiveGetShowPrerollFingerprint : Fingerprint(
    definingClass = "/data/video/pojo/PrerollDirective;",
    name = "getShowPreroll",
    returnType = "Z"
)

internal object AdParametersGetShowPreRollFingerprint : Fingerprint(
    definingClass = "/advertising/adparameters/AdParameters;",
    name = "getShowPreRoll",
    returnType = "Z"
)

internal object GetAppVideoAdRequestFingerprint : Fingerprint(
    definingClass = "/videoplayback/fragment/VideoPlaybackFragment;",
    name = "getAppVideoAdRequest",
    returnType = $$"/VideoPlaybackFragment$AppVideoAdRequest;"
)

internal object GetPromotedVideoAdFragmentFingerprint : Fingerprint(
    definingClass = "/advertising/network/PromotedVideoAdFragmentWrapper;",
    name = "getPromotedVideoAdFragment",
    returnType = "/PromotedVideoAdFragment;"
)

internal object GetVerticalVideoDisplayAdFingerprint : Fingerprint(
    definingClass = "/video/feed/VerticalVideoDisplayAdsDataSource;",
    name = "getVerticalVideoDisplayAd",
    returnType = "Ljava/lang/Object;",
    parameters = listOf(
        "Ljava/lang/Double;",
        "Lkotlin/coroutines/Continuation;"
    )
)
