package org.ronininc.home;
import android.app.Activity;
import android.appwidget.*;
import android.app.AlertDialog;
import android.content.*;
import android.content.pm.ResolveInfo;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.*;
import android.os.Bundle;
import android.provider.Settings;
import android.view.*;
import android.widget.*;
import java.util.*;
import android.view.inputmethod.InputMethodManager;
import android.view.inputmethod.EditorInfo;
import android.text.*;

public final class MainActivity extends Activity {
 private static final int SILVER=0xffe5e5e5, MUTED=0xffb9b9b9;
 private int cols=4,iconSize=56; private boolean labels=true; private HomePager pager; private LinearLayout indicators;
 private LinearLayout root, content, results, suggestions;private FrameLayout outer, tray;private View leftHandle,rightHandle,previousFocus;private final ArrayList<View> trayControls=new ArrayList<>();private int trayIndex;private final ArrayList<ResolveInfo> homeApps=new ArrayList<>();
 private final ArrayList<ResolveInfo> apps=new ArrayList<>();
 private final ArrayList<String> order=new ArrayList<>();
 private AppWidgetHost widgetHost; private AppWidgetManager widgetManager; private int pendingWidget=-1;
 private static final int WIDGET_PICK=701,WIDGET_CONFIG=702;
 private int page=0, rows=4; private boolean arranging;
 private static final class LocalDrag {final String app; LocalDrag(String a){app=a;}}
 private void moveApp(String app,int target){if(target<0||!order.contains(app))return;order.remove(app);order.add(Math.min(target,order.size()),app);saveOrder();refresh();home(false,0);} private boolean searching=false;
 private float sx,sy; private boolean gestureConsumed;
 private EditText searchField; private ScrollView resultScroll; private boolean returning;
 private int dp(float n){return Math.round(n*getResources().getDisplayMetrics().density);}
 private String id(ResolveInfo a){return a.activityInfo.packageName+"/"+a.activityInfo.name;}
 private String label(ResolveInfo a){return a.loadLabel(getPackageManager()).toString();}
 @Override public void onCreate(Bundle b){super.onCreate(b);widgetManager=AppWidgetManager.getInstance(this);widgetHost=new AppWidgetHost(this,1901);if(b!=null)pendingWidget=b.getInt("pendingWidget",-1);getWindow().setFlags(WindowManager.LayoutParams.FLAG_SHOW_WALLPAPER,WindowManager.LayoutParams.FLAG_SHOW_WALLPAPER); getWindow().setStatusBarColor(Color.TRANSPARENT);getWindow().setNavigationBarColor(Color.TRANSPARENT);refresh();home(false,0);offerDefaultHome();}
 @Override public void onResume(){super.onResume();if(root!=null&&!searching){page=0;refresh();home(false,0);}}
 @Override protected void onNewIntent(Intent i){super.onNewIntent(i);setIntent(i);searching=false;page=0;refresh();home(false,0);offerDefaultHome();}
 private void refresh(){
   apps.clear(); Intent q=new Intent(Intent.ACTION_MAIN);q.addCategory(Intent.CATEGORY_LAUNCHER);
   for(ResolveInfo a:getPackageManager().queryIntentActivities(q,0))
     if(!a.activityInfo.packageName.equals(getPackageName())||a.activityInfo.name.equals(SettingsActivity.class.getName()))apps.add(a);
   apps.sort(Comparator.comparing(this::label,String.CASE_INSENSITIVE_ORDER).thenComparing(this::id));
   order.clear();String saved=getSharedPreferences("MainActivity",0).getString("order","");
   for(String v:saved.split("\\n"))if(!v.isEmpty()&&apps.stream().anyMatch(a->id(a).equals(v))&&!order.contains(v))order.add(v);
   String settingsId=getPackageName()+"/"+SettingsActivity.class.getName();
   if(!order.contains(settingsId)&&apps.stream().anyMatch(a->id(a).equals(settingsId)))order.add(0,settingsId);
   for(ResolveInfo a:apps)if(!order.contains(id(a)))order.add(id(a));
   apps.sort(Comparator.comparingInt(a->order.indexOf(id(a))));
 }
 private void saveOrder(){getSharedPreferences("MainActivity",0).edit().putString("order",String.join("\n",order)).apply();}
 private GradientDrawable shape(int a,int b,int stroke,int radius){
   GradientDrawable g=new GradientDrawable(GradientDrawable.Orientation.TL_BR,new int[]{a,b});g.setCornerRadius(dp(radius));g.setStroke(dp(1),stroke);return g;
 }
 private Drawable satin(){return new RippleDrawable(android.content.res.ColorStateList.valueOf(0x55ffffff),shape(0xff242424,0xff111111,0xff363636,14),null);}
 private TextView text(String s,float size,int color){TextView t=new TextView(this);t.setText(s);t.setTextSize(size);t.setTextColor(color);t.setGravity(Gravity.CENTER);return t;}
 private TextView button(String s,Runnable r){TextView t=text(s,15,SILVER);t.setTypeface(Typeface.create("sans-serif-medium",0));t.setPadding(dp(14),0,dp(14),0);t.setMinHeight(dp(48));t.setBackground(satin());t.setElevation(dp(2));t.setOnClickListener(v->{Haptics.tap(v,false);r.run();});return t;}
 private LinearLayout vertical(){LinearLayout l=new LinearLayout(this);l.setOrientation(1);return l;}
 private LinearLayout horizontal(){LinearLayout l=new LinearLayout(this);l.setGravity(Gravity.CENTER_VERTICAL);return l;}
 private void base(boolean dark){
   root=vertical();root.setPadding(dp(17),dp(20),dp(17),dp(14));root.setBackgroundColor(dark?0xff080808:0x00000000);
   root.setOnApplyWindowInsetsListener((v,in)->{android.graphics.Insets i=in.getInsets(WindowInsets.Type.systemBars()|WindowInsets.Type.displayCutout());v.setPadding(dp(17)+i.left,dp(12)+i.top,dp(17)+i.right,dp(12)+i.bottom);return in;});
   outer=new FrameLayout(this);outer.addView(root,new FrameLayout.LayoutParams(-1,-1));tray=null;leftHandle=null;rightHandle=null;previousFocus=null;trayControls.clear();setContentView(outer);root.requestApplyInsets();
 }
 private void home(boolean move,int direction){
   if(searchField!=null){InputMethodManager im=getSystemService(InputMethodManager.class);if(im!=null)im.hideSoftInputFromWindow(searchField.getWindowToken(),0);}
   searching=false;searchField=null;resultScroll=null;returning=false;
   android.content.SharedPreferences prefs=getSharedPreferences("appearance",0);
   cols=Math.max(3,Math.min(5,prefs.getInt("columns",4)));
   iconSize=Math.max(42,Math.min(64,prefs.getInt("iconSize",56)));labels=prefs.getBoolean("labels",true);
   android.view.WindowMetrics wm=getWindowManager().getCurrentWindowMetrics();
   android.graphics.Insets wi=wm.getWindowInsets().getInsetsIgnoringVisibility(WindowInsets.Type.systemBars()|WindowInsets.Type.displayCutout());
   int h=Math.round((wm.getBounds().height()-wi.top-wi.bottom)/getResources().getDisplayMetrics().density);
   rows=GridFit.rows(h,arranging);int per=rows*cols;
   homeApps.clear();homeApps.addAll(apps);
   if(getSharedPreferences("shortcut_slots",0).getBoolean("hidePinned",false)){
     java.util.Set<String> hidden=new java.util.HashSet<>(ShortcutSlots.get(this,"left",apps));hidden.addAll(ShortcutSlots.get(this,"right",apps));
     homeApps.removeIf(a->hidden.contains(id(a))&&!a.activityInfo.name.equals(SettingsActivity.class.getName()));
   }
   int pages=Math.max(1,(homeApps.size()+per-1)/per);
   page=Math.max(0,Math.min(pages+1,page));base(false);
   root.setBackgroundColor(0x00000000);
   if(arranging){LinearLayout edit=horizontal();edit.setGravity(Gravity.END);edit.addView(button("Done",()->{arranging=false;home(false,0);}),new LinearLayout.LayoutParams(-2,dp(45)));root.addView(edit);}
   ArrayList<View> deck=new ArrayList<>();
   deck.add(favoritesPage());
   for(int pg=0;pg<=pages;pg++){
     LinearLayout screen=vertical();screen.setPadding(dp(3),dp(16),dp(3),dp(6));
     if(pg==pages){
       FrameLayout blank=new FrameLayout(this);TextView hint=text("Hold to customize",14,SILVER);hint.setShadowLayer(dp(4),0,1,Color.BLACK);
       FrameLayout.LayoutParams hp=new FrameLayout.LayoutParams(-2,dp(48),Gravity.CENTER);blank.addView(hint,hp);
       blank.setOnLongClickListener(v->{settings();return true;});hint.setOnLongClickListener(v->{settings();return true;});screen.addView(blank,new LinearLayout.LayoutParams(-1,0,1));
     }else for(int r=0;r<rows;r++){
       LinearLayout row=horizontal();screen.addView(row,new LinearLayout.LayoutParams(-1,0,1));
       for(int c=0;c<cols;c++){int n=pg*per+r*cols+c;if(n<homeApps.size())row.addView(tile(homeApps.get(n)),new LinearLayout.LayoutParams(0,-1,1));else row.addView(new View(this),new LinearLayout.LayoutParams(0,-1,1));}
     }
     deck.add(screen);
   }
   pager=new HomePager(this,deck,page,p->{page=p;drawIndicators(deck.size());});root.addView(pager,new LinearLayout.LayoutParams(-1,0,1));
   indicators=horizontal();indicators.setGravity(Gravity.CENTER);root.addView(indicators,new LinearLayout.LayoutParams(-1,dp(32)));drawIndicators(deck.size());
   LinearLayout dock=horizontal();dock.setGravity(Gravity.CENTER);dock.setPadding(dp(12),dp(4),dp(12),dp(4));
   TextView search=button("⌕   Search",this::search);search.setTextSize(15);search.setBackground(new RippleDrawable(android.content.res.ColorStateList.valueOf(0x33ffffff),shape(0xab303030,0x8a0a0a0a,0x55ffffff,27),null));
   dock.addView(search,new LinearLayout.LayoutParams(dp(160),dp(49)));root.addView(dock,new LinearLayout.LayoutParams(-1,dp(59))); if(!arranging)addHandles();
 }
  @Override protected void onStart(){super.onStart();if(widgetHost!=null)try{widgetHost.startListening();}catch(RuntimeException ignored){}}
 @Override protected void onStop(){if(widgetHost!=null)try{widgetHost.stopListening();}catch(RuntimeException ignored){}super.onStop();}
 @Override protected void onSaveInstanceState(Bundle b){super.onSaveInstanceState(b);b.putInt("pendingWidget",pendingWidget);}
 private int activeWidget(){return getSharedPreferences("mission_widget",0).getInt("id",-1);}
 private void deleteWidget(int id){if(id>=0&&widgetHost!=null)try{widgetHost.deleteAppWidgetId(id);}catch(RuntimeException ignored){}}
 private void chooseWidget(){
   if(widgetHost==null||pendingWidget>=0)return;
   try{
     pendingWidget=widgetHost.allocateAppWidgetId();
     Intent pick=new Intent(AppWidgetManager.ACTION_APPWIDGET_PICK).putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID,pendingWidget);
     startActivityForResult(pick,WIDGET_PICK);
   }catch(RuntimeException e){deleteWidget(pendingWidget);pendingWidget=-1;Toast.makeText(this,"Android widget picker unavailable",Toast.LENGTH_SHORT).show();}
 }
 private void clearWidget(){
   deleteWidget(activeWidget());getSharedPreferences("mission_widget",0).edit().remove("id").apply();home(false,0);
 }
 private void widgetOptions(){
   if(activeWidget()<0){chooseWidget();return;}
   new AlertDialog.Builder(this).setTitle("Mission status widget").setItems(new String[]{"Replace widget","Remove widget"},(d,i)->{if(i==0)chooseWidget();else clearWidget();}).setNegativeButton("Cancel",null).show();
 }
 @Override protected void onActivityResult(int request,int result,Intent data){
   super.onActivityResult(request,result,data);
   if(request!=WIDGET_PICK&&request!=WIDGET_CONFIG)return;
   if(pendingWidget<0)return;
   // The returned ID must match the exact allocation this host made.
   int returned=data==null?pendingWidget:data.getIntExtra(AppWidgetManager.EXTRA_APPWIDGET_ID,pendingWidget);
   AppWidgetProviderInfo info=widgetManager.getAppWidgetInfo(pendingWidget);
   if(result!=RESULT_OK||returned!=pendingWidget||info==null){deleteWidget(pendingWidget);pendingWidget=-1;return;}
   if(request==WIDGET_PICK&&info.configure!=null){
     try{widgetHost.startAppWidgetConfigureActivityForResult(this,pendingWidget,0,WIDGET_CONFIG,null);return;}
     catch(RuntimeException failure){deleteWidget(pendingWidget);pendingWidget=-1;Toast.makeText(this,"Widget configuration unavailable",Toast.LENGTH_SHORT).show();return;}
   }
   int previous=activeWidget();
   getSharedPreferences("mission_widget",0).edit().putInt("id",pendingWidget).apply();
   pendingWidget=-1;if(previous!=activeWidget())deleteWidget(previous);page=0;home(false,0);
 }
 private View missionStatus(){
   LinearLayout panel=vertical();panel.setPadding(dp(14),dp(8),dp(14),dp(8));panel.setBackground(favoriteSurface(false));
   LinearLayout top=horizontal();TextView title=text("PROJECT STATUS",11,MUTED);title.setGravity(Gravity.START|Gravity.CENTER_VERTICAL);title.setLetterSpacing(.12f);top.addView(title,new LinearLayout.LayoutParams(0,dp(32),1));
   TextView edit=text(activeWidget()<0?"+ Add widget":"Edit widget",12,SILVER);edit.setMinimumHeight(dp(40));edit.setContentDescription("Choose mission status widget");edit.setOnClickListener(v->{Haptics.tap(v,false);widgetOptions();});top.addView(edit,new LinearLayout.LayoutParams(-2,dp(40)));panel.addView(top);
   int id=activeWidget();AppWidgetProviderInfo info=id>=0?widgetManager.getAppWidgetInfo(id):null;
   if(info!=null&&widgetHost!=null){
     try{AppWidgetHostView v=widgetHost.createView(this,id,info);panel.addView(v,new LinearLayout.LayoutParams(-1,0,1));v.addOnLayoutChangeListener((w,l,t,r,b,ol,ot,or,ob)->{if(r-l!=or-ol||b-t!=ob-ot){float den=getResources().getDisplayMetrics().density;int width=Math.max(1,Math.round((r-l)/den)),height=Math.max(1,Math.round((b-t)/den));v.updateAppWidgetSize(null,width,height,width,height);}});return panel;}catch(RuntimeException ignored){}
   }
   LinearLayout disconnected=horizontal();
   MissionGlyph glyph=new MissionGlyph(this);disconnected.addView(glyph,new LinearLayout.LayoutParams(dp(88),-1));
   LinearLayout copy=vertical();copy.setGravity(Gravity.CENTER_VERTICAL);TextView empty=text("No project feed",15,SILVER);empty.setGravity(Gravity.START);copy.addView(empty);
   TextView detail=text("Not connected · progress —%",12,MUTED);detail.setGravity(Gravity.START);copy.addView(detail);disconnected.addView(copy,new LinearLayout.LayoutParams(0,-1,1));panel.addView(disconnected,new LinearLayout.LayoutParams(-1,0,1));
   return panel;
 }
  private View nodeStats(){
   LinearLayout row=horizontal();
   String[] labels={"CAPACITY","RAM USED","SYSTEM LOAD"};
   for(String name:labels){
     LinearLayout card=vertical();card.setGravity(Gravity.CENTER);card.setPadding(dp(4),dp(5),dp(4),dp(5));card.setBackground(favoriteSurface(false));
     TextView title=text(name,10,MUTED);title.setSingleLine(true);card.addView(title,new LinearLayout.LayoutParams(-1,dp(18)));
     TextView value=text("—",23,SILVER);card.addView(value,new LinearLayout.LayoutParams(-1,0,1));
     TextView state=text("No node feed",10,MUTED);state.setSingleLine(true);card.addView(state,new LinearLayout.LayoutParams(-1,dp(17)));
     card.setContentDescription(name+": home node telemetry not connected");
     LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(0,-1,1);lp.setMargins(dp(5),dp(3),dp(5),dp(3));row.addView(card,lp);
   }
   return row;
 }
 private View favoritesPage(){
   LinearLayout screen=vertical();screen.setPadding(dp(10),dp(12),dp(10),dp(8));
   LinearLayout header=horizontal();
   TextView title=text("Mission Command",25,SILVER);title.setTypeface(Typeface.create("sans-serif-light",0));title.setGravity(Gravity.START|Gravity.CENTER_VERTICAL);title.setShadowLayer(dp(3),0,1,Color.BLACK);
   header.addView(title,new LinearLayout.LayoutParams(0,dp(48),1));
   TextView edit=button("Edit",()->editFavorites());edit.setContentDescription("Edit favorites");
   header.addView(edit,new LinearLayout.LayoutParams(dp(74),dp(44)));screen.addView(header);
   LinearLayout.LayoutParams statusLp=new LinearLayout.LayoutParams(-1,0,1.15f);statusLp.setMargins(dp(5),dp(5),dp(5),dp(5));screen.addView(missionStatus(),statusLp);
   screen.addView(nodeStats(),new LinearLayout.LayoutParams(-1,dp(80)));
   java.util.List<String> chosen=Favorites.get(this,apps);
   for(int r=0;r<3;r++){
     LinearLayout row=horizontal();screen.addView(row,new LinearLayout.LayoutParams(-1,0,1));
     for(int c=0;c<2;c++){
       int n=r*2+c;ResolveInfo a=n<chosen.size()?ShortcutSlots.resolve(chosen.get(n),apps):null;
       LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(0,-1,1);lp.setMargins(dp(5),dp(6),dp(5),dp(6));
       row.addView(favoriteTile(a),lp);
     }
   }
   return screen;
 }
 private View favoriteTile(ResolveInfo a){
   LinearLayout card=vertical();card.setGravity(Gravity.CENTER);card.setPadding(dp(12),dp(10),dp(12),dp(8));
   card.setBackground(favoriteSurface(false));card.setElevation(dp(3));card.setFocusable(true);card.setClickable(true);
   card.setOnFocusChangeListener((v,f)->v.setBackground(favoriteSurface(f)));
   FrameLayout iconFrame=new FrameLayout(this);
   if(a!=null){
     ImageView icon=new ImageView(this);icon.setImageDrawable(a.loadIcon(getPackageManager()));icon.setScaleType(ImageView.ScaleType.CENTER_INSIDE);
     iconFrame.addView(icon,new FrameLayout.LayoutParams(dp(76),-1,Gravity.CENTER));
   }else{
     TextView plus=text("+",32,MUTED);plus.setTypeface(Typeface.create("sans-serif-light",0));iconFrame.addView(plus,new FrameLayout.LayoutParams(-1,-1));
   }
   card.addView(iconFrame,new LinearLayout.LayoutParams(-1,0,1));
   TextView name=text(a==null?"Add app":label(a),14,SILVER);name.setTypeface(Typeface.create("sans-serif-medium",0));name.setMaxLines(1);name.setEllipsize(android.text.TextUtils.TruncateAt.END);
   card.addView(name,new LinearLayout.LayoutParams(-1,dp(27)));
   card.setContentDescription(a==null?"Add favorite app":"Favorite: "+label(a));
   card.setOnClickListener(v->{Haptics.tap(v,false);if(a==null)editFavorites();else launch(a);});
   card.setOnLongClickListener(v->{editFavorites();return true;});
   return card;
 }
 private Drawable favoriteSurface(boolean focused){
   return new RippleDrawable(android.content.res.ColorStateList.valueOf(0x48ffffff),shape(0xed252525,0xf00c0c0c,focused?0xffe9e9e9:0xff555555,23),null);
 }
 private void editFavorites(){closeTray(false);Favorites.edit(this,apps,()->{page=0;refresh();home(false,0);});}
 private void drawIndicators(int count){
   if(indicators==null)return;indicators.removeAllViews();
   for(int i=0;i<count;i++){final int j=i;FrameLayout hit=new FrameLayout(this);View marker=new View(this);GradientDrawable dot=new GradientDrawable();dot.setColor(i==page?0xfff5f7fb:0x80e1e5e9);dot.setCornerRadius(dp(5));marker.setBackground(dot);
     hit.addView(marker,new FrameLayout.LayoutParams(dp(i==page?19:6),dp(6),Gravity.CENTER));hit.setContentDescription(i==0?"Favorites home page":i==count-1?"Customize page":"App page "+i);hit.setOnClickListener(v->{Haptics.tap(v,false);if(pager!=null)pager.page(j,true);});indicators.addView(hit,new LinearLayout.LayoutParams(dp(24),-1));}
 }
 private View tile(ResolveInfo a){
   FitTile tile=new FitTile(this);tile.setOrientation(LinearLayout.VERTICAL);tile.setGravity(Gravity.CENTER);tile.setPadding(dp(3),dp(4),dp(3),dp(4));tile.setContentDescription(label(a));tile.setFocusable(true);tile.setClickable(true);tile.setOnFocusChangeListener((v,focus)->v.setBackground(focus?shape(0x33333333,0x22222222,0x99eeeeee,14):null));
   FrameLayout frame=new FrameLayout(this);frame.setElevation(dp(4));ImageView icon=new ImageView(this);icon.setImageDrawable(a.loadIcon(getPackageManager()));icon.setScaleType(ImageView.ScaleType.FIT_CENTER);FrameLayout.LayoutParams ip=new FrameLayout.LayoutParams(dp(iconSize),dp(iconSize),Gravity.CENTER);frame.addView(icon,ip);tile.addView(frame,new LinearLayout.LayoutParams(dp(iconSize+4),dp(iconSize+4)));
   TextView name=text(label(a),12,SILVER);name.setVisibility(labels||searching?View.VISIBLE:View.GONE);name.setMaxLines(2);name.setEllipsize(android.text.TextUtils.TruncateAt.END);name.setShadowLayer(dp(3),0,1,Color.BLACK);tile.addView(name,new LinearLayout.LayoutParams(-1,dp(30)));tile.bind(frame,icon,name,dp(iconSize));
   tile.setOnClickListener(v->{Haptics.tap(v,false);launch(a);});
   tile.setOnLongClickListener(v->{new AlertDialog.Builder(this).setTitle(label(a)).setItems(new String[]{"Rearrange by drag","Move earlier","Move later","Move to first page","App info"},(d,i)->{int n=order.indexOf(id(a));if(n<0)return;if(i==4){open(new Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS,android.net.Uri.parse("package:"+a.activityInfo.packageName)));return;} if(i==0){Toast.makeText(this,"Hold an app and drag onto another app",Toast.LENGTH_SHORT).show(); arranging=true;home(false,0);return;} int target=i==1?Math.max(0,n-1):i==2?Math.min(order.size()-1,n+1):0;moveApp(id(a),target);}).show();return true;});
   if(arranging&&!searching) {
     tile.setOnLongClickListener(v->v.startDragAndDrop(ClipData.newPlainText("Ronin local rearrange",""),new View.DragShadowBuilder(v),new LocalDrag(id(a)),0));
     tile.setOnDragListener((v,e)->{if(!(e.getLocalState() instanceof LocalDrag))return false;
       switch(e.getAction()){case DragEvent.ACTION_DRAG_STARTED:return true;case DragEvent.ACTION_DRAG_ENTERED:v.setAlpha(.55f);return true;case DragEvent.ACTION_DRAG_EXITED:case DragEvent.ACTION_DRAG_ENDED:v.setAlpha(1f);return true;case DragEvent.ACTION_DROP:LocalDrag drag=(LocalDrag)e.getLocalState();v.setAlpha(1f);moveApp(drag.app,order.indexOf(id(a)));return true;default:return true;}
     });
   }
   return tile;
 }
 private void launch(ResolveInfo a){if(a.activityInfo.packageName.equals(getPackageName())&&a.activityInfo.name.equals(SettingsActivity.class.getName())){settings();return;}Intent i=new Intent(Intent.ACTION_MAIN);i.addCategory(Intent.CATEGORY_LAUNCHER);i.setComponent(new ComponentName(a.activityInfo.packageName,a.activityInfo.name));i.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK|Intent.FLAG_ACTIVITY_RESET_TASK_IF_NEEDED);try{startActivity(i);Favorites.record(this,id(a));}catch(ActivityNotFoundException|SecurityException e){Toast.makeText(this,"Not available on this phone",Toast.LENGTH_SHORT).show();}}
 private void open(Intent i){try{startActivity(i);}catch(ActivityNotFoundException|SecurityException e){Toast.makeText(this,"Not available on this phone",Toast.LENGTH_SHORT).show();}}
 private void search(){
   closeTray(false);arranging=false;searching=true;base(true);LinearLayout bar=horizontal();TextView back=text("‹",32,SILVER);back.setContentDescription("Back to Home");back.setOnClickListener(v->{Haptics.tap(v,false);home(false,0);});bar.addView(back,new LinearLayout.LayoutParams(dp(44),dp(50)));TextView title=text("Search",24,SILVER);title.setGravity(Gravity.START|Gravity.CENTER_VERTICAL);bar.addView(title,new LinearLayout.LayoutParams(0,dp(50),1));root.addView(bar);
   searchField=new EditText(this);searchField.setSingleLine(true);searchField.setTextColor(SILVER);searchField.setHintTextColor(0xff999999);searchField.setHint("Search apps");searchField.setContentDescription("Search installed apps");
   searchField.setBackground(shape(0xff1a1a1a,0xff141414,0xff303030,14));searchField.setPadding(dp(16),0,dp(16),0);searchField.setInputType(InputType.TYPE_CLASS_TEXT);searchField.setImeOptions(EditorInfo.IME_ACTION_SEARCH|EditorInfo.IME_FLAG_NO_PERSONALIZED_LEARNING);searchField.setImportantForAutofill(View.IMPORTANT_FOR_AUTOFILL_NO);searchField.setSaveEnabled(false);searchField.setFilters(new InputFilter[]{new InputFilter.LengthFilter(96)});root.addView(searchField,new LinearLayout.LayoutParams(-1,dp(53)));
   resultScroll=new ScrollView(this);results=vertical();resultScroll.addView(results);root.addView(resultScroll,new LinearLayout.LayoutParams(-1,0,1));
   suggestions=horizontal();root.addView(suggestions,new LinearLayout.LayoutParams(-1,dp(46)));
   searchField.addTextChangedListener(new TextWatcher(){public void beforeTextChanged(CharSequence s,int a,int c,int f){} public void onTextChanged(CharSequence s,int a,int b,int c){} public void afterTextChanged(Editable e){filter();}});
   filter();searchField.requestFocus();searchField.post(()->{if(searching&&searchField!=null){InputMethodManager im=getSystemService(InputMethodManager.class);if(im!=null)im.showSoftInput(searchField,InputMethodManager.SHOW_IMPLICIT);}});
 }
 private void filter(){if(searchField==null)return;results.removeAllViews();suggestions.removeAllViews();String q=searchField.getText().toString().trim();if(q.isEmpty())return;
   List<ResolveInfo> found=new ArrayList<>();for(ResolveInfo a:apps)if(label(a).toLowerCase(Locale.ROOT).contains(q.toLowerCase(Locale.ROOT)))found.add(a);
   for(int j=0;j<Math.min(3,found.size());j++){ResolveInfo a=found.get(j);TextView b=text(label(a),14,SILVER);b.setOnClickListener(v->{Haptics.tap(v,false);launch(a);});b.setBackground(new RippleDrawable(android.content.res.ColorStateList.valueOf(0x33ffffff),new ColorDrawable(Color.TRANSPARENT),new ColorDrawable(Color.WHITE)));b.setSingleLine();b.setEllipsize(android.text.TextUtils.TruncateAt.END);LinearLayout.LayoutParams p=new LinearLayout.LayoutParams(0,dp(44),1);p.setMargins(dp(3),0,dp(3),0);suggestions.addView(b,p);}
   for(int j=0;j<found.size();j+=cols){LinearLayout row=horizontal();results.addView(row,new LinearLayout.LayoutParams(-1,dp(110)));for(int c=0;c<cols;c++)if(j+c<found.size())row.addView(tile(found.get(j+c)),new LinearLayout.LayoutParams(0,-1,1));else row.addView(new View(this),new LinearLayout.LayoutParams(0,-1,1));}
 }
 private void settings(){closeTray(false);open(new Intent(this,SettingsActivity.class));}
 private void addHandles(){
   leftHandle=edgeHandle("left");rightHandle=edgeHandle("right");
   outer.addView(leftHandle,handleParams(true));outer.addView(rightHandle,handleParams(false));
 }
 private FrameLayout.LayoutParams handleParams(boolean left){
   FrameLayout.LayoutParams p=new FrameLayout.LayoutParams(dp(28),dp(85),Gravity.CENTER_VERTICAL|(left?Gravity.LEFT:Gravity.RIGHT));
   android.graphics.Insets in=getWindowManager().getCurrentWindowMetrics().getWindowInsets().getInsetsIgnoringVisibility(WindowInsets.Type.displayCutout());
   p.leftMargin=left?dp(3)+in.left:0;p.rightMargin=left?0:dp(3)+in.right;return p;
 }
 private View edgeHandle(String side){
   boolean left=side.equals("left");TextView v=text(left?"›":"‹",23,SILVER);v.setContentDescription("Unfold "+side+" app shortcuts");v.setBackground(shape(0x8a333333,0x77070707,0x80aaaaaa,15));v.setFocusable(true);v.setClickable(true);
   v.setOnClickListener(x->{Haptics.tap(v,false);openTray(side);});
   v.setOnTouchListener(new View.OnTouchListener(){float start;public boolean onTouch(View w,MotionEvent e){
     if(e.getActionMasked()==MotionEvent.ACTION_DOWN){start=e.getRawX();return true;}
     if(e.getActionMasked()==MotionEvent.ACTION_UP){float dx=e.getRawX()-start;if(Math.abs(dx)<dp(14)||(left?dx>dp(14):dx<-dp(14)))w.performClick();return true;}
     return true;
   }});return v;
 }
 private void openTray(String side){
   if(searching||arranging||outer==null)return;closeTray(false);previousFocus=getCurrentFocus();trayControls.clear();boolean left=side.equals("left");
   tray=new FrameLayout(this);tray.setBackgroundColor(0x4d000000);
   root.setDescendantFocusability(ViewGroup.FOCUS_BLOCK_DESCENDANTS);
   root.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO_HIDE_DESCENDANTS);
   if(previousFocus!=null)previousFocus.clearFocus();
   tray.setOnClickListener(v->closeTray(true));
   LinearLayout panel=vertical();panel.setGravity(Gravity.CENTER_VERTICAL);panel.setPadding(dp(12),dp(16),dp(12),dp(16));panel.setBackground(shape(0xf2232323,0xf2080808,0xff777777,25));panel.setElevation(dp(14));panel.setClickable(true);
   TextView title=text(left?"L E F T":"R I G H T",12,MUTED);panel.addView(title,new LinearLayout.LayoutParams(-1,dp(24)));
   for(String id:ShortcutSlots.get(this,side,apps)){ResolveInfo a=ShortcutSlots.resolve(id,apps);if(a==null)continue;
     LinearLayout line=horizontal();line.setPadding(dp(8),dp(4),dp(8),dp(4));line.setBackground(satin());line.setFocusable(true);line.setFocusableInTouchMode(true);line.setClickable(true);trayControls.add(line);line.setOnFocusChangeListener((v,focus)->v.setBackground(focus?shape(0xff393939,0xff161616,0xffededed,14):satin()));
     ImageView icon=new ImageView(this);icon.setImageDrawable(a.loadIcon(getPackageManager()));line.addView(icon,new LinearLayout.LayoutParams(dp(36),dp(36)));
     TextView label=text(label(a),14,SILVER);label.setGravity(Gravity.START|Gravity.CENTER_VERTICAL);label.setSingleLine(true);label.setEllipsize(android.text.TextUtils.TruncateAt.END);label.setPadding(dp(8),0,0,0);line.addView(label,new LinearLayout.LayoutParams(0,dp(48),1));
     LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(-1,dp(56));lp.bottomMargin=dp(7);panel.addView(line,lp);line.setOnClickListener(v->{Haptics.tap(v,false);closeTray(false);launch(a);});
   }
   TextView edit=button("Edit shortcuts",this::settings);edit.setFocusable(true);edit.setFocusableInTouchMode(true);edit.setOnFocusChangeListener((v,focus)->v.setBackground(focus?shape(0xff393939,0xff161616,0xffededed,14):satin()));trayControls.add(edit);panel.addView(edit,new LinearLayout.LayoutParams(-1,dp(48)));
   FrameLayout.LayoutParams p=new FrameLayout.LayoutParams(Math.min(dp(216),Math.max(dp(152),outer.getWidth()*2/3)),FrameLayout.LayoutParams.WRAP_CONTENT,Gravity.CENTER_VERTICAL|(left?Gravity.LEFT:Gravity.RIGHT));
   if(left)p.leftMargin=dp(8);else p.rightMargin=dp(8);
   tray.addView(panel,p);outer.addView(tray,new FrameLayout.LayoutParams(-1,-1));tray.setTag(panel);
   if(leftHandle!=null)leftHandle.setVisibility(View.GONE);if(rightHandle!=null)rightHandle.setVisibility(View.GONE);
   panel.setPivotX(left?0:dp(216));panel.setTranslationX(left?-dp(175):dp(175));panel.setScaleX(.78f);panel.setAlpha(.25f);
   panel.animate().translationX(0).scaleX(1f).alpha(1f).setDuration(230).setInterpolator(new android.view.animation.DecelerateInterpolator(1.7f)).start();
   trayIndex=TrayFocus.first(trayControls.size());focusTraySelection();
 }
 private void closeTray(boolean animate){
   if(tray==null)return;FrameLayout old=tray;tray=null;View restore=previousFocus;trayControls.clear();
   View panel=(View)old.getTag();Runnable done=()->{if(old.getParent() instanceof ViewGroup)((ViewGroup)old.getParent()).removeView(old);if(tray==null){root.setDescendantFocusability(ViewGroup.FOCUS_AFTER_DESCENDANTS);root.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_AUTO);if(leftHandle!=null)leftHandle.setVisibility(View.VISIBLE);if(rightHandle!=null)rightHandle.setVisibility(View.VISIBLE);if(restore!=null&&restore.isAttachedToWindow())restore.requestFocus();}};
   if(animate&&panel!=null)panel.animate().alpha(0f).scaleX(.88f).setDuration(150).withEndAction(done).start();else done.run();
 }
 private void focusTraySelection(){
   if(trayIndex<0||trayIndex>=trayControls.size())return;
   View selection=trayControls.get(trayIndex);selection.requestFocus();
 }
 @Override public boolean dispatchKeyEvent(KeyEvent event){
   int code=event.getKeyCode();boolean down=event.getAction()==KeyEvent.ACTION_DOWN;
   if(tray!=null){
     if(down){
       if(code==KeyEvent.KEYCODE_ESCAPE||code==KeyEvent.KEYCODE_BUTTON_B){closeTray(true);return true;}
       if(code==KeyEvent.KEYCODE_BUTTON_L1||code==KeyEvent.KEYCODE_BUTTON_R1){if(event.getRepeatCount()==0)openTray(code==KeyEvent.KEYCODE_BUTTON_L1?"left":"right");return true;}
       if(code==KeyEvent.KEYCODE_DPAD_UP||code==KeyEvent.KEYCODE_DPAD_DOWN||code==KeyEvent.KEYCODE_TAB){
         int delta=code==KeyEvent.KEYCODE_DPAD_UP||(code==KeyEvent.KEYCODE_TAB&&event.isShiftPressed())?-1:1;
         trayIndex=TrayFocus.move(trayIndex,trayControls.size(),delta);focusTraySelection();return true;
       }
       if(code==KeyEvent.KEYCODE_ENTER||code==KeyEvent.KEYCODE_DPAD_CENTER||code==KeyEvent.KEYCODE_BUTTON_A){
         if(event.getRepeatCount()==0&&trayIndex>=0&&trayIndex<trayControls.size())trayControls.get(trayIndex).performClick();return true;
       }
     }
     // Modal shortcut tray never passes controller/keyboard navigation to hidden home tiles.
     if(code==KeyEvent.KEYCODE_DPAD_LEFT||code==KeyEvent.KEYCODE_DPAD_RIGHT||code==KeyEvent.KEYCODE_DPAD_UP||code==KeyEvent.KEYCODE_DPAD_DOWN||code==KeyEvent.KEYCODE_DPAD_CENTER||code==KeyEvent.KEYCODE_TAB||code==KeyEvent.KEYCODE_ENTER||code==KeyEvent.KEYCODE_BUTTON_A||code==KeyEvent.KEYCODE_BUTTON_B||code==KeyEvent.KEYCODE_BUTTON_L1||code==KeyEvent.KEYCODE_BUTTON_R1||code==KeyEvent.KEYCODE_ESCAPE)return true;
     return super.dispatchKeyEvent(event);
   }
   if(!down||event.getRepeatCount()!=0)return super.dispatchKeyEvent(event);
   if(code==KeyEvent.KEYCODE_ESCAPE||code==KeyEvent.KEYCODE_BUTTON_B){if(searching){home(false,0);return true;}}
   if(!searching&&!arranging){
     if(code==KeyEvent.KEYCODE_BUTTON_L1){openTray("left");return true;}
     if(code==KeyEvent.KEYCODE_BUTTON_R1){openTray("right");return true;}
     if(pager!=null&&(code==KeyEvent.KEYCODE_PAGE_UP||code==KeyEvent.KEYCODE_PAGE_DOWN)){pager.page(page+(code==KeyEvent.KEYCODE_PAGE_UP?-1:1),true);return true;}
     if(code==KeyEvent.KEYCODE_BUTTON_A){View focus=getCurrentFocus();if(focus!=null&&focus.isClickable()){focus.performClick();return true;}}
   }
   return super.dispatchKeyEvent(event);
 }
 private void offerDefaultHome(){
   Intent entry=getIntent();
   if(entry==null||!entry.hasCategory(Intent.CATEGORY_LAUNCHER)||HomeRole.held(this)||getPreferences(0).getBoolean("homeOfferSeenV2",false))return;
   getPreferences(0).edit().putBoolean("homeOfferSeenV2",true).apply();
   new AlertDialog.Builder(this).setTitle("Make Ronin your Home").setMessage("Choose Ronin Home as Android’s default launcher. You can switch back anytime in Ronin Settings.")
    .setNegativeButton("Not now",null).setPositiveButton("Set as Home",(d,w)->HomeRole.request(this)).show();
 }
 @Override public boolean dispatchTouchEvent(MotionEvent e){
   if(arranging||tray!=null)return super.dispatchTouchEvent(e);
   int a=e.getActionMasked();
   if(a==MotionEvent.ACTION_DOWN){sx=e.getX();sy=e.getY();gestureConsumed=false;returning=false;}
   float dx=e.getX()-sx,dy=e.getY()-sy;
   if(searching){
     if(a==MotionEvent.ACTION_MOVE&&!gestureConsumed&&dy>dp(14)&&dy>Math.abs(dx)*1.4f&&(resultScroll==null||!resultScroll.canScrollVertically(-1))){
       MotionEvent cancel=MotionEvent.obtain(e);cancel.setAction(MotionEvent.ACTION_CANCEL);super.dispatchTouchEvent(cancel);cancel.recycle();gestureConsumed=true;returning=true;
     }
     if(returning){
       if(a==MotionEvent.ACTION_MOVE){root.setTranslationY(Math.max(0,dy*.8f));return true;}
       if(a==MotionEvent.ACTION_UP||a==MotionEvent.ACTION_CANCEL){returning=false;if(a==MotionEvent.ACTION_UP&&dy>dp(65)){home(false,0);}else root.animate().translationY(0).setDuration(180).start();return true;}
       return true;
     }
     return super.dispatchTouchEvent(e);
   }
   if(a==MotionEvent.ACTION_UP&&!gestureConsumed&&dy < -dp(65)&&Math.abs(dy)>1.4*Math.abs(dx)){
     MotionEvent cancel=MotionEvent.obtain(e);cancel.setAction(MotionEvent.ACTION_CANCEL);super.dispatchTouchEvent(cancel);cancel.recycle();gestureConsumed=true;search();return true;
   }
   return super.dispatchTouchEvent(e);
 }
 @Override public void onBackPressed(){if(tray!=null){closeTray(true);return;}if(arranging){arranging=false;home(false,0);}else if(searching){home(false,0);}else if(page!=0){if(pager!=null)pager.page(0,true);else{page=0;home(false,0);}}else super.onBackPressed();}
}
