package org.ronininc.kingmaker.pixel;

import android.app.Activity;
import android.content.Context;
import android.content.pm.LauncherApps;
import android.content.pm.ShortcutInfo;
import android.os.Process;
import android.widget.Toast;

import java.util.List;

final class PinnedWebShortcuts {
    static List<ShortcutInfo> own(Context context) {
        var service=context.getSystemService(LauncherApps.class);
        if(service==null)return List.of();
        try {
            if(!service.hasShortcutHostPermission())return List.of();
            var query=new LauncherApps.ShortcutQuery().setQueryFlags(LauncherApps.ShortcutQuery.FLAG_MATCH_PINNED);
            var found=service.getShortcuts(query,Process.myUserHandle());
            return found==null ? List.of() : found.stream()
                    .filter(s->s.isPinned()&&s.isEnabled()&&Process.myUserHandle().equals(s.getUserHandle()))
                    .sorted((a,b)->java.text.Collator.getInstance().compare(label(a),label(b)))
                    .collect(java.util.stream.Collectors.toList());
        } catch(RuntimeException ex) { return List.of(); }
    }
    static String label(ShortcutInfo shortcut){
        return shortcut.getShortLabel()==null ? "Shortcut" : shortcut.getShortLabel().toString();
    }
    static android.graphics.drawable.Drawable icon(Activity activity,ShortcutInfo shortcut,int size){
        var service=activity.getSystemService(LauncherApps.class);
        try {
            var src=service.getShortcutIconDrawable(shortcut,activity.getResources().getDisplayMetrics().densityDpi);
            if(src!=null)return RoninIcons.app(src,size);
        } catch(RuntimeException ignored) {}
        return RoninIcons.glyph(RoninIcons.Glyph.APPS,size);
    }
    static boolean open(Activity activity,ShortcutInfo shortcut){
        var service=activity.getSystemService(LauncherApps.class);
        if(service==null||!service.hasShortcutHostPermission()||!Process.myUserHandle().equals(shortcut.getUserHandle()))return false;
        try {
            service.startShortcut(shortcut.getPackage(),shortcut.getId(),null,null,shortcut.getUserHandle());
            return true;
        } catch(RuntimeException ex) {
            Toast.makeText(activity,"That shortcut is unavailable",Toast.LENGTH_SHORT).show();return false;
        }
    }
}
