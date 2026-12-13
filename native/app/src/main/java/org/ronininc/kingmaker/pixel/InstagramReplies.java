package org.ronininc.kingmaker.pixel;

import android.app.Activity;
import android.app.AlertDialog;
import android.app.Notification;
import android.app.PendingIntent;
import android.app.RemoteInput;
import android.content.Context;
import android.content.Intent;
import android.os.Bundle;
import android.os.Process;
import android.service.notification.StatusBarNotification;
import android.widget.Toast;
import java.lang.ref.WeakReference;
import java.util.ArrayList;
import java.util.regex.Pattern;

/** Uses only a reply action Instagram itself supplied to Android. Never opens or scrapes an inbox. */
final class InstagramReplies {
    private static final String PKG="com.instagram.android";
    private static final long RECENT=90_000L;
    private static final Pattern COMMAND=Pattern.compile(
        "^(?:hey[, ]+)?(?:(?:can|could) you )?(?:reply|respond)(?: to)? (?:that|this|the instagram notification)(?: and)?(?: just)? (?:say|saying) (.{1,1000})$",Pattern.CASE_INSENSITIVE);
    static volatile WeakReference<OrbNotifications.Listener> listener=new WeakReference<>(null);
    private static final java.util.concurrent.atomic.AtomicLong notificationEpoch = new java.util.concurrent.atomic.AtomicLong();
    static void changed(StatusBarNotification alert) {
        if(alert==null || (PKG.equals(alert.getPackageName()) && Process.myUserHandle().equals(alert.getUser())))
            notificationEpoch.incrementAndGet();
    }
    private InstagramReplies(){}
    private static android.content.SharedPreferences prefs(Context c){return c.getSharedPreferences("ronin-notification-replies",Context.MODE_PRIVATE);}
    static void settings(Activity a) {
        boolean on=prefs(a).getBoolean("instagram",false);
        new AlertDialog.Builder(a).setTitle("Instagram notification replies")
            .setMessage("When Android notification access is allowed, Ronin can draft a reply to one recent Instagram notification that offers a Reply button. You confirm the conversation label and exact message before sending. If no Reply button exists, use Instagram.")
            .setPositiveButton(on?"Turn off":"Enable",(d,w)->prefs(a).edit().putBoolean("instagram",!on).apply())
            .setNegativeButton("Close",null).show();
    }
    static boolean accept(Activity a,String brief){
        var m=COMMAND.matcher(brief.strip());
        if(!m.matches())return false;
        if(!prefs(a).getBoolean("instagram",false)){
            toast(a,"Enable Instagram replies in Ronin settings first");return true;
        }
        var match=choices(null);
        if(match.size()!=1){
            toast(a,match.isEmpty() ? "No recent Instagram alert has a Reply action" : "More than one Instagram alert can be replied to. Open Instagram to choose.");
            return true;
        }
        String body=m.group(1).strip();
        if(body.isEmpty())return true;
        Reply preview=match.get(0);
        String target=label(preview.notice());
        if(target==null){toast(a,"That alert does not identify the conversation");return true;}
        ReplyTarget snapshot=snapshot(preview,target);
        new AlertDialog.Builder(a).setTitle("Reply on Instagram to “"+target+"”?")
            .setMessage(body).setNegativeButton("Cancel",null).setPositiveButton("Send reply",(d,w)->{
                if(!prefs(a).getBoolean("instagram",false))return;
                var privacy=a.getSystemService(android.app.KeyguardManager.class);
                var again=choices(null);
                if(privacy==null||privacy.isDeviceLocked()||privacy.isKeyguardLocked()
                        ||again.size()!=1 || !snapshot.sameForConfirmation(snapshot(again.get(0),label(again.get(0).notice())),again.size())){
                    toast(a,"That alert changed or the phone locked. Nothing sent.");return;
                }
                var item=again.get(0);
                try{
                    Bundle text=new Bundle();
                    text.putCharSequence(item.input().getResultKey(),body);
                    Intent fill=new Intent();
                    RemoteInput.addResultsToIntent(new RemoteInput[]{item.input()},fill,text);
                    RemoteInput.setResultsSource(fill,RemoteInput.SOURCE_FREE_FORM_INPUT);
                    item.action().actionIntent.send(a,0,fill);
                    toast(a,"Reply handed to Instagram");
                }catch(PendingIntent.CanceledException | RuntimeException ex){toast(a,"Reply could not be handed off");}
            }).show();
        return true;
    }
    private record Reply(StatusBarNotification notice,Notification.Action action,RemoteInput input){}
    private static ReplyTarget snapshot(Reply source,String label) {
        var notice=source.notice();
        return new ReplyTarget(notice.getKey(),notice.getPostTime(),notificationEpoch.get(),
                notice.getUser().toString(),label,source.action().actionIntent,source.input().getResultKey());
    }
    private static ArrayList<Reply> choices(String key){
        var replies=new ArrayList<Reply>();var service=listener.get();
        if(service==null)return replies;
        try{
            var notices=key==null?service.getActiveNotifications():service.getActiveNotifications(new String[]{key});
            if(notices==null)return replies;
            long now=System.currentTimeMillis();
            for(var sbn:notices){
                if(sbn==null||!PKG.equals(sbn.getPackageName())||!Process.myUserHandle().equals(sbn.getUser())
                        ||now-sbn.getPostTime()>RECENT||sbn.getPostTime()>now||sbn.isOngoing())continue;
                var n=sbn.getNotification();
                if(n==null||n.visibility==Notification.VISIBILITY_SECRET||(n.flags&Notification.FLAG_GROUP_SUMMARY)!=0||n.actions==null)continue;
                for(var act:n.actions){
                    if(act==null||act.getSemanticAction()!=Notification.Action.SEMANTIC_ACTION_REPLY
                            ||act.actionIntent==null||act.actionIntent.isImmutable()
                            ||!PKG.equals(act.actionIntent.getCreatorPackage())||act.getRemoteInputs()==null)continue;
                    for(var input:act.getRemoteInputs())if(input!=null&&input.getAllowFreeFormInput())replies.add(new Reply(sbn,act,input));
                }
            }
        }catch(RuntimeException ignored){}
        return replies;
    }
    private static String label(StatusBarNotification notice){
        Bundle info=notice.getNotification().extras;
        CharSequence label=info==null?null:info.getCharSequence(Notification.EXTRA_TITLE);
        if(label==null)return null;
        String value=label.toString().replaceAll("[\\p{Cc}\\p{Cf}]"," ").strip();
        if(value.isEmpty())return null;
        return value.substring(0,Math.min(value.length(),55));
    }
    private static void toast(Activity a,String text){Toast.makeText(a,text,Toast.LENGTH_LONG).show();}
}
