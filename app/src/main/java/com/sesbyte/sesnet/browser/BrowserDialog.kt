package com.sesbyte.sesnet.browser

/**
 * Represents active modal browser dialogs for JS alert/confirm/prompt and HTTP auth (HFR-25).
 */
sealed class BrowserDialog {

    /**
     * JavaScript alert dialog with message and confirm button.
     */
    data class Alert(
        val message: String,
        val onConfirm: () -> Unit
    ) : BrowserDialog()

    /**
     * JavaScript confirm dialog with Cancel (default safe focus) and OK buttons.
     */
    data class Confirm(
        val message: String,
        val onConfirm: () -> Unit,
        val onCancel: () -> Unit
    ) : BrowserDialog()

    /**
     * JavaScript prompt dialog with text input, Cancel (default), and OK buttons.
     */
    data class Prompt(
        val message: String,
        val defaultValue: String = "",
        val onConfirm: (String) -> Unit,
        val onCancel: () -> Unit
    ) : BrowserDialog()

    /**
     * HTTP Authentication dialog with host, realm, username/password fields, Cancel, and Log In.
     */
    data class HttpAuth(
        val host: String,
        val realm: String,
        val onAuth: (username: String, password: String) -> Unit,
        val onCancel: () -> Unit
    ) : BrowserDialog()

    /**
     * TV download confirmation dialog with filename, total bytes, and safe Cancel/Download actions.
     */
    data class DownloadConfirm(
        val fileName: String,
        val totalBytes: Long,
        val url: String,
        val onConfirm: () -> Unit,
        val onCancel: () -> Unit
    ) : BrowserDialog()
}
