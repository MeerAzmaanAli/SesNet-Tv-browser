package com.sesbyte.sesnet.platform

import kotlinx.coroutines.flow.StateFlow

/**
 * Interface observing device network connectivity (HFR-04, Section 4.5).
 *
 * Uses system network callbacks rather than active polling to conserve TV CPU and battery.
 */
interface NetworkMonitor {

    /**
     * Observable stream indicating whether the device has an active internet connection.
     */
    val isOnline: StateFlow<Boolean>
}
