package com.arrowjam.domain.difficulty

/**
 * Safe logger for level generation telemetry that operates in both Android runtime
 * and JVM unit test environments.
 */
object LevelLogger {
    var lastLoggedMetadata: LevelMetadata? = null

    fun log(metadata: LevelMetadata) {
        lastLoggedMetadata = metadata
        val report = metadata.toDebugLog()
        try {
            android.util.Log.d("ArrowJamGen", report)
        } catch (_: Throwable) {
            // In JVM unit tests android.util.Log is not available
            println(report)
        }
    }
}
