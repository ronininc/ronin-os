package org.ronininc.kingmaker.pixel;

import android.animation.ValueAnimator;
import android.app.Activity;
import android.app.AlertDialog;
import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.nfc.NfcAdapter;
import android.os.Handler;
import android.os.Looper;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Toast;

final class NfcRipple {
    private final AssistantActivity home;
    private final Handler main = new Handler(Looper.getMainLooper());
    private AlertDialog scan;
    private NfcAdapter reader;
    private long sequence;
    private final Runnable timeout = () -> { if (scan != null) scan.dismiss(); };
    NfcRipple(AssistantActivity home) { this.home = home; }

    void offer() {
        var adapter = NfcAdapter.getDefaultAdapter(home);
        var menu = new AlertDialog.Builder(home).setTitle("NFC ripple")
                .setMessage("Preview the ripple, or scan a compatible tag for up to 15 seconds. Ronin doesn’t read the tag’s contents. Tap-to-pay pauses only while scanning.")
                .setNegativeButton("Done", null).setNeutralButton("Preview", (d,w) -> home.getWindow().getDecorView().post(this::show));
        if (adapter != null) menu.setPositiveButton("Scan tag", (d,w) -> home.getWindow().getDecorView().post(() -> start(adapter)));
        menu.show();
    }

    private void start(NfcAdapter adapter) {
        if (home.isFinishing() || home.isDestroyed()
                || !home.getLifecycleSafeForNfc()) return;
        if (!adapter.isEnabled()) { Toast.makeText(home, "Turn on NFC in Android settings", Toast.LENGTH_SHORT).show(); return; }
        stop();
        final long run = ++sequence;
        scan = new AlertDialog.Builder(home).setTitle("Hold a tag near your Pixel")
                .setMessage("Waiting for one NFC tag. Tap-to-pay is paused while this is open.")
                .setNegativeButton("Cancel", null).create();
        scan.setOnDismissListener(d -> stop());
        scan.show();
        reader = adapter;
        try {
            adapter.enableReaderMode(home, ignored -> main.post(() -> {
                if (sequence != run || reader != adapter || scan == null || !scan.isShowing()) return;
                stop();
                home.getWindow().getDecorView().post(this::show);
            }), NfcAdapter.FLAG_READER_NFC_A | NfcAdapter.FLAG_READER_NFC_B | NfcAdapter.FLAG_READER_NFC_F
                    | NfcAdapter.FLAG_READER_NFC_V | NfcAdapter.FLAG_READER_SKIP_NDEF_CHECK
                    | NfcAdapter.FLAG_READER_NO_PLATFORM_SOUNDS, null);
            main.postDelayed(timeout, 15_000);
        } catch (IllegalStateException | SecurityException ex) {
            stop();
            Toast.makeText(home, "NFC scan unavailable", Toast.LENGTH_SHORT).show();
        }
    }
    void stop() {
        sequence++;
        main.removeCallbacks(timeout);
        if (reader != null) {
            try { reader.disableReaderMode(home); } catch (IllegalStateException | SecurityException ignored) {}
            reader = null;
        }
        if (scan != null) {
            var old = scan;
            scan = null;
            old.setOnDismissListener(null);
            old.dismiss();
        }
    }
    private void show() {
        if (home.isFinishing() || home.isDestroyed() || !home.getLifecycleSafeForNfc()) return;
        ViewGroup root = home.findViewById(android.R.id.content);
        var wave = new Wave(home);
        root.addView(wave, new ViewGroup.LayoutParams(-1,-1));
        if (!ValueAnimator.areAnimatorsEnabled()) {
            wave.value = .63f; wave.invalidate(); wave.postDelayed(() -> root.removeView(wave), 280); return;
        }
        ValueAnimator anim = ValueAnimator.ofFloat(0f,1f);
        anim.setDuration(780);
        anim.addUpdateListener(a -> { wave.value = (Float)a.getAnimatedValue(); wave.invalidate(); });
        anim.addListener(new android.animation.AnimatorListenerAdapter() {
            @Override public void onAnimationEnd(android.animation.Animator a) { root.removeView(wave); }
        });
        anim.start();
    }
    private static final class Wave extends View {
        final Paint ink = new Paint(Paint.ANTI_ALIAS_FLAG);
        float value;
        Wave(Context c) { super(c); setImportantForAccessibility(IMPORTANT_FOR_ACCESSIBILITY_NO); }
        @Override protected void onDraw(Canvas c) {
            float x=getWidth()/2f, y=getHeight()/2f, length=(float)Math.hypot(x,y);
            ink.setStyle(Paint.Style.STROKE);
            for (int i=0;i<3;i++) {
                float f=Math.max(0,value-i*.095f);
                if(f<=0) continue;
                ink.setColor(0xffd4e2e6);
                ink.setAlpha((int)(128*(1f-f)));
                ink.setStrokeWidth(2f+5f*(1f-f));
                c.drawCircle(x,y,length*(.05f+f*1.23f),ink);
            }
        }
    }
}
