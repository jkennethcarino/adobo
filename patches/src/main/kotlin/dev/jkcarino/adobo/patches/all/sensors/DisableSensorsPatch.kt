package dev.jkcarino.adobo.patches.all.sensors

import app.morphe.patcher.extensions.InstructionExtensions.getInstruction
import app.morphe.patcher.extensions.InstructionExtensions.replaceInstruction
import app.morphe.patcher.patch.booleanOption
import app.morphe.patcher.patch.mutableClassDefBy
import app.morphe.patcher.patch.patch
import app.morphe.patcher.util.getReference
import app.morphe.patcher.util.matchAllMethodIndicesForEach
import app.morphe.patcher.util.proxy.mutableTypes.encodedValue.MutableBooleanEncodedValue
import app.morphe.patcher.util.proxy.mutableTypes.encodedValue.MutableLongEncodedValue
import app.morphe.patcher.util.registersUsed
import com.android.tools.smali.dexlib2.iface.instruction.RegisterRangeInstruction
import com.android.tools.smali.dexlib2.iface.reference.MethodReference
import com.android.tools.smali.dexlib2.immutable.value.ImmutableBooleanEncodedValue
import com.android.tools.smali.dexlib2.immutable.value.ImmutableLongEncodedValue

private const val EXTENSION_CLASS = "Ldev/jkcarino/extension/all/sensors/DisableSensorsPatch;"
private const val DISABLED_TYPES_FIELD = "disabledTypesMask"
private const val DISABLE_VENDOR_SENSORS_FIELD = "disableVendorSensors"

@Suppress("unused")
val disableSensorsPatch = patch(
    name = "Disable sensors",
    description = "Disables access to built-in sensors that measure motion, orientation, and " +
        "environmental conditions.",
    default = false
) {
    extendWith("extensions/all/sensors.mpe")

    val sensorOptions =
        sensorDefinitions().map { definition ->
            definition to booleanOption(
                key = definition.key,
                default = true,
                title = definition.title,
                description = "Disable the ${definition.title.lowercase()} sensor."
            )
        }

    val disableVendorSensors by booleanOption(
        key = "disableVendorSensors",
        default = true,
        title = "Vendor sensors",
        description = "Disable vendor-specific and private sensors."
    )

    execute {
        val disabledTypesMask =
            sensorOptions.fold(0L) { mask, (definition, option) ->
                if (option.value == true) {
                    mask or (1L shl definition.type)
                } else {
                    mask
                }
            }

        val vendorSensorsDisabled = disableVendorSensors == true

        if (disabledTypesMask == 0L && !vendorSensorsDisabled) {
            return@execute
        }

        setDisabledSensorsConfiguration(
            disabledTypesMask = disabledTypesMask,
            disableVendorSensors = vendorSensorsDisabled
        )

        sensorManagerCallsFingerprint
            .matchAllMethodIndicesForEach(requireMatches = false) { index ->
                val instruction = getInstruction(index)
                val reference = instruction.getReference<MethodReference>()
                    ?: return@matchAllMethodIndicesForEach
                val registers = instruction.registersUsed

                val replacementDescriptor =
                    buildString {
                        append(EXTENSION_CLASS)
                        append("->")
                        append(reference.name)
                        append("($SENSOR_MANAGER_CLASS")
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
 * Defines a sensor type and its patch option.
 *
 * @property type The `Sensor.TYPE_*` value.
 * @property key The option key.
 * @property title The option title.
 */
private data class SensorDefinition(
    val type: Int,
    val key: String,
    val title: String,
)

/**
 * Returns the selectable sensor definitions.
 */
private fun sensorDefinitions() = listOf(
    SensorDefinition(1, "disableAccelerometer", "Accelerometer"),
    SensorDefinition(2, "disableMagneticField", "Magnetic field"),
    SensorDefinition(3, "disableOrientation", "Orientation"),
    SensorDefinition(4, "disableGyroscope", "Gyroscope"),
    SensorDefinition(5, "disableLight", "Light"),
    SensorDefinition(6, "disablePressure", "Pressure"),
    SensorDefinition(7, "disableTemperature", "Temperature"),
    SensorDefinition(8, "disableProximity", "Proximity"),
    SensorDefinition(9, "disableGravity", "Gravity"),
    SensorDefinition(10, "disableLinearAcceleration", "Linear acceleration"),
    SensorDefinition(11, "disableRotationVector", "Rotation vector"),
    SensorDefinition(12, "disableRelativeHumidity", "Relative humidity"),
    SensorDefinition(13, "disableAmbientTemperature", "Ambient temperature"),
    SensorDefinition(14, "disableMagneticFieldUncalibrated", "Magnetic field (uncalibrated)"),
    SensorDefinition(15, "disableGameRotationVector", "Game rotation vector"),
    SensorDefinition(16, "disableGyroscopeUncalibrated", "Gyroscope (uncalibrated)"),
    SensorDefinition(17, "disableSignificantMotion", "Significant motion"),
    SensorDefinition(18, "disableStepDetector", "Step detector"),
    SensorDefinition(19, "disableStepCounter", "Step counter"),
    SensorDefinition(20, "disableGeomagneticRotationVector", "Geomagnetic rotation vector"),
    SensorDefinition(21, "disableHeartRate", "Heart rate"),
    SensorDefinition(28, "disablePose6Dof", "Pose 6DOF"),
    SensorDefinition(29, "disableStationaryDetect", "Stationary detect"),
    SensorDefinition(30, "disableMotionDetect", "Motion detect"),
    SensorDefinition(31, "disableHeartBeat", "Heart beat"),
    SensorDefinition(34, "disableLowLatencyOffBodyDetect", "Low latency off-body detect"),
    SensorDefinition(35, "disableAccelerometerUncalibrated", "Accelerometer (uncalibrated)"),
    SensorDefinition(36, "disableHingeAngle", "Hinge angle"),
    SensorDefinition(37, "disableHeadTracker", "Head tracker"),
    SensorDefinition(38, "disableAccelerometerLimitedAxes", "Accelerometer limited axes"),
    SensorDefinition(39, "disableGyroscopeLimitedAxes", "Gyroscope limited axes"),
    SensorDefinition(40, "disableAccelerometerLimitedAxesUncalibrated", "Accelerometer limited axes (uncalibrated)"),
    SensorDefinition(41, "disableGyroscopeLimitedAxesUncalibrated", "Gyroscope limited axes (uncalibrated)"),
    SensorDefinition(42, "disableHeading", "Heading"),
)

/**
 * Updates the extension's disabled sensors configuration.
 *
 * @param disabledTypesMask Bitmask of disabled sensor types.
 * @param disableVendorSensors Whether vendor-defined sensor types are disabled.
 */
private fun setDisabledSensorsConfiguration(
    disabledTypesMask: Long,
    disableVendorSensors: Boolean,
) {
    mutableClassDefBy(EXTENSION_CLASS).apply {
        staticFields
            .first { field -> field.name == DISABLED_TYPES_FIELD }
            .setInitialValue(
                initialValue = MutableLongEncodedValue(
                    longEncodedValue = ImmutableLongEncodedValue(disabledTypesMask)
                )
            )

        staticFields
            .first { field -> field.name == DISABLE_VENDOR_SENSORS_FIELD }
            .setInitialValue(
                initialValue = MutableBooleanEncodedValue(
                    booleanEncodedValue = ImmutableBooleanEncodedValue.forBoolean(
                        disableVendorSensors
                    )
                )
            )
    }
}
