package com.whisprfree.bubble;

import android.content.Context;
import android.content.SharedPreferences;

/** Small wrapper around saved settings. */
final class Prefs {
    private final SharedPreferences sp;
    Prefs(Context c) { sp = c.getSharedPreferences("whispr", Context.MODE_PRIVATE); }

    String groqKey() { return sp.getString("groqKey", "").trim(); }
    void groqKey(String v) { sp.edit().putString("groqKey", v.trim()).apply(); }

    boolean polish() { return sp.getBoolean("polish", false); }
    void polish(boolean v) { sp.edit().putBoolean("polish", v).apply(); }

    String lang() { String l = sp.getString("lang", "").trim(); return l.isEmpty() ? "en-US" : l; }
    void lang(String v) { sp.edit().putString("lang", v.trim()).apply(); }

    /** Keep listening across pauses until the bubble is tapped again. */
    boolean continuous() { return sp.getBoolean("continuous", true); }
    void continuous(boolean v) { sp.edit().putBoolean("continuous", v).apply(); }

    int bubbleX() { return sp.getInt("bx", -1); }
    int bubbleY() { return sp.getInt("by", 400); }
    void bubblePos(int x, int y) { sp.edit().putInt("bx", x).putInt("by", y).apply(); }
}
