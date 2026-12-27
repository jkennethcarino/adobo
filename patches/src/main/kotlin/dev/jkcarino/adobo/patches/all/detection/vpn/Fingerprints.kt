package dev.jkcarino.adobo.patches.all.detection.vpn

import app.morphe.patcher.Fingerprint
import app.morphe.patcher.anyInstruction
import app.morphe.patcher.methodCall
import com.android.tools.smali.dexlib2.Opcode

private const val EXTENSION_PACKAGE_PREFIX = "Ldev/jkcarino/extension/"

private const val NETWORK_CAPABILITIES = "Landroid/net/NetworkCapabilities;"
private const val LINK_PROPERTIES = "Landroid/net/LinkProperties;"
private const val NETWORK_INFO = "Landroid/net/NetworkInfo;"
private const val CONNECTIVITY_MANAGER = "Landroid/net/ConnectivityManager;"
private const val NETWORK_INTERFACE = "Ljava/net/NetworkInterface;"

internal val vpnDetectionCallsFingerprint = Fingerprint(
    filters = listOf(
        anyInstruction(
            virtualCall(
                definingClass = NETWORK_CAPABILITIES,
                name = "hasTransport",
                parameters = listOf("I"),
                returnType = "Z",
            ),
            virtualCall(
                definingClass = NETWORK_CAPABILITIES,
                name = "hasCapability",
                parameters = listOf("I"),
                returnType = "Z",
            ),
            virtualCall(
                definingClass = NETWORK_CAPABILITIES,
                name = "getTransportTypes",
                parameters = listOf(),
                returnType = "[I",
            ),
            virtualCall(
                definingClass = NETWORK_CAPABILITIES,
                name = "getCapabilities",
                parameters = listOf(),
                returnType = "[I",
            ),
            virtualCall(
                definingClass = NETWORK_CAPABILITIES,
                name = "getTransportInfo",
                parameters = listOf(),
                returnType = "Landroid/net/TransportInfo;",
            ),
            virtualCall(
                definingClass = NETWORK_CAPABILITIES,
                name = "toString",
                parameters = listOf(),
                returnType = "Ljava/lang/String;",
            ),
            virtualCall(
                definingClass = LINK_PROPERTIES,
                name = "getInterfaceName",
                parameters = listOf(),
                returnType = "Ljava/lang/String;",
            ),
            virtualCall(
                definingClass = LINK_PROPERTIES,
                name = "getRoutes",
                parameters = listOf(),
                returnType = "Ljava/util/List;",
            ),
            virtualCall(
                definingClass = LINK_PROPERTIES,
                name = "getLinkAddresses",
                parameters = listOf(),
                returnType = "Ljava/util/List;",
            ),
            virtualCall(
                definingClass = LINK_PROPERTIES,
                name = "getDnsServers",
                parameters = listOf(),
                returnType = "Ljava/util/List;",
            ),
            virtualCall(
                definingClass = LINK_PROPERTIES,
                name = "toString",
                parameters = listOf(),
                returnType = "Ljava/lang/String;",
            ),
            virtualCall(
                definingClass = CONNECTIVITY_MANAGER,
                name = "getNetworkInfo",
                parameters = listOf("I"),
                returnType = NETWORK_INFO,
            ),
            virtualCall(
                definingClass = CONNECTIVITY_MANAGER,
                name = "getAllNetworkInfo",
                parameters = listOf(),
                returnType = "[$NETWORK_INFO",
            ),
            virtualCall(
                definingClass = NETWORK_INFO,
                name = "getType",
                parameters = listOf(),
                returnType = "I",
            ),
            virtualCall(
                definingClass = NETWORK_INFO,
                name = "getTypeName",
                parameters = listOf(),
                returnType = "Ljava/lang/String;",
            ),
            virtualCall(
                definingClass = NETWORK_INFO,
                name = "toString",
                parameters = listOf(),
                returnType = "Ljava/lang/String;",
            ),
            virtualCall(
                definingClass = NETWORK_INTERFACE,
                name = "getName",
                parameters = listOf(),
                returnType = "Ljava/lang/String;",
            ),
            virtualCall(
                definingClass = NETWORK_INTERFACE,
                name = "getDisplayName",
                parameters = listOf(),
                returnType = "Ljava/lang/String;",
            ),
            staticCall(
                name = "getByName",
                parameters = listOf("Ljava/lang/String;"),
                returnType = NETWORK_INTERFACE,
            ),
            staticCall(
                name = "getNetworkInterfaces",
                parameters = listOf(),
                returnType = "Ljava/util/Enumeration;",
            ),
        )
    ),
    custom = { _, classDef ->
        !classDef.type.startsWith(EXTENSION_PACKAGE_PREFIX)
    }
)

private fun virtualCall(
    definingClass: String,
    name: String,
    parameters: List<String>,
    returnType: String,
) = methodCall(
    definingClass = definingClass,
    name = name,
    parameters = parameters,
    returnType = returnType,
    opcodes = listOf(Opcode.INVOKE_VIRTUAL, Opcode.INVOKE_VIRTUAL_RANGE),
)

private fun staticCall(
    name: String,
    parameters: List<String>,
    returnType: String,
) = methodCall(
    definingClass = NETWORK_INTERFACE,
    name = name,
    parameters = parameters,
    returnType = returnType,
    opcodes = listOf(Opcode.INVOKE_STATIC, Opcode.INVOKE_STATIC_RANGE),
)
