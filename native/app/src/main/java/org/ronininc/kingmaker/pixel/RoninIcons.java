package org.ronininc.kingmaker.pixel;

import android.graphics.*;
import android.graphics.drawable.AdaptiveIconDrawable;
import android.graphics.drawable.Drawable;

/** Silver linework and a consistent charcoal tile on all Ronin surfaces. */
final class RoninIcons {
    enum Glyph { PHONE, MESSAGE, CAMERA, APPS, KEYBOARD, SEARCH, SETTINGS, ATTACH, SEND, CLOSE, DIAGNOSTICS, LOOK, FLIP }
    private RoninIcons() {}
    static Drawable glyph(Glyph kind, int size) { return new Ink(kind, null, false, size); }
    static Drawable app(Drawable app, int size) {
        Drawable source = fresh(app);
        boolean outline = false;
        if (android.os.Build.VERSION.SDK_INT >= 33 && source instanceof AdaptiveIconDrawable adaptive
                && adaptive.getMonochrome() != null) {
            source = fresh(adaptive.getMonochrome());
            outline = true;
        }
        return new Ink(null, source, outline, size);
    }
    private static Drawable fresh(Drawable d) {
        if (d == null) return null;
        var state = d.getConstantState();
        return state == null ? d.mutate() : state.newDrawable().mutate();
    }
    private static final class Ink extends Drawable {
        private final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Glyph kind;
        private final Drawable app;
        private final int size;
        private final boolean outline;
        private final Path path = new Path();
        private final ColorMatrixColorFilter silver;
        Ink(Glyph kind, Drawable app, boolean outline, int size) {
            this.kind = kind; this.app = app; this.size = size; this.outline = outline;
            var matrix = new ColorMatrix();
            matrix.setSaturation(0f);
            silver = new ColorMatrixColorFilter(matrix);
        }
        @Override public int getIntrinsicWidth() { return size; }
        @Override public int getIntrinsicHeight() { return size; }
        @Override public void draw(Canvas c) {
            Rect b = getBounds();
            c.save();
            c.translate(b.left,b.top);
            c.scale(b.width()/24f,b.height()/24f);
            p.setColor(0xffe9e8e6);
            p.setStyle(Paint.Style.STROKE); p.setStrokeWidth(1.55f);
            p.setStrokeJoin(Paint.Join.ROUND); p.setStrokeCap(Paint.Cap.ROUND);
            if (kind != null) drawGlyph(c, kind);
            else if (app != null) drawApp(c);
            c.restore();
        }
        private void drawApp(Canvas c) {
            p.setStyle(Paint.Style.FILL); p.setColor(0xff202124);
            c.drawRoundRect(.3f,.3f,23.7f,23.7f,6.2f,6.2f,p);
            p.setStyle(Paint.Style.STROKE); p.setStrokeWidth(.55f); p.setColor(0xff77787a);
            c.drawRoundRect(.5f,.5f,23.5f,23.5f,6f,6f,p);
            if (outline) app.setTint(0xffeeeeee);
            else app.setColorFilter(silver);
            app.setBounds(4,4,20,20);
            app.draw(c);
        }
        private void drawGlyph(Canvas c, Glyph g) {
            switch (g) {
                case PHONE:
                    path.reset(); path.moveTo(5,3); path.cubicTo(2,5,4,10,8,15);
                    path.cubicTo(12,19,17,22,21,18); path.lineTo(16.7f,14.5f);
                    path.lineTo(14,16); path.cubicTo(11,14.5f,9.5f,13,8,10);
                    path.lineTo(9.5f,7); path.lineTo(6.5f,3); path.close(); c.drawPath(path,p); break;
                case MESSAGE:
                    path.reset(); path.moveTo(8,18); path.lineTo(4,21); path.lineTo(4,16);
                    path.cubicTo(-1,10,5,3,12,3); path.cubicTo(23,3,25,18,12,18);
                    path.close(); c.drawPath(path,p);
                    for(int i=8;i<=16;i+=4) c.drawCircle(i,10.6f,.45f,p); break;
                case CAMERA:
                    c.drawRoundRect(2.5f,6.5f,21.5f,20,3,3,p); line(c,8,6.5f,10,4); line(c,10,4,14,4); line(c,14,4,16,6.5f); c.drawCircle(12,13,3.3f,p); break;
                case LOOK: // Sound around the lens. The plain CAMERA opens the phone's camera app.
                    c.drawRoundRect(2.5f,6.5f,21.5f,20,3,3,p); line(c,8,6.5f,10,4); line(c,10,4,14,4); line(c,14,4,16,6.5f); c.drawCircle(12,13,2.2f,p);
                    c.drawArc(6.5f,7.7f,17.5f,18.7f,-34,68,false,p); c.drawArc(6.5f,7.7f,17.5f,18.7f,146,68,false,p); break;
                case APPS:
                    for(int x=4;x<21;x+=9) for(int y=4;y<21;y+=9) c.drawRoundRect(x,y,x+6.9f,y+6.9f,1.45f,1.45f,p); break;
                case KEYBOARD:
                    c.drawRoundRect(2.5f,5.5f,21.5f,18.5f,3,3,p);
                    for(int x=6;x<=18;x+=4){ line(c,x,9.5f,x+.6f,9.5f); line(c,x,12f,x+.6f,12f); }
                    line(c,8,15,16,15); break;
                case SEARCH: c.drawCircle(10.3f,10.3f,5.3f,p); line(c,14.4f,14.4f,20,20); break;
                case SETTINGS:
                    path.reset();
                    for(int i=0;i<32;i++) {
                        float r=i%4==0||i%4==3?8:10; double a=(i-.5)*Math.PI/16;
                        float x=12+r*(float)Math.cos(a), y=12+r*(float)Math.sin(a);
                        if(i==0) path.moveTo(x,y); else path.lineTo(x,y);
                    }
                    path.close(); c.drawPath(path,p); c.drawCircle(12,12,3.2f,p); break;
                case ATTACH: line(c,12,5,12,19); line(c,5,12,19,12); break;
                case SEND: line(c,12,5,12,19); line(c,12,5,6,11); line(c,12,5,18,11); break;
                case DIAGNOSTICS:
                    line(c,3,12,7,12); line(c,7,12,10,6); line(c,10,6,13,18);
                    line(c,13,18,16,10); line(c,16,10,18,12); line(c,18,12,21,12); break;
                case CLOSE: line(c,6,6,18,18); line(c,18,6,6,18); break;
                case FLIP:
                    c.drawArc(5,5,19,19,200,140,false,p); line(c,18.6f,9.6f,18.9f,5.8f); line(c,18.6f,9.6f,14.9f,9);
                    c.drawArc(5,5,19,19,20,140,false,p); line(c,5.4f,14.4f,5.1f,18.2f); line(c,5.4f,14.4f,9.1f,15); break;
            }
        }
        private void line(Canvas c,float x,float y,float a,float b){ c.drawLine(x,y,a,b,p); }
        @Override public void setAlpha(int a) {}
        @Override public void setColorFilter(ColorFilter f) {}
        @SuppressWarnings("deprecation") @Override public int getOpacity() { return PixelFormat.TRANSLUCENT; }
    }
}
