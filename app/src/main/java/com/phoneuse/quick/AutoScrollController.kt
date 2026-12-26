package com.phoneuse.quick

import com.phoneuse.i18n.tr
import com.phoneuse.service.PhoneUseAccessibilityService
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.job
import kotlinx.coroutines.launch

enum class AutoScrollStart { STARTED, ALREADY_ON, NO_SERVICE }

/**
 * Repeats one upward finger swipe about every 2.5 seconds (Shorts / Reels style).
 * It stops when the user says stop / auto scroll off, when the accessibility connection drops,
 * or when a swipe is refused (screen off or locked). It never reports a swipe that did not happen.
 */
object AutoScrollController {
    const val INTERVAL_MS = 2_500L
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private val lock = Any()
    private var job: Job? = null

    val isRunning: Boolean get() = synchronized(lock) { job?.isActive == true }

    /** [notify] receives an honest notice if the loop stops on its own (connection lost or swipe refused). */
    fun start(notify: (String) -> Unit): AutoScrollStart {
        if (!PhoneUseAccessibilityService.isConnected()) return AutoScrollStart.NO_SERVICE
        synchronized(lock) {
            if (job?.isActive == true) return AutoScrollStart.ALREADY_ON
            job = scope.launch {
                try {
                    while (isActive) {
                        if (!PhoneUseAccessibilityService.isConnected()) {
                            notify(tr("Accessibility service was turned off", "접근성 서비스가 꺼졌어요"))
                            return@launch
                        }
                        val swiped = try {
                            QuickActions.swipe(up = true)
                        } catch (e: CancellationException) {
                            throw e
                        } catch (_: Exception) {
                            false
                        }
                        if (!swiped) {
                            if (isActive) {
                                if (!PhoneUseAccessibilityService.isConnected()) {
                                    notify(tr("Accessibility service was turned off", "접근성 서비스가 꺼졌어요"))
                                } else {
                                    notify(
                                        tr(
                                            "Auto scroll stopped: the swipe was not accepted",
                                            "자동 스크롤을 멈췄어요: 스와이프가 거부됐어요",
                                        ),
                                    )
                                }
                            }
                            return@launch
                        }
                        delay(INTERVAL_MS)
                    }
                } finally {
                    val self = currentCoroutineContext().job
                    synchronized(lock) { if (job === self) job = null }
                }
            }
        }
        return AutoScrollStart.STARTED
    }

    /** Cancels repeating swipes. True when it was running. */
    fun stop(): Boolean {
        val current = synchronized(lock) {
            val running = job
            job = null
            running
        }
        if (current?.isActive != true) return false
        current.cancel()
        return true
    }
}
