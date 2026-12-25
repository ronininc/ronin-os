package org.ronininc.home;
import android.app.WallpaperColors;
import android.app.WallpaperManager;
import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.Color;
import android.os.Handler;
import android.os.Looper;
/** Names on Home are white. Over a pale wallpaper they need a little black behind them, over a dark one none. */
final class Veil {
 private Veil(){}
 private static final int ACROSS=12,DOWN=20;private static final Handler ui=new Handler(Looper.getMainLooper());
 /** The veil for the wallpaper seen last, so Home opens with the right one. */
 static int last(Context c){return c.getSharedPreferences("veil",0).getInt("color",0);}
 /** Looks at the wallpaper off the main thread: the owner's own photo when there is one, else the main colors Android gives out. */
 static void look(Context c,Bitmap photo,Runnable changed){
  Context app=c.getApplicationContext();
  AppLooks.reader.execute(()->{
   int now;try{now=WallpaperPolicy.veil(photo!=null?of(photo):of(WallpaperManager.getInstance(app).getWallpaperColors(WallpaperManager.FLAG_SYSTEM)));}catch(RuntimeException unknown){return;}
   if(now==last(app))return;app.getSharedPreferences("veil",0).edit().putInt("color",now).apply();ui.post(changed);
  });
 }
 private static float of(Bitmap photo){
  Bitmap small=Bitmap.createScaledBitmap(photo,ACROSS,DOWN,true);int[] dots=new int[ACROSS*DOWN];small.getPixels(dots,0,ACROSS,0,0,ACROSS,DOWN);return WallpaperPolicy.brightness(dots);
 }
 private static float of(WallpaperColors w){
  float most=0;if(w!=null)for(Color c:new Color[]{w.getPrimaryColor(),w.getSecondaryColor(),w.getTertiaryColor()})if(c!=null)most=Math.max(most,WallpaperPolicy.brightness(c.toArgb()));
  return most;
 }
}
