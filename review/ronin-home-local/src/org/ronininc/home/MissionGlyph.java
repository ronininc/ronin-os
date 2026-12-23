package org.ronininc.home;
import android.content.Context;
import android.graphics.*;
import android.view.View;
/** Decorative disconnected evidence glyph. Never represents measured motion or progress. */
final class MissionGlyph extends View {
 private final Paint p=new Paint(Paint.ANTI_ALIAS_FLAG);
 MissionGlyph(Context c){super(c);setImportantForAccessibility(IMPORTANT_FOR_ACCESSIBILITY_NO);}
 @Override protected void onDraw(Canvas canvas){
  super.onDraw(canvas);float w=getWidth(),h=getHeight(),u=Math.min(w,h)/80f;if(u<=0)return;
  canvas.save();canvas.translate(w/2f,h/2f);canvas.scale(u,u);
  p.setStyle(Paint.Style.STROKE);p.setStrokeWidth(1.5f);p.setColor(0xff787878);
  canvas.drawCircle(0,0,31,p);canvas.drawLine(-39,0,-31,0,p);canvas.drawLine(31,0,39,0,p);
  p.setColor(0xffbcbcbc);canvas.drawCircle(0,-13,7,p);canvas.drawRoundRect(-11,-3,11,14,7,7,p);
  canvas.drawLine(-8,14,-13,22,p);canvas.drawLine(8,14,13,22,p);
  p.setStyle(Paint.Style.FILL);p.setColor(0xff555555);canvas.drawCircle(-31,0,3,p);canvas.drawCircle(31,0,3,p);
  canvas.restore();
 }
}
