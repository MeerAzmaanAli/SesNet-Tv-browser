package com.sesbyte.sesnet.input

import android.view.InputDevice

/**
 * Detects presence of attached physical pointer hardware (mice, trackballs) (HFR-20).
 */
class PhysicalInputDetector(
    private val deviceIdsProvider: () -> IntArray = { InputDevice.getDeviceIds() },
    private val deviceProvider: (Int) -> InputDevice? = { InputDevice.getDevice(it) }
) {

    /**
     * Checks if any attached non-virtual input device provides mouse or trackball input.
     */
    fun hasPhysicalMouse(): Boolean {
        val deviceIds = deviceIdsProvider()
        for (id in deviceIds) {
            val device = deviceProvider(id) ?: continue
            if (device.isVirtual) continue

            val sources = device.sources
            val isMouse = (sources and InputDevice.SOURCE_MOUSE) == InputDevice.SOURCE_MOUSE
            val isTrackball = (sources and InputDevice.SOURCE_TRACKBALL) == InputDevice.SOURCE_TRACKBALL

            if (isMouse || isTrackball) {
                return true
            }
        }
        return false
    }
}
