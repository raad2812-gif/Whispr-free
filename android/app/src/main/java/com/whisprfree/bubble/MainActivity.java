package com.whisprfree.bubble;

import android.Manifest;
import android.app.Activity;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.content.res.Configuration;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.provider.Settings;
import android.text.Editable;
import android.text.InputType;
import android.text.TextWatcher;
import android.text.method.LinkMovementMethod;
import android.text.Html;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.Switch;
import android.widget.TextView;

/** Setup screen: permissions, settings and the on/off switch for the bubble. */
public class MainActivity extends Activity {
    private int bg, surface, text, muted, line, accent = 0xFF5B5BF6, ok = 0xFF16A34A;
    private Prefs prefs;
    private TextView micStatus, overlayStatus, a11yStatus;
    private Button startBtn;

    @Override protected void onCreate(Bundle s) {
        super.onCreate(s);
        prefs = new Prefs(this);
        boolean dark = (getResources().getConfiguration().uiMode & Configuration.UI_MODE_NIGHT_MASK) == Configuration.UI_MODE_NIGHT_YES;
        bg = dark ? 0xFF0D0F14 : 0xFFF6F7FB;
        surface = dark ? 0xFF161922 : 0xFFFFFFFF;
        text = dark ? 0xFFECEEF3 : 0xFF151821;
        muted = dark ? 0xFF8B92A3 : 0xFF6B7282;
        line = dark ? 0xFF262B38 : 0xFFE4E7EE;
        getWindow().setStatusBarColor(bg);
        getWindow().setNavigationBarColor(bg);
        if (!dark) getWindow().getDecorView().setSystemUiVisibility(View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR);

        LinearLayout col = new LinearLayout(this);
        col.setOrientation(LinearLayout.VERTICAL);
        col.setPadding(dp(20), dp(28), dp(20), dp(40));

        TextView title = tv("Whispr Bubble", 28, text, true);
        col.addView(title);
        col.addView(tv("Tap the floating bubble in any app, speak, and your words appear where the cursor is. Free.", 15, muted, false), mt(6));

        // Step 1: microphone
        micStatus = status();
        col.addView(card("1. Microphone", "So the phone can hear you.", micStatus,
            button("Allow microphone", v -> askMic())), mt(22));

        // Step 2: overlay
        overlayStatus = status();
        col.addView(card("2. Display over other apps", "So the bubble can float on top of other apps.", overlayStatus,
            button("Open setting", v -> startActivity(new Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
                Uri.parse("package:" + getPackageName()))))), mt(12));

        // Step 3: accessibility
        a11yStatus = status();
        LinearLayout a11yBtns = new LinearLayout(this);
        a11yBtns.setOrientation(LinearLayout.VERTICAL);
        a11yBtns.addView(button("Open accessibility settings", v -> startActivity(new Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS))));
        a11yBtns.addView(button("Open app info (for 'Restricted setting')", v -> startActivity(
            new Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.parse("package:" + getPackageName())))), mt(8));
        col.addView(card("3. Typing helper (accessibility)",
            "Lets the app type the text into the box you are using. It only touches the box with your cursor, "
            + "only after you tap the bubble, and saves nothing. Without it, text is copied and you paste it yourself.\n\n"
            + "In Accessibility, tap Installed apps (or Downloaded apps) > Whispr Bubble typing > turn on. "
            + "If Android says 'Restricted setting', tap Open app info below, tap the 3 dots at the top right, "
            + "choose Allow restricted settings, then try again.",
            a11yStatus, a11yBtns), mt(12));

        // Settings
        LinearLayout set = new LinearLayout(this);
        set.setOrientation(LinearLayout.VERTICAL);
        Switch cont = sw("Keep listening until I tap stop (works with screen off)", prefs.continuous());
        cont.setOnCheckedChangeListener((b, c) -> prefs.continuous(c));
        set.addView(cont);
        Switch pol = sw("AI polish with Groq (free key)", prefs.polish());
        pol.setOnCheckedChangeListener((b, c) -> prefs.polish(c));
        set.addView(pol, mt(10));
        EditText key = input("Groq API key (gsk_...)", prefs.groqKey(), true);
        key.addTextChangedListener(watch(prefs::groqKey));
        set.addView(key, mt(8));
        TextView keyHint = tv("", 13, muted, false);
        keyHint.setText(Html.fromHtml("Free, no card: <a href=\"https://console.groq.com/keys\">console.groq.com/keys</a>. Polish sends your words to Groq. Leave it off to keep everything on your phone and Google's speech service.", Html.FROM_HTML_MODE_LEGACY));
        keyHint.setMovementMethod(LinkMovementMethod.getInstance());
        keyHint.setLinkTextColor(accent);
        set.addView(keyHint, mt(4));
        EditText lang = input("Language (en-US)", prefs.lang().equals("en-US") ? "" : prefs.lang(), false);
        lang.addTextChangedListener(watch(prefs::lang));
        set.addView(tv("Speech language, e.g. en-US, en-CA, fr-CA", 13, muted, false), mt(12));
        set.addView(lang, mt(4));
        col.addView(card("Settings", null, null, set), mt(12));

        // Start / stop
        startBtn = new Button(this);
        startBtn.setAllCaps(false);
        startBtn.setTextSize(17);
        startBtn.setTextColor(0xFFFFFFFF);
        startBtn.setTypeface(Typeface.DEFAULT_BOLD);
        GradientDrawable g = new GradientDrawable(GradientDrawable.Orientation.TL_BR, new int[]{0xFF5B5BF6, 0xFF9B5CF6});
        g.setCornerRadius(dp(18));
        startBtn.setBackground(g);
        startBtn.setOnClickListener(v -> toggleBubble());
        LinearLayout.LayoutParams blp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, dp(56));
        blp.topMargin = dp(20);
        col.addView(startBtn, blp);

        col.addView(tv("Try it: start the bubble, tap this box, then tap the bubble and talk. Long-press the bubble to turn it off.", 13, muted, false), mt(18));
        EditText test = input("Test box", "", false);
        test.setMinLines(3);
        test.setGravity(Gravity.TOP);
        test.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_MULTI_LINE | InputType.TYPE_TEXT_FLAG_CAP_SENTENCES);
        col.addView(test, mt(6));

        ScrollView sv = new ScrollView(this);
        sv.setBackgroundColor(bg);
        sv.setFitsSystemWindows(true);
        sv.addView(col);
        setContentView(sv);

        if (checkSelfPermission(Manifest.permission.RECORD_AUDIO) != PackageManager.PERMISSION_GRANTED) askMic();
    }

    @Override protected void onResume() { super.onResume(); refresh(); }

    private void refresh() {
        boolean mic = checkSelfPermission(Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED;
        boolean over = Settings.canDrawOverlays(this);
        boolean a11y = a11yOn();
        mark(micStatus, mic); mark(overlayStatus, over); mark(a11yStatus, a11y);
        startBtn.setText(BubbleService.running ? "Turn bubble off" : "Start bubble");
    }

    private void toggleBubble() {
        if (BubbleService.running) { stopService(new Intent(this, BubbleService.class)); BubbleService.running = false; refresh(); return; }
        if (checkSelfPermission(Manifest.permission.RECORD_AUDIO) != PackageManager.PERMISSION_GRANTED) { askMic(); return; }
        if (!Settings.canDrawOverlays(this)) {
            startActivity(new Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION, Uri.parse("package:" + getPackageName())));
            return;
        }
        startForegroundService(new Intent(this, BubbleService.class));
        BubbleService.running = true;
        refresh();
    }

    private void askMic() {
        if (Build.VERSION.SDK_INT >= 33)
            requestPermissions(new String[]{Manifest.permission.RECORD_AUDIO, Manifest.permission.POST_NOTIFICATIONS}, 1);
        else requestPermissions(new String[]{Manifest.permission.RECORD_AUDIO}, 1);
    }

    @Override public void onRequestPermissionsResult(int c, String[] p, int[] r) { refresh(); }

    private boolean a11yOn() {
        if (TypeService.instance != null) return true;
        String s = Settings.Secure.getString(getContentResolver(), Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES);
        return s != null && s.contains(getPackageName() + "/");
    }

    // ---------- tiny UI helpers ----------

    private int dp(int v) { return Math.round(v * getResources().getDisplayMetrics().density); }

    private LinearLayout.LayoutParams mt(int top) {
        LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        p.topMargin = dp(top);
        return p;
    }

    private TextView tv(String s, int sp, int color, boolean bold) {
        TextView t = new TextView(this);
        t.setText(s); t.setTextSize(sp); t.setTextColor(color);
        t.setLineSpacing(0, 1.2f);
        if (bold) t.setTypeface(Typeface.DEFAULT_BOLD);
        return t;
    }

    private TextView status() { return tv("", 14, muted, true); }

    private void mark(TextView t, boolean on) {
        t.setText(on ? "✓ Done" : "Not set yet");
        t.setTextColor(on ? ok : 0xFFEF4444);
    }

    private Button button(String label, View.OnClickListener l) {
        Button b = new Button(this);
        b.setText(label); b.setAllCaps(false); b.setTextColor(accent); b.setTextSize(15);
        GradientDrawable g = new GradientDrawable();
        g.setCornerRadius(dp(12)); g.setColor(0x1A5B5BF6);
        b.setBackground(g);
        b.setOnClickListener(l);
        return b;
    }

    private Switch sw(String label, boolean on) {
        Switch s = new Switch(this);
        s.setText(label); s.setTextColor(text); s.setTextSize(15); s.setChecked(on);
        return s;
    }

    private EditText input(String hint, String value, boolean secret) {
        EditText e = new EditText(this);
        e.setHint(hint); e.setText(value); e.setTextColor(text); e.setHintTextColor(muted); e.setTextSize(15);
        e.setSingleLine(!secret ? false : true);
        if (secret) e.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_VARIATION_PASSWORD);
        GradientDrawable g = new GradientDrawable();
        g.setCornerRadius(dp(12)); g.setColor(bg); g.setStroke(dp(1), line);
        e.setBackground(g);
        e.setPadding(dp(14), dp(12), dp(14), dp(12));
        return e;
    }

    private interface Saver { void save(String v); }

    private TextWatcher watch(Saver s) {
        return new TextWatcher() {
            public void beforeTextChanged(CharSequence c, int a, int b, int d) { }
            public void onTextChanged(CharSequence c, int a, int b, int d) { }
            public void afterTextChanged(Editable e) { s.save(e.toString()); }
        };
    }

    private LinearLayout card(String title, String body, TextView statusView, View action) {
        LinearLayout c = new LinearLayout(this);
        c.setOrientation(LinearLayout.VERTICAL);
        c.setPadding(dp(16), dp(16), dp(16), dp(16));
        GradientDrawable g = new GradientDrawable();
        g.setCornerRadius(dp(18)); g.setColor(surface); g.setStroke(dp(1), line);
        c.setBackground(g);
        LinearLayout head = new LinearLayout(this);
        head.setOrientation(LinearLayout.HORIZONTAL);
        TextView t = tv(title, 17, text, true);
        head.addView(t, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        if (statusView != null) head.addView(statusView);
        c.addView(head);
        if (body != null) c.addView(tv(body, 14, muted, false), mt(6));
        if (action != null) c.addView(action, mt(12));
        return c;
    }
}
