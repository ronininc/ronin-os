package org.ronininc.home;
import android.app.WallpaperColors;
import android.app.WallpaperManager;
import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.Color;
import android.os.Handler;
import android.os.Looper;
import android.os.Parcel;
/** Names on Home are white. Over a pale wallpaper they need a little black behind them, over a dark one none. */
final class Veil {
 private Veil(){}
 private static final int ACROSS=12,DOWN=20;private static final Handler ui=new Handler(Looper.getMainLooper());
 /** The veil for the wallpaper seen last, so Home opens with the right one. */
 static int last(Context c){return c.getSharedPreferences("veil",0).getInt("color",0);}
 /** Looks at the wallpaper off the main thread: the owner's own photo when there is one, else the colors Android gives out. */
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
 /** Android's main colors say which hues a wallpaper has, not how pale it is: a pink sky is called dark red. The full list knows. */
 private static float of(WallpaperColors w){
  if(w==null)return 0;int[][] all=all(w);if(all!=null)return WallpaperPolicy.brightness(all[0],all[1]);
  // Without the list: the palest main color, and Android's own verdict on the whole picture.
  int says=w.getColorHints();float most=(says&WallpaperColors.HINT_SUPPORTS_DARK_TEXT)!=0?.7f:(says&WallpaperColors.HINT_SUPPORTS_DARK_THEME)==0?.3f:0;
  for(Color c:new Color[]{w.getPrimaryColor(),w.getSecondaryColor(),w.getTertiaryColor()})if(c!=null)most=Math.max(most,WallpaperPolicy.brightness(c.toArgb()));
  return most;
 }
 /** Every color of the wallpaper and how much of it there is, the way Android hands them from app to app. Null when an Android writes them differently, or when a moving wallpaper only named its main ones. */
 private static int[][] all(WallpaperColors w){
  Parcel p=Parcel.obtain();
  try{
   w.writeToParcel(p,0);int size=p.dataSize()/4;p.setDataPosition(0);int main=p.readInt();if(main<0||main>size-3)return null;p.setDataPosition(4*(1+main));
   int count=p.readInt();if(count<1||count>size||size!=main+2*count+3)return null;
   int[] colors=new int[count],shares=new int[count];boolean known=false;for(int i=0;i<count;i++){colors[i]=p.readInt();shares[i]=p.readInt();if(shares[i]<0)return null;known|=shares[i]>0;}
   return known&&p.readInt()==w.getColorHints()?new int[][]{colors,shares}:null;
  }finally{p.recycle();}
 }
}
