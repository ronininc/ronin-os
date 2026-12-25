package org.ronininc.home;
import android.app.*;
import android.content.Context;
import android.graphics.*;
import android.os.*;
import java.util.*;
import org.robolectric.annotation.*;
/** Robolectric 4.18.1 cannot load its own WallpaperManager on Android 15 (it mentions a class of Android 16). This one says which colors the wallpaper has. */
@Implements(value=WallpaperManager.class,isInAndroidSdk=false)
public class PaperStandIn {
 static WallpaperColors colors;static final List<WallpaperManager.OnColorsChangedListener> heard=new ArrayList<>();
 @Implementation protected WallpaperColors getWallpaperColors(int which){return colors;}
 @Implementation protected void addOnColorsChangedListener(WallpaperManager.OnColorsChangedListener l,Handler h){heard.add(l);}
 @Implementation protected void removeOnColorsChangedListener(WallpaperManager.OnColorsChangedListener l){heard.remove(l);}
 static void set(WallpaperColors c){colors=c;for(WallpaperManager.OnColorsChangedListener l:new ArrayList<>(heard))l.onColorsChanged(c,WallpaperManager.FLAG_SYSTEM);}
}
