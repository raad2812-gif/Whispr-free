package com.whisprfree.bubble;

import android.Manifest;
import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.app.Service;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.content.pm.ServiceInfo;
import android.graphics.PixelFormat;
import android.os.Build;
import android.os.Bundle;
import android.os.Handler;
import android.os.IBinder;
import android.os.Looper;
import android.provider.Settings;
import android.speech.RecognitionListener;
import android.speech.RecognizerIntent;
import android.speech.SpeechRecognizer;
import android.util.DisplayMetrics;
import android.view.Gravity;
import android.view.MotionEvent;
import android.view.ViewConfiguration;
import android.view.WindowManager;
import android.widget.Toast;

import java.util.ArrayList;

/** Shows the floating bubble over other apps and runs dictation when it is tapped. */
public class BubbleService extends Service {
    static volatile boolean running;
    private static final String CH = "bubble";
    private static final String ACTION_STOP = "stop";
    private static final String ACTION_FINISH = "finish";

    private final Handler main = new Handler(Looper.getMainLooper());
    private WindowManager wm;
    private BubbleView bubble;
    private WindowManager.LayoutParams lp;
    private Prefs prefs;

    private SpeechRecognizer rec;
    private final StringBuilder buffer = new StringBuilder();
    private String partial = "";
    private boolean userStopped;
    private int emptyInARow, netErrors, clientErrors;
    private android.os.PowerManager.WakeLock wake;
    private final Runnable stopFallback = () -> { append(partial); partial = ""; finish(); };

    @Override public IBinder onBind(Intent i) { return null; }

    @Override public int onStartCommand(Intent intent, int flags, int startId) {
        if (intent != null && ACTION_STOP.equals(intent.getAction())) { stopSelf(); return START_NOT_STICKY; }
        if (intent != null && ACTION_FINISH.equals(intent.getAction())) {
            if (bubble != null && bubble.getState() == BubbleView.State.LISTENING) stopDictation();
            return START_NOT_STICKY;
        }
        prefs = new Prefs(this);
        try {
            Notification n = buildNotification(false);
            if (Build.VERSION.SDK_INT >= 30) startForeground(1, n, ServiceInfo.FOREGROUND_SERVICE_TYPE_MICROPHONE);
            else startForeground(1, n);
        } catch (Exception e) {
            toast("Open Whispr Bubble and tap Start bubble again");
            stopSelf();
            return START_NOT_STICKY;
        }
        if (bubble == null) showBubble();
        running = true;
        return START_NOT_STICKY;
    }

    private Notification buildNotification(boolean listening) {
        NotificationManager nm = getSystemService(NotificationManager.class);
        nm.createNotificationChannel(new NotificationChannel(CH, "Floating bubble", NotificationManager.IMPORTANCE_MIN));
        PendingIntent open = PendingIntent.getActivity(this, 0, new Intent(this, MainActivity.class), PendingIntent.FLAG_IMMUTABLE);
        PendingIntent stop = PendingIntent.getService(this, 1,
            new Intent(this, BubbleService.class).setAction(ACTION_STOP), PendingIntent.FLAG_IMMUTABLE);
        Notification.Builder b = new Notification.Builder(this, CH)
            .setSmallIcon(R.drawable.ic_notif)
            .setContentIntent(open)
            .setOngoing(true);
        if (listening) {
            PendingIntent fin = PendingIntent.getService(this, 2,
                new Intent(this, BubbleService.class).setAction(ACTION_FINISH), PendingIntent.FLAG_IMMUTABLE);
            b.setContentTitle("Listening")
             .setContentText("Keeps going until you tap the bubble or Stop")
             .setVisibility(Notification.VISIBILITY_PUBLIC)
             .addAction(new Notification.Action.Builder(null, "Stop", fin).build());
        } else {
            b.setContentTitle("Whispr bubble is on")
             .setContentText("Tap the bubble in any app to dictate")
             .addAction(new Notification.Action.Builder(null, "Turn off", stop).build());
        }
        return b.build();
    }

    private void setListening(boolean on) {
        NotificationManager nm = getSystemService(NotificationManager.class);
        try { nm.notify(1, buildNotification(on)); } catch (Exception ignored) { }
        if (on) {
            if (wake == null) {
                android.os.PowerManager pm = getSystemService(android.os.PowerManager.class);
                wake = pm.newWakeLock(android.os.PowerManager.PARTIAL_WAKE_LOCK, "whispr:dictation");
                wake.setReferenceCounted(false);
            }
            wake.acquire(4 * 60 * 60 * 1000L); // safety cap: 4 hours
        } else if (wake != null && wake.isHeld()) {
            wake.release();
        }
    }

    // ---------- bubble window ----------

    private void showBubble() {
        if (!Settings.canDrawOverlays(this)) { toast("Allow 'Display over other apps' first"); stopSelf(); return; }
        wm = getSystemService(WindowManager.class);
        bubble = new BubbleView(this);
        int size = dp(68);
        lp = new WindowManager.LayoutParams(size, size,
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
            // Not focusable, so the app underneath keeps its cursor and keyboard.
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE | WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS,
            PixelFormat.TRANSLUCENT);
        lp.gravity = Gravity.TOP | Gravity.START;
        DisplayMetrics dm = getResources().getDisplayMetrics();
        lp.x = prefs.bubbleX() < 0 ? dm.widthPixels - size : prefs.bubbleX();
        lp.y = prefs.bubbleY();
        bubble.setOnTouchListener(new DragTap());
        wm.addView(bubble, lp);
    }

    private class DragTap implements android.view.View.OnTouchListener {
        private float downX, downY; private int startX, startY; private boolean dragging, longFired;
        private final int slop = ViewConfiguration.get(BubbleService.this).getScaledTouchSlop();
        private final Runnable longPress = () -> {
            longFired = true;
            toast("Bubble turned off. Open Whispr Bubble to turn it back on.");
            stopSelf();
        };

        @Override public boolean onTouch(android.view.View v, MotionEvent e) {
            switch (e.getActionMasked()) {
                case MotionEvent.ACTION_DOWN:
                    downX = e.getRawX(); downY = e.getRawY(); startX = lp.x; startY = lp.y;
                    dragging = false; longFired = false;
                    main.postDelayed(longPress, 900);
                    return true;
                case MotionEvent.ACTION_MOVE:
                    float dx = e.getRawX() - downX, dy = e.getRawY() - downY;
                    if (!dragging && Math.hypot(dx, dy) > slop) { dragging = true; main.removeCallbacks(longPress); }
                    if (dragging && bubble != null) {
                        lp.x = startX + (int) dx; lp.y = startY + (int) dy;
                        wm.updateViewLayout(bubble, lp);
                    }
                    return true;
                case MotionEvent.ACTION_UP:
                    main.removeCallbacks(longPress);
                    if (longFired) return true;
                    if (dragging) snapToEdge(); else onTap();
                    return true;
                case MotionEvent.ACTION_CANCEL:
                    main.removeCallbacks(longPress);
                    return true;
            }
            return false;
        }
    }

    private void snapToEdge() {
        if (bubble == null) return;
        int w = getResources().getDisplayMetrics().widthPixels;
        lp.x = (lp.x + lp.width / 2 < w / 2) ? 0 : w - lp.width;
        lp.y = Math.max(0, lp.y);
        wm.updateViewLayout(bubble, lp);
        prefs.bubblePos(lp.x, lp.y);
    }

    // ---------- dictation ----------

    private void onTap() {
        switch (bubble.getState()) {
            case IDLE: startDictation(); break;
            case LISTENING: stopDictation(); break;
            case WORKING: break;
        }
    }

    private void startDictation() {
        if (checkSelfPermission(Manifest.permission.RECORD_AUDIO) != PackageManager.PERMISSION_GRANTED) {
            toast("Allow the microphone in Whispr Bubble first");
            startActivity(new Intent(this, MainActivity.class).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK));
            return;
        }
        if (!SpeechRecognizer.isRecognitionAvailable(this)) {
            toast("No speech recognizer on this phone. Install or enable the Google app.");
            return;
        }
        buffer.setLength(0); partial = ""; userStopped = false; emptyInARow = 0; netErrors = 0; clientErrors = 0;
        bubble.setState(BubbleView.State.LISTENING);
        setListening(true);
        listen();
    }

    private void listen() {
        if (rec == null) {
            rec = SpeechRecognizer.createSpeechRecognizer(this);
            rec.setRecognitionListener(new Listener());
        }
        Intent i = new Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH)
            .putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
            .putExtra(RecognizerIntent.EXTRA_LANGUAGE, prefs.lang())
            .putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, true)
            .putExtra(RecognizerIntent.EXTRA_CALLING_PACKAGE, getPackageName())
            .putExtra(RecognizerIntent.EXTRA_SPEECH_INPUT_COMPLETE_SILENCE_LENGTH_MILLIS, 2500L)
            .putExtra(RecognizerIntent.EXTRA_SPEECH_INPUT_POSSIBLY_COMPLETE_SILENCE_LENGTH_MILLIS, 2500L);
        if (Build.VERSION.SDK_INT >= 33) {
            i.putExtra(RecognizerIntent.EXTRA_ENABLE_FORMATTING, RecognizerIntent.FORMATTING_OPTIMIZE_QUALITY);
        }
        partial = "";
        rec.startListening(i);
    }

    private void stopDictation() {
        userStopped = true;
        if (rec != null) rec.stopListening();
        main.postDelayed(stopFallback, 4000); // if the recognizer never answers
    }

    private void append(String s) {
        if (s == null || s.trim().isEmpty()) return;
        if (buffer.length() > 0) buffer.append(' ');
        buffer.append(s.trim());
    }

    private class Listener implements RecognitionListener {
        @Override public void onReadyForSpeech(Bundle b) { }
        @Override public void onBeginningOfSpeech() { }
        @Override public void onRmsChanged(float db) {
            if (bubble != null && bubble.getState() == BubbleView.State.LISTENING) bubble.setLevel((db + 2f) / 12f);
        }
        @Override public void onBufferReceived(byte[] b) { }
        @Override public void onEndOfSpeech() { }
        @Override public void onEvent(int t, Bundle b) { }

        @Override public void onPartialResults(Bundle b) {
            ArrayList<String> r = b.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION);
            if (r != null && !r.isEmpty() && !r.get(0).isEmpty()) partial = r.get(0);
        }

        @Override public void onResults(Bundle b) {
            ArrayList<String> r = b.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION);
            String best = (r != null && !r.isEmpty() && !r.get(0).isEmpty()) ? r.get(0) : partial;
            append(best);
            partial = "";
            if (best == null || best.isEmpty()) emptyInARow++; else { emptyInARow = 0; netErrors = 0; clientErrors = 0; }
            afterSegment();
        }

        @Override public void onError(int err) {
            append(partial); // keep anything heard before the error
            partial = "";
            if (err == SpeechRecognizer.ERROR_INSUFFICIENT_PERMISSIONS) {
                toast("Microphone permission missing. Open Whispr Bubble.");
                userStopped = true;
            } else if (err == SpeechRecognizer.ERROR_NETWORK || err == SpeechRecognizer.ERROR_NETWORK_TIMEOUT
                    || err == SpeechRecognizer.ERROR_SERVER) {
                // Brief signal drops are common with the screen off: retry for about a minute before giving up.
                if (++netErrors > 30) {
                    toast("Speech service needs internet (or download offline speech in Google settings)");
                    userStopped = true;
                }
            } else if (err == SpeechRecognizer.ERROR_RECOGNIZER_BUSY || err == SpeechRecognizer.ERROR_CLIENT) {
                if (rec != null) { rec.destroy(); rec = null; }
                if (++clientErrors > 20) { toast("Speech service stopped responding"); userStopped = true; }
            } else {
                emptyInARow++; // no match / silence
            }
            afterSegment();
        }
    }

    /** Called after each recognizer session ends. Keep going until the user taps stop or goes quiet. */
    private void afterSegment() {
        if (bubble == null) return;
        if (!userStopped) {
            // Continuous mode: never stop on silence, only when the user taps stop.
            // Off: stop after one quiet stretch, like normal Android voice typing.
            if (prefs.continuous()) { main.postDelayed(this::listenIfStillOn, (netErrors + clientErrors) > 0 ? 2000 : 150); return; }
            if (emptyInARow < 1 && buffer.length() == 0) { listen(); return; }
        }
        finish();
    }

    private void listenIfStillOn() {
        if (bubble != null && bubble.getState() == BubbleView.State.LISTENING && !userStopped) listen();
    }

    private void finish() {
        main.removeCallbacks(stopFallback);
        if (bubble == null || bubble.getState() != BubbleView.State.LISTENING) return;
        main.removeCallbacksAndMessages(null);
        setListening(false);
        if (rec != null) rec.cancel();
        String raw = buffer.toString();
        buffer.setLength(0);
        String clean = Cleanup.clean(raw);
        if (clean.isEmpty()) { toast("Didn't catch that"); bubble.setState(BubbleView.State.IDLE); return; }

        String key = prefs.groqKey();
        if (prefs.polish() && !key.isEmpty()) {
            bubble.setState(BubbleView.State.WORKING);
            new Thread(() -> {
                String out = clean; String note = null;
                try { out = Polish.run(key, clean); }
                catch (Exception e) { note = "AI polish failed, used basic cleanup"; }
                final String fOut = out, fNote = note;
                main.post(() -> { if (fNote != null) toast(fNote); deliver(fOut); });
            }).start();
        } else {
            deliver(clean);
        }
    }

    private void deliver(String text) {
        if (bubble != null) bubble.setState(BubbleView.State.IDLE);
        TypeService ts = TypeService.instance;
        boolean ok = false;
        try { ok = ts != null && ts.insert(text); } catch (Exception ignored) { }
        if (!ok) {
            TypeService.copy(this, text);
            toast(ts == null ? "Copied. Turn on the typing helper in Whispr Bubble to insert automatically."
                             : "Copied. Long-press the text box and tap Paste.");
        }
    }

    // ---------- helpers ----------

    private void toast(String s) { main.post(() -> Toast.makeText(this, s, Toast.LENGTH_LONG).show()); }
    private int dp(int v) { return Math.round(v * getResources().getDisplayMetrics().density); }

    @Override public void onDestroy() {
        running = false;
        main.removeCallbacksAndMessages(null);
        if (wake != null && wake.isHeld()) wake.release();
        if (rec != null) { rec.destroy(); rec = null; }
        if (bubble != null && wm != null) { try { wm.removeView(bubble); } catch (Exception ignored) { } }
        bubble = null;
        super.onDestroy();
    }
}
