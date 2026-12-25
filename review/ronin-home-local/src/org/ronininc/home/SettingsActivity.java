package org.ronininc.home;
import android.app.*;
import android.content.*;
import android.content.res.ColorStateList;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.*;
import android.os.Bundle;
import android.provider.Settings;
import android.view.*;
import android.widget.*;

public final class SettingsActivity extends Activity {
 static final String EDIT_TRAY="org.ronininc.home.EDIT_TRAY";
 private ScrollView scroll;
 private LinearLayout body,section;
 private android.graphics.Bitmap backdrop;
 private static final int PHOTO_PICK=741;
 private boolean importing;private String pressed;
 private static final int SILVER=0xffe5e5e5, MUTED=0xffd4d4d4;
 private int dp(float n){return Math.round(n*getResources().getDisplayMetrics().density);}
 @Override public void onCreate(Bundle b){super.onCreate(b);getWindow().addFlags(WindowManager.LayoutParams.FLAG_SHOW_WALLPAPER);getWindow().setDecorFitsSystemWindows(false);getWindow().setNavigationBarContrastEnforced(false);editTray(b==null?getIntent():null);}
 @Override protected void onNewIntent(Intent i){super.onNewIntent(i);editTray(i);}
 private void editTray(Intent i){String side=i==null?null:i.getStringExtra(EDIT_TRAY);if("left".equals(side)||"right".equals(side))editSlots(side);}
 @Override protected void onResume(){super.onResume();backdrop=WallpaperStore.read(this);safeRender();}
 private GradientDrawable shape(int top,int bottom,int edge,int radius){GradientDrawable d=new GradientDrawable(GradientDrawable.Orientation.TL_BR,new int[]{top,bottom});d.setCornerRadius(dp(radius));d.setStroke(dp(1),edge);return d;}
 private TextView text(String s,int size,int color){TextView t=new TextView(this);t.setText(s);t.setTextSize(size);t.setTextColor(color);return t;}
 private void safeRender(){
   try{render();}catch(RuntimeException failure){
     LinearLayout fallback=new LinearLayout(this);fallback.setOrientation(1);fallback.setPadding(dp(24),dp(48),dp(24),dp(24));fallback.setBackgroundColor(0xff080808);
     fallback.addView(text("Ronin Settings",32,SILVER));fallback.addView(text("The settings layout could not load. Android settings are still available.",16,MUTED));
     Button real=new Button(this);real.setText("Open Android settings");real.setOnClickListener(v->open(new Intent(Settings.ACTION_SETTINGS)));fallback.addView(real);
     Button retry=new Button(this);retry.setText("Retry Ronin settings");retry.setOnClickListener(v->safeRender());fallback.addView(retry);setContentView(fallback);
   }
 }
 private void render(){
   int keep=scroll==null?0:scroll.getScrollY();
   LinearLayout root=new LinearLayout(this);root.setOrientation(1);root.setBackgroundColor(0xc2000000);
   root.setOnApplyWindowInsetsListener((v,in)->{android.graphics.Insets i=in.getInsets(WindowInsets.Type.systemBars()|WindowInsets.Type.displayCutout());v.setPadding(dp(20)+i.left,dp(12)+i.top,dp(20)+i.right,dp(12)+i.bottom);return in;});
   scroll=new ScrollView(this);scroll.setDefaultFocusHighlightEnabled(false);scroll.setFillViewport(true);scroll.setVerticalScrollBarEnabled(false);body=new LinearLayout(this);body.setOrientation(1);scroll.addView(body);root.addView(scroll,new LinearLayout.LayoutParams(-1,-1));
   FrameLayout canvas=new FrameLayout(this);if(backdrop!=null){ImageView photo=new ImageView(this);photo.setImageBitmap(backdrop);photo.setScaleType(ImageView.ScaleType.CENTER_CROP);photo.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);canvas.addView(photo,new FrameLayout.LayoutParams(-1,-1));}canvas.addView(root,new FrameLayout.LayoutParams(-1,-1));setContentView(canvas);root.requestApplyInsets();
   TextView back=text("‹  Home",16,MUTED);back.setPadding(0,dp(10),0,dp(12));MotionFX.press(back,false);back.setOnClickListener(v->{Haptics.tap(v,false);finish();});body.addView(back);
   TextView brand=text("R O N I N",13,MUTED);body.addView(brand);
   TextView title=text("Settings",38,SILVER);title.setTypeface(Typeface.create("sans-serif-light",0));body.addView(title);
   group("HOME & APPEARANCE");
   android.content.SharedPreferences appearance=getSharedPreferences("appearance",0);
   row("Favorites home","Choose up to six large tiles, or use most launched",()->Favorites.edit(this,ShortcutSlots.inventory(this),this::safeRender));
   row("App grid",appearance.contains("columns")?appearance.getInt("columns",4)+" columns":"Fits the screen",()->choose("App grid","columns",new String[]{"3 columns","4 columns","5 columns"},new int[]{3,4,5},4));
   row("Icon size",appearance.getInt("iconSize",56)+" dp",()->choose("Icon size","iconSize",new String[]{"Compact","Balanced","Large"},new int[]{46,56,64},56));
   row("App labels",appearance.getBoolean("labels",true)?"Visible":"Hidden",()->{appearance.edit().putBoolean("labels",!appearance.getBoolean("labels",true)).apply();render();});
   if(getResources().getConfiguration().smallestScreenWidthDp<600)row("Turn sideways",appearance.getBoolean("turn",false)?"On · Home turns with the phone":"Off · Home stays upright",()->{appearance.edit().putBoolean("turn",!appearance.getBoolean("turn",false)).apply();render();});
   row("Keyboard colors",appearance.getBoolean("silverKeys",false)?"Silver keys · black text":"Obsidian keys · silver text",()->new AlertDialog.Builder(this).setTitle("Keyboard colors").setSingleChoiceItems(new String[]{"Obsidian / silver","Silver / obsidian"},appearance.getBoolean("silverKeys",false)?1:0,(d,i)->{appearance.edit().putBoolean("silverKeys",i==1).apply();d.dismiss();render();}).setNegativeButton("Cancel",null).show());
   row("Default Home",HomeRole.held(this)?"Ronin Home is active":"Choose Ronin as your Android launcher",()->HomeRole.request(this));
   row("Home background",WallpaperStore.exists(this)?"Custom photo · tap to replace":"Choose a photo from your phone",this::pickBackground);
   if(WallpaperStore.exists(this))row("Remove custom background","Return to Android’s current wallpaper",()->{if(!importing){WallpaperStore.clear(this);backdrop=null;safeRender();}});
   row("Pale wallpaper",appearance.getBoolean("veil",true)?"Darkened a little so white names stay readable":"Shown as it is",()->{appearance.edit().putBoolean("veil",!appearance.getBoolean("veil",true)).apply();render();});
   row("Android wallpaper","Use Android’s system wallpaper picker",()->open(new Intent(Intent.ACTION_SET_WALLPAPER)));
   row("App arrangement","Reset only the Ronin app layout",()->new AlertDialog.Builder(this).setTitle("Reset app arrangement?").setNegativeButton("Cancel",null).setPositiveButton("Reset",(d,w)->{getSharedPreferences("MainActivity",0).edit().remove("order").apply();Toast.makeText(this,"Arrangement reset",Toast.LENGTH_SHORT).show();}).show());
   group("SIDE SHORTCUTS");
   row("Left tray","Choose up to four apps",()->editSlots("left"));
   row("Right tray","Choose up to four apps",()->editSlots("right"));
   row("Hide pinned icons",getSharedPreferences("shortcut_slots",0).getBoolean("hidePinned",false)?"Pinned apps hidden from Home grid":"Pinned apps also shown on Home",()->{android.content.SharedPreferences sp=getSharedPreferences("shortcut_slots",0);sp.edit().putBoolean("hidePinned",!sp.getBoolean("hidePinned",false)).apply();safeRender();});
   group("TOUCH & HAPTICS");
   row("Motion effects",appearance.getBoolean("motion",true)?"On · responsive glass and transitions":"Reduced motion",()->{appearance.edit().putBoolean("motion",!appearance.getBoolean("motion",true)).apply();render();});
   row("Touch feedback",Haptics.enabled(this)?"On · short vibration":"Off",()->{getSharedPreferences("appearance",0).edit().putBoolean("haptics",!Haptics.enabled(this)).apply();render();});
   row("Test vibration","Feel a short touch pulse",()->Toast.makeText(this,Haptics.test(this),Toast.LENGTH_LONG).show());
   row("System vibration settings","Adjust Android touch vibration intensity",()->open(new Intent(Settings.ACTION_SOUND_SETTINGS)));
   group("KEYBOARD");
   row("Enable Ronin Keyboard","Open Android’s keyboard settings",()->open(new Intent(Settings.ACTION_INPUT_METHOD_SETTINGS)));
   row("Choose keyboard","Select Ronin Keyboard as your system input method",()->{android.view.inputmethod.InputMethodManager im=getSystemService(android.view.inputmethod.InputMethodManager.class);if(im!=null)im.showInputMethodPicker();});
   row("Choose a GIF","Select an image from Android’s file picker",()->open(new Intent(this,org.ronininc.input.GifPickerActivity.class)));
   group("ANDROID DEVICE SETTINGS");
   row("All Android settings","Open the real device settings",()->open(new Intent(Settings.ACTION_SETTINGS)));
   row("Device security","Android lock screen and device protection",()->open(new Intent(Settings.ACTION_SECURITY_SETTINGS)));
   row("Network & VPN","Android VPN and always-on options",()->open(new Intent(Settings.ACTION_VPN_SETTINGS)));
   row("Private DNS","Open Android network settings",()->open(new Intent(Settings.ACTION_WIRELESS_SETTINGS)));
   row("System updates","Android security and platform updates",()->open(new Intent("android.settings.SYSTEM_UPDATE_SETTINGS")));
   group("PROTECTION PROVIDER");
   row("Protection app",ProtectionProvider.label(this),()->ProtectionProvider.select(this,this::safeRender));
   row("Open protection app","Open your selected installed app",()->ProtectionProvider.open(this));
   row("Android VPN status",ProtectionProvider.networkState(this),()->open(new Intent(Settings.ACTION_VPN_SETTINGS)));
   row("Protection evidence","PQC and firewall coverage not independently verified",()->new AlertDialog.Builder(this).setTitle("Protection evidence").setMessage("Ronin Home can launch your selected protection provider and read Android’s active network transport. It does not install, configure or run protection commands. Android’s VPN status alone cannot prove firewall coverage, encryption or post-quantum security. Configure the provider and always-on VPN in their own authorized interfaces.").setPositiveButton("Close",null).show());
   String version=version();
   group("ABOUT");row("Ronin Home",version+" · native Android launcher",()->new AlertDialog.Builder(this).setTitle("Ronin Home "+version).setMessage("Runs locally. Custom background is stored privately. Home-node status requires an installed Android widget provider. Selected emoji art: Microsoft Fluent Emoji (MIT); Unicode fallback for other emoji.").setPositiveButton("Close",null).show());
   // Changing one setting redraws the list; stay where the owner was reading.
   View again=pressed==null?null:body.findViewWithTag(pressed);if(again!=null){again.requestFocus();again.performAccessibilityAction(android.view.accessibility.AccessibilityNodeInfo.ACTION_ACCESSIBILITY_FOCUS,null);}
   if(keep>0){ScrollView now=scroll;now.addOnLayoutChangeListener(new View.OnLayoutChangeListener(){@Override public void onLayoutChange(View v,int l,int t,int r,int b,int ol,int ot,int or,int ob){v.removeOnLayoutChangeListener(this);now.scrollTo(0,keep);}});}
 }
 private String version(){try{return getPackageManager().getPackageInfo(getPackageName(),0).versionName.replace("-local","");}catch(android.content.pm.PackageManager.NameNotFoundException|RuntimeException unknown){return "";}}
 private void pickBackground(){
   if(importing)return;
   Intent pick=new Intent(Intent.ACTION_OPEN_DOCUMENT).addCategory(Intent.CATEGORY_OPENABLE).setType("image/*").addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
   try{startActivityForResult(pick,PHOTO_PICK);}catch(ActivityNotFoundException|SecurityException e){Toast.makeText(this,"Android photo picker unavailable",Toast.LENGTH_SHORT).show();}
 }
 @Override protected void onActivityResult(int request,int result,Intent data){
   super.onActivityResult(request,result,data);
   if(request==HomeRole.ASK){if(result!=RESULT_OK)HomeRole.answered(this);return;}
   if(request!=PHOTO_PICK||result!=RESULT_OK||data==null||data.getData()==null||importing)return;
   importing=true;
   android.net.Uri photo=data.getData();Context app=getApplicationContext();
   new Thread(()->{
     boolean saved;
     try{WallpaperStore.importPhoto(app,photo);saved=true;}catch(java.io.IOException|RuntimeException failure){saved=false;}
     final boolean ok=saved;
     runOnUiThread(()->{importing=false;if(!isFinishing()&&!isDestroyed()){backdrop=WallpaperStore.read(this);safeRender();Toast.makeText(this,ok?"Home background saved":"Couldn't load that image; choose another photo (up to 24 MiB)",Toast.LENGTH_LONG).show();}});
   },"RoninWallpaperImport").start();
 }
 private void editSlots(String side){
   java.util.List<android.content.pm.ResolveInfo> all=ShortcutSlots.inventory(this);
   String[] names=new String[all.size()];boolean[] checked=new boolean[all.size()];
   java.util.List<String> selected=ShortcutSlots.get(this,side,all);
   for(int i=0;i<all.size();i++){names[i]=AppLooks.label(this,all.get(i));checked[i]=selected.contains(ShortcutSlots.id(all.get(i)));}
   new AlertDialog.Builder(this).setTitle(side.equals("left")?"Left shortcuts":"Right shortcuts")
    .setMultiChoiceItems(names,checked,(dialog,index,on)->{
      checked[index]=on;
      if(on){int count=0;for(boolean b:checked)if(b)count++;if(count>ShortcutSlots.LIMIT){checked[index]=false;((AlertDialog)dialog).getListView().setItemChecked(index,false);Toast.makeText(this,"Four shortcuts per side",Toast.LENGTH_SHORT).show();}}
    }).setNegativeButton("Cancel",null).setPositiveButton("Save",(d,w)->{
      java.util.List<String> chosen=new java.util.ArrayList<>();for(int i=0;i<checked.length;i++)if(checked[i])chosen.add(ShortcutSlots.id(all.get(i)));
      ShortcutSlots.set(this,side,chosen,all);safeRender();
    }).show();
 }
 private void group(String label){TextView t=text(label,12,MUTED);t.setTypeface(Typeface.create("sans-serif-medium",0));t.setPadding(dp(10),dp(24),0,dp(10));t.setAccessibilityHeading(true);body.addView(t);section=new LinearLayout(this);section.setOrientation(1);section.setBackground(MotionFX.glass(this,24,false));section.setClipToOutline(true);body.addView(section);}
 private void choose(String title,String key,String[] options,int[] values,int fallback){
  android.content.SharedPreferences p=getSharedPreferences("appearance",0);int selected=0;for(int i=0;i<values.length;i++)if(values[i]==p.getInt(key,fallback))selected=i;
  new AlertDialog.Builder(this).setTitle(title).setSingleChoiceItems(options,selected,(d,i)->{p.edit().putInt(key,values[i]).apply();d.dismiss();render();}).setNegativeButton("Cancel",null).show();
 }
 private void row(String title,String detail,Runnable click){
   LinearLayout row=new LinearLayout(this);row.setGravity(Gravity.CENTER_VERTICAL);row.setPadding(dp(17),dp(12),dp(15),dp(12));row.setMinimumHeight(dp(62));row.setBackground(new RippleDrawable(ColorStateList.valueOf(0x28ffffff),new ColorDrawable(Color.TRANSPARENT),new ColorDrawable(Color.WHITE)));
   LinearLayout labels=new LinearLayout(this);labels.setOrientation(1);TextView name=text(title,16,SILVER);name.setTypeface(Typeface.create("sans-serif-medium",0));labels.addView(name);TextView hint=text(detail,13,MUTED);hint.setPadding(0,dp(4),0,0);labels.addView(hint);row.addView(labels,new LinearLayout.LayoutParams(0,-2,1));TextView arrow=text("›",26,MUTED);row.addView(arrow);row.setFocusable(true);MotionFX.press(row,false);row.setTag(title);row.setOnClickListener(v->{Haptics.tap(v,false);pressed=title;click.run();});row.setContentDescription(title+". "+detail);
   if(section.getChildCount()>0){View hairline=new View(this);hairline.setBackgroundColor(0xff303030);LinearLayout.LayoutParams line=new LinearLayout.LayoutParams(-1,dp(1));line.setMarginStart(dp(16));line.setMarginEnd(dp(16));section.addView(hairline,line);}section.addView(row,new LinearLayout.LayoutParams(-1,-2));
 }
 private void open(Intent i){try{startActivity(i);}catch(ActivityNotFoundException|SecurityException e){Toast.makeText(this,"Unavailable on this phone",Toast.LENGTH_SHORT).show();}}
}
