package com.whisprfree.bubble;

import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** Rule-based cleanup for dictated text. Same rules as the PWA (cleanup.js) and Windows app. Free and offline. */
final class Cleanup {
    private static final int CI = Pattern.CASE_INSENSITIVE;
    private static final Pattern SCRATCH = Pattern.compile("\\bscratch that\\b", CI);
    private static final Pattern SCRATCH_CLAUSE = Pattern.compile("(^|[.!?\\n])[^.!?\\n]*?\\bscratch that\\b[.,!?]?", CI);
    private static final Pattern FILLERS = Pattern.compile("\\b(?:um+|uh+|uhm+|erm+|er|ah+|hmm+|mm+|mhm)\\b[,.]?\\s*", CI);
    private static final Object[][] SPOKEN = {
        {Pattern.compile("\\s*\\bnew paragraph\\b\\s*", CI), "\n\n"},
        {Pattern.compile("\\s*\\bnew line\\b\\s*", CI), "\n"},
        {Pattern.compile("\\s*\\b(?:full stop|period)\\b", CI), "."},
        {Pattern.compile("\\s*\\bcomma\\b", CI), ","},
        {Pattern.compile("\\s*\\bquestion mark\\b", CI), "?"},
        {Pattern.compile("\\s*\\bexclamation (?:mark|point)\\b", CI), "!"},
        {Pattern.compile("\\s*\\bcolon\\b", CI), ":"},
    };
    private static final Pattern DUPES = Pattern.compile("\\b(\\w+)(\\s+\\1\\b)+", CI);
    private static final Pattern CAPS = Pattern.compile("(^|[.!?]\\s+|\\n)([a-z])");

    static String clean(String text) {
        String t = " " + (text == null ? "" : text) + " ";
        int guard = 0;
        while (SCRATCH.matcher(t).find() && guard++ < 20) t = SCRATCH_CLAUSE.matcher(t).replaceFirst("$1");
        t = FILLERS.matcher(t).replaceAll("");
        for (Object[] s : SPOKEN) t = ((Pattern) s[0]).matcher(t).replaceAll(Matcher.quoteReplacement((String) s[1]));
        t = DUPES.matcher(t).replaceAll("$1");
        t = t.replaceAll("[ \\t]+", " ")
             .replaceAll(" +([,.!?:;])", "$1")
             .replaceAll("([,.!?:;])(?=[A-Za-z])", "$1 ")
             .replaceAll(",([.!?])", "$1")
             .replaceAll(" *\\n *", "\n")
             .trim();
        t = t.replaceAll("\\bi\\b(?=[\\s',.!?]|$)", "I");
        Matcher m = CAPS.matcher(t);
        StringBuffer sb = new StringBuffer();
        while (m.find()) m.appendReplacement(sb, Matcher.quoteReplacement(m.group(1) + m.group(2).toUpperCase()));
        m.appendTail(sb);
        t = sb.toString();
        if (!t.isEmpty() && t.matches("(?s).*[A-Za-z0-9)]$") && t.split("\\s+").length >= 3) t += ".";
        return t;
    }
}
