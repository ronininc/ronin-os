package org.ronininc.kingmaker.pixel;

import android.app.Activity;
import android.content.ComponentName;
import android.content.Intent;
import android.content.pm.LauncherApps;
import android.graphics.drawable.Drawable;
import android.os.Build;
import android.os.Process;
import android.widget.Toast;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.function.Supplier;

/** One resilient, current-profile app catalog and launch path for drawer, carousel, and voice. */
final class RoninApps {
    record Entry(ComponentName component,String label,String packageLabel,Supplier<Drawable> icon) {
        String packageName(){return component.getPackageName();}
    }
    private RoninApps(){}
    static List<Entry> list(Activity owner) {
        var results=new LinkedHashMap<ComponentName,Entry>();
        var home=owner.getSystemService(LauncherApps.class);
        var pm=owner.getPackageManager();
        if(home!=null){
            try {
                for(var item:home.getActivityList(null,Process.myUserHandle())){
                    var key=item.getComponentName();
                    if(owner.getPackageName().equals(key.getPackageName()))continue;
                    String label=safeLabel(()->item.getLabel(),key.getPackageName());
                    String app=safeLabel(()->item.getApplicationInfo().loadLabel(pm),label);
                    results.putIfAbsent(key,new Entry(key,label,app,()->item.getIcon(0)));
                }
            }catch(RuntimeException ignored){}
        }
        try{
            var intent=new Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER);
            for(var item:pm.queryIntentActivities(intent,0)){
                if(item.activityInfo==null||owner.getPackageName().equals(item.activityInfo.packageName)
                        ||!item.activityInfo.enabled||!item.activityInfo.exported)continue;
                var key=new ComponentName(item.activityInfo.packageName,item.activityInfo.name);
                String label=safeLabel(()->item.loadLabel(pm),key.getPackageName());
                String app=safeLabel(()->item.activityInfo.applicationInfo.loadLabel(pm),label);
                results.putIfAbsent(key,new Entry(key,label,app,()->item.loadIcon(pm)));
            }
        }catch(RuntimeException ignored){}
        var sorted=new ArrayList<>(results.values());
        var collator=java.text.Collator.getInstance();
        sorted.sort(Comparator.comparing(Entry::label,collator));
        return sorted;
    }
    private static String safeLabel(Supplier<CharSequence> text,String fallback){
        try { var label=text.get();if(label!=null&&!label.toString().isBlank())return label.toString(); }
        catch(RuntimeException ignored){}
        return fallback;
    }
    static Drawable icon(Entry app,int size) {
        try { var icon=app.icon().get(); if(icon!=null)return RoninIcons.app(icon,size); }
        catch(RuntimeException | LinkageError ignored){}
        return RoninIcons.glyph(RoninIcons.Glyph.APPS,size);
    }
    static boolean open(Activity owner,Entry app){
        if(app==null||owner.getPackageName().equals(app.packageName()))return false;
        var launcher=owner.getSystemService(LauncherApps.class);
        if(launcher!=null){
            try{launcher.startMainActivity(app.component(),Process.myUserHandle(),null,null);return true;}
            catch(RuntimeException ignored){}
        }
        try { owner.startActivity(Intent.makeMainActivity(app.component()));return true; }
        catch(RuntimeException ignored){}
        return openPackage(owner,app.packageName());
    }
    static boolean openPackage(Activity owner,String pkg){
        if(pkg==null||owner.getPackageName().equals(pkg))return false;
        var pm=owner.getPackageManager();
        try {
            var intent=pm.getLaunchIntentForPackage(pkg);
            if(intent!=null){owner.startActivity(intent);return true;}
        }catch(RuntimeException ignored){}
        if(Build.VERSION.SDK_INT>=33){
            try{
                var sender=pm.getLaunchIntentSenderForPackage(pkg);
                owner.startIntentSender(sender,null,0,0,0);
                return true;
            }catch(android.content.IntentSender.SendIntentException | RuntimeException ignored){}
        }
        return false;
    }
    static void tileActions(Activity owner,Entry app,Runnable beforeSwitch) {
        if(!(owner instanceof HomeActivity)||app==null)return;
        String pkg=app.packageName();
        if(owner.getPackageName().equals(pkg))return;
        boolean uninstall=false;
        try {
            var info=owner.getPackageManager().getApplicationInfo(pkg,0);
            boolean system=(info.flags&(android.content.pm.ApplicationInfo.FLAG_SYSTEM|android.content.pm.ApplicationInfo.FLAG_UPDATED_SYSTEM_APP))!=0;
            var users=owner.getSystemService(android.os.UserManager.class);
            boolean restricted=users==null||users.hasUserRestriction(android.os.UserManager.DISALLOW_UNINSTALL_APPS)
                ||users.hasUserRestriction(android.os.UserManager.DISALLOW_APPS_CONTROL);
            uninstall=AppTilePolicy.uninstallAvailable(owner.getPackageName(),pkg,true,system,restricted);
        } catch(android.content.pm.PackageManager.NameNotFoundException | RuntimeException ignored){}
        final boolean canUninstall=uninstall;
        new android.app.AlertDialog.Builder(owner).setTitle(app.packageLabel())
            .setItems(canUninstall?new String[]{"App info","Uninstall"}:new String[]{"App info"},(dialog,index)->{
                try {
                    String action=index==1&&canUninstall?Intent.ACTION_UNINSTALL_PACKAGE:android.provider.Settings.ACTION_APPLICATION_DETAILS_SETTINGS;
                    // Keep the package scoped to the tile and use Android's own confirmation.
                    owner.startActivity(new Intent(action,android.net.Uri.fromParts("package",pkg,null)));
                    beforeSwitch.run();
                } catch(RuntimeException e) {
                    Toast.makeText(owner,"Android couldn’t open that action for "+app.packageLabel(),Toast.LENGTH_SHORT).show();
                }
            }).setNegativeButton("Cancel",null).show();
    }
    static void unavailable(Activity owner,String label) {
        Toast.makeText(owner,"Android couldn’t open "+label+". Try it in Pixel Launcher to check the app itself.",Toast.LENGTH_LONG).show();
    }
}
