package com.sesbyte.sesnet.platform

/**
 * Platform abstraction for speech recognition (FR-13, HFR-18, Section 4.5).
 */
interface SpeechInput {

    /**
     * Whether a speech recognizer service is installed and available on this device.
     */
    val isAvailable: Boolean

    /**
     * Starts listening for voice speech.
     *
     * @param onResult Callback invoked with recognized speech text.
     * @param onError Callback invoked with error message if recognition fails.
     */
    fun startListening(onResult: (String) -> Unit, onError: (String) -> Unit)

    /**
     * Stops listening for speech.
     */
    fun stopListening()

    /**
     * Cleans up recognizer resources.
     */
    fun destroy()
}
