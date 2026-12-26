package org.ronininc.input;

import android.graphics.Canvas;
import android.graphics.ColorFilter;
import android.graphics.Paint;
import android.graphics.PixelFormat;
import android.graphics.Rect;
import android.graphics.RectF;
import android.graphics.drawable.Drawable;

/** Small monochrome language globe, not a platform emoji or image asset. */
final class GlobeIcon extends Drawable {
    private final int size;
    private final boolean silver;
    private final Paint paint=new Paint(Paint.ANTI_ALIAS_FLAG);
    GlobeIcon(int size,boolean silver){this.size=size;this.silver=silver;paint.setStyle(Paint.Style.STROKE);}
    @Override public int getIntrinsicWidth(){return size;}
    @Override public int getIntrinsicHeight(){return size;}
    @Override public boolean isStateful(){return true;}
    @Override protected boolean onStateChange(int[] state){invalidateSelf();return true;}
    @Override public void draw(Canvas c){
        Rect r=getBounds();float left=r.left,top=r.top,w=r.width(),h=r.height();
        float inset=Math.max(1f,w*.095f);
        boolean pressed=false;for(int v:getState())if(v==android.R.attr.state_pressed||v==android.R.attr.state_activated)pressed=true;
        paint.setColor((silver^pressed)?0xff19191b:0xffededf0);
        paint.setStrokeWidth(Math.max(1f,w*.078f));
        RectF globe=new RectF(left+inset,top+inset,left+w-inset,top+h-inset);
        c.drawOval(globe,paint);
        c.drawOval(new RectF(left+w*.31f,top+inset,left+w*.69f,top+h-inset),paint);
        c.drawLine(left+inset,top+h*.5f,left+w-inset,top+h*.5f,paint);
        c.drawLine(left+w*.19f,top+h*.29f,left+w*.81f,top+h*.29f,paint);
        c.drawLine(left+w*.19f,top+h*.71f,left+w*.81f,top+h*.71f,paint);
    }
    @Override public void setAlpha(int alpha){paint.setAlpha(alpha);invalidateSelf();}
    @Override public void setColorFilter(ColorFilter filter){paint.setColorFilter(filter);invalidateSelf();}
    @Override public int getOpacity(){return PixelFormat.TRANSLUCENT;}
}
