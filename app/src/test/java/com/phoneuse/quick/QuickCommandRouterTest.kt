package com.phoneuse.quick

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class QuickCommandRouterTest {
    @Test
    fun exactEnglishCommands() {
        assertEquals(QuickCommand.OpenYouTube, QuickCommandRouter.parse("open YouTube"))
        assertEquals(QuickCommand.OpenYouTube, QuickCommandRouter.parse("Open YouTube!"))
        assertEquals(QuickCommand.OpenYouTubeShorts, QuickCommandRouter.parse("YouTube Shorts"))
        assertEquals(QuickCommand.AutoScroll(true), QuickCommandRouter.parse("auto scroll on"))
        assertEquals(QuickCommand.AutoScroll(false), QuickCommandRouter.parse("auto scroll off"))
        assertEquals(QuickCommand.SwipeUp, QuickCommandRouter.parse("swipe up"))
        assertEquals(QuickCommand.SwipeDown, QuickCommandRouter.parse("swipe down"))
        assertEquals(QuickCommand.Stop, QuickCommandRouter.parse("stop"))
    }

    @Test
    fun wakePrefixAndPunctuation() {
        assertEquals(QuickCommand.OpenYouTube, QuickCommandRouter.parse("Itachi, open YouTube."))
        assertEquals(QuickCommand.SwipeUp, QuickCommandRouter.parse("itachi swipe up"))
        assertEquals(QuickCommand.Stop, QuickCommandRouter.parse("Hey Itachi, stop!"))
        assertEquals(QuickCommand.AutoScroll(true), QuickCommandRouter.parse("Itachi - auto-scroll on"))
        assertNull(QuickCommandRouter.parse("Itachi"))
        assertNull(QuickCommandRouter.parse("Itachi,"))
    }

    @Test
    fun hinglishAliases() {
        assertEquals(QuickCommand.OpenYouTube, QuickCommandRouter.parse("YouTube kholo"))
        assertEquals(QuickCommand.OpenYouTube, QuickCommandRouter.parse("Itachi youtube chalu karo"))
        assertEquals(QuickCommand.OpenYouTubeShorts, QuickCommandRouter.parse("YouTube Shorts kholo"))
        assertEquals(QuickCommand.AutoScroll(true), QuickCommandRouter.parse("auto scroll chalu karo"))
        assertEquals(QuickCommand.AutoScroll(false), QuickCommandRouter.parse("stop auto scroll"))
        assertEquals(QuickCommand.AutoScroll(false), QuickCommandRouter.parse("auto scroll band karo"))
        assertEquals(QuickCommand.SwipeUp, QuickCommandRouter.parse("upar swipe karo"))
        assertEquals(QuickCommand.SwipeDown, QuickCommandRouter.parse("neeche swipe karo"))
        assertEquals(QuickCommand.Stop, QuickCommandRouter.parse("ruko"))
    }

    @Test
    fun hindiAliases() {
        assertEquals(QuickCommand.OpenYouTube, QuickCommandRouter.parse("यूट्यूब खोलो"))
        assertEquals(QuickCommand.OpenYouTubeShorts, QuickCommandRouter.parse("यूट्यूब शॉर्ट्स खोलो"))
        assertEquals(QuickCommand.AutoScroll(true), QuickCommandRouter.parse("ऑटो स्क्रॉल चालू करो"))
        assertEquals(QuickCommand.AutoScroll(false), QuickCommandRouter.parse("ऑटो स्क्रॉल बंद करो"))
        assertEquals(QuickCommand.SwipeUp, QuickCommandRouter.parse("ऊपर स्वाइप करो"))
        assertEquals(QuickCommand.SwipeDown, QuickCommandRouter.parse("नीचे स्वाइप करो"))
        assertEquals(QuickCommand.Stop, QuickCommandRouter.parse("रुको"))
    }

    @Test
    fun nonCommandsAreLeftToTheModel() {
        assertNull(QuickCommandRouter.parse(""))
        assertNull(QuickCommandRouter.parse("   "))
        assertNull(QuickCommandRouter.parse("open YouTube and search for lofi songs"))
        assertNull(QuickCommandRouter.parse("how do I stop an app from draining battery"))
        assertNull(QuickCommandRouter.parse("swipe up meaning"))
        assertNull(QuickCommandRouter.parse("don't stop"))
        assertNull(QuickCommandRouter.parse("auto scroll speed"))
        assertNull(QuickCommandRouter.parse("youtube shorts vs reels"))
    }
}
