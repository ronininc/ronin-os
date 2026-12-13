package org.ronininc.kingmaker.pixel;

import android.Manifest;
import android.app.*;
import android.content.*;
import android.content.pm.PackageManager;
import android.os.Build;
import android.provider.Settings;

/** Optional, generic alerts for Studio results actually received on this phone. */
final class StudioJobAlerts {
    static final int PERMISSION_REQUEST=79;
    private static final String PREF="ronin_studio_job_alerts", ENABLED="enabled", CHANNEL="ronin_studio_job_results";
    private final Activity owner;
    StudioJobAlerts(Activity owner){this.owner=owner;}
    private boolean permitted(){
        var manager=owner.getSystemService(NotificationManager.class);
        if(manager==null||!manager.areNotificationsEnabled())return false;
        if(Build.VERSION.SDK_INT>=33&&owner.checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS)!=PackageManager.PERMISSION_GRANTED)return false;
        var channel=manager.getNotificationChannel(CHANNEL);
        return channel==null||channel.getImportance()!=NotificationManager.IMPORTANCE_NONE;
    }
    private boolean enabled(){return owner.getSharedPreferences(PREF,Context.MODE_PRIVATE).getBoolean(ENABLED,false);}
    private void set(boolean enabled){owner.getSharedPreferences(PREF,Context.MODE_PRIVATE).edit().putBoolean(ENABLED,enabled).apply();}
    void settings(){
        new AlertDialog.Builder(owner).setTitle("Studio job alerts")
            .setMessage((enabled()?(permitted()?"On.":"On in Ronin, blocked by Android."):"Off.")
                        +"\nGet a private Android alert when Ronin receives a finished Studio job. The notification does not include your request or result.")
            .setPositiveButton(enabled()?"Turn off":"Turn on",(d,w)->{
                if(enabled()){set(false);return;}
                ensureChannel();
                if(Build.VERSION.SDK_INT>=33&&owner.checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS)!=PackageManager.PERMISSION_GRANTED)
                    owner.requestPermissions(new String[]{Manifest.permission.POST_NOTIFICATIONS},PERMISSION_REQUEST);
                else set(true);
            })
            .setNeutralButton("Android settings",(d,w)->{
                try{owner.startActivity(new Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS).putExtra(Settings.EXTRA_APP_PACKAGE,owner.getPackageName()));}
                catch(ActivityNotFoundException ignored){}
            })
            .setNegativeButton("Close",null).show();
    }
    void permissionResult(boolean granted){set(granted);}
    private void ensureChannel(){
        var manager=owner.getSystemService(NotificationManager.class);
        if(manager==null)return;
        var channel=new NotificationChannel(CHANNEL,"Studio job results",NotificationManager.IMPORTANCE_DEFAULT);
        channel.setDescription("Alerts when the phone receives a Studio job result.");
        channel.setLockscreenVisibility(Notification.VISIBILITY_SECRET);
        manager.createNotificationChannel(channel);
    }
    void completed(String requestId,boolean assistantEnabled){
        if(!StudioJobAlertPolicy.post(enabled(),permitted(),assistantEnabled,true,requestId))return;
        ensureChannel();
        var manager=owner.getSystemService(NotificationManager.class);
        if(manager==null)return;
        Intent open=new Intent(owner,owner.getClass()).setAction(Intent.ACTION_MAIN)
            .addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP|Intent.FLAG_ACTIVITY_SINGLE_TOP);
        var tap=PendingIntent.getActivity(owner,0,open,PendingIntent.FLAG_IMMUTABLE|PendingIntent.FLAG_UPDATE_CURRENT);
        try {
            manager.notify(requestId,1,new Notification.Builder(owner,CHANNEL)
                .setSmallIcon(R.drawable.ic_studio_job_notification).setContentTitle("Kingmaker").setContentText("A Studio job returned a result.")
                .setVisibility(Notification.VISIBILITY_SECRET).setAutoCancel(true).setContentIntent(tap)
                .setCategory(Notification.CATEGORY_STATUS).build());
        }catch(SecurityException ignored){}
    }
}
