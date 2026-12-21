package com.whisprfree.bubble;

import android.accessibilityservice.AccessibilityService;
import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.Context;
import android.os.Build;
import android.os.Bundle;
import android.view.accessibility.AccessibilityEvent;
import android.view.accessibility.AccessibilityNodeInfo;

/**
 * Accessibility service whose only job is to put dictated text into the text box
 * that currently has the cursor. It does not log, store or send anything.
 */
public class TypeService extends AccessibilityService {
    static volatile TypeService instance;
    private AccessibilityNodeInfo lastEditable;

    @Override protected void onServiceConnected() { instance = this; }

    @Override public void onAccessibilityEvent(AccessibilityEvent e) {
        // Remember the last text box the user touched, in case focus lookup fails later.
        AccessibilityNodeInfo n = e.getSource();
        if (n != null && n.isEditable()) lastEditable = n;
    }

    @Override public void onInterrupt() { }

    @Override public void onDestroy() { instance = null; super.onDestroy(); }

    @Override public boolean onUnbind(android.content.Intent i) { instance = null; return super.onUnbind(i); }

    private AccessibilityNodeInfo target() {
        AccessibilityNodeInfo n = null;
        try { n = findFocus(AccessibilityNodeInfo.FOCUS_INPUT); } catch (Exception ignored) { }
        if (n == null && getRootInActiveWindow() != null) n = getRootInActiveWindow().findFocus(AccessibilityNodeInfo.FOCUS_INPUT);
        if (n != null && n.isEditable()) return n;
        if (lastEditable != null && lastEditable.refresh() && lastEditable.isEditable() && lastEditable.isFocused()) return lastEditable;
        return null;
    }

    /** Insert text at the cursor. Returns false if no text box was found or the app refused. */
    boolean insert(String text) {
        AccessibilityNodeInfo n = target();
        if (n == null) return false;

        if (!n.isPassword()) {
            CharSequence cur = n.getText();
            if (Build.VERSION.SDK_INT >= 26 && n.isShowingHintText()) cur = "";
            String s = cur == null ? "" : cur.toString();
            int st = n.getTextSelectionStart(), en = n.getTextSelectionEnd();
            if (st < 0 || st > s.length() || en < 0 || en > s.length()) { st = s.length(); en = s.length(); }
            int a = Math.min(st, en), b = Math.max(st, en);
            String before = s.substring(0, a), after = s.substring(b);
            String ins = text;
            if (!before.isEmpty() && !Character.isWhitespace(before.charAt(before.length() - 1))
                    && !ins.matches("(?s)^[,.!?:;].*")) ins = " " + ins;
            if (!after.isEmpty() && !Character.isWhitespace(after.charAt(0))) ins = ins + " ";

            Bundle args = new Bundle();
            args.putCharSequence(AccessibilityNodeInfo.ACTION_ARGUMENT_SET_TEXT_CHARSEQUENCE, before + ins + after);
            if (n.performAction(AccessibilityNodeInfo.ACTION_SET_TEXT, args)) {
                int pos = before.length() + ins.length();
                Bundle sel = new Bundle();
                sel.putInt(AccessibilityNodeInfo.ACTION_ARGUMENT_SELECTION_START_INT, pos);
                sel.putInt(AccessibilityNodeInfo.ACTION_ARGUMENT_SELECTION_END_INT, pos);
                n.performAction(AccessibilityNodeInfo.ACTION_SET_SELECTION, sel);
                return true;
            }
        }
        // Fallback: paste from the clipboard into the box.
        copy(this, text);
        return n.performAction(AccessibilityNodeInfo.ACTION_PASTE);
    }

    static void copy(Context c, String text) {
        ClipboardManager cm = (ClipboardManager) c.getSystemService(Context.CLIPBOARD_SERVICE);
        if (cm != null) cm.setPrimaryClip(ClipData.newPlainText("Whispr", text));
    }
}
