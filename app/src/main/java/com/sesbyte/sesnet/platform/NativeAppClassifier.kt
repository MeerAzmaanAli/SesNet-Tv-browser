package com.sesbyte.sesnet.platform

/**
 * Classifies URLs into known streaming services that support native-app handoff (FR-24, D-017).
 */
object NativeAppClassifier {

    enum class TargetService {
        NETFLIX,
        YOUTUBE,
        NONE
    }

    fun classify(url: String): TargetService {
        if (url.isBlank()) return TargetService.NONE
        val lower = url.lowercase()
        return when {
            lower.contains("netflix.com") -> TargetService.NETFLIX
            lower.contains("youtube.com") || lower.contains("youtu.be") -> TargetService.YOUTUBE
            else -> TargetService.NONE
        }
    }
}
