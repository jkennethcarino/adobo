package dev.jkcarino.extension.all.sensors;

import android.hardware.Sensor;
import android.hardware.SensorEventListener;
import android.hardware.SensorManager;
import android.hardware.TriggerEventListener;
import android.os.Build;
import android.os.Handler;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

@SuppressWarnings("unused")
public final class DisableSensorsPatch {

    private static long disabledTypesMask;
    private static boolean disableVendorSensors;

    private DisableSensorsPatch() {
    }

    /**
     * Returns whether a sensor type is disabled.
     *
     * @param type the sensor type constant from {@link Sensor}
     * @return true if the sensor type is disabled
     */
    private static boolean isDisabled(int type) {
        if (type >= Sensor.TYPE_DEVICE_PRIVATE_BASE) {
            return disableVendorSensors;
        }
        return type > 0 && type < Long.SIZE && (disabledTypesMask & (1L << type)) != 0L;
    }

    /**
     * Returns whether a sensor is disabled.
     *
     * @param sensor the sensor to check
     * @return true if the sensor is disabled
     */
    private static boolean isDisabled(Sensor sensor) {
        return sensor != null && isDisabled(sensor.getType());
    }

    /**
     * Returns the sensors that are not disabled.
     *
     * @param sensors the sensor list to filter
     * @return the filtered sensor list
     */
    private static List<Sensor> filterSensors(List<Sensor> sensors) {
        if (disabledTypesMask == 0L && !disableVendorSensors) {
            return sensors;
        }
        if (sensors == null || sensors.isEmpty()) {
            return sensors;
        }

        List<Sensor> filtered = new ArrayList<>(sensors.size());
        for (Sensor sensor : sensors) {
            if (!isDisabled(sensor)) {
                filtered.add(sensor);
            }
        }
        return filtered;
    }

    /**
     * Returns the default sensor for a type, or null if the sensor type is disabled.
     *
     * @param manager the {@link SensorManager} instance to delegate to
     * @param type    the sensor type constant from {@link Sensor}
     * @return the default sensor, or null
     */
    public static Sensor getDefaultSensor(SensorManager manager, int type) {
        return isDisabled(type) ? null : manager.getDefaultSensor(type);
    }

    /**
     * Returns the default sensor for a type and wake-up flag, or null if the
     * sensor type is disabled.
     *
     * @param manager the {@link SensorManager} instance to delegate to
     * @param type    the sensor type constant from {@link Sensor}
     * @param wakeUp  whether to return a wake-up sensor
     * @return the default sensor, or null
     */
    public static Sensor getDefaultSensor(SensorManager manager, int type, boolean wakeUp) {
        return isDisabled(type) ? null : manager.getDefaultSensor(type, wakeUp);
    }

    /**
     * Returns the sensors for a type, excluding disabled sensor types.
     *
     * @param manager the {@link SensorManager} instance to query
     * @param type    the sensor type constant from {@link Sensor}, or {@link Sensor#TYPE_ALL}
     * @return the filtered sensor list
     */
    public static List<Sensor> getSensorList(SensorManager manager, int type) {
        if (isDisabled(type)) {
            return Collections.emptyList();
        }
        return filterSensors(manager.getSensorList(type));
    }

    /**
     * Returns the dynamic sensors for a type, excluding disabled sensor types.
     *
     * @param manager the {@link SensorManager} instance to query
     * @param type    the sensor type constant from {@link Sensor}, or {@link Sensor#TYPE_ALL}
     * @return the filtered sensor list
     */
    public static List<Sensor> getDynamicSensorList(SensorManager manager, int type) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N && !isDisabled(type)) {
            return filterSensors(manager.getDynamicSensorList(type));
        }
        return Collections.emptyList();
    }

    /**
     * Registers a sensor listener if the sensor is not disabled.
     *
     * @param manager          the {@link SensorManager} instance to register with
     * @param listener         the {@link SensorEventListener} that receives sensor events
     * @param sensor           the {@link Sensor} to register for
     * @param samplingPeriodUs the sampling period in microseconds
     * @return true if the listener was registered
     */
    public static boolean registerListener(
            SensorManager manager,
            SensorEventListener listener,
            Sensor sensor,
            int samplingPeriodUs) {
        if (isDisabled(sensor)) {
            return false;
        }
        return manager.registerListener(listener, sensor, samplingPeriodUs);
    }

    /**
     * Registers a sensor listener with a maximum reporting latency if the sensor is not disabled.
     *
     * @param manager            the {@link SensorManager} instance to register with
     * @param listener           the {@link SensorEventListener} that receives sensor events
     * @param sensor             the {@link Sensor} to register for
     * @param samplingPeriodUs   the sampling period in microseconds
     * @param maxReportLatencyUs the maximum time in microseconds events may be batched
     *                           before being reported
     * @return true if the listener was registered
     */
    public static boolean registerListener(
            SensorManager manager,
            SensorEventListener listener,
            Sensor sensor,
            int samplingPeriodUs,
            int maxReportLatencyUs) {
        if (isDisabled(sensor)) {
            return false;
        }
        return manager.registerListener(listener, sensor, samplingPeriodUs, maxReportLatencyUs);
    }

    /**
     * Registers a sensor listener with a handler if the sensor is not disabled.
     *
     * @param manager          the {@link SensorManager} instance to register with
     * @param listener         the {@link SensorEventListener} that receives sensor events
     * @param sensor           the {@link Sensor} to register for
     * @param samplingPeriodUs the sampling period in microseconds
     * @param handler          the {@link Handler} on which sensor events are delivered
     * @return true if the listener was registered
     */
    public static boolean registerListener(
            SensorManager manager,
            SensorEventListener listener,
            Sensor sensor,
            int samplingPeriodUs,
            Handler handler) {
        if (isDisabled(sensor)) {
            return false;
        }
        return manager.registerListener(listener, sensor, samplingPeriodUs, handler);
    }

    /**
     * Registers a sensor listener with a maximum reporting latency and handler if the
     * sensor is not disabled.
     *
     * @param manager            the {@link SensorManager} instance to register with
     * @param listener           the {@link SensorEventListener} that receives sensor events
     * @param sensor             the {@link Sensor} to register for
     * @param samplingPeriodUs   the sampling period in microseconds
     * @param maxReportLatencyUs the maximum time in microseconds events may be batched
     *                           before being reported
     * @param handler            the {@link Handler} on which sensor events are delivered
     * @return true if the listener was registered
     */
    public static boolean registerListener(
            SensorManager manager,
            SensorEventListener listener,
            Sensor sensor,
            int samplingPeriodUs,
            int maxReportLatencyUs,
            Handler handler) {
        if (isDisabled(sensor)) {
            return false;
        }
        return manager.registerListener(
                listener,
                sensor,
                samplingPeriodUs,
                maxReportLatencyUs,
                handler);
    }

    /**
     * Requests a trigger sensor if the sensor is not disabled.
     *
     * @param manager  the {@link SensorManager} instance to request the trigger sensor from
     * @param listener the {@link TriggerEventListener} that receives the trigger event
     * @param sensor   the {@link Sensor} to use as a trigger
     * @return true if the trigger sensor was requested
     */
    public static boolean requestTriggerSensor(
            SensorManager manager,
            TriggerEventListener listener,
            Sensor sensor) {
        if (isDisabled(sensor)) {
            return false;
        }
        return manager.requestTriggerSensor(listener, sensor);
    }
}
