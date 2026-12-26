package com.phoneuse.quick

import android.content.ActivityNotFoundException
import android.content.Intent
import android.net.Uri
import com.phoneuse.screen.DisplayBounds
import com.phoneuse.screen.UiNode
import com.phoneuse.service.PhoneUseAccessibilityService
import java.util.Locale

/** Device actions for the quick commands; every one needs the live accessibility connection. */
internal object QuickActions {
    private const val SWIPE_MS = 360L
    private val SHORTS_LABELS = setOf("shorts", "short", "शॉर्ट्स", "शोर्ट्स")

    suspend fun openYouTube(): Boolean {
        val s = PhoneUseAccessibilityService.instance?.takeIf { PhoneUseAccessibilityService.isConnected() } ?: return false
        return s.controller.launchApp(QuickCommand.YOUTUBE_PACKAGE)
    }

    suspend fun openYouTubeShorts(): Boolean {
        val s = PhoneUseAccessibilityService.instance?.takeIf { PhoneUseAccessibilityService.isConnected() } ?: return false
        // Explicit package deep link goes straight to the Shorts player; never a chooser or browser.
        for (url in listOf(QuickCommand.SHORTS_URL, QuickCommand.SHORTS_APP_URL)) {
            val intent = Intent(Intent.ACTION_VIEW, Uri.parse(url)).apply {
                setPackage(QuickCommand.YOUTUBE_PACKAGE)
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            try {
                s.startActivity(intent)
                return true
            } catch (_: ActivityNotFoundException) {
                // Try the next link form, then the on-screen Shorts tab.
            } catch (_: SecurityException) {
                // Fall through to the on-screen tab.
            }
        }
        if (!s.controller.launchApp(QuickCommand.YOUTUBE_PACKAGE)) return false
        s.controller.waitForIdle(5_000)
        val snapshot = s.controller.snapshot()
        val tab = snapshot.roots.asSequence()
            .flatMap { it.withDescendants() }
            .filter { it.visibleToUser && !it.covered }
            .sortedByDescending { it.clickable }
            .firstOrNull { node ->
                val text = node.text?.trim()?.lowercase(Locale.ROOT)
                val desc = node.contentDescription?.trim()?.lowercase(Locale.ROOT)
                text in SHORTS_LABELS || desc in SHORTS_LABELS
            } ?: return false
        return s.controller.click(tab)
    }

    /**
     * One finger swipe. Up moves from near the bottom to near the top (the next Short);
     * down moves from near the top to near the bottom. The controller keeps both ends off system gesture strips.
     */
    suspend fun swipe(up: Boolean): Boolean {
        val s = PhoneUseAccessibilityService.instance?.takeIf { PhoneUseAccessibilityService.isConnected() } ?: return false
        val b = DisplayBounds.full(s)
        if (b.width() <= 0 || b.height() <= 0) return false
        val x = b.centerX()
        val upper = b.top + (b.height() * 0.28f).toInt()
        val lower = b.top + (b.height() * 0.72f).toInt()
        val from = if (up) lower else upper
        val to = if (up) upper else lower
        return s.controller.swipe(x, from, x, to, SWIPE_MS)
    }

    private fun UiNode.withDescendants(): Sequence<UiNode> = sequence {
        yield(this@withDescendants)
        for (child in children) yieldAll(child.withDescendants())
    }
}
