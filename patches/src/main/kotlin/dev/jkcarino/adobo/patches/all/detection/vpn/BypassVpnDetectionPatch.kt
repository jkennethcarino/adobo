package dev.jkcarino.adobo.patches.all.detection.vpn

import app.morphe.patcher.extensions.InstructionExtensions.getInstruction
import app.morphe.patcher.extensions.InstructionExtensions.replaceInstruction
import app.morphe.patcher.patch.patch
import app.morphe.patcher.util.getReference
import app.morphe.patcher.util.matchAllMethodIndicesForEach
import app.morphe.patcher.util.registersUsed
import com.android.tools.smali.dexlib2.Opcode
import com.android.tools.smali.dexlib2.iface.instruction.RegisterRangeInstruction
import com.android.tools.smali.dexlib2.iface.reference.MethodReference
import java.util.logging.Logger

private const val EXTENSION_CLASS =
    "Ldev/jkcarino/extension/all/detection/vpn/BypassVpnDetectionPatch;"

@Suppress("unused")
val bypassVpnDetectionPatch = patch(
    name = "Bypass VPN detection",
    description = "Prevents the app from detecting an active VPN connection.",
    default = false
) {
    extendWith("extensions/all/detection/vpn.mpe")

    execute {
        var changesMade = false

        vpnDetectionCallsFingerprint.matchAllMethodIndicesForEach(
            requireMatches = false
        ) { index ->
            val instruction = getInstruction(index)
            val reference = instruction.getReference<MethodReference>()
                ?: return@matchAllMethodIndicesForEach
            val registers = instruction.registersUsed

            val isStaticCall =
                instruction.opcode == Opcode.INVOKE_STATIC ||
                    instruction.opcode == Opcode.INVOKE_STATIC_RANGE

            val hookDescriptor =
                buildString {
                    append(EXTENSION_CLASS)
                    append("->")
                    append(reference.name)
                    append('(')
                    if (!isStaticCall) {
                        append(reference.definingClass)
                    }
                    reference.parameterTypes.forEach { append(it) }
                    append(')')
                    append(reference.returnType)
                }

            val replacement =
                if (instruction is RegisterRangeInstruction) {
                    "invoke-static/range { v${registers.first()} .. v${registers.last()} }, " +
                        hookDescriptor
                } else {
                    "invoke-static {${registers.joinToString(", ") { "v$it" }}}, $hookDescriptor"
                }

            replaceInstruction(index, replacement)
            changesMade = true
        }

        if (!changesMade) {
            Logger.getLogger(this::class.java.name)
                .info("Skipping 'Bypass VPN detection': no VPN checks found.")
        }
    }
}
