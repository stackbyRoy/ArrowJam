package com.arrowjam.domain.difficulty

/**
 * Safe logger for level generation telemetry that operates in both Android runtime
 * and JVM unit test environments.
 */
object LevelLogger {
    /** Most recently logged [LevelMetadata], exposed for verification in unit tests. */
    var lastLoggedMetadata: LevelMetadata? = null

    /**
     * Records [metadata] in [lastLoggedMetadata] and prints its debug report via Android Logcat
     * or stdout when running on a standard JVM.
     */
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
