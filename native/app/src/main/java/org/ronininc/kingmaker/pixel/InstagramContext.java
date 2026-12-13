package org.ronininc.kingmaker.pixel;

import android.app.Activity;
import android.app.AlertDialog;
import android.app.KeyguardManager;
import android.app.Notification;
import android.content.Context;
import android.os.PowerManager;
import android.os.Process;
import android.service.notification.StatusBarNotification;
import android.widget.Toast;

import java.util.ArrayList;
import java.util.List;
import java.util.function.BiConsumer;
import java.util.function.BooleanSupplier;
import java.util.function.Consumer;

/** Reads one explicitly requested live notification. Does not store or export the inbox. */
final class InstagramContext {
    private static final String PACKAGE="com.instagram.android";
    private static final long AGE=120_000;
    private final Activity activity;
    private final BooleanSupplier usable;
    private Binding lastRead;
    private record Binding(String key,long posted,String digest) {}
    private record Entry(Binding binding,String sender,String excerpt) {}
    InstagramContext(Activity activity,BooleanSupplier usable){this.activity=activity;this.usable=usable;}
    private android.content.SharedPreferences prefs(){ return activity.getSharedPreferences("ronin-notification-context",Context.MODE_PRIVATE); }
    void settings(){
        boolean on=prefs().getBoolean("enabled",false);
        new AlertDialog.Builder(activity).setTitle("Read Instagram notifications")
            .setMessage("With notification access enabled, Ronin reads one visible notification when you ask. Nothing goes to Kingmaker until you review and confirm the specific excerpt. This does not give Ronin access to your Instagram inbox.")
            .setPositiveButton(on?"Turn off":"Enable",(d,w)->{
                prefs().edit().putBoolean("enabled",!on).apply();clear();
            }).setNegativeButton("Close",null).show();
    }
    void clear(){lastRead=null;}
    private boolean allowed(){
        var keyguard=activity.getSystemService(KeyguardManager.class);
        var power=activity.getSystemService(PowerManager.class);
        return usable.getAsBoolean() && prefs().getBoolean("enabled",false)
                && keyguard!=null && !keyguard.isDeviceLocked() && !keyguard.isKeyguardLocked()
                && power!=null && power.isInteractive();
    }
    boolean accept(String text,BiConsumer<String,String> show,Consumer<PendingDraft> askStudio){
        var request=NotificationBrief.parse(text);
        if(request==null)return false;
        if(!allowed()) { toast("Enable Instagram notification reading in Ronin settings first");return true; }
        if(request.action()==NotificationBrief.Action.READ){
            var entries=live(null);
            if(entries.size()!=1){
                clear();
                toast(entries.isEmpty()?"No readable recent Instagram message. Check notification access.":"More than one Instagram message is recent. Open Instagram to choose.");
                return true;
            }
            var entry=entries.get(0);
            lastRead=entry.binding();
            show.accept(entry.sender(),entry.excerpt());
            return true;
        }
        var binding=lastRead;
        if(binding==null){toast("Ask Ronin to read a recent Instagram notification first");return true;}
        var same=live(binding);
        if(same.size()!=1){clear();toast("That notification changed or expired. Nothing sent.");return true;}
        askStudio.accept(new PendingDraft(same.get(0).sender(),same.get(0).excerpt(),request.direction(),
                ()->allowed() && live(binding).size()==1));
        return true;
    }
    record PendingDraft(String sender,String excerpt,String direction,BooleanSupplier stillCurrent) {}
    private List<Entry> live(Binding selected){
        var out=new ArrayList<Entry>();
        var listener=InstagramReplies.listener.get();
        if(listener==null)return out;
        try {
            var notices=selected==null?listener.getActiveNotifications():listener.getActiveNotifications(new String[]{selected.key()});
            if(notices==null)return out;
            long now=System.currentTimeMillis();
            for(StatusBarNotification sbn:notices){
                if(sbn==null||!PACKAGE.equals(sbn.getPackageName())||!Process.myUserHandle().equals(sbn.getUser())
                    ||sbn.isOngoing()||sbn.getPostTime()>now||now-sbn.getPostTime()>AGE)continue;
                var n=sbn.getNotification();
                if(n==null||n.extras==null||!Notification.CATEGORY_MESSAGE.equals(n.category)
                    ||n.visibility==Notification.VISIBILITY_SECRET||(n.flags&Notification.FLAG_GROUP_SUMMARY)!=0)continue;
                String sender=safe(n.extras.getCharSequence(Notification.EXTRA_TITLE),65);
                String excerpt=safe(n.extras.getCharSequence(Notification.EXTRA_TEXT),430);
                if(sender.isEmpty()||excerpt.isEmpty())continue;
                var binding=new Binding(sbn.getKey(),sbn.getPostTime(),fingerprint(sender,excerpt));
                if(selected==null||selected.equals(binding))out.add(new Entry(binding,sender,excerpt));
            }
        }catch(RuntimeException ignored){} return out;
    }
    private static String safe(CharSequence s,int limit){return NotificationBrief.excerpt(s==null?null:s.toString(),limit);}
    private static String fingerprint(String a,String b){
        try{
            var digest=java.security.MessageDigest.getInstance("SHA-256");
            return android.util.Base64.encodeToString(digest.digest((a+"\n"+b).getBytes(java.nio.charset.StandardCharsets.UTF_8)),android.util.Base64.NO_WRAP);
        }catch(java.security.NoSuchAlgorithmException impossible){throw new IllegalStateException(impossible);}
    }
    private void toast(String text){Toast.makeText(activity,text,Toast.LENGTH_LONG).show();}
}
