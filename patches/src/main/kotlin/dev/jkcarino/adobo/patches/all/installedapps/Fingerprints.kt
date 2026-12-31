package dev.jkcarino.adobo.patches.all.installedapps

import app.morphe.patcher.Fingerprint
import app.morphe.patcher.InstructionFilter
import app.morphe.patcher.anyInstruction
import app.morphe.patcher.methodCall
import com.android.tools.smali.dexlib2.Opcode

internal const val PACKAGE_MANAGER_CLASS = "Landroid/content/pm/PackageManager;"
private const val EXTENSION_PACKAGE_PREFIX = "Ldev/jkcarino/extension/"

private const val PACKAGE_INFO_FLAGS =
    $$"Landroid/content/pm/PackageManager$PackageInfoFlags;"
private const val APPLICATION_INFO_FLAGS =
    $$"Landroid/content/pm/PackageManager$ApplicationInfoFlags;"
private const val RESOLVE_INFO_FLAGS =
    $$"Landroid/content/pm/PackageManager$ResolveInfoFlags;"
private const val COMPONENT_INFO_FLAGS =
    $$"Landroid/content/pm/PackageManager$ComponentInfoFlags;"

internal val api33FlagTypes = setOf(
    PACKAGE_INFO_FLAGS,
    APPLICATION_INFO_FLAGS,
    RESOLVE_INFO_FLAGS,
    COMPONENT_INFO_FLAGS,
)

internal val packageManagerQueryCallsFingerprint = packageManagerListCallsFingerprint(
    packageManagerCall(
        name = "getInstalledApplications",
        parameters = listOf("I"),
    ),
    packageManagerCall(
        name = "getInstalledApplications",
        parameters = listOf(APPLICATION_INFO_FLAGS),
    ),
    packageManagerCall(
        name = "getInstalledPackages",
        parameters = listOf("I"),
    ),
    packageManagerCall(
        name = "getInstalledPackages",
        parameters = listOf(PACKAGE_INFO_FLAGS),
    ),
    packageManagerCall(
        name = "getPackagesHoldingPermissions",
        parameters = listOf("[Ljava/lang/String;", "I"),
    ),
    packageManagerCall(
        name = "getPackagesHoldingPermissions",
        parameters = listOf("[Ljava/lang/String;", PACKAGE_INFO_FLAGS),
    ),
    packageManagerCall(
        name = "getPreferredPackages",
        parameters = listOf("I"),
    ),
    packageManagerCall(
        name = "queryIntentActivities",
        parameters = listOf("Landroid/content/Intent;", "I"),
    ),
    packageManagerCall(
        name = "queryIntentActivities",
        parameters = listOf("Landroid/content/Intent;", RESOLVE_INFO_FLAGS),
    ),
    packageManagerCall(
        name = "queryIntentActivityOptions",
        parameters = listOf(
            "Landroid/content/ComponentName;",
            "[Landroid/content/Intent;",
            "Landroid/content/Intent;",
            "I",
        ),
    ),
    packageManagerCall(
        name = "queryIntentActivityOptions",
        parameters = listOf(
            "Landroid/content/ComponentName;",
            "Ljava/util/List;",
            "Landroid/content/Intent;",
            RESOLVE_INFO_FLAGS,
        ),
    ),
    packageManagerCall(
        name = "queryBroadcastReceivers",
        parameters = listOf("Landroid/content/Intent;", "I"),
    ),
    packageManagerCall(
        name = "queryBroadcastReceivers",
        parameters = listOf("Landroid/content/Intent;", RESOLVE_INFO_FLAGS),
    ),
    packageManagerCall(
        name = "queryIntentServices",
        parameters = listOf("Landroid/content/Intent;", "I"),
    ),
    packageManagerCall(
        name = "queryIntentServices",
        parameters = listOf("Landroid/content/Intent;", RESOLVE_INFO_FLAGS),
    ),
    packageManagerCall(
        name = "queryIntentContentProviders",
        parameters = listOf("Landroid/content/Intent;", "I"),
    ),
    packageManagerCall(
        name = "queryIntentContentProviders",
        parameters = listOf("Landroid/content/Intent;", RESOLVE_INFO_FLAGS),
    ),
    packageManagerCall(
        name = "queryContentProviders",
        parameters = listOf("Ljava/lang/String;", "I", "I"),
    ),
    packageManagerCall(
        name = "queryContentProviders",
        parameters = listOf("Ljava/lang/String;", "I", COMPONENT_INFO_FLAGS),
    ),
    packageManagerCall(
        name = "queryInstrumentation",
        parameters = listOf("Ljava/lang/String;", "I"),
    ),
)

private fun packageManagerListCallsFingerprint(
    vararg calls: InstructionFilter,
) = Fingerprint(
    filters = listOf(anyInstruction(*calls)),
    custom = { _, classDef ->
        !classDef.type.startsWith(EXTENSION_PACKAGE_PREFIX)
    }
)

private fun packageManagerCall(
    name: String,
    parameters: List<String>,
) = methodCall(
    definingClass = PACKAGE_MANAGER_CLASS,
    name = name,
    parameters = parameters,
    returnType = "Ljava/util/List;",
    opcodes = listOf(
        Opcode.INVOKE_VIRTUAL,
        Opcode.INVOKE_VIRTUAL_RANGE,
    )
)
