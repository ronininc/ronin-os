package org.ronininc.kingmaker.pixel;

import android.animation.ValueAnimator;
import android.app.Activity;
import android.app.AlertDialog;
import android.app.KeyguardManager;
import android.app.Notification;
import android.app.NotificationManager;
import android.content.ActivityNotFoundException;
import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.graphics.drawable.Drawable;
import android.graphics.drawable.GradientDrawable;
import android.os.PowerManager;
import android.provider.Settings;
import android.service.notification.NotificationListenerService;
import android.service.notification.StatusBarNotification;
import android.view.Gravity;
import android.view.View;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;

import java.lang.ref.WeakReference;
import java.util.function.BooleanSupplier;

/** Unlocked foreground orb only. Never reads notification text, images, actions or history. */
public final class OrbNotifications {
    private static final String PREFS = "orb_notification_preferences", KEY = "visual_preview_enabled";
    private static final String CALLS = "active_call_preview_enabled";
    private static WeakReference<OrbNotifications> foreground = new WeakReference<>(null);
    private final Activity activity;
    private final FrameLayout field;
    private final View orb;
    private final BooleanSupplier available;
    private final Runnable reset = this::fadeBack;
    private LinearLayout card;
    private int lastKey;
    private long lastTime = -100_000L;
    private boolean active;

    OrbNotifications(Activity activity, FrameLayout field, View orb, BooleanSupplier available) {
        this.activity=activity; this.field=field; this.orb=orb; this.available=available;
    }
    void resume() { active = true; foreground = new WeakReference<>(this); }
    void pause() {
        active = false;
        if (foreground.get() == this) foreground.clear();
        hide();
    }
    private static boolean enabled(Context c) {
        return c.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getBoolean(KEY, false);
    }
    private static boolean callPreviews(Context c) {
        return c.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getBoolean(CALLS,false);
    }
    String diagnosticState() {
        return "Notification access: " + (!hasAccess()?"not granted":!Listener.connected?"waiting for Android":"connected")
                + "\nOrb previews: " + (enabled(activity)?"on":"off")
                + "\nOngoing call previews: " + (callPreviews(activity)?"requested · needs Android Real-time":"off");
    }
    private ComponentName listenerComponent() { return new ComponentName(activity, Listener.class); }
    private boolean hasAccess() {
        var manager = activity.getSystemService(NotificationManager.class);
        return manager != null && manager.isNotificationListenerAccessGranted(listenerComponent());
    }
    private boolean canShow() {
        if (!active || !activity.hasWindowFocus() || !available.getAsBoolean()) return false;
        var privacy = activity.getSystemService(KeyguardManager.class);
        var power = activity.getSystemService(PowerManager.class);
        return privacy != null
                && !privacy.isKeyguardLocked() && !privacy.isDeviceLocked() && power != null && power.isInteractive();
    }
    private void androidAccess() {
        try {
            activity.startActivity(new Intent(Settings.ACTION_NOTIFICATION_LISTENER_DETAIL_SETTINGS)
                    .putExtra(Settings.EXTRA_NOTIFICATION_LISTENER_COMPONENT_NAME, listenerComponent().flattenToString()));
        } catch (ActivityNotFoundException e) {
            try { activity.startActivity(new Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS)); }
            catch (ActivityNotFoundException ignored) {}
        }
    }
    private void callSettings() {
        boolean calls=callPreviews(activity);
        new AlertDialog.Builder(activity).setTitle("Ongoing call previews")
            .setMessage((calls?"On in Kingmaker.":"Off in Kingmaker.")
                +"\n\nShow an app icon and Call alert for ongoing calls only. No caller name, phone number or audio. Android’s Real-time notification category must also be checked.")
            .setPositiveButton(calls?"Turn off":"Turn on", (d,w)->{
                activity.getSharedPreferences(PREFS,Context.MODE_PRIVATE).edit().putBoolean(CALLS,!calls).apply();
                if(!calls)androidAccess(); else hide();
            })
            .setNeutralButton("Android settings",(d,w)->androidAccess()).setNegativeButton("Close",null).show();
    }
    void settings() {
        boolean on = enabled(activity), granted = hasAccess();
        String state = !on ? "Off." : !granted ? "Android notification access is needed."
                : !Listener.connected ? "Access granted. Waiting for Android to connect." : "On.";
        new AlertDialog.Builder(activity).setTitle("Orb notification previews")
            .setMessage(state + "\n\nWhen the orb is visible and your phone is unlocked, it can briefly show the app’s icon and alert type, including for silent alerts. No notification text is read or kept for previews. Android controls sound.")
            .setPositiveButton(on && granted ? "Turn off" : "Turn on", (d, w) -> {
                boolean enable = !(on && granted);
                activity.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit().putBoolean(KEY, enable).apply();
                if (!enable) hide();
                else if (!hasAccess()) androidAccess();
            })
            .setNeutralButton("Preview", (d, w) -> field.postDelayed(() -> {
                if (canShow()) show("Sample alert", "New message",
                        RoninIcons.glyph(RoninIcons.Glyph.MESSAGE, dp(60)));
            }, 300))
            .setNegativeButton("Calls", (d,w)->callSettings()).show();
    }
    private int dp(int n) { return Math.round(activity.getResources().getDisplayMetrics().density * n); }
    private void display(String pkg, String category, int key) {
        long now = android.os.SystemClock.elapsedRealtime();
        if (!enabled(activity) || !canShow() || card != null || (key == lastKey && now - lastTime < 15000L)
                || now - lastTime < 700L) return;
        lastKey = key;
        lastTime = now;
        var pm = activity.getPackageManager();
        String label = "App";
        Drawable icon = RoninIcons.glyph(RoninIcons.Glyph.APPS, dp(60));
        try {
            var info = pm.getApplicationInfo(pkg, 0);
            label = pm.getApplicationLabel(info).toString().replaceAll("[\\p{Cc}\\p{Cf}]", " ").strip();
            if (label.isBlank()) label = "App";
            if (label.codePointCount(0,label.length()) > 38) label = label.substring(0,label.offsetByCodePoints(0,38));
            Drawable actual = pm.getApplicationIcon(info);
            if (actual != null) icon = actual;
        } catch (PackageManager.NameNotFoundException | SecurityException ignored) {}
        show(label, category, icon);
        DeviceDiagnostics.observed(activity,"orbAt");
    }
    private void show(String label, String category, Drawable icon) {
        if (card != null) return;
        boolean motion = ValueAnimator.areAnimatorsEnabled();
        var next = new LinearLayout(activity);
        next.setGravity(Gravity.CENTER);
        next.setOrientation(LinearLayout.VERTICAL);
        next.setPadding(dp(34), dp(20), dp(34), dp(20));
        var backdrop = new GradientDrawable();
        backdrop.setShape(GradientDrawable.OVAL);
        backdrop.setColor(0xff000000);
        backdrop.setStroke(dp(1), 0xff454545);
        next.setBackground(backdrop);
        var image = new ImageView(activity);
        image.setImageDrawable(icon);
        image.setScaleType(ImageView.ScaleType.FIT_CENTER);
        image.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
        next.addView(image, new LinearLayout.LayoutParams(dp(74), dp(74)));
        var text = new TextView(activity);
        text.setText(label + " · " + category);
        text.setTextColor(0xfff2f0ea);
        text.setTextSize(15);
        text.setGravity(Gravity.CENTER);
        text.setMaxLines(2);
        text.setEllipsize(android.text.TextUtils.TruncateAt.END);
        text.setPadding(0, dp(13), 0, 0);
        text.setAccessibilityLiveRegion(View.ACCESSIBILITY_LIVE_REGION_POLITE);
        next.addView(text, new LinearLayout.LayoutParams(-2,-2));
        next.setOnClickListener(v -> fadeBack());
        next.setFocusable(true);
        next.setContentDescription(label + ", " + category + ". Tap to dismiss.");
        card = next;
        orb.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
        orb.setEnabled(false);
        FrameLayout.LayoutParams orbBounds = (FrameLayout.LayoutParams) orb.getLayoutParams();
        field.addView(next, new FrameLayout.LayoutParams(orbBounds.width, orbBounds.height, Gravity.CENTER));
        if (motion) {
            next.setAlpha(0f); next.setScaleX(.72f); next.setScaleY(.72f);
            orb.animate().alpha(0f).scaleX(.66f).scaleY(.66f).setDuration(235).start();
            next.animate().alpha(1f).scaleX(1f).scaleY(1f).setDuration(235).start();
        } else {
            orb.setAlpha(0f);
        }
        field.postDelayed(reset, 2550);
    }
    private void fadeBack() {
        if (card == null) return;
        if (!ValueAnimator.areAnimatorsEnabled()) { hide(); return; }
        field.removeCallbacks(reset);
        var closing = card;
        orb.animate().alpha(1f).scaleX(1f).scaleY(1f).setDuration(240).start();
        closing.animate().alpha(0f).scaleX(.75f).scaleY(.75f).setDuration(240)
                .withEndAction(() -> { if (card == closing) hide(); }).start();
    }
    void hide() {
        field.removeCallbacks(reset);
        if (card == null) return;
        var old = card; card = null;
        old.animate().cancel();
        orb.animate().cancel();
        field.removeView(old);
        orb.setAlpha(1f); orb.setScaleX(1f); orb.setScaleY(1f);
        orb.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_AUTO);
        orb.setEnabled(true);
    }
    private static String category(String value) {
        if (Notification.CATEGORY_MESSAGE.equals(value)) return "New message";
        if (Notification.CATEGORY_CALL.equals(value) || Notification.CATEGORY_MISSED_CALL.equals(value)) return "Call alert";
        if (Notification.CATEGORY_EVENT.equals(value) || Notification.CATEGORY_REMINDER.equals(value)) return "Reminder";
        if (Notification.CATEGORY_ALARM.equals(value)) return "Alarm";
        return "New notification";
    }
    public static final class Listener extends NotificationListenerService {
        private static volatile boolean connected;
        @Override public void onListenerConnected() {
            super.onListenerConnected();
            connected = true;
            InstagramReplies.changed(null);
            InstagramReplies.listener = new WeakReference<>(this);
        }
        @Override public void onListenerDisconnected() {
            connected = false;
            InstagramReplies.changed(null);
            if(InstagramReplies.listener.get()==this)InstagramReplies.listener.clear();
            super.onListenerDisconnected();
        }
        @Override public void onNotificationRemoved(StatusBarNotification sbn) {
            InstagramReplies.changed(sbn);
        }
        @Override public void onNotificationPosted(StatusBarNotification sbn, RankingMap ranks) {
            InstagramReplies.changed(sbn);
            OrbNotifications home = foreground.get();
            if (home == null || !enabled(home.activity) || !home.canShow() || sbn == null || ranks == null
                    || !android.os.Process.myUserHandle().equals(sbn.getUser())
                    || getPackageName().equals(sbn.getPackageName())) return;
            Notification n = sbn.getNotification();
            if (n == null || n.visibility == Notification.VISIBILITY_SECRET
                    || (n.flags & Notification.FLAG_GROUP_SUMMARY) != 0) return;
            boolean ongoing=sbn.isOngoing() || (n.flags & (Notification.FLAG_FOREGROUND_SERVICE | Notification.FLAG_ONGOING_EVENT))!=0;
            if (ongoing && !(callPreviews(home.activity) && Notification.CATEGORY_CALL.equals(n.category))) return;
            Ranking r = new Ranking();
            if (!ranks.getRanking(sbn.getKey(), r) || r.getImportance() < NotificationManager.IMPORTANCE_MIN
                    || !r.matchesInterruptionFilter()) return;
            home.display(sbn.getPackageName(), category(n.category), sbn.getKey().hashCode());
        }
    }
}
