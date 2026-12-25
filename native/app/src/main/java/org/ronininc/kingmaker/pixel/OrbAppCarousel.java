package org.ronininc.kingmaker.pixel;

import android.app.Activity;
import android.content.Context;
import android.content.SharedPreferences;
import android.graphics.Color;
import android.graphics.drawable.GradientDrawable;
import android.text.TextUtils;
import android.view.Gravity;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewConfiguration;
import android.view.accessibility.AccessibilityNodeInfo;
import android.widget.Button;
import android.widget.FrameLayout;
import android.widget.TextView;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.function.Predicate;
import java.util.function.Supplier;

/** A home-only app orbit. No usage-access permission, network or microphone. */
final class OrbAppCarousel {
    private static final String PREFS = "ronin_app_launches";
    private static final int MAX_APPS = 5;
    private static final int ACCESSIBILITY_OPEN = 0x01000f01;
    private final Activity activity;
    private final FrameLayout field;
    private final MeshOrb orb;
    private final TextView hint;
    private final Supplier<String> idleHint;
    private final Predicate<RoninApps.Entry> launch;
    private final ArrayList<Button> tiles = new ArrayList<>();
    private final int slop;
    private Object backCallback;
    private boolean open, dragging, vertical, paused;
    private int pointer = MotionEvent.INVALID_POINTER_ID;
    private float x, y, angle, baseAngle;

    OrbAppCarousel(Activity activity, FrameLayout field, MeshOrb orb, TextView hint,
            Supplier<String> idleHint, Predicate<RoninApps.Entry> launch) {
        this.activity = activity; this.field = field; this.orb = orb;
        this.hint = hint; this.idleHint = idleHint; this.launch = launch;
        slop = ViewConfiguration.get(activity).getScaledTouchSlop();
        orb.setOnTouchListener(this::touch);
        field.addOnLayoutChangeListener((view, left, top, right, bottom, ol, ot, or, ob) -> {
            if (open && (right-left != or-ol || bottom-top != ob-ot)) layoutTiles();
        });
        orb.setAccessibilityDelegate(new View.AccessibilityDelegate() {
            @Override public void onInitializeAccessibilityNodeInfo(View host, AccessibilityNodeInfo info) {
                super.onInitializeAccessibilityNodeInfo(host, info);
                info.addAction(new AccessibilityNodeInfo.AccessibilityAction(ACCESSIBILITY_OPEN,
                        open ? "Close favorite apps" : "Show favorite apps"));
            }
            @Override public boolean performAccessibilityAction(View host, int action, android.os.Bundle args) {
                if (action == ACCESSIBILITY_OPEN) {
                    if (open) close(); else show();
                    return true;
                }
                return super.performAccessibilityAction(host, action, args);
            }
        });
        refreshCaption();
    }

    static void record(Activity activity, String pkg) {
        SharedPreferences prefs = activity.getSharedPreferences(PREFS, Context.MODE_PRIVATE);
        long count = prefs.getLong("n:" + pkg, 0);
        prefs.edit().putLong("n:" + pkg, Math.min(count + 1, 1_000_000))
                .putLong("t:" + pkg, System.currentTimeMillis()).apply();
    }

    boolean isOpen() { return open; }
    /** The live camera needs the space around the orb, so favorite apps wait until it closes. */
    void pause(boolean value) { paused = value; if (value) close(); refreshCaption(); }
    void refreshCaption() {
        hint.setText(open ? "Tap an app to open it" : idleHint.get());
        orb.setContentDescription(open ? "Close favorite apps" : idleHint.get());
    }

    void close() {
        if (!open) return;
        open = false;
        if (android.os.Build.VERSION.SDK_INT >= 33 && backCallback != null) {
            activity.getOnBackInvokedDispatcher().unregisterOnBackInvokedCallback(
                    (android.window.OnBackInvokedCallback) backCallback);
            backCallback = null;
        }
        for (Button tile : tiles) field.removeView(tile);
        tiles.clear();
        orb.setCarousel(false);
        refreshCaption();
    }

    private void show() {
        if (open || paused) return;
        var prefs=activity.getSharedPreferences(PREFS,Context.MODE_PRIVATE);
        var apps=RoninApps.list(activity);
        apps.sort((a,b)->{
            String pa=a.packageName(),pb=b.packageName();
            return OrbMotion.compare(prefs.getLong("n:"+pa,0),prefs.getLong("t:"+pa,0),
                    prefs.getLong("n:"+pb,0),prefs.getLong("t:"+pb,0));
        });
        var shown = new HashSet<String>();
        for (var entry : apps) {
            if (!shown.add(entry.packageName())) continue;
            String label = entry.label();
            Button tile = new Button(activity);
            tile.setText(label);
            tile.setAllCaps(false);
            tile.setTextColor(Color.WHITE);
            tile.setTextSize(10);
            tile.setGravity(Gravity.CENTER);
            tile.setMinWidth(0);
            tile.setMinimumWidth(0);
            tile.setMinHeight(0);
            tile.setMinimumHeight(0);
            tile.setPadding(dp(3), dp(3), dp(3), dp(3));
            tile.setSingleLine(true);
            tile.setEllipsize(TextUtils.TruncateAt.END);
            tile.setContentDescription("Open " + label);
            var icon = RoninApps.icon(entry, dp(27));
            icon.setBounds(0, 0, dp(27), dp(27));
            tile.setCompoundDrawables(null, icon, null, null);
            GradientDrawable background = new GradientDrawable();
            background.setCornerRadius(dp(20));
            background.setColor(0xff161618);
            background.setStroke(dp(1), 0xff656467);
            tile.setBackground(background);
            tile.setOnClickListener(v -> launch.test(entry));
            tile.setOnLongClickListener(v->{RoninApps.tileActions(activity,entry,this::close);return true;});
            tiles.add(tile);
            field.addView(tile, new FrameLayout.LayoutParams(dp(66), dp(51), Gravity.TOP | Gravity.LEFT));
            if (tiles.size() == MAX_APPS) break;
        }
        if (tiles.isEmpty()) return;
        open = true;
        if (android.os.Build.VERSION.SDK_INT >= 33) {
            android.window.OnBackInvokedCallback callback = this::close;
            backCallback = callback;
            activity.getOnBackInvokedDispatcher().registerOnBackInvokedCallback(
                    android.window.OnBackInvokedDispatcher.PRIORITY_DEFAULT, callback);
        }
        angle = 0;
        orb.setCarousel(true);
        refreshCaption();
        layoutTiles();
    }

    private void layoutTiles() {
        int n = tiles.size();
        if (n == 0) return;
        float centerX = field.getWidth() / 2f;
        float centerY = field.getHeight() / 2f;
        float rx = Math.max(0, Math.min(dp(110), centerX - dp(35)));
        float ry = Math.max(0, Math.min(dp(115), centerY - dp(46)));
        for (int i = 0; i < n; i++) {
            double a = Math.toRadians(-90f + angle + i * 360f / n);
            Button tile = tiles.get(i);
            tile.setTranslationX(centerX + (float) Math.cos(a) * rx - dp(33));
            tile.setTranslationY(centerY + (float) Math.sin(a) * ry - dp(26));
        }
    }

    private boolean touch(View v, MotionEvent e) {
        switch (e.getActionMasked()) {
            case MotionEvent.ACTION_DOWN:
                pointer = e.getPointerId(0);
                x = e.getRawX(); y = e.getRawY();
                baseAngle = angle;
                dragging = false;
                v.setPressed(true);
                return true;
            case MotionEvent.ACTION_POINTER_DOWN:
            case MotionEvent.ACTION_CANCEL:
                pointer = MotionEvent.INVALID_POINTER_ID;
                v.setPressed(false);
                if (open) { angle = OrbMotion.snapped(angle, tiles.size()); layoutTiles(); }
                return true;
            case MotionEvent.ACTION_MOVE:
                if (e.getPointerId(0) != pointer) return true;
                float dx = e.getRawX() - x, dy = e.getRawY() - y;
                if (!dragging && OrbMotion.crossedSlop(dx, dy, slop)) {
                    dragging = true;
                    vertical = Math.abs(dy) > Math.abs(dx);
                    if (!open) { show(); baseAngle = 0; }
                    v.setPressed(false);
                }
                if (dragging && open) {
                    angle = baseAngle + (vertical ? dy : dx) * 1.7f / activity.getResources().getDisplayMetrics().density;
                    layoutTiles();
                }
                return true;
            case MotionEvent.ACTION_UP:
                v.setPressed(false);
                if (e.getPointerId(0) != pointer) return true;
                pointer = MotionEvent.INVALID_POINTER_ID;
                if (!dragging && !OrbMotion.crossedSlop(e.getRawX()-x, e.getRawY()-y, slop)) v.performClick();
                else if (open) { angle = OrbMotion.snapped(angle, tiles.size()); layoutTiles(); }
                return true;
            default: return true;
        }
    }

    private int dp(int value) { return Math.round(value * activity.getResources().getDisplayMetrics().density); }
}
