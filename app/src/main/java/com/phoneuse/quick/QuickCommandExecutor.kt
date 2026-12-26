package com.phoneuse.quick

import android.content.Context
import android.content.Intent
import android.provider.Settings
import com.phoneuse.i18n.tr
import com.phoneuse.service.PhoneUseAccessibilityService
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

/**
 * Runs deterministic quick commands. Every device action first checks [PhoneUseAccessibilityService.isConnected];
 * when the service is off it opens Accessibility Settings and says so instead of pretending to act.
 */
object QuickCommandExecutor {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private val deviceLock = Mutex()

    fun execute(
        context: Context,
        command: QuickCommand,
        /** Stops the agent run; true when a run was active and therefore stopped. */
        stopAgent: () -> Boolean,
        toast: (String) -> Unit,
    ) {
        val app = context.applicationContext
        when (command) {
            QuickCommand.Stop -> {
                val stoppedScroll = AutoScrollController.stop()
                val stoppedRun = stopAgent()
                if (stoppedScroll) toast(tr("Auto scroll stopped", "자동 스크롤을 멈췄어요"))
                if (!stoppedScroll && !stoppedRun) toast(tr("Nothing to stop", "멈출 게 없어요"))
            }
            is QuickCommand.AutoScroll -> if (command.on) startScroll(app, toast) else stopScroll(toast)
            QuickCommand.OpenYouTube,
            QuickCommand.OpenYouTubeShorts,
            QuickCommand.SwipeUp,
            QuickCommand.SwipeDown,
            -> launchDevice(app, command, toast)
        }
    }

    private fun startScroll(app: Context, toast: (String) -> Unit) {
        if (!PhoneUseAccessibilityService.isConnected()) {
            openServiceSettings(app, toast)
            return
        }
        when (AutoScrollController.start(toast)) {
            AutoScrollStart.STARTED -> toast(tr("Auto scroll on", "자동 스크롤을 켰어요"))
            AutoScrollStart.ALREADY_ON -> toast(tr("Auto scroll is already on", "자동 스크롤이 이미 켜져 있어요"))
            AutoScrollStart.NO_SERVICE -> openServiceSettings(app, toast)
        }
    }

    private fun stopScroll(toast: (String) -> Unit) {
        if (AutoScrollController.stop()) {
            toast(tr("Auto scroll off", "자동 스크롤을 껐어요"))
        } else {
            toast(tr("Auto scroll is already off", "자동 스크롤이 이미 꺼져 있어요"))
        }
    }

    private fun launchDevice(app: Context, command: QuickCommand, toast: (String) -> Unit) {
        if (!PhoneUseAccessibilityService.isConnected()) {
            openServiceSettings(app, toast)
            return
        }
        scope.launch {
            deviceLock.withLock {
                if (!PhoneUseAccessibilityService.isConnected()) {
                    openServiceSettings(app, toast)
                    return@withLock
                }
                val ok = try {
                    when (command) {
                        QuickCommand.OpenYouTube -> QuickActions.openYouTube()
                        QuickCommand.OpenYouTubeShorts -> QuickActions.openYouTubeShorts()
                        QuickCommand.SwipeUp -> QuickActions.swipe(up = true)
                        QuickCommand.SwipeDown -> QuickActions.swipe(up = false)
                        else -> false
                    }
                } catch (e: CancellationException) {
                    throw e
                } catch (_: Exception) {
                    false
                }
                if (ok) {
                    toast(successText(command))
                } else if (!PhoneUseAccessibilityService.isConnected()) {
                    openServiceSettings(app, toast)
                } else {
                    toast(failureText(command))
                }
            }
        }
    }

    private fun successText(command: QuickCommand): String = when (command) {
        QuickCommand.OpenYouTube -> tr("Opening YouTube", "YouTube를 열어요")
        QuickCommand.OpenYouTubeShorts -> tr("Opening YouTube Shorts", "YouTube Shorts를 열어요")
        QuickCommand.SwipeUp -> tr("Swiped up", "위로 스와이프했어요")
        QuickCommand.SwipeDown -> tr("Swiped down", "아래로 스와이프했어요")
        else -> ""
    }

    private fun failureText(command: QuickCommand): String = when (command) {
        QuickCommand.OpenYouTube -> tr("YouTube isn't installed or couldn't be opened", "YouTube가 설치되어 있지 않거나 열 수 없어요")
        QuickCommand.OpenYouTubeShorts -> tr("Couldn't open YouTube Shorts", "YouTube Shorts를 열지 못했어요")
        QuickCommand.SwipeUp, QuickCommand.SwipeDown -> tr("Couldn't swipe", "스와이프하지 못했어요")
        else -> tr("Couldn't do that", "실행하지 못했어요")
    }

    private fun openServiceSettings(app: Context, toast: (String) -> Unit) {
        toast(tr("Please turn on the accessibility service", "접근성 서비스를 켜주세요"))
        val intent = Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        try {
            app.startActivity(intent)
        } catch (_: Exception) {
            toast(tr("Couldn't open accessibility settings", "접근성 설정을 열지 못했어요"))
        }
    }
}
