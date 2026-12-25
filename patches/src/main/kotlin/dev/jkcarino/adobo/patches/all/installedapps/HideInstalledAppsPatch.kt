package dev.jkcarino.adobo.patches.all.installedapps

import app.morphe.patcher.extensions.InstructionExtensions.getInstruction
import app.morphe.patcher.extensions.InstructionExtensions.replaceInstruction
import app.morphe.patcher.patch.booleanOption
import app.morphe.patcher.patch.mutableClassDefBy
import app.morphe.patcher.patch.packageMetadata
import app.morphe.patcher.patch.patch
import app.morphe.patcher.patch.stringsOption
import app.morphe.patcher.util.getReference
import app.morphe.patcher.util.matchAllMethodIndicesForEach
import app.morphe.patcher.util.registersUsed
import com.android.tools.smali.dexlib2.iface.instruction.RegisterRangeInstruction
import com.android.tools.smali.dexlib2.iface.reference.MethodReference
import dev.jkcarino.adobo.util.setStaticBooleanField
import dev.jkcarino.adobo.util.setStaticStringField

private const val EXTENSION_CLASS =
    "Ldev/jkcarino/extension/all/installedapps/HideInstalledAppsPatch;"
private const val EXTENSION_CLASS_API_33 =
    $$"Ldev/jkcarino/extension/all/installedapps/HideInstalledAppsPatch$Api33Impl;"

private val packageNamePattern =
    """^[A-Za-z][A-Za-z0-9_]*(\.[A-Za-z0-9_]+)*$""".toRegex()

@Suppress("unused")
val hideInstalledAppsPatch = patch(
    name = "Hide installed apps",
    description = "Hides user-installed apps, system apps, " +
        "or both from the installed app lists and query results this app sees. " +
        "Other apps can still see them.",
    default = false
) {
    extendWith("extensions/all/installedapps.mpe")

    val hideUserInstalledApps = booleanOption(
        key = "hideUserInstalledApps",
        default = true,
        title = "Hide user-installed apps",
        description = "Hide apps installed by the user."
    )

    val hideSystemInstalledApps = booleanOption(
        key = "hideSystemInstalledApps",
        default = false,
        title = "Hide system apps",
        description = "Hide pre-installed and updated system apps."
    )

    val hidePatchedApp = booleanOption(
        key = "hidePatchedApp",
        default = false,
        title = "Hide the patched app itself",
        description = "Also hide this app from its own results."
    )

    val includedPackageNames = stringsOption(
        key = "includedPackages",
        default = null,
        title = "Included package names",
        description = "Package names of apps that should always appear in results, even if " +
            "user-installed or system apps are hidden.",
        required = false
    ) { packages ->
        packages == null || packages.all { it.trim().matches(packageNamePattern) }
    }

    val excludedPackageNames = stringsOption(
        key = "excludedPackages",
        default = null,
        title = "Excluded package names",
        description = "Package names of apps that should always be hidden from results, even " +
            "if user-installed or system apps are shown.",
        required = false
    ) { packages ->
        packages == null || packages.all { it.trim().matches(packageNamePattern) }
    }

    execute {
        fun normalizePackageNames(packages: List<String>?): List<String> {
            return packages.orEmpty()
                .map { it.trim() }
                .filter { it.isNotEmpty() }
                .distinct()
        }

        val hideUserApps = hideUserInstalledApps.value == true
        val hideSystemApps = hideSystemInstalledApps.value == true
        val hidePatchedAppSetting = hidePatchedApp.value == true
        val includedPackages = normalizePackageNames(includedPackageNames.value)
        val excludedPackages = normalizePackageNames(excludedPackageNames.value)

        if (!hideUserApps
            && !hideSystemApps
            && !hidePatchedAppSetting
            && excludedPackages.isEmpty()
        ) {
            return@execute
        }

        configureExtension(
            hideUserInstalledApps = hideUserApps,
            hideSystemInstalledApps = hideSystemApps,
            hidePatchedApp = hidePatchedAppSetting,
            includedPackages = includedPackages,
            excludedPackages = excludedPackages,
            patchedPackageName = packageMetadata.packageName
        )

        packageManagerQueryCallsFingerprint.matchAllMethodIndicesForEach(
            requireMatches = false
        ) { index ->
            val instruction = getInstruction(index)
            val reference = instruction.getReference<MethodReference>()
                ?: return@matchAllMethodIndicesForEach
            val registers = instruction.registersUsed

            val extensionClass =
                if (reference.parameterTypes.any { it.toString() in api33FlagTypes }) {
                    EXTENSION_CLASS_API_33
                } else {
                    EXTENSION_CLASS
                }

            val replacementDescriptor =
                buildString {
                    append(extensionClass)
                    append("->")
                    append(reference.name)
                    append("($PACKAGE_MANAGER_CLASS")
                    reference.parameterTypes.forEach { append(it) }
                    append(")")
                    append(reference.returnType)
                }

            val replacement =
                if (instruction is RegisterRangeInstruction) {
                    "invoke-static/range { v${registers.first()} .. v${registers.last()} }, " +
                        replacementDescriptor
                } else {
                    "invoke-static { ${registers.joinToString(separator = ", ") { "v$it" }} }, " +
                        replacementDescriptor
                }

            replaceInstruction(index, replacement)
        }
    }
}

/**
 * Updates the extension's installed apps configuration.
 *
 * @param hideUserInstalledApps Whether user-installed apps are hidden from results.
 * @param hideSystemInstalledApps Whether system apps are hidden from results.
 * @param hidePatchedApp Whether the patched app itself is hidden from results.
 * @param includedPackages Package names to always include in results.
 * @param excludedPackages Package names to always exclude from results.
 * @param patchedPackageName The patched app's own package name, always considered included.
 */
private fun configureExtension(
    hideUserInstalledApps: Boolean,
    hideSystemInstalledApps: Boolean,
    hidePatchedApp: Boolean,
    includedPackages: List<String>,
    excludedPackages: List<String>,
    patchedPackageName: String,
) {
    mutableClassDefBy(EXTENSION_CLASS).apply {
        setStaticBooleanField("hideUserInstalledApps", hideUserInstalledApps)
        setStaticBooleanField("hideSystemInstalledApps", hideSystemInstalledApps)
        setStaticBooleanField("hidePatchedApp", hidePatchedApp)
        setStaticStringField("includedPackages", includedPackages.joinToString(separator = ","))
        setStaticStringField("excludedPackages", excludedPackages.joinToString(separator = ","))
        setStaticStringField("patchedPackageName", patchedPackageName)
    }
}
