package org.ronininc.home;

import android.app.Activity;
import android.content.Intent;
import android.content.ActivityNotFoundException;
import android.content.res.ColorStateList;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.graphics.drawable.RippleDrawable;
import android.net.Uri;
import android.provider.MediaStore;
import android.view.Gravity;
import android.view.View;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

/** Native, user-tapped shortcuts; no calling, sending, recording or web requests by the launcher. */
final class QuickDock {
 private QuickDock(){}
 private static int dp(Activity a,float v){return Math.round(v*a.getResources().getDisplayMetrics().density);}
 private static GradientDrawable glass(Activity a,boolean focused){
  GradientDrawable d=new GradientDrawable(GradientDrawable.Orientation.TOP_BOTTOM,
   new int[]{0x99a4a4a4,0x80353535,0xb0121212});
  d.setCornerRadius(dp(a,29));d.setStroke(dp(a,1),focused?0xffeeeeee:0x77e0e0e0);return d;
 }
 private static RippleDrawable tileSurface(Activity a,boolean focused){
  GradientDrawable d=new GradientDrawable(GradientDrawable.Orientation.TL_BR,
   focused?new int[]{0x88dedede,0x66444444}:new int[]{0x3cffffff,0x11000000});
  d.setCornerRadius(dp(a,20));d.setStroke(dp(a,1),focused?0xeeeeeeee:0x33ffffff);
  GradientDrawable mask=new GradientDrawable();mask.setColor(Color.WHITE);mask.setCornerRadius(dp(a,20));
  return new RippleDrawable(ColorStateList.valueOf(0x66ffffff),d,mask);
 }
 /** standing: the dock of a phone lying on its side, one button above the other. */
 static LinearLayout create(Activity a,boolean standing){
  LinearLayout bar=new LinearLayout(a);bar.setOrientation(standing?LinearLayout.VERTICAL:LinearLayout.HORIZONTAL);bar.setGravity(Gravity.CENTER);bar.setPadding(dp(a,5),dp(a,5),dp(a,5),dp(a,5));
  bar.setBackground(glass(a,false));bar.setElevation(dp(a,5));
  add(a,bar,"Phone",R.drawable.dock_phone,()->launch(a,"Phone",new Intent(Intent.ACTION_DIAL)));
  add(a,bar,"Messages",R.drawable.dock_messages,()->launch(a,"Messages",
   Intent.makeMainSelectorActivity(Intent.ACTION_MAIN,Intent.CATEGORY_APP_MESSAGING),
   new Intent(Intent.ACTION_SENDTO,Uri.parse("smsto:"))));
  add(a,bar,"Browser",R.drawable.dock_browser,()->launch(a,"Browser",
   Intent.makeMainSelectorActivity(Intent.ACTION_MAIN,Intent.CATEGORY_APP_BROWSER)));
  add(a,bar,"Camera",R.drawable.dock_camera,()->launch(a,"Camera",new Intent(MediaStore.INTENT_ACTION_STILL_IMAGE_CAMERA)));
  return bar;
 }
 private static void add(Activity a,LinearLayout bar,String name,int iconResource,Runnable action){
  LinearLayout tile=new LinearLayout(a);tile.setOrientation(LinearLayout.VERTICAL);tile.setGravity(Gravity.CENTER);
  tile.setBackground(tileSurface(a,false));tile.setFocusable(true);tile.setClickable(true);MotionFX.press(tile,false);
  tile.setContentDescription("Open "+name);tile.setOnFocusChangeListener((v,f)->v.setBackground(tileSurface(a,f)));
  ImageView icon=new ImageView(a);icon.setImageResource(iconResource);
  icon.setScaleType(ImageView.ScaleType.FIT_CENTER);icon.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
  tile.addView(icon,new LinearLayout.LayoutParams(dp(a,26),dp(a,26)));
  TextView label=new TextView(a);label.setText(name);label.setTextColor(0xffefefef);label.setTextSize(10);
  label.setTypeface(Typeface.create("sans-serif-medium",Typeface.NORMAL));label.setGravity(Gravity.CENTER);
  label.setMaxLines(1);label.setEllipsize(android.text.TextUtils.TruncateAt.END);label.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
  tile.addView(label,new LinearLayout.LayoutParams(-1,-2));
  tile.setOnClickListener(v->{Haptics.tap(v,false);action.run();});
  boolean standing=bar.getOrientation()==LinearLayout.VERTICAL;LinearLayout.LayoutParams p=standing?new LinearLayout.LayoutParams(-1,0,1):new LinearLayout.LayoutParams(0,-1,1);
  int gap=dp(a,3);p.setMargins(standing?0:gap,standing?gap:0,standing?0:gap,standing?gap:0);bar.addView(tile,p);
 }
 private static void launch(Activity a,String label,Intent... options){
  for(Intent i:options){
   // Each app in its own task: without this it opens inside Home, is missing from Recents and is closed by the Home button.
   try{a.startActivity(i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK|Intent.FLAG_ACTIVITY_RESET_TASK_IF_NEEDED));return;}
   catch(ActivityNotFoundException|SecurityException unavailable){/* offer only explicit native alternatives */}
  }
  Toast.makeText(a,label+" app unavailable on this phone",Toast.LENGTH_SHORT).show();
 }
}
