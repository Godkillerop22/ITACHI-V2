package com.phoneuse.quick

import java.util.Locale

/**
 * Pure parser for the deterministic quick commands, in English, Hinglish and Hindi (Devanagari).
 * Returns null for everything else so normal model runs are untouched. Only an exact command phrase
 * (after an optional wake word like "Itachi" and polite filler) is recognized, never a partial match.
 */
object QuickCommandRouter {
    // Optional wake word: "Itachi ..." / "hey Itachi ..."; any punctuation or whitespace after it.
    private val WAKE = Regex("^(?:(?:hey|ok|okay)\\s+)?(?:itachi|इटाची)(?:\\s*[,:;]\\s*|\\s+|$)", RegexOption.IGNORE_CASE)
    private val POLITE = Regex("^(?:please|plz|kripya|कृपया)\\s+")
    private val HYPHENS = Regex("[-‐‑‒–—]")
    private val SPACES = Regex("\\s+")
    private val EDGE_PUNCT = Regex("^[\\s,.;:!?।…\"'“”‘’]+|[\\s,.;:!?।…\"'“”‘’]+$")

    private val OPEN_YOUTUBE = setOf(
        "open youtube", "launch youtube", "start youtube", "youtube", "youtube open", "youtube start",
        "open youtube app", "youtube open karo", "youtube kholo", "youtube khol do", "youtube kholiye",
        "youtube chalu karo", "youtube chalao", "youtube start karo", "youtube shuru karo",
        "youtube open करो", "youtube खोलो", "youtube चालू करो", "youtube चलाओ",
        "यूट्यूब", "यूट्यूब खोलो", "यूट्यूब खोल दो", "यूट्यूब ओपन करो", "यूट्यूब चालू करो",
        "यूट्यूब चलाओ", "यूट्यूब शुरू करो", "यूट्यूब खोलिए", "युट्यूब खोलो", "युट्यूब चालू करो",
        "युट्यूब चलाओ", "युट्यूब ओपन करो",
    )

    private val OPEN_SHORTS = setOf(
        "youtube shorts", "youtube short", "open youtube shorts", "open youtube short", "shorts",
        "open shorts", "launch shorts", "start shorts", "youtube shorts open", "youtube shorts open karo",
        "youtube shorts kholo", "youtube shorts khol do", "youtube shorts chalao", "youtube shorts chalu karo",
        "youtube shorts start karo", "youtube short kholo", "youtube short chalao",
        "shorts kholo", "shorts khol do", "shorts chalao", "shorts chalu karo", "shorts open karo",
        "shorts start karo", "shorts dikhao", "shorts open", "short kholo", "short chalao", "short open karo",
        "youtube shorts खोलो", "youtube shorts चालू करो", "youtube shorts चलाओ", "shorts खोलो", "shorts चालू करो",
        "यूट्यूब शॉर्ट्स", "यूट्यूब शॉर्ट्स खोलो", "यूट्यूब शॉर्ट्स खोल दो", "यूट्यूब शॉर्ट्स ओपन करो",
        "यूट्यूब शॉर्ट्स चालू करो", "यूट्यूब शॉर्ट्स चलाओ", "यूट्यूब शॉर्ट्स शुरू करो",
        "यूट्यूब शॉर्ट खोलो", "यूट्यूब शोर्ट्स खोलो", "यूट्यूब शोर्ट्स चालू करो",
        "शॉर्ट्स", "शॉर्ट्स खोलो", "शॉर्ट्स खोल दो", "शॉर्ट्स ओपन करो", "शॉर्ट्स चालू करो",
        "शॉर्ट्स चलाओ", "शॉर्ट्स शुरू करो", "शॉर्ट्स दिखाओ", "शोर्ट्स खोलो", "शोर्ट्स चालू करो",
        "युट्यूब शॉर्ट्स खोलो", "युट्यूब शॉर्ट्स चालू करो",
    )

    private val AUTO_SCROLL_ON = setOf(
        "auto scroll on", "auto scroll start", "start auto scroll", "turn on auto scroll", "enable auto scroll",
        "auto scroll chalu karo", "auto scroll on karo", "auto scroll start karo", "auto scroll shuru karo",
        "auto scroll chalu", "autoscroll on", "start autoscroll", "autoscroll chalu karo", "autoscroll start karo",
        "auto scroll ऑन", "auto scroll ऑन करो", "auto scroll चालू करो", "auto scroll चालू", "auto scroll शुरू करो",
        "ऑटो स्क्रॉल", "ऑटो स्क्रॉल ऑन", "ऑटो स्क्रॉल ऑन करो", "ऑटो स्क्रॉल चालू करो", "ऑटो स्क्रॉल चालू",
        "ऑटो स्क्रॉल शुरू करो", "ऑटो स्क्रॉल स्टार्ट करो", "ऑटोस्क्रॉल ऑन", "ऑटोस्क्रॉल चालू करो",
        "ऑटो स्क्रोल चालू करो",
    )

    private val AUTO_SCROLL_OFF = setOf(
        "auto scroll off", "stop auto scroll", "turn off auto scroll", "disable auto scroll", "auto scroll stop",
        "auto scroll band", "auto scroll band karo", "auto scroll off karo", "auto scroll roko", "auto scroll बंद",
        "auto scroll बंद करो", "auto scroll ऑफ", "auto scroll ऑफ करो", "autoscroll off", "stop autoscroll",
        "autoscroll band karo", "autoscroll roko",
        "ऑटो स्क्रॉल ऑफ", "ऑटो स्क्रॉल ऑफ करो", "ऑटो स्क्रॉल बंद", "ऑटो स्क्रॉल बंद करो", "ऑटो स्क्रॉल रोको",
        "ऑटो स्क्रॉल स्टॉप करो", "ऑटोस्क्रॉल ऑफ", "ऑटोस्क्रॉल बंद करो", "ऑटो स्क्रोल बंद करो",
    )

    private val SWIPE_UP = setOf(
        "swipe up", "swipe up karo", "up swipe", "up swipe karo", "upar swipe", "upar swipe karo",
        "upper swipe karo", "swipe karo upar", "screen up swipe karo", "swipe up screen",
        "swipe up करो", "swipe up ऊपर", "स्वाइप अप", "स्वाइप अप करो", "स्वाईप अप", "स्वाईप अप करो",
        "ऊपर स्वाइप करो", "ऊपर स्वाइप", "ऊपर स्वाइप कर दो", "ऊपर स्वाईप करो", "उपर स्वाइप करो",
        "स्क्रीन ऊपर स्वाइप करो", "स्क्रीन को ऊपर स्वाइप करो",
    )

    private val SWIPE_DOWN = setOf(
        "swipe down", "swipe down karo", "down swipe", "down swipe karo", "neeche swipe", "neeche swipe karo",
        "niche swipe", "niche swipe karo", "swipe karo neeche", "swipe karo niche", "screen down swipe karo",
        "swipe down screen", "swipe down करो",
        "स्वाइप डाउन", "स्वाइप डाउन करो", "स्वाईप डाउन", "स्वाईप डाउन करो",
        "नीचे स्वाइप करो", "नीचे स्वाइप", "नीचे स्वाइप कर दो", "नीचे स्वाईप करो", "निचे स्वाइप करो",
        "स्क्रीन नीचे स्वाइप करो", "स्क्रीन को नीचे स्वाइप करो",
    )

    private val STOP = setOf(
        "stop", "stop it", "stop now", "stop karo", "stop kar do", "ruko", "ab ruko", "bas karo", "band karo",
        "cancel", "cancel it", "स्टॉप", "स्टॉप करो", "रुको", "अब रुको", "बंद करो", "बस करो", "रोको",
        "stop करो", "cancel करो",
    )

    fun parse(text: String): QuickCommand? {
        var s = text.trim().lowercase(Locale.ROOT)
        s = HYPHENS.replace(s, " ")
        s = SPACES.replace(s, " ")
        s = EDGE_PUNCT.replace(s, "")
        // Optional wake prefix, then optional polite filler ("please", "kripya", ...).
        s = WAKE.replaceFirst(s, "")
        s = EDGE_PUNCT.replace(s, "")
        while (true) {
            val stripped = POLITE.replaceFirst(s, "")
            if (stripped == s) break
            s = stripped
        }
        s = SPACES.replace(s, " ").trim()
        if (s.isEmpty()) return null
        return when (s) {
            in OPEN_SHORTS -> QuickCommand.OpenYouTubeShorts
            in OPEN_YOUTUBE -> QuickCommand.OpenYouTube
            in AUTO_SCROLL_ON -> QuickCommand.AutoScroll(on = true)
            in AUTO_SCROLL_OFF -> QuickCommand.AutoScroll(on = false)
            in SWIPE_UP -> QuickCommand.SwipeUp
            in SWIPE_DOWN -> QuickCommand.SwipeDown
            in STOP -> QuickCommand.Stop
            else -> null
        }
    }
}
