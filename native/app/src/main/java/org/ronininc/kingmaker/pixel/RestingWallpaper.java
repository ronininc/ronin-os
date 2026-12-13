package org.ronininc.kingmaker.pixel;

import android.animation.ValueAnimator;
import android.content.*;
import android.graphics.*;
import android.os.*;
import android.service.wallpaper.WallpaperService;
import android.view.SurfaceHolder;

/** Supplies wallpaper only, not the device's lock screen or always-on policy. */
public final class RestingWallpaper extends WallpaperService {
    @Override public Engine onCreateEngine(){return new OrbitEngine();}
    static final class Art {
        private final Paint paint=new Paint();
        private final Rect clip=new Rect();
        private final RectF bounds=new RectF();
        private final Bitmap mosaic=Bitmap.createBitmap(CrabNebulaArt.WIDTH,CrabNebulaArt.HEIGHT,Bitmap.Config.ARGB_8888);
        private final int[] pixels=new int[CrabNebulaArt.WIDTH*CrabNebulaArt.HEIGHT];
        void draw(Canvas canvas,double seconds){
            canvas.drawColor(0xff04060b);
            if(!canvas.getClipBounds(clip))return;
            CrabNebulaArt.paint(pixels,seconds);
            mosaic.setPixels(pixels,0,CrabNebulaArt.WIDTH,0,0,CrabNebulaArt.WIDTH,CrabNebulaArt.HEIGHT);
            float scale=Math.max((float)clip.width()/CrabNebulaArt.WIDTH,(float)clip.height()/CrabNebulaArt.HEIGHT);
            float w=CrabNebulaArt.WIDTH*scale,h=CrabNebulaArt.HEIGHT*scale;
            float left=clip.exactCenterX()-w*.5f,top=clip.exactCenterY()-h*.5f;
            bounds.set(left,top,left+w,top+h);
            paint.setFilterBitmap(false);
            canvas.drawBitmap(mosaic,null,bounds,paint);
        }
    }
    private final class OrbitEngine extends Engine {
        final Handler main=new Handler(Looper.getMainLooper());
        final long epoch=SystemClock.elapsedRealtime();
        final Art art=new Art();
        final Runnable frame=this::draw;
        boolean visible,surface,registered;
        final BroadcastReceiver screen=new BroadcastReceiver(){
            @Override public void onReceive(Context c,Intent i){if(visible&&surface)draw();}
        };
        @Override public void onCreate(SurfaceHolder holder){
            super.onCreate(holder);
            var filter=new IntentFilter();filter.addAction(Intent.ACTION_SCREEN_ON);filter.addAction(Intent.ACTION_SCREEN_OFF);
            if(Build.VERSION.SDK_INT>=33)registerReceiver(screen,filter,Context.RECEIVER_NOT_EXPORTED);else registerReceiver(screen,filter);
            registered=true;
        }
        @Override public void onSurfaceChanged(SurfaceHolder h,int format,int w,int height){super.onSurfaceChanged(h,format,w,height);surface=true;draw();}
        @Override public void onVisibilityChanged(boolean shown){visible=shown;if(shown)draw();else main.removeCallbacks(frame);}
        @Override public void onSurfaceDestroyed(SurfaceHolder holder){surface=false;main.removeCallbacks(frame);super.onSurfaceDestroyed(holder);}
        @Override public void onDestroy(){
            surface=false;main.removeCallbacks(frame);if(registered)unregisterReceiver(screen);super.onDestroy();
        }
        private void draw(){
            main.removeCallbacks(frame);
            if(!surface)return;
            var power=getSystemService(PowerManager.class);
            boolean moving=visible&&power!=null&&power.isInteractive()&&ValueAnimator.areAnimatorsEnabled();
            var holder=getSurfaceHolder();
            if(holder.getSurface().isValid()){
                Canvas c=null;
                try{c=holder.lockCanvas();if(c!=null)art.draw(c,moving?(SystemClock.elapsedRealtime()-epoch)/1000.0:0);}
                catch(RuntimeException ignored){}
                finally{if(c!=null)try{holder.unlockCanvasAndPost(c);}catch(RuntimeException ignored){}}
            }
            if(moving)main.postDelayed(frame,160);
        }
    }
}
