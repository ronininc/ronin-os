package org.ronininc.kingmaker.pixel;

import android.animation.ValueAnimator;
import android.app.Activity;
import android.app.Dialog;
import android.graphics.Canvas;
import android.os.Bundle;
import android.os.SystemClock;
import android.view.Gravity;
import android.view.View;
import android.view.WindowInsets;
import android.widget.*;

/** A preview of a system clock over the wallpaper, not a lock screen replacement. */
final class NebulaClockPreview extends Dialog {
    private final Activity owner;
    private final Runnable apply;
    NebulaClockPreview(Activity owner,Runnable apply){
        super(owner,android.R.style.Theme_Material_NoActionBar);
        this.owner=owner;this.apply=apply;setOwnerActivity(owner);
    }
    @Override protected void onCreate(Bundle state){
        super.onCreate(state);
        var stack=new FrameLayout(owner);
        stack.setBackgroundColor(0xff04060b);
        var motion=new View(owner){
            final long started=SystemClock.elapsedRealtime();
            final RestingWallpaper.Art art=new RestingWallpaper.Art();
            @Override protected void onDraw(Canvas canvas){
                boolean animate=ValueAnimator.areAnimatorsEnabled()&&isShown()&&hasWindowFocus();
                art.draw(canvas,animate?(SystemClock.elapsedRealtime()-started)/1000.0:0);
                if(animate)postInvalidateDelayed(160);
            }
            @Override public void onWindowFocusChanged(boolean focused){super.onWindowFocusChanged(focused);invalidate();}
        };
        motion.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
        stack.addView(motion,new FrameLayout.LayoutParams(-1,-1));
        var clock=new TextClock(owner);
        clock.setFormat12Hour("h:mm");clock.setFormat24Hour("HH:mm");
        clock.setTextSize(79);clock.setTextColor(0xffecebe7);
        clock.setShadowLayer(dp(10),0,dp(2),0xf0000000);clock.setGravity(Gravity.CENTER);
        clock.setTypeface(android.graphics.Typeface.create("sans-serif-light",android.graphics.Typeface.NORMAL));
        stack.addView(clock,new FrameLayout.LayoutParams(-1,-2,Gravity.CENTER));
        var footer=new LinearLayout(owner);footer.setGravity(Gravity.CENTER);
        var back=new Button(owner);back.setText("Back");back.setOnClickListener(v->dismiss());
        var set=new Button(owner);set.setText("Set wallpaper");set.setOnClickListener(v->{dismiss();apply.run();});
        footer.addView(back);footer.addView(set);
        var slot=new FrameLayout.LayoutParams(-1,dp(64),Gravity.BOTTOM);
        slot.bottomMargin=dp(16);stack.addView(footer,slot);
        stack.setOnApplyWindowInsetsListener((v,insets)->{
            var edge=insets.getInsets(WindowInsets.Type.systemBars()|WindowInsets.Type.displayCutout());
            v.setPadding(edge.left,edge.top,edge.right,edge.bottom);return insets;
        });
        setContentView(stack);
        if(getWindow()!=null){getWindow().setStatusBarColor(0xff04060b);getWindow().setNavigationBarColor(0xff04060b);}
    }
    private int dp(int n){return Math.round(owner.getResources().getDisplayMetrics().density*n);}
}
