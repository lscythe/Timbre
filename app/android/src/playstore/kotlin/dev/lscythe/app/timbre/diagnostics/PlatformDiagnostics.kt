/*
 * Copyright (C) 2026 Lscythe
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU General Public License as published by
 * the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 *
 * This program is distributed in the hope that it will be useful,
 * but WITHOUT ANY WARRANTY; without even the implied warranty of
 * MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE.  See the
 * GNU General Public License for more details.
 *
 * You should have received a copy of the GNU General Public License
 * along with this program.  If not, see <https://www.gnu.org/licenses/>.
 */

package dev.lscythe.app.timbre.diagnostics

import android.app.ActivityManager
import android.app.ApplicationExitInfo
import android.app.ApplicationStartInfo
import android.content.Context
import android.os.Build
import android.os.ProfilingManager
import android.os.ProfilingResult
import android.os.ProfilingTrigger
import androidx.activity.ComponentActivity
import androidx.annotation.RequiresApi
import androidx.core.content.edit
import androidx.lifecycle.DefaultLifecycleObserver
import androidx.lifecycle.LifecycleOwner
import androidx.metrics.performance.FrameData
import androidx.metrics.performance.JankStats
import dev.lscythe.app.timbre.core.common.CrashReporter
import java.util.concurrent.ExecutorService
import java.util.concurrent.Executors

private const val DIAGNOSTICS_THREAD_NAME = "timbre-diagnostics"
private const val DIAGNOSTICS_PREFS_NAME = "timbre_diagnostics"
private const val KEY_LAST_EXIT_TIMESTAMP = "last_reported_exit_timestamp"
private const val NO_TIMESTAMP = 0L
private const val ALL_PIDS = 0
private const val MAX_EXIT_REASONS = 1
private const val NANOS_PER_MILLISECOND = 1_000_000L
private const val PROFILING_RATE_LIMIT_HOURS = 24

private const val TAG_EXIT_REASON = "last_exit_reason"
private const val TAG_EXIT_STATUS = "last_exit_status"
private const val TAG_EXIT_PSS_KB = "last_exit_pss_kb"
private const val TAG_EXIT_RSS_KB = "last_exit_rss_kb"
private const val TAG_EXIT_DESCRIPTION = "last_exit_description"
private const val TAG_START_TYPE = "last_start_type"
private const val TAG_START_REASON = "last_start_reason"
private const val TAG_START_FORCE_STOPPED = "last_start_force_stopped"
private const val TAG_START_TTID_MS = "last_start_ttid_ms"
private const val TAG_START_TTFD_MS = "last_start_ttfd_ms"
private const val TAG_PROFILING_ERROR_CODE = "last_profiling_error_code"
private const val TAG_PROFILING_RESULT_PATH = "last_profiling_result_path"
private const val TAG_PROFILING_ERROR_MESSAGE = "last_profiling_error_message"
private const val TAG_JANK_FRAME_NANOS = "last_jank_frame_ui_nanos"
private const val TAG_JANK_FRAME_STATES = "last_jank_frame_states"

/**
 * Playstore-only Android diagnostics wiring `ApplicationExitInfo` (API 30+), `ApplicationStartInfo`
 * (API 35+), `ProfilingManager` (API 35+ / system triggers on API 36+), and lifecycle-aware
 * `JankStats` frame tracking.
 */
internal object PlatformDiagnostics : AppDiagnostics {
    private val backgroundExecutor: ExecutorService by lazy {
        Executors.newSingleThreadExecutor { runnable ->
            Thread(runnable, DIAGNOSTICS_THREAD_NAME).apply { isDaemon = true }
        }
    }

    override fun onApplicationCreate(context: Context, crashReporter: CrashReporter) {
        val appContext = context.applicationContext
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            backgroundExecutor.execute { reportPreviousExitInfo(appContext, crashReporter) }
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.VANILLA_ICE_CREAM) {
            registerStartInfoListener(appContext, crashReporter)
            registerProfilingManager(appContext, crashReporter)
        }
    }

    override fun attachActivity(activity: ComponentActivity, crashReporter: CrashReporter) {
        val jankStats =
            JankStats.createAndTrack(activity.window) { frameData ->
                recordJankFrame(frameData = frameData, crashReporter = crashReporter)
            }
        activity.lifecycle.addObserver(
            object : DefaultLifecycleObserver {
                override fun onResume(owner: LifecycleOwner) {
                    jankStats.isTrackingEnabled = true
                }

                override fun onPause(owner: LifecycleOwner) {
                    jankStats.isTrackingEnabled = false
                }
            },
        )
    }

    @RequiresApi(Build.VERSION_CODES.R)
    private fun reportPreviousExitInfo(context: Context, crashReporter: CrashReporter) {
        val activityManager =
            context.getSystemService(Context.ACTIVITY_SERVICE) as? ActivityManager ?: return
        val latestExit =
            activityManager
                .getHistoricalProcessExitReasons(context.packageName, ALL_PIDS, MAX_EXIT_REASONS)
                .firstOrNull() ?: return

        val prefs = context.getSharedPreferences(DIAGNOSTICS_PREFS_NAME, Context.MODE_PRIVATE)
        val lastReportedTimestamp = prefs.getLong(KEY_LAST_EXIT_TIMESTAMP, NO_TIMESTAMP)
        if (latestExit.timestamp <= lastReportedTimestamp) {
            return
        }
        prefs.edit { putLong(KEY_LAST_EXIT_TIMESTAMP, latestExit.timestamp) }

        crashReporter.setTag(TAG_EXIT_REASON, exitReasonName(latestExit.reason))
        crashReporter.setTag(TAG_EXIT_STATUS, latestExit.status.toString())
        crashReporter.setTag(TAG_EXIT_PSS_KB, latestExit.pss.toString())
        crashReporter.setTag(TAG_EXIT_RSS_KB, latestExit.rss.toString())
        latestExit.description?.takeIf(String::isNotBlank)?.let { description ->
            crashReporter.setTag(TAG_EXIT_DESCRIPTION, description)
        }
    }

    @RequiresApi(Build.VERSION_CODES.VANILLA_ICE_CREAM)
    private fun registerStartInfoListener(context: Context, crashReporter: CrashReporter) {
        val activityManager =
            context.getSystemService(Context.ACTIVITY_SERVICE) as? ActivityManager ?: return
        activityManager.addApplicationStartInfoCompletionListener(backgroundExecutor) { startInfo ->
            recordStartInfo(startInfo = startInfo, crashReporter = crashReporter)
        }
    }

    @RequiresApi(Build.VERSION_CODES.VANILLA_ICE_CREAM)
    private fun recordStartInfo(
        startInfo: ApplicationStartInfo,
        crashReporter: CrashReporter,
    ) {
        crashReporter.setTag(TAG_START_TYPE, startTypeName(startInfo.startType))
        crashReporter.setTag(TAG_START_REASON, startInfo.reason.toString())
        crashReporter.setTag(TAG_START_FORCE_STOPPED, startInfo.wasForceStopped().toString())

        val timestamps = startInfo.startupTimestamps
        val launchNanos = timestamps[ApplicationStartInfo.START_TIMESTAMP_LAUNCH] ?: return
        timestamps[ApplicationStartInfo.START_TIMESTAMP_FIRST_FRAME]?.let { firstFrameNanos ->
            val ttidMs = (firstFrameNanos - launchNanos).coerceAtLeast(0L) / NANOS_PER_MILLISECOND
            crashReporter.setTag(TAG_START_TTID_MS, ttidMs.toString())
        }
        timestamps[ApplicationStartInfo.START_TIMESTAMP_FULLY_DRAWN]?.let { fullyDrawnNanos ->
            val ttfdMs = (fullyDrawnNanos - launchNanos).coerceAtLeast(0L) / NANOS_PER_MILLISECOND
            crashReporter.setTag(TAG_START_TTFD_MS, ttfdMs.toString())
        }
    }

    @RequiresApi(Build.VERSION_CODES.VANILLA_ICE_CREAM)
    private fun registerProfilingManager(context: Context, crashReporter: CrashReporter) {
        val profilingManager = context.getSystemService(ProfilingManager::class.java) ?: return
        profilingManager.registerForAllProfilingResults(backgroundExecutor) { result ->
            recordProfilingResult(result = result, crashReporter = crashReporter)
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.BAKLAVA) {
            registerSystemProfilingTriggers(profilingManager)
        }
    }

    @RequiresApi(Build.VERSION_CODES.BAKLAVA)
    private fun registerSystemProfilingTriggers(profilingManager: ProfilingManager) {
        val triggers =
            listOf(
                ProfilingTrigger.Builder(ProfilingTrigger.TRIGGER_TYPE_APP_FULLY_DRAWN)
                    .setRateLimitingPeriodHours(PROFILING_RATE_LIMIT_HOURS)
                    .build(),
                ProfilingTrigger.Builder(ProfilingTrigger.TRIGGER_TYPE_ANR)
                    .setRateLimitingPeriodHours(PROFILING_RATE_LIMIT_HOURS)
                    .build(),
            )
        profilingManager.addProfilingTriggers(triggers)
    }

    @RequiresApi(Build.VERSION_CODES.VANILLA_ICE_CREAM)
    private fun recordProfilingResult(
        result: ProfilingResult,
        crashReporter: CrashReporter,
    ) {
        crashReporter.setTag(TAG_PROFILING_ERROR_CODE, result.errorCode.toString())
        result.resultFilePath?.takeIf(String::isNotBlank)?.let { filePath ->
            crashReporter.setTag(TAG_PROFILING_RESULT_PATH, filePath)
        }
        result.errorMessage?.takeIf(String::isNotBlank)?.let { errorMessage ->
            crashReporter.setTag(TAG_PROFILING_ERROR_MESSAGE, errorMessage)
        }
    }

    private fun recordJankFrame(frameData: FrameData, crashReporter: CrashReporter) {
        if (!frameData.isJank) {
            return
        }
        crashReporter.setTag(TAG_JANK_FRAME_NANOS, frameData.frameDurationUiNanos.toString())
        if (frameData.states.isNotEmpty()) {
            val statesSummary =
                frameData.states.joinToString(separator = ",") { state ->
                    "${state.key}=${state.value}"
                }
            crashReporter.setTag(TAG_JANK_FRAME_STATES, statesSummary)
        }
    }

    @RequiresApi(Build.VERSION_CODES.R)
    private fun exitReasonName(reason: Int): String =
        when (reason) {
            ApplicationExitInfo.REASON_ANR -> "ANR"
            ApplicationExitInfo.REASON_CRASH -> "CRASH"
            ApplicationExitInfo.REASON_CRASH_NATIVE -> "CRASH_NATIVE"
            ApplicationExitInfo.REASON_LOW_MEMORY -> "LOW_MEMORY"
            ApplicationExitInfo.REASON_EXCESSIVE_RESOURCE_USAGE -> "EXCESSIVE_RESOURCE_USAGE"
            ApplicationExitInfo.REASON_USER_REQUESTED -> "USER_REQUESTED"
            ApplicationExitInfo.REASON_USER_STOPPED -> "USER_STOPPED"
            ApplicationExitInfo.REASON_EXIT_SELF -> "EXIT_SELF"
            else -> "REASON_$reason"
        }

    @RequiresApi(Build.VERSION_CODES.VANILLA_ICE_CREAM)
    private fun startTypeName(startType: Int): String =
        when (startType) {
            ApplicationStartInfo.START_TYPE_COLD -> "COLD"
            ApplicationStartInfo.START_TYPE_WARM -> "WARM"
            ApplicationStartInfo.START_TYPE_HOT -> "HOT"
            else -> "TYPE_$startType"
        }
}
