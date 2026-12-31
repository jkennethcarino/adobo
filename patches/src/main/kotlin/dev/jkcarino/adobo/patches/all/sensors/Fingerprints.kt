package dev.jkcarino.adobo.patches.all.sensors

import app.morphe.patcher.Fingerprint
import app.morphe.patcher.anyInstruction
import app.morphe.patcher.methodCall
import com.android.tools.smali.dexlib2.Opcode

internal const val SENSOR_MANAGER_CLASS = "Landroid/hardware/SensorManager;"
private const val EXTENSION_PACKAGE_PREFIX = "Ldev/jkcarino/extension/"

internal val sensorManagerCallsFingerprint = Fingerprint(
    filters = listOf(
        anyInstruction(
            sensorManagerCall(
                name = "getDefaultSensor",
                parameters = listOf("I"),
                returnType = "Landroid/hardware/Sensor;",
            ),
            sensorManagerCall(
                name = "getDefaultSensor",
                parameters = listOf("I", "Z"),
                returnType = "Landroid/hardware/Sensor;",
            ),
            sensorManagerCall(
                name = "getSensorList",
                parameters = listOf("I"),
                returnType = "Ljava/util/List;",
            ),
            sensorManagerCall(
                name = "getDynamicSensorList",
                parameters = listOf("I"),
                returnType = "Ljava/util/List;",
            ),
            sensorManagerCall(
                name = "registerListener",
                parameters = listOf(
                    "Landroid/hardware/SensorEventListener;",
                    "Landroid/hardware/Sensor;",
                    "I",
                ),
                returnType = "Z",
            ),
            sensorManagerCall(
                name = "registerListener",
                parameters = listOf(
                    "Landroid/hardware/SensorEventListener;",
                    "Landroid/hardware/Sensor;",
                    "I",
                    "I",
                ),
                returnType = "Z",
            ),
            sensorManagerCall(
                name = "registerListener",
                parameters = listOf(
                    "Landroid/hardware/SensorEventListener;",
                    "Landroid/hardware/Sensor;",
                    "I",
                    "Landroid/os/Handler;",
                ),
                returnType = "Z",
            ),
            sensorManagerCall(
                name = "registerListener",
                parameters = listOf(
                    "Landroid/hardware/SensorEventListener;",
                    "Landroid/hardware/Sensor;",
                    "I",
                    "I",
                    "Landroid/os/Handler;",
                ),
                returnType = "Z",
            ),
            sensorManagerCall(
                name = "requestTriggerSensor",
                parameters = listOf(
                    "Landroid/hardware/TriggerEventListener;",
                    "Landroid/hardware/Sensor;",
                ),
                returnType = "Z",
            ),
        )
    ),
    custom = { _, classDef ->
        !classDef.type.startsWith(EXTENSION_PACKAGE_PREFIX)
    }
)

/**
 * Creates a filter matching calls to a `SensorManager` method.
 *
 * @param name Method name.
 * @param parameters Parameter types.
 * @param returnType Return type.
 */
private fun sensorManagerCall(
    name: String,
    parameters: List<String>,
    returnType: String,
) = methodCall(
    definingClass = SENSOR_MANAGER_CLASS,
    name = name,
    parameters = parameters,
    returnType = returnType,
    opcodes = listOf(
        Opcode.INVOKE_VIRTUAL,
        Opcode.INVOKE_VIRTUAL_RANGE,
    )
)
