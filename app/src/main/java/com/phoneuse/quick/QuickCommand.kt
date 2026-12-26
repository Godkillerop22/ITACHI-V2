package com.phoneuse.quick

/** Deterministic fast-path commands handled without calling the model. */
sealed interface QuickCommand {
    /** Opens the installed YouTube app. */
    data object OpenYouTube : QuickCommand

    /** Opens YouTube directly on its Shorts feed. */
    data object OpenYouTubeShorts : QuickCommand

    /** Starts or stops repeated upward swipes. */
    data class AutoScroll(val on: Boolean) : QuickCommand

    /** One finger swipe up: bottom to top of the screen. */
    data object SwipeUp : QuickCommand

    /** One finger swipe down: top to bottom of the screen. */
    data object SwipeDown : QuickCommand

    /** Stops auto-scroll and any running agent task. */
    data object Stop : QuickCommand

    companion object {
        const val YOUTUBE_PACKAGE = "com.google.android.youtube"
        const val SHORTS_URL = "https://www.youtube.com/shorts"
        const val SHORTS_APP_URL = "vnd.youtube://www.youtube.com/shorts"
    }
}
