package org.ronininc.kingmaker.pixel;

import android.animation.ValueAnimator;
import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Bitmap;
import android.graphics.Rect;
import android.graphics.RectF;
import android.graphics.Paint;
import android.graphics.Path;
import android.os.SystemClock;
import android.view.View;

final class MeshOrb extends View {
    private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Path track = new Path();
    private java.util.List<String> stack=java.util.List.of();
    private String jobTitle="";
    private java.util.List<String> roster=java.util.List.of();
    private String rosterTitle="", speaker="Kingmaker";
    void setAgentRoster(OrbAgent agent){
        roster=agent==null?java.util.List.of():agent.badges();
        speaker=agent==null?"Kingmaker":agent.label;
        rosterTitle=agent==null?"":agent.cloud()?agent.label:"Studio team";
        describe(); invalidate();
    }
    private void describe(){
        if(!answer.isEmpty()){setContentDescription(report?"Open "+speaker+" report":
            speaker+" answered: "+answer+". Tap to ask again.");return;}
        var ids=stack.isEmpty()?roster:stack;
        var title=stack.isEmpty()?rosterTitle:jobTitle;
        setContentDescription(ids.isEmpty()?"Ask "+speaker+" by voice":
            ids.stream().map(x->NAMES.getOrDefault(x,x)).collect(java.util.stream.Collectors.joining(", "))+". "+title);
    }
    private String answer="";
    private boolean report;
    void setAnswer(String value,boolean isReport){
        answer=value; report=isReport;
        describe();
        invalidate();
    }
    private void drawAnswer(Canvas c){
        float size=Math.min(getWidth(),getHeight()),cx=getWidth()*.5f,cy=getHeight()*.49f;
        var p=stackPaint;
        p.setStyle(Paint.Style.FILL);p.setColor(0xf4142228);c.drawCircle(cx,cy,size*.42f,p);
        p.setStyle(Paint.Style.STROKE);p.setStrokeWidth(Math.max(2,size*.008f));p.setColor(0xffa6d3dc);c.drawCircle(cx,cy,size*.42f,p);
        var tp=new android.text.TextPaint(Paint.ANTI_ALIAS_FLAG);
        tp.setColor(0xfff5fbff);tp.setTextSize(size*(report?.062f:answer.codePointCount(0,answer.length())<=5?.22f:.074f));
        int width=Math.max(1,(int)(size*.67f));
        var text=android.text.StaticLayout.Builder.obtain(answer,0,answer.length(),tp,width)
            .setAlignment(android.text.Layout.Alignment.ALIGN_CENTER).setIncludePad(false).setMaxLines(4)
            .setEllipsize(android.text.TextUtils.TruncateAt.END).build();
        c.save();c.translate(cx-width*.5f,cy-text.getHeight()*.5f);text.draw(c);c.restore();
        if(!speakingAgent.isEmpty()&&logos.containsKey(speakingAgent)){
            drawAgentIcon(c,speakingAgent,cx,cy-size*.31f,size*.057f,true);
        }
    }
    private String speakingAgent="";
    private final java.util.Map<String,android.graphics.drawable.Drawable> logos = new java.util.HashMap<>();
    private final Paint stackPaint=new Paint(Paint.ANTI_ALIAS_FLAG);
    void setSpeakingAgent(String id){speakingAgent=id==null?"":id;invalidate();}
    private static int agentColor(String id){return switch(id){
        case "kingmaker" -> 0xff71c6ff;
        case "solomon" -> 0xffffc572;
        case "hermes" -> 0xff79eabb;
        case "openbot" -> 0xffbd94ff;
        case "muse" -> 0xff70adff;
        case "grok" -> 0xffff668d;
        default -> 0xff91a3ab;
    };}
    private void drawAgentIcon(Canvas c,String id,float x,float y,float r,boolean confirmedActive){
        var p=stackPaint;int color=agentColor(id);
        boolean speak=id.equals(speakingAgent);
        p.setStyle(Paint.Style.FILL);p.setColor(0xff121c22);c.drawCircle(x,y,r,p);
        p.setStyle(Paint.Style.STROKE);p.setStrokeWidth(Math.max(1,r*(speak?.18f:confirmedActive?.12f:.052f)));
        p.setColor(color);c.drawCircle(x,y,r,p);
        if(speak||confirmedActive){
            p.setStrokeWidth(Math.max(1,r*.065f));p.setAlpha(speak?175:90);c.drawCircle(x,y,r*1.22f,p);
        }
        p.setAlpha(255);
        var logo=logos.get(id);
        if(logo!=null){int w=Math.round(r*.77f);logo.setBounds(Math.round(x)-w,Math.round(y)-w,Math.round(x)+w,Math.round(y)+w);logo.draw(c);}
    }
    private static final java.util.Map<String,String> NAMES=java.util.Map.of(
        "kingmaker","Kingmaker","hermes","Hermes","openbot","OpenBot","blender","Blender",
        "muse","Muse","godot","Godot","solomon","Solomon","grok","Grok Bot");
    void setStack(java.util.List<String> next,String title){
        if(stack.equals(next)&&jobTitle.equals(title))return;
        stack=java.util.List.copyOf(next);jobTitle=title;
        describe();
        invalidate();
    }
    private void stackDraw(Canvas c,double t,float cx,float cy,java.util.List<String> badges,String label){
        final float size=Math.min(getWidth(),getHeight()), radius=size*.413f;
        cy=getHeight()*.455f;
        var p=stackPaint;
        p.setStyle(Paint.Style.STROKE);p.setColor(0xff64767d);p.setStrokeWidth(Math.max(1,size*.005f));
        c.drawCircle(cx,cy,radius+(float)Math.sin(t*2.3)*size*.007f,p);
        p.setColor(0x353e646f);c.drawCircle(cx,cy,radius+size*.014f,p);
        final int columns=Math.min(4,badges.size()), rows=(badges.size()+columns-1)/columns;
        final float step=size*(columns==4?.175f:.22f), rr=size*(columns==4?.065f:.081f);
        p.setTextAlign(Paint.Align.CENTER);
        for(int i=0;i<badges.size();i++){
            String id=badges.get(i);int row=i/columns,col=i%columns,len=Math.min(columns,badges.size()-row*columns);
            float x=cx+(col-(len-1)*.5f)*step;
            float y=cy+(row-(rows-1)*.5f)*step+(float)Math.sin(t*1.9+i)*size*.012f;
            drawAgentIcon(c,id,x,y,rr,stack.contains(id));
            p.setStyle(Paint.Style.FILL);p.setTextSize(size*.034f);p.setColor(0xffbccdd2);
            c.drawText(NAMES.getOrDefault(id,id),x,y+rr+size*.046f,p);
        }
        p.setStyle(Paint.Style.FILL);p.setColor(0xffedf4f5);p.setTextSize(size*.042f);
        String title=android.text.TextUtils.ellipsize(label,new android.text.TextPaint(p),size*.88f,android.text.TextUtils.TruncateAt.END).toString();
        c.drawText(title,cx,cy+radius+size*.082f,p);
    }
    private float target, level, typing, typingGoal, carousel, carouselGoal;
    void setCarousel(boolean value) { carouselGoal = value ? 1f : 0f; invalidate(); }
    void setTyping(boolean value) { typingGoal = value ? 1f : 0f; invalidate(); }
    private final Bitmap art = OrbArt.bitmap();
    private android.graphics.drawable.Drawable visual;
    void setVisual(android.graphics.drawable.Drawable next) {
        if (visual instanceof android.graphics.drawable.AnimatedImageDrawable animated) animated.stop();
        if (visual != null) visual.setCallback(null);
        visual = next;
        if (next != null) next.setCallback(this);
        if (isAttachedToWindow() && next instanceof android.graphics.drawable.AnimatedImageDrawable animated
                && ValueAnimator.areAnimatorsEnabled() && isShown()) animated.start();
        invalidate();
    }
    @Override protected boolean verifyDrawable(android.graphics.drawable.Drawable who) {
        return who == visual || super.verifyDrawable(who);
    }
    @Override protected void onDetachedFromWindow() {
        if (visual instanceof android.graphics.drawable.AnimatedImageDrawable animated) animated.stop();
        super.onDetachedFromWindow();
    }
    private final Paint bitmapPaint = new Paint(Paint.ANTI_ALIAS_FLAG | Paint.FILTER_BITMAP_FLAG);
    private final Rect slice = new Rect();
    private final RectF area = new RectF();

    MeshOrb(Context context) {
        super(context);
        paint.setStyle(Paint.Style.STROKE);
        setFocusable(true);
        logos.put("kingmaker",context.getDrawable(R.drawable.orb_agent_kingmaker));
        logos.put("solomon",context.getDrawable(R.drawable.orb_agent_solomon));
        logos.put("hermes",context.getDrawable(R.drawable.orb_agent_hermes));
        logos.put("openbot",context.getDrawable(R.drawable.orb_agent_openbot));
        logos.put("muse",context.getDrawable(R.drawable.orb_agent_muse));
        logos.put("grok",context.getDrawable(R.drawable.orb_agent_grok));
    }
    void setLevel(float next) { target = next; invalidate(); }
    @Override protected void onDraw(Canvas canvas) {
        super.onDraw(canvas);
        boolean animation = ValueAnimator.areAnimatorsEnabled();
        double t = animation ? SystemClock.uptimeMillis() / 1000d : 0d;
        if(!answer.isEmpty()){drawAnswer(canvas);return;}
        if(!stack.isEmpty()||!roster.isEmpty()){
            stackDraw(canvas,t,getWidth()*.5f,getHeight()*.5f,stack.isEmpty()?roster:stack,stack.isEmpty()?rosterTitle:jobTitle);
            if(animation&&isShown()&&getWindowVisibility()==VISIBLE)postInvalidateDelayed(34);
            return;
        }
        level += (target - level) * .27f;
        typing += (typingGoal - typing) * .20f;
        carousel = animation ? carousel + (carouselGoal - carousel) * .23f : carouselGoal;
        float strength = animation ? level : 0f;
        float cx = getWidth() * .5f;
        float cy = (float)(getHeight() * (.5f - .09f * typing) + Math.sin(t * 1.25d) * getHeight() * .026d);
        canvas.save();
        canvas.scale(1f - .49f * carousel, 1f - .49f * carousel, cx, cy);
        float radius = Math.min(getWidth(), getHeight()) * .34f;
        if (visual != null) {
            float max = Math.min(getWidth(),getHeight()) * (.92f - .21f * typing + .023f * (float)Math.sin(t * 1.7) + strength * .08f);
            float ratio = Math.max(1, visual.getIntrinsicWidth()) / (float)Math.max(1, visual.getIntrinsicHeight());
            float w = ratio >= 1 ? max : max * ratio, h = ratio >= 1 ? max / ratio : max;
            visual.setBounds(Math.round(cx - w/2), Math.round(cy - h/2), Math.round(cx + w/2), Math.round(cy + h/2));
            visual.draw(canvas);
        } else if (art != null) {
            float side = Math.min(getWidth(), getHeight()) * (.98f - .21f * typing + .026f * (float)Math.sin(t * 1.7) + strength * .025f);
            float left = cx - side / 2f, top = cy - side / 2f;
            canvas.save();
            canvas.rotate((float)(t * (animation ? 2.3d : 0d) % 360), cx, cy);
            for (int j = 0; j < 48; j++) {
                int y1 = j * art.getHeight() / 48, y2 = (j + 1) * art.getHeight() / 48;
                float shift = animation ? (float)(Math.sin(j * .28d - t * 2.3) * side * (.012d + .038d * strength)
                    + Math.sin(j * .50d + t * 6.8d) * side * .027d * strength) : 0f;
                slice.set(0, y1, art.getWidth(), y2);
                area.set(left + shift, top + j * side / 48f, left + side + shift, top + (j + 1) * side / 48f);
                canvas.drawBitmap(art, slice, area, bitmapPaint);
            }
            canvas.restore();
        }
        paint.setStrokeWidth(Math.max(1f, radius / 110f));
        for (int ring = 0; ring < 33 && ((art == null && visual == null) || strength >= .04f); ring++) {
            float phase = (ring - 16) / 16f;
            paint.setColor(0xffd3e0e3);
            paint.setAlpha(art == null && visual == null ? (int)(42 + 111 * (1f - Math.abs(phase))) : (int)(strength * 25f));
            track.reset();
            for (int j = 0; j <= 96; j++) {
                double a = j * Math.PI / 48d;
                double rot = a + t * .18d + phase * .4d;
                double ripple = .075d * Math.sin(5 * rot + phase * 4 - t * 1.6d)
                        + strength * .23d * Math.sin(7 * a - t * 9.5d + ring * .29d);
                double r = radius * (1 + ripple) * (1 - .32d * phase * phase);
                float x = cx + (float)(Math.cos(a) * r);
                float y = cy + (float)(Math.sin(a) * r * (.56d + phase * .18d)
                        + radius * phase * .42d);
                if (j == 0) track.moveTo(x, y); else track.lineTo(x, y);
            }
            track.close(); canvas.drawPath(track, paint);
        }
        canvas.restore();
        if (animation && isShown() && getWindowVisibility() == VISIBLE)
            postInvalidateDelayed(34);
    }
    @Override protected void onWindowVisibilityChanged(int visibility) {
        super.onWindowVisibilityChanged(visibility);
        if (visual instanceof android.graphics.drawable.AnimatedImageDrawable animated) {
            if (visibility == VISIBLE && ValueAnimator.areAnimatorsEnabled()) animated.start();
            else animated.stop();
        }
        if (visibility == VISIBLE) invalidate();
    }
}
