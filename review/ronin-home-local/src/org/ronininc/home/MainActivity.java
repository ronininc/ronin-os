package org.ronininc.home;
import android.app.Activity;
import android.animation.ObjectAnimator;
import android.animation.ValueAnimator;
import android.view.accessibility.AccessibilityNodeInfo;
import android.appwidget.*;
import android.app.AlertDialog;
import android.app.WallpaperManager;
import android.content.*;
import android.content.pm.ActivityInfo;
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
 private static final int WIDGET_BIND=701,WIDGET_CONFIG=702;
 private int page=0, rows=4, nameHeight, drawn; private boolean side;
 private static final class LocalDrag {final String app; LocalDrag(String a){app=a;}}
 private boolean editingHome=false;
 private View editDone,homeFind;
 private final ArrayList<EditVisual> editTiles=new ArrayList<>();
 private final ArrayDeque<Runnable> pendingPageFills=new ArrayDeque<>();
 private static final class EditVisual {
   final View tile,icon,remove;final int page;ObjectAnimator jiggle;
   EditVisual(View t,View i,View r,int p){tile=t;icon=i;remove=r;page=p;}
   void stop(){if(jiggle!=null){jiggle.cancel();jiggle=null;}icon.setRotation(0f);}
 }
 private void moveApp(String app,String anchor,boolean after){
   if(HomeEditPolicy.moveRelative(order,app,anchor,after)){saveOrder();refresh();home(false,0);}
 }
 private void moveEnd(String app){if(HomeEditPolicy.moveEnd(order,app)){saveOrder();refresh();home(false,0);}}
 private boolean searching=false;
 private float sx,sy; private boolean gestureConsumed,openingSearch;
 private EditText searchField; private ScrollView resultScroll; private boolean returning;
 private android.graphics.Bitmap homeWallpaper;
 private int dp(float n){return Math.round(n*getResources().getDisplayMetrics().density);}
 /** The height n lines of text need at the text size set in Android. */
 private int lines(float sp,int n){TextPaint p=new TextPaint();p.setTextSize(android.util.TypedValue.applyDimension(android.util.TypedValue.COMPLEX_UNIT_SP,sp,getResources().getDisplayMetrics()));android.graphics.Paint.FontMetricsInt f=p.getFontMetricsInt();return n*(f.descent-f.ascent);}
 /** What lies over the wallpaper so that white names stay readable: nothing over a dark one, more the paler it is. */
 private int ground(){int veil=getSharedPreferences("appearance",0).getBoolean("veil",true)?Veil.last(this):0;return searching&&veil>>>24<0x38?0x38000000:veil;}
 private void look(){Veil.look(this,homeWallpaper,()->{if(root!=null)root.setBackgroundColor(ground());});}
 private final WallpaperManager.OnColorsChangedListener wallpaperChanged=(colors,which)->{if(homeWallpaper==null)look();};
 /** A phone stays upright unless the owner chose otherwise in Settings. A tablet always turns. */
 private void turn(){
   boolean may=getResources().getConfiguration().smallestScreenWidthDp>=600||getSharedPreferences("appearance",0).getBoolean("turn",false);
   int want=may?ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED:ActivityInfo.SCREEN_ORIENTATION_NOSENSOR;if(getRequestedOrientation()!=want)setRequestedOrientation(want);
 }
 private String id(ResolveInfo a){return a.activityInfo.packageName+"/"+a.activityInfo.name;}
 private String label(ResolveInfo a){return AppLooks.label(this,a);}
 @Override public void onCreate(Bundle b){super.onCreate(b);turn();widgetManager=AppWidgetManager.getInstance(this);widgetHost=new AppWidgetHost(this,1901);if(b!=null){pendingWidget=b.getInt("pendingWidget",-1);page=b.getInt("page",0);}getWindow().setFlags(WindowManager.LayoutParams.FLAG_SHOW_WALLPAPER,WindowManager.LayoutParams.FLAG_SHOW_WALLPAPER); getWindow().setStatusBarColor(Color.TRANSPARENT);getWindow().setNavigationBarColor(Color.TRANSPARENT);getWindow().setNavigationBarContrastEnforced(false);
   // Android 15 draws every app behind the bars. Ask for the same on 12 to 14, so the photo reaches every edge there too.
   getWindow().setDecorFitsSystemWindows(false);refresh();home(false,0);
   if(b!=null&&b.getBoolean("searching")){search();searchField.setText(b.getString("query",""));searchField.setSelection(searchField.length());}
   IntentFilter changes=new IntentFilter();for(String s:new String[]{Intent.ACTION_PACKAGE_ADDED,Intent.ACTION_PACKAGE_REMOVED,Intent.ACTION_PACKAGE_CHANGED,Intent.ACTION_PACKAGE_REPLACED})changes.addAction(s);
   changes.addDataScheme("package");registerReceiver(packages,changes);
   WallpaperManager.getInstance(this).addOnColorsChangedListener(wallpaperChanged,ui);
 }
 private boolean stale,resumed,dragging;private String shown="";private long wallpaperStamp=-1;private AlertDialog appMenu;
 /** Apps installed, removed or updated. Bursts are joined, and a rearrange in progress is never pulled from under the finger. */
 private final android.os.Handler ui=new android.os.Handler(android.os.Looper.getMainLooper());
 private final Runnable appsChanged=()->{stale=true;if(resumed&&!dragging)sync();};
 private final BroadcastReceiver packages=new BroadcastReceiver(){@Override public void onReceive(Context c,Intent i){ui.removeCallbacks(appsChanged);ui.postDelayed(appsChanged,250);}};
 private String state(){
   StringBuilder b=new StringBuilder();for(ResolveInfo a:apps)b.append(AppLooks.version(a)).append(label(a)).append('\n');
   b.append(getWindowManager().getCurrentWindowMetrics().getBounds()).append(WallpaperStore.stamp(this)).append(new TreeSet<>(hiddenHome()));
   for(String name:new String[]{"appearance","shortcut_slots","mission_widget"})b.append(new TreeMap<String,Object>(getSharedPreferences(name,0).getAll()));
   AppWidgetProviderInfo widget=activeWidget()<0?null:widgetManager.getAppWidgetInfo(activeWidget());
   return b.append(widget==null?"no widget":widget.provider.flattenToString()).append(Favorites.get(this,apps)).toString();
 }
 /** Redraw only when something Home shows has changed, and stay on the page the owner was on. */
 private void sync(){
   refresh();stale=false;if(state().equals(shown))return;
   if(searching)filter();else home(false,0);
 }
 @Override public void onResume(){super.onResume();resumed=true;turn();if(root!=null)sync();refreshEditMotion();look();}
 @Override protected void onPause(){resumed=false;stopEditMotion();super.onPause();}
 @Override protected void onDestroy(){stopEditMotion();ui.removeCallbacksAndMessages(null);unregisterReceiver(packages);WallpaperManager.getInstance(this).removeOnColorsChangedListener(wallpaperChanged);if(appMenu!=null)appMenu.dismiss();super.onDestroy();}
 /** The Home button: always the first page. */
 @Override protected void onNewIntent(Intent i){
   super.onNewIntent(i);setIntent(i);if(appMenu!=null)appMenu.dismiss();closeTray(false);if(editingHome)setEditing(false);
   if(searching||pager==null){page=0;home(false,0);}else pager.page(0,hasWindowFocus());
 }
 private void refresh(){
   apps.clear(); Intent q=new Intent(Intent.ACTION_MAIN);q.addCategory(Intent.CATEGORY_LAUNCHER);
   for(ResolveInfo a:getPackageManager().queryIntentActivities(q,0))
     if(!a.activityInfo.packageName.equals(getPackageName())||a.activityInfo.name.equals(SettingsActivity.class.getName()))apps.add(a);
   apps.sort(Comparator.comparing(this::label,String.CASE_INSENSITIVE_ORDER).thenComparing(this::id));
   HashMap<String,ResolveInfo> here=new HashMap<>();for(ResolveInfo a:apps)here.putIfAbsent(id(a),a);
   LinkedHashSet<String> sorted=new LinkedHashSet<>();
   for(String v:getSharedPreferences("MainActivity",0).getString("order","").split("\\n"))if(here.containsKey(v))sorted.add(v);
   String settingsId=getPackageName()+"/"+SettingsActivity.class.getName();
   order.clear();if(here.containsKey(settingsId)&&!sorted.contains(settingsId))order.add(settingsId);
   for(ResolveInfo a:apps)sorted.add(id(a));
   if(!order.isEmpty())sorted.remove(settingsId);order.addAll(sorted);
   apps.clear();for(String v:order)apps.add(here.get(v));
   AppLooks.keep(apps);
 }
 private void saveOrder(){getSharedPreferences("MainActivity",0).edit().putString("order",String.join("\n",order)).apply();}
 private Set<String> hiddenHome(){return new HashSet<>(getSharedPreferences("MainActivity",0).getStringSet("hiddenHome",Collections.emptySet()));}
 private boolean canHide(ResolveInfo a){return HomeEditPolicy.canHide(getPackageName(),id(a));}
 private void setHidden(ResolveInfo a,boolean hidden){
   if(hidden&&!canHide(a))return;
   Set<String> next=hiddenHome();if(hidden)next.add(id(a));else next.remove(id(a));
   getSharedPreferences("MainActivity",0).edit().putStringSet("hiddenHome",next).apply();
   if(searching){shown=state();filter();}else home(false,0);
 }
 private void stopEditMotion(){for(EditVisual e:editTiles)e.stop();}
 private void refreshEditMotion(){
   boolean animate=editingHome&&resumed&&MotionFX.enabled(this);
   for(EditVisual e:editTiles){
     e.remove.setVisibility(editingHome&&e.remove.getTag()==Boolean.TRUE?View.VISIBLE:View.GONE);
     if(animate&&e.page==page){if(e.jiggle==null){
       e.jiggle=ObjectAnimator.ofFloat(e.icon,View.ROTATION,-1.7f,1.7f,-1.7f);
       e.jiggle.setDuration(240);e.jiggle.setRepeatCount(ValueAnimator.INFINITE);
       e.jiggle.setInterpolator(new android.view.animation.LinearInterpolator());e.jiggle.start();
     }}else e.stop();
   }
   if(editDone!=null)editDone.setVisibility(editingHome?View.VISIBLE:View.GONE);
   if(homeFind!=null)homeFind.setVisibility(editingHome?View.GONE:View.VISIBLE);
 }
 private void setEditing(boolean enabled){
   if(searching||editingHome==enabled)return;
   editingHome=enabled;
   if(enabled){while(!pendingPageFills.isEmpty())pendingPageFills.removeFirst().run();}
   refreshEditMotion();
   if(editDone!=null&&enabled)editDone.announceForAccessibility("Editing Home. Hold and drag an icon, or tap its corner remove button. Tap Done to finish.");
 }
 private void beginIconDrag(View source,ResolveInfo a){
   if(searching)return;
   Haptics.tap(source,false);setEditing(true);dragTargets(a);
   boolean started=source.startDragAndDrop(ClipData.newPlainText("Ronin local rearrange",""),new View.DragShadowBuilder(source),new LocalDrag(id(a)),0);
   if(!started)endDrag(); // edit stays available; tap an icon for accessible move controls
 }
 private ArrayList<String> visibleIds(){ArrayList<String> ids=new ArrayList<>();for(ResolveInfo item:homeApps)ids.add(id(item));return ids;}
 private void moveAdjacent(ResolveInfo a,int by){
   String anchor=HomeEditPolicy.adjacent(visibleIds(),id(a),by);
   if(anchor!=null)moveApp(id(a),anchor,by>0);
 }
 private void editRemoval(ResolveInfo a){
   if(appMenu!=null)appMenu.dismiss();ArrayList<String> choices=new ArrayList<>();ArrayList<Runnable> actions=new ArrayList<>();
   if(canHide(a)){choices.add("Remove from Home (keep installed)");actions.add(()->setHidden(a,true));}
   if(AppActions.canDelete(this,a)){choices.add("Uninstall app (Android confirmation)");actions.add(()->AppActions.delete(this,a));}
   choices.add("App info");actions.add(()->AppActions.info(this,a));
   appMenu=new AlertDialog.Builder(this).setTitle(label(a)).setItems(choices.toArray(new String[0]),(d,i)->actions.get(i).run()).setNegativeButton("Cancel",null).show();
 }
 private void editIconMenu(ResolveInfo a){
   if(appMenu!=null)appMenu.dismiss();ArrayList<String> choices=new ArrayList<>();ArrayList<Runnable> actions=new ArrayList<>();
   if(HomeEditPolicy.adjacent(visibleIds(),id(a),-1)!=null){choices.add("Move earlier");actions.add(()->moveAdjacent(a,-1));}
   if(HomeEditPolicy.adjacent(visibleIds(),id(a),1)!=null){choices.add("Move later");actions.add(()->moveAdjacent(a,1));}
   if(canHide(a)){choices.add("Remove or uninstall…");actions.add(()->editRemoval(a));}
   choices.add("App info");actions.add(()->AppActions.info(this,a));
   appMenu=new AlertDialog.Builder(this).setTitle(label(a)).setItems(choices.toArray(new String[0]),(d,i)->actions.get(i).run()).setNegativeButton("Cancel",null).show();
 }
 private GradientDrawable shape(int a,int b,int stroke,int radius){
   GradientDrawable g=new GradientDrawable(GradientDrawable.Orientation.TL_BR,new int[]{a,b});g.setCornerRadius(dp(radius));g.setStroke(dp(1),stroke);return g;
 }
 private Drawable satin(){return MotionFX.glassButton(this,16);}
 private TextView text(String s,float size,int color){TextView t=new TextView(this);t.setText(s);t.setTextSize(size);t.setTextColor(color);t.setGravity(Gravity.CENTER);return t;}
 private TextView fit(String s,float size,float least,int color){TextView t=new FitText(this,s,size,least);t.setTextColor(color);t.setGravity(Gravity.CENTER);return t;}
 private TextView button(String s,Runnable r){TextView t=text(s,15,SILVER);t.setTypeface(Typeface.create("sans-serif-medium",0));t.setPadding(dp(14),0,dp(14),0);t.setMinHeight(dp(48));t.setBackground(satin());t.setElevation(dp(2));MotionFX.press(t,false);t.setOnClickListener(v->{Haptics.tap(v,false);r.run();});return t;}
 private LinearLayout vertical(){LinearLayout l=new LinearLayout(this);l.setOrientation(1);return l;}
 private LinearLayout horizontal(){LinearLayout l=new LinearLayout(this);l.setGravity(Gravity.CENTER_VERTICAL);return l;}
 private View shade;
 private void base(boolean dark){
   root=vertical();root.setPadding(dp(17),dp(20),dp(17),dp(14));root.setBackgroundColor(dark?0xff080808:0x00000000);
   root.setOnApplyWindowInsetsListener((v,in)->{android.graphics.Insets i=in.getInsets(WindowInsets.Type.systemBars()|WindowInsets.Type.displayCutout()|(searching?WindowInsets.Type.ime():0));v.setPadding(dp(17)+i.left,dp(12)+i.top,dp(17)+i.right,dp(12)+i.bottom);atEdges(edges(in));if(shade!=null)shade.setLayoutParams(new FrameLayout.LayoutParams(-1,2*in.getInsetsIgnoringVisibility(WindowInsets.Type.statusBars()).top+dp(40),Gravity.TOP));return in;});
   long photoStamp=WallpaperStore.stamp(this);if(photoStamp!=wallpaperStamp){wallpaperStamp=photoStamp;homeWallpaper=WallpaperStore.read(this);}
   stopEditMotion();editTiles.clear();pendingPageFills.clear();editDone=null;homeFind=null;
   dragging=false;dragUi.clear();ui.removeCallbacks(flip);
   outer=new FrameLayout(this);
   if(!dark&&homeWallpaper!=null){
     ImageView photo=new ImageView(this);photo.setImageBitmap(homeWallpaper);photo.setScaleType(ImageView.ScaleType.CENTER_CROP);
     photo.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);outer.addView(photo,new FrameLayout.LayoutParams(-1,-1));
   }
   // Android's clock is white here. On a pale wallpaper it needs a darker ground than the names do.
   shade=null;if(!dark){shade=new View(this);shade.setBackground(new GradientDrawable(GradientDrawable.Orientation.TOP_BOTTOM,new int[]{0x99000000,0x66000000,0x00000000}));shade.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);outer.addView(shade,new FrameLayout.LayoutParams(-1,dp(88),Gravity.TOP));}
   outer.addView(root,new FrameLayout.LayoutParams(-1,-1));tray=null;leftHandle=null;rightHandle=null;previousFocus=null;trayControls.clear();setContentView(outer);root.requestApplyInsets();
 }
 private void home(boolean move,int direction){
   nameHeight=Math.max(dp(30),lines(12,2)+dp(2));
   if(searchField!=null){InputMethodManager im=getSystemService(InputMethodManager.class);if(im!=null)im.hideSoftInputFromWindow(searchField.getWindowToken(),0);}
   boolean wasSearching=searching;searching=false;searchField=null;resultScroll=null;returning=false;openingSearch=false;
   android.content.SharedPreferences prefs=getSharedPreferences("appearance",0);
   iconSize=Math.max(42,Math.min(64,prefs.getInt("iconSize",56)));labels=prefs.getBoolean("labels",true);
   android.view.WindowMetrics wm=getWindowManager().getCurrentWindowMetrics();
   android.graphics.Insets wi=wm.getWindowInsets().getInsetsIgnoringVisibility(WindowInsets.Type.systemBars()|WindowInsets.Type.displayCutout());
   float den=getResources().getDisplayMetrics().density;int w=Math.round((wm.getBounds().width()-wi.left-wi.right)/den),h=Math.round((wm.getBounds().height()-wi.top-wi.bottom)/den);
   side=GridFit.side(w,h);cols=GridFit.columns(prefs.getInt("columns",4),w-34-(side?85:0));
   rows=GridFit.rows(h,side?93:161,65+Math.round(nameHeight/den));int per=rows*cols;
   homeApps.clear();homeApps.addAll(apps);
   Set<String> hiddenIcons=hiddenHome();homeApps.removeIf(a->hiddenIcons.contains(id(a))&&canHide(a));
   if(getSharedPreferences("shortcut_slots",0).getBoolean("hidePinned",false)){
     java.util.Set<String> hidden=new java.util.HashSet<>(ShortcutSlots.get(this,"left",apps));hidden.addAll(ShortcutSlots.get(this,"right",apps));
     homeApps.removeIf(a->hidden.contains(id(a))&&!a.activityInfo.name.equals(SettingsActivity.class.getName()));
   }
   int pages=Math.max(1,(homeApps.size()+per-1)/per);
   page=Math.max(0,Math.min(pages+1,page));base(false);
   root.setBackgroundColor(ground());
   // On its side: the pages on the left, the dock standing on the right.
   LinearLayout place=root;if(side){root.setOrientation(LinearLayout.HORIZONTAL);place=vertical();place.setPadding(0,0,dp(17),0);root.addView(place,new LinearLayout.LayoutParams(0,-1,1));}
   ArrayList<View> deck=new ArrayList<>();
   deck.add(favoritesPage());
   for(int pg=0;pg<=pages;pg++){
     // As far in as the side handles reach, so no name ends under one.
     LinearLayout screen=vertical();screen.setPadding(dp(11),dp(16),dp(11),dp(6));
     if(pg==pages){
       FrameLayout blank=new FrameLayout(this);TextView hint=text("Tap to customize",14,SILVER);hint.setShadowLayer(dp(4),0,1,Color.BLACK);
       FrameLayout.LayoutParams hp=new FrameLayout.LayoutParams(-2,dp(48),Gravity.CENTER);blank.addView(hint,hp);
       blank.setOnLongClickListener(v->{settings();return true;});hint.setOnLongClickListener(v->{settings();return true;});blank.setOnClickListener(v->settings());hint.setOnClickListener(v->settings());screen.addView(blank,new LinearLayout.LayoutParams(-1,0,1));
     }else{
       int first=pg*per,pageNumber=pg+1;Runnable fill=()->{for(int r=0;r<rows;r++){
         LinearLayout row=horizontal();screen.addView(row,new LinearLayout.LayoutParams(-1,0,1));
         for(int c=0;c<cols;c++){int n=first+r*cols+c;row.addView(n<homeApps.size()?tile(homeApps.get(n),pageNumber):emptyCell(),new LinearLayout.LayoutParams(0,-1,1));}
       }};
       if(editingHome||Math.abs(pg+1-page)<=1)fill.run();else pendingPageFills.addLast(fill);
     }
     deck.add(screen);
   }
   pager=new HomePager(this,deck,page,p->{page=p;refreshEditMotion();},this::updateIndicators);place.addView(pager,new LinearLayout.LayoutParams(-1,0,1));
   // The way into search for everybody who does not know the swipe up, and beside it one dot for each page.
   LinearLayout below=horizontal();below.setGravity(Gravity.CENTER);ImageView find=new ImageView(this);find.setImageResource(R.drawable.home_search);find.setScaleType(ImageView.ScaleType.CENTER);find.setContentDescription("Search apps");find.setFocusable(true);find.setClickable(true);MotionFX.press(find,false);find.setOnClickListener(v->{Haptics.tap(v,false);search();});
   FrameLayout editSlot=new FrameLayout(this);homeFind=find;editSlot.addView(find,new FrameLayout.LayoutParams(-1,-1));
   TextView done=button("Done",()->setEditing(false));done.setPadding(dp(4),0,dp(4),0);done.setContentDescription("Done editing Home");editDone=done;editSlot.addView(done,new FrameLayout.LayoutParams(-1,-1));below.addView(editSlot,new LinearLayout.LayoutParams(dp(72),-1));
   indicators=horizontal();below.addView(indicators,new LinearLayout.LayoutParams(-2,-1));place.addView(below,new LinearLayout.LayoutParams(-1,dp(48)));drawIndicators(deck.size(),dp(w-34-(side?85:0)-72));if(wasSearching)MotionFX.enter(pager,-dp(12));refreshEditMotion();
   root.addView(QuickDock.create(this,side),side?new LinearLayout.LayoutParams(dp(68),-1):new LinearLayout.LayoutParams(-1,dp(68)));addHandles();
   shown=state();
   // The page in view and its neighbors are there at once. The rest follow one by one, so many apps never hold up Home.
   int mine=++drawn;ui.post(new Runnable(){public void run(){if(mine!=drawn||pendingPageFills.isEmpty())return;pendingPageFills.removeFirst().run();refreshEditMotion();ui.post(this);}});
 }
  @Override protected void onStart(){super.onStart();if(widgetHost!=null)try{widgetHost.startListening();}catch(RuntimeException ignored){}}
 @Override protected void onStop(){if(widgetHost!=null)try{widgetHost.stopListening();}catch(RuntimeException ignored){}super.onStop();}
 @Override protected void onSaveInstanceState(Bundle b){super.onSaveInstanceState(b);b.putInt("pendingWidget",pendingWidget);b.putInt("page",page);b.putBoolean("searching",searching);if(searchField!=null)b.putString("query",searchField.getText().toString());}
 private int activeWidget(){return getSharedPreferences("mission_widget",0).getInt("id",-1);}
 private void deleteWidget(int id){if(id>=0&&widgetHost!=null)try{widgetHost.deleteAppWidgetId(id);}catch(RuntimeException ignored){}}
 private void chooseWidget(){
   if(widgetHost==null||pendingWidget>=0)return;
   if(appMenu!=null)appMenu.dismiss();appMenu=WidgetList.show(this,widgetManager,this::addWidget);
 }
 /** The first time, Android asks with a button of its own whether Ronin may show widgets. */
 private void addWidget(AppWidgetProviderInfo w){
   if(pendingWidget>=0)return;
   try{
     pendingWidget=widgetHost.allocateAppWidgetId();
     if(widgetManager.bindAppWidgetIdIfAllowed(pendingWidget,w.provider)){placeWidget(false);return;}
     startActivityForResult(new Intent(AppWidgetManager.ACTION_APPWIDGET_BIND).putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID,pendingWidget).putExtra(AppWidgetManager.EXTRA_APPWIDGET_PROVIDER,w.provider),WIDGET_BIND);
   }catch(RuntimeException refused){dropWidget("Android did not add this widget. Try another one.");}
 }
 private void dropWidget(String why){deleteWidget(pendingWidget);pendingWidget=-1;if(why!=null)Toast.makeText(this,why,Toast.LENGTH_LONG).show();}
 private void clearWidget(){
   deleteWidget(activeWidget());getSharedPreferences("mission_widget",0).edit().remove("id").apply();home(false,0);
 }
 private void widgetOptions(){
   if(activeWidget()<0||widgetManager.getAppWidgetInfo(activeWidget())==null){chooseWidget();return;}
   new AlertDialog.Builder(this).setTitle("Home node widget").setItems(new String[]{"Replace widget","Remove widget"},(d,i)->{if(i==0)chooseWidget();else clearWidget();}).setNegativeButton("Cancel",null).show();
 }
 @Override protected void onActivityResult(int request,int result,Intent data){
   super.onActivityResult(request,result,data);
   if(request!=WIDGET_BIND&&request!=WIDGET_CONFIG)return;
   if(pendingWidget<0)return;
   // The returned ID must match the exact allocation this host made.
   int returned=data==null?pendingWidget:data.getIntExtra(AppWidgetManager.EXTRA_APPWIDGET_ID,pendingWidget);
   if(result!=RESULT_OK||returned!=pendingWidget){dropWidget(null);return;}
   placeWidget(request==WIDGET_CONFIG);
 }
 private void placeWidget(boolean ready){
   AppWidgetProviderInfo info=widgetManager.getAppWidgetInfo(pendingWidget);
   if(info==null){dropWidget("Android did not add this widget. Try another one.");return;}
   if(!ready&&WidgetOrder.mustAsk(info.configure!=null,info.widgetFeatures)){
     // From Android 14 on, an app says itself that a page it opens for another app may come to the front.
     Bundle front=android.os.Build.VERSION.SDK_INT<34?null:android.app.ActivityOptions.makeBasic().setPendingIntentBackgroundActivityStartMode(android.app.ActivityOptions.MODE_BACKGROUND_ACTIVITY_START_ALLOWED).toBundle();
     try{widgetHost.startAppWidgetConfigureActivityForResult(this,pendingWidget,0,WIDGET_CONFIG,front);}
     catch(RuntimeException failure){dropWidget("This widget could not open its settings. Try another one.");}
     return;
   }
   int previous=activeWidget();
   getSharedPreferences("mission_widget",0).edit().putInt("id",pendingWidget).apply();
   pendingWidget=-1;if(previous!=activeWidget())deleteWidget(previous);page=0;home(false,0);
 }
 private View missionStatus(){
   LinearLayout panel=vertical();panel.setPadding(dp(14),dp(8),dp(14),dp(8));panel.setBackground(favoriteSurface(false));
   LinearLayout top=horizontal();TextView title=fit("HOME NODE",11,9,MUTED);title.setGravity(Gravity.START|Gravity.CENTER_VERTICAL);title.setLetterSpacing(.12f);top.addView(title,new LinearLayout.LayoutParams(0,dp(32),1));
   TextView edit=text(activeWidget()<0||widgetManager.getAppWidgetInfo(activeWidget())==null?"+ Add widget":"Edit widget",12,SILVER);edit.setMinimumHeight(dp(40));edit.setMaxLines(1);edit.setContentDescription("Choose a widget for your home node");edit.setOnClickListener(v->{Haptics.tap(v,false);widgetOptions();});top.addView(edit,new LinearLayout.LayoutParams(-2,dp(40)));panel.addView(top);
   int id=activeWidget();AppWidgetProviderInfo info=id>=0?widgetManager.getAppWidgetInfo(id):null;
   if(info!=null&&widgetHost!=null){
     try{AppWidgetHostView v=widgetHost.createView(this,id,info);panel.addView(v,new LinearLayout.LayoutParams(-1,0,1));v.addOnLayoutChangeListener((w,l,t,r,b,ol,ot,or,ob)->{if(r-l!=or-ol||b-t!=ob-ot){float den=getResources().getDisplayMetrics().density;int width=Math.max(1,Math.round((r-l)/den)),height=Math.max(1,Math.round((b-t)/den));v.updateAppWidgetSize(null,width,height,width,height);}});return panel;}catch(RuntimeException ignored){}
   }
   LinearLayout disconnected=horizontal();
   MissionGlyph glyph=new MissionGlyph(this);disconnected.addView(glyph,new LinearLayout.LayoutParams(dp(88),-1));
   // Both sentences in one text that gets smaller as a whole, so large text never loses its last line on a small phone.
   String first="No node widget selected";android.text.SpannableString words=new android.text.SpannableString(first+"\nTap to choose one for your home node");
   words.setSpan(new android.text.style.RelativeSizeSpan(.8f),first.length(),words.length(),0);words.setSpan(new android.text.style.ForegroundColorSpan(MUTED),first.length(),words.length(),0);
   TextView empty=text("",15,SILVER);int full=Math.round(empty.getTextSize());empty.setText(words);empty.setGravity(Gravity.START|Gravity.CENTER_VERTICAL);
   empty.setAutoSizeTextTypeUniformWithConfiguration(Math.min(dp(10),full-1),full,1,android.util.TypedValue.COMPLEX_UNIT_PX);
   disconnected.addView(empty,new LinearLayout.LayoutParams(0,-1,1));disconnected.setOnClickListener(v->{Haptics.tap(v,false);widgetOptions();});panel.addView(disconnected,new LinearLayout.LayoutParams(-1,0,1));
   return panel;
 }
 private View favoritesPage(){
   LinearLayout screen=vertical();screen.setPadding(dp(10),dp(12),dp(10),dp(8));
   LinearLayout header=horizontal();
   TextView title=fit("Mission Command",25,14,SILVER);title.setTypeface(Typeface.create("sans-serif-light",0));title.setGravity(Gravity.START|Gravity.CENTER_VERTICAL);title.setShadowLayer(dp(3),0,1,Color.BLACK);
   header.addView(title,new LinearLayout.LayoutParams(0,dp(48),1));
   TextView edit=button("Edit",()->editFavorites());edit.setContentDescription("Edit favorites");
   edit.setMinWidth(dp(74));edit.setMaxLines(1);header.addView(edit,new LinearLayout.LayoutParams(-2,dp(44)));screen.addView(header);
   LinearLayout place=screen;
   if(side){LinearLayout both=horizontal();screen.addView(both,new LinearLayout.LayoutParams(-1,0,1));LinearLayout.LayoutParams sp=new LinearLayout.LayoutParams(0,-1,1);sp.setMargins(dp(5),dp(6),dp(5),dp(6));both.addView(missionStatus(),sp);place=vertical();both.addView(place,new LinearLayout.LayoutParams(0,-1,1.5f));}
   else{LinearLayout.LayoutParams sp=new LinearLayout.LayoutParams(-1,0,1.8f);sp.setMargins(dp(5),dp(5),dp(5),dp(5));screen.addView(missionStatus(),sp);}
   java.util.List<String> chosen=Favorites.get(this,apps);
   int across=side?3:2;
   for(int r=0;r<6/across;r++){
     LinearLayout row=horizontal();place.addView(row,new LinearLayout.LayoutParams(-1,0,1));
     for(int c=0;c<across;c++){
       int n=r*across+c;ResolveInfo a=n<chosen.size()?ShortcutSlots.resolve(chosen.get(n),apps):null;
       LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(0,-1,1);lp.setMargins(dp(5),dp(6),dp(5),dp(6));
       row.addView(favoriteTile(a),lp);
     }
   }
   return screen;
 }
 private View favoriteTile(ResolveInfo a){
   LinearLayout card=new FavoriteCard(this);
   card.setBackground(favoriteSurface(false));card.setElevation(dp(3));card.setFocusable(true);card.setClickable(true);MotionFX.press(card,false);
   card.setOnFocusChangeListener((v,f)->v.setBackground(favoriteSurface(f)));
   FrameLayout iconFrame=new FrameLayout(this);
   if(a!=null){
     ImageView icon=new ImageView(this);AppLooks.icon(icon,a);icon.setScaleType(ImageView.ScaleType.CENTER_INSIDE);
     iconFrame.addView(icon,new FrameLayout.LayoutParams(dp(76),-1,Gravity.CENTER));
   }else{
     TextView plus=text("+",32,MUTED);plus.setTypeface(Typeface.create("sans-serif-light",0));iconFrame.addView(plus,new FrameLayout.LayoutParams(-1,-1));
   }
   card.addView(iconFrame,new LinearLayout.LayoutParams(-1,0,1));
   TextView name=fit(a==null?"Add app":label(a),14,11,SILVER);name.setTypeface(Typeface.create("sans-serif-medium",0));
   card.addView(name,new LinearLayout.LayoutParams(-1,Math.max(dp(27),lines(14,1)+dp(6))));
   card.setContentDescription(a==null?"Add favorite app":"Favorite: "+label(a));
   card.setOnClickListener(v->{Haptics.tap(v,false);if(a==null)editFavorites();else launch(a);});
   card.setOnLongClickListener(v->{Haptics.tap(v,false);if(a==null)editFavorites();else appMenu(a,"Change favorites",this::editFavorites);return true;});
   return card;
 }
 private Drawable favoriteSurface(boolean focused){
   return new RippleDrawable(android.content.res.ColorStateList.valueOf(0x48ffffff),focused?shape(0xdd3e3e3e,0xf0181818,0xffe9e9e9,23):MotionFX.glass(this,23,false),null);
 }
 private void editFavorites(){closeTray(false);Favorites.edit(this,apps,()->{page=0;refresh();home(false,0);});}
 private void drawIndicators(int count,int room){
   if(indicators==null)return;indicators.removeAllViews();int each=GridFit.dot(dp(24),room,count);
   for(int i=0;i<count;i++){final int j=i;FrameLayout hit=new FrameLayout(this);View marker=new View(this);GradientDrawable dot=new GradientDrawable();dot.setColor(0xfff5f5f5);dot.setCornerRadius(dp(5));marker.setBackground(dot);
     hit.addView(marker,new FrameLayout.LayoutParams(dp(7),dp(6),Gravity.CENTER));hit.setTag(marker);hit.setContentDescription(i==0?"Favorites home page":i==count-1?"Customize page":"App page "+i);hit.setOnClickListener(v->{Haptics.tap(v,false);if(pager!=null)pager.page(j,true);});indicators.addView(hit,new LinearLayout.LayoutParams(each,-1));}
   updateIndicators(page);
 }
 private void updateIndicators(float position){
   if(indicators==null)return;
   for(int i=0;i<indicators.getChildCount();i++){View marker=(View)indicators.getChildAt(i).getTag();if(marker!=null){float delta=i-position;marker.setScaleX(Math.min(MotionPolicy.indicator(delta),.85f*indicators.getChildAt(i).getLayoutParams().width/dp(7)));marker.setAlpha(MotionPolicy.indicatorAlpha(delta));}}
 }
 private View tile(ResolveInfo a){return tile(a,-1);}
 private View tile(ResolveInfo a,int pageNumber){
   FitTile tile=new FitTile(this);tile.setOrientation(LinearLayout.VERTICAL);tile.setGravity(Gravity.CENTER);tile.setPadding(dp(3),dp(4),dp(3),dp(4));tile.setContentDescription(label(a));tile.setFocusable(true);tile.setClickable(true);MotionFX.press(tile,false);tile.setOnFocusChangeListener((v,focus)->v.setBackground(focus?shape(0x33333333,0x22222222,0x99eeeeee,14):null));
   FrameLayout frame=new FrameLayout(this);frame.setElevation(dp(4));ImageView icon=new ImageView(this);AppLooks.icon(icon,a);icon.setScaleType(ImageView.ScaleType.FIT_CENTER);FrameLayout.LayoutParams ip=new FrameLayout.LayoutParams(dp(iconSize),dp(iconSize),Gravity.CENTER);frame.addView(icon,ip);tile.addView(frame,new LinearLayout.LayoutParams(dp(iconSize+4),dp(iconSize+4)));
   TextView name=text(label(a),12,SILVER);name.setVisibility(labels||searching?View.VISIBLE:View.GONE);name.setMaxLines(2);name.setIncludeFontPadding(false);name.setEllipsize(android.text.TextUtils.TruncateAt.END);name.setShadowLayer(dp(3),0,1,Color.BLACK);tile.addView(name,new LinearLayout.LayoutParams(-1,nameHeight));tile.bind(frame,icon,name,dp(iconSize));
   tile.setOnClickListener(v->{Haptics.tap(v,false);if(editingHome&&!searching)editIconMenu(a);else launch(a);});
   if(searching){tile.setOnLongClickListener(v->{Haptics.tap(v,false);appMenu(a,null,null);return true;});return tile;}
   FrameLayout cell=new FrameLayout(this);cell.setClipChildren(true);cell.addView(tile,new FrameLayout.LayoutParams(-1,-1));
   // The badge is an independent 48dp target. Its small visual X stays at the top-left corner; holding the badge can also drag.
   FrameLayout remove=new FrameLayout(this);remove.setClickable(true);remove.setFocusable(true);remove.setTag(canHide(a));remove.setContentDescription("Remove "+label(a)+" from Home"+(AppActions.canDelete(this,a)?" or uninstall":""));
   TextView x=text("×",19,0xff151515);x.setTypeface(Typeface.DEFAULT_BOLD);x.setBackground(shape(0xfff8f8f8,0xffc7c7c7,0xffffffff,16));
   FrameLayout.LayoutParams xp=new FrameLayout.LayoutParams(dp(24),dp(24),Gravity.TOP|Gravity.LEFT);xp.leftMargin=dp(5);xp.topMargin=dp(4);remove.addView(x,xp);remove.setElevation(dp(8));
   remove.setOnClickListener(v->{Haptics.tap(v,false);editRemoval(a);});
   remove.setOnLongClickListener(v->{beginIconDrag(cell,a);return true;});
   cell.addView(remove,new FrameLayout.LayoutParams(dp(48),dp(48),Gravity.TOP|Gravity.LEFT));
   remove.setVisibility(editingHome&&canHide(a)?View.VISIBLE:View.GONE);
   editTiles.add(new EditVisual(tile,icon,remove,pageNumber));
   tile.setOnLongClickListener(v->{beginIconDrag(cell,a);return true;});
   tile.setAccessibilityDelegate(new View.AccessibilityDelegate(){
     @Override public void onInitializeAccessibilityNodeInfo(View host,AccessibilityNodeInfo info){super.onInitializeAccessibilityNodeInfo(host,info);if(editingHome){info.setStateDescription("Editing Home");info.addAction(new AccessibilityNodeInfo.AccessibilityAction(0x01020001,"Move earlier"));info.addAction(new AccessibilityNodeInfo.AccessibilityAction(0x01020002,"Move later"));}}
     @Override public boolean performAccessibilityAction(View host,int action,Bundle args){if(editingHome&&action==0x01020001){moveAdjacent(a,-1);return true;}if(editingHome&&action==0x01020002){moveAdjacent(a,1);return true;}return super.performAccessibilityAction(host,action,args);}
   });
   cell.setOnDragListener((v,e)->{if(!(e.getLocalState() instanceof LocalDrag))return false;
     switch(e.getAction()){
       case DragEvent.ACTION_DRAG_STARTED:return editingHome;
       case DragEvent.ACTION_DRAG_ENTERED:v.setAlpha(.78f);return true;
       case DragEvent.ACTION_DRAG_EXITED:case DragEvent.ACTION_DRAG_ENDED:v.setAlpha(1f);if(e.getAction()==DragEvent.ACTION_DRAG_ENDED)ui.post(this::endDrag);return true;
       case DragEvent.ACTION_DROP:LocalDrag drag=(LocalDrag)e.getLocalState();boolean after=e.getX()>v.getWidth()/2f;v.setAlpha(1f);ui.post(()->{endDrag();if(!drag.app.equals(id(a)))moveApp(drag.app,id(a),after);});return true;
       default:return true;
     }
   });
   return cell;
 }
 private void appMenu(ResolveInfo a,String extra,Runnable action){
   if(appMenu!=null)appMenu.dismiss();
   if(searching&&extra==null&&canHide(a)){boolean hidden=hiddenHome().contains(id(a));appMenu=AppActions.menu(this,a,hidden?"Add back to Home":"Remove from Home (keep installed)",()->setHidden(a,!hidden));}
   else appMenu=AppActions.menu(this,a,extra,action);
 }
 /** An empty spot on the last page takes a dropped app too: it goes to the end. */
 private View emptyCell(){
   View cell=new View(this);
   cell.setOnDragListener((v,e)->{if(!(e.getLocalState() instanceof LocalDrag))return false;if(e.getAction()==DragEvent.ACTION_DROP){String app=((LocalDrag)e.getLocalState()).app;ui.post(()->{endDrag();moveEnd(app);});}return true;});
   return cell;
 }
 // While an app is held: Delete and App info along the top, and both side edges turn the page.
 private final ArrayList<View> dragUi=new ArrayList<>();private int flipBy;
 private final Runnable flip=new Runnable(){public void run(){
   if(!dragging||pager==null)return;int next=page+flipBy;
   if(next>=1&&next<=pager.getChildCount()-2){pager.page(next,true);ui.postDelayed(this,750);}
 }};
 private void dragTargets(ResolveInfo a){
   if(outer==null)return;dragging=true;if(leftHandle!=null)leftHandle.setVisibility(View.GONE);if(rightHandle!=null)rightHandle.setVisibility(View.GONE);
   for(int to=-1;to<=1;to+=2){
     final int by=to;View edge=new View(this);
     edge.setOnDragListener((v,e)->{if(!(e.getLocalState() instanceof LocalDrag))return false;
       int k=e.getAction();if(k==DragEvent.ACTION_DRAG_ENTERED){flipBy=by;ui.removeCallbacks(flip);ui.postDelayed(flip,350);}
       else if(k==DragEvent.ACTION_DRAG_EXITED||k==DragEvent.ACTION_DROP)ui.removeCallbacks(flip);
       else if(k==DragEvent.ACTION_DRAG_ENDED)ui.post(this::endDrag);return true;});
     FrameLayout.LayoutParams strip=new FrameLayout.LayoutParams(dp(30),-1,by<0?Gravity.LEFT:Gravity.RIGHT);if(side&&by>0)strip.rightMargin=dp(68)+root.getPaddingRight();
     outer.addView(edge,strip);dragUi.add(edge);
   }
   // In the dock's place, never over the apps: a held app would otherwise land on Delete when it is let go in the first row.
   View dock=root.getChildAt(root.getChildCount()-1);dock.setVisibility(View.INVISIBLE);
   LinearLayout bar=side?vertical():horizontal();
   if(canHide(a))dropTarget(bar,"Remove / uninstall…",()->editRemoval(a));
   dropTarget(bar,"App info",()->AppActions.info(this,a));
   FrameLayout.LayoutParams p=side?new FrameLayout.LayoutParams(dp(68),-1,Gravity.RIGHT):new FrameLayout.LayoutParams(-1,dp(68),Gravity.BOTTOM);
   p.setMargins(side?0:root.getPaddingLeft(),side?root.getPaddingTop():0,root.getPaddingRight(),root.getPaddingBottom());outer.addView(bar,p);dragUi.add(bar);
 }
 private void dropTarget(LinearLayout bar,String name,Runnable action){
   TextView t=text(name,15,SILVER);t.setTypeface(Typeface.create("sans-serif-medium",0));t.setBackground(shape(0xf0303030,0xf0121212,0xff8a8a8a,18));
   t.setOnDragListener((v,e)->{if(!(e.getLocalState() instanceof LocalDrag))return false;
     int k=e.getAction();if(k==DragEvent.ACTION_DRAG_ENTERED){t.setBackground(shape(0xffe9e9e9,0xffc4c4c4,0xffffffff,18));t.setTextColor(0xff080808);Haptics.tap(v,false);}
     else if(k==DragEvent.ACTION_DRAG_EXITED){t.setBackground(shape(0xf0303030,0xf0121212,0xff8a8a8a,18));t.setTextColor(SILVER);}
     else if(k==DragEvent.ACTION_DROP)ui.post(()->{endDrag();action.run();});return true;});
   LinearLayout.LayoutParams p=side?new LinearLayout.LayoutParams(-1,0,1):new LinearLayout.LayoutParams(0,-1,1);int gap=dp(4);p.setMargins(side?0:gap,side?gap:0,side?0:gap,side?gap:0);bar.addView(t,p);
 }
 private void endDrag(){
   if(!dragging)return;dragging=false;ui.removeCallbacks(flip);for(View v:dragUi)if(v.getParent() instanceof ViewGroup)((ViewGroup)v.getParent()).removeView(v);dragUi.clear();
   if(leftHandle!=null)leftHandle.setVisibility(View.VISIBLE);if(rightHandle!=null)rightHandle.setVisibility(View.VISIBLE);root.getChildAt(root.getChildCount()-1).setVisibility(View.VISIBLE);
   if(stale&&resumed)ui.post(this::sync);
 }
 private void launch(ResolveInfo a){if(a.activityInfo.packageName.equals(getPackageName())&&a.activityInfo.name.equals(SettingsActivity.class.getName())){settings();return;}Intent i=new Intent(Intent.ACTION_MAIN);i.addCategory(Intent.CATEGORY_LAUNCHER);i.setComponent(new ComponentName(a.activityInfo.packageName,a.activityInfo.name));i.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK|Intent.FLAG_ACTIVITY_RESET_TASK_IF_NEEDED);try{startActivity(i);Favorites.record(this,id(a));}catch(ActivityNotFoundException|SecurityException e){Toast.makeText(this,"Not available on this phone",Toast.LENGTH_SHORT).show();}}
 private void open(Intent i){try{startActivity(i);}catch(ActivityNotFoundException|SecurityException e){Toast.makeText(this,"Not available on this phone",Toast.LENGTH_SHORT).show();}}
 private void search(){
   if(editingHome)setEditing(false);closeTray(false);searching=true;openingSearch=false;base(false);root.setBackgroundColor(ground());LinearLayout bar=horizontal();TextView back=text("‹",32,SILVER);back.setContentDescription("Back to Home");MotionFX.press(back,false);back.setOnClickListener(v->{Haptics.tap(v,false);home(false,0);});bar.addView(back,new LinearLayout.LayoutParams(dp(44),dp(50)));if(!side){TextView title=text("Search",24,SILVER);title.setGravity(Gravity.START|Gravity.CENTER_VERTICAL);bar.addView(title,new LinearLayout.LayoutParams(0,dp(50),1));}root.addView(bar);
   searchField=new EditText(this);searchField.setSingleLine(true);searchField.setTextColor(SILVER);searchField.setHintTextColor(0xff999999);searchField.setHint("Search apps");searchField.setContentDescription("Search installed apps");
   searchField.setBackground(MotionFX.glass(this,23,false));searchField.setPadding(dp(16),0,dp(16),0);searchField.setInputType(InputType.TYPE_CLASS_TEXT);searchField.setImeOptions(EditorInfo.IME_ACTION_SEARCH|EditorInfo.IME_FLAG_NO_PERSONALIZED_LEARNING);searchField.setImportantForAutofill(View.IMPORTANT_FOR_AUTOFILL_NO);searchField.setSaveEnabled(false);searchField.setFilters(new InputFilter[]{new InputFilter.LengthFilter(96)});if(side)bar.addView(searchField,new LinearLayout.LayoutParams(0,dp(50),1));else root.addView(searchField,new LinearLayout.LayoutParams(-1,dp(53)));
   resultScroll=new ScrollView(this);resultScroll.setDefaultFocusHighlightEnabled(false);results=vertical();resultScroll.addView(results);root.addView(resultScroll,new LinearLayout.LayoutParams(-1,0,1));
   suggestions=horizontal();root.addView(suggestions,new LinearLayout.LayoutParams(-1,dp(46)));
   searchField.addTextChangedListener(new TextWatcher(){public void beforeTextChanged(CharSequence s,int a,int c,int f){} public void onTextChanged(CharSequence s,int a,int b,int c){} public void afterTextChanged(Editable e){filter();}});
   searchField.setOnEditorActionListener((v,action,event)->{if(event==null||event.getAction()==KeyEvent.ACTION_DOWN)if(firstResult!=null)launch(firstResult);return true;});
   filter();MotionFX.enter(root,dp(18));searchField.requestFocus();searchField.post(()->{if(searching&&searchField!=null){InputMethodManager im=getSystemService(InputMethodManager.class);if(im!=null)im.showSoftInput(searchField,InputMethodManager.SHOW_IMPLICIT);}});
 }
 private ResolveInfo firstResult;
 private void filter(){firstResult=null;if(searchField==null)return;results.removeAllViews();suggestions.removeAllViews();String q=searchField.getText().toString().trim();if(q.isEmpty())return;
   List<ResolveInfo> found=new ArrayList<>();for(ResolveInfo a:apps)if(AppSearch.plain(label(a)).contains(AppSearch.plain(q)))found.add(a);
   // Names that start with what was typed come first: Enter opens the first one.
   found.sort(Comparator.comparingInt((ResolveInfo a)->AppSearch.plain(label(a)).startsWith(AppSearch.plain(q))?0:1));if(!found.isEmpty())firstResult=found.get(0);
   for(int j=0;j<Math.min(3,found.size());j++){ResolveInfo a=found.get(j);TextView b=fit(label(a),14,11,SILVER);MotionFX.press(b,false);b.setOnClickListener(v->{Haptics.tap(v,false);launch(a);});b.setBackground(new RippleDrawable(android.content.res.ColorStateList.valueOf(0x33ffffff),new ColorDrawable(Color.TRANSPARENT),new ColorDrawable(Color.WHITE)));LinearLayout.LayoutParams p=new LinearLayout.LayoutParams(0,dp(44),1);p.setMargins(dp(3),0,dp(3),0);suggestions.addView(b,p);}
   for(int j=0;j<found.size();j+=cols){LinearLayout row=horizontal();results.addView(row,new LinearLayout.LayoutParams(-1,dp(80)+nameHeight));for(int c=0;c<cols;c++)if(j+c<found.size())row.addView(tile(found.get(j+c)),new LinearLayout.LayoutParams(0,-1,1));else row.addView(new View(this),new LinearLayout.LayoutParams(0,-1,1));}
 }
 private void settings(){closeTray(false);open(new Intent(this,SettingsActivity.class));}
 private void editTray(String edge){closeTray(false);open(new Intent(this,SettingsActivity.class).putExtra(SettingsActivity.EDIT_TRAY,edge));}
 private void addHandles(){
   leftHandle=edgeHandle("left");rightHandle=edgeHandle("right");
   outer.addView(leftHandle,new FrameLayout.LayoutParams(dp(28),dp(85),Gravity.CENTER_VERTICAL|Gravity.LEFT));outer.addView(rightHandle,new FrameLayout.LayoutParams(dp(28),dp(85),Gravity.CENTER_VERTICAL|Gravity.RIGHT));
   atEdges(edges(getWindowManager().getCurrentWindowMetrics().getWindowInsets()));
 }
 private static android.graphics.Insets edges(WindowInsets in){return in.getInsetsIgnoringVisibility(WindowInsets.Type.systemBars()|WindowInsets.Type.displayCutout());}
 /** The handles and an open tray keep clear of the camera and the system buttons, also when these change sides as the phone is turned over. */
 private void atEdges(android.graphics.Insets in){
   margins(leftHandle,dp(3)+in.left,0);margins(rightHandle,0,dp(side?88:3)+in.right);
   if(tray!=null&&tray.getTag()!=null){View panel=(View)tray.getTag();boolean left=(((FrameLayout.LayoutParams)panel.getLayoutParams()).gravity&Gravity.RIGHT)!=Gravity.RIGHT;margins(panel,left?dp(8)+in.left:0,left?0:dp(8)+in.right);}
 }
 private static void margins(View v,int left,int right){
   if(v==null)return;FrameLayout.LayoutParams p=(FrameLayout.LayoutParams)v.getLayoutParams();if(p.leftMargin==left&&p.rightMargin==right)return;p.leftMargin=left;p.rightMargin=right;v.setLayoutParams(p);
 }
 private View edgeHandle(String edge){
   boolean left=edge.equals("left");TextView v=text(left?"›":"‹",23,SILVER);v.setContentDescription("Unfold "+edge+" app shortcuts");v.setBackground(MotionFX.glassButton(this,15));v.setFocusable(true);v.setClickable(true);MotionFX.press(v,false);
   v.setOnClickListener(x->{Haptics.tap(v,false);openTray(edge);});
   v.setOnTouchListener(new View.OnTouchListener(){float start;public boolean onTouch(View w,MotionEvent e){
     if(e.getActionMasked()==MotionEvent.ACTION_DOWN){start=e.getRawX();w.setPressed(true);return true;}
     if(e.getActionMasked()==MotionEvent.ACTION_CANCEL){w.setPressed(false);return true;}
     if(e.getActionMasked()==MotionEvent.ACTION_UP){w.setPressed(false);float dx=e.getRawX()-start;if(Math.abs(dx)<dp(14)||(left?dx>dp(14):dx<-dp(14)))w.performClick();return true;}
     return true;
   }});
   // Without this, a pull from the edge is taken by Android as Back.
   v.addOnLayoutChangeListener((w,l,t,r,b,ol,ot,or,ob)->w.setSystemGestureExclusionRects(List.of(new android.graphics.Rect(0,0,r-l,b-t))));return v;
 }
 private void openTray(String edge){
   if(searching||outer==null)return;closeTray(false);previousFocus=getCurrentFocus();trayControls.clear();boolean left=edge.equals("left");
   tray=new FrameLayout(this);tray.setBackgroundColor(0x4d000000);
   root.setDescendantFocusability(ViewGroup.FOCUS_BLOCK_DESCENDANTS);
   root.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO_HIDE_DESCENDANTS);
   if(previousFocus!=null)previousFocus.clearFocus();
   tray.setOnClickListener(v->closeTray(true));
   LinearLayout panel=vertical();panel.setGravity(Gravity.CENTER_VERTICAL);panel.setPadding(dp(12),dp(side?8:16),dp(12),dp(side?8:16));panel.setBackground(shape(0xf2232323,0xf2080808,0xff777777,25));panel.setElevation(dp(14));panel.setClickable(true);
   TextView title=text(left?"L E F T":"R I G H T",12,MUTED);panel.addView(title,new LinearLayout.LayoutParams(-1,dp(24)));
   for(String id:ShortcutSlots.get(this,edge,apps)){ResolveInfo a=ShortcutSlots.resolve(id,apps);if(a==null)continue;
     LinearLayout line=horizontal();line.setPadding(dp(8),dp(4),dp(8),dp(4));line.setBackground(satin());line.setFocusable(true);line.setFocusableInTouchMode(true);line.setClickable(true);MotionFX.press(line,false);trayControls.add(line);line.setOnFocusChangeListener((v,focus)->v.setBackground(focus?shape(0xff393939,0xff161616,0xffededed,14):satin()));
     ImageView icon=new ImageView(this);AppLooks.icon(icon,a);line.addView(icon,new LinearLayout.LayoutParams(dp(36),dp(36)));
     TextView label=fit(label(a),14,11,SILVER);label.setGravity(Gravity.START|Gravity.CENTER_VERTICAL);label.setPadding(dp(8),0,0,0);line.addView(label,new LinearLayout.LayoutParams(0,dp(48),1));
     LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(-1,dp(side?46:56));lp.bottomMargin=dp(side?4:7);panel.addView(line,lp);line.setOnClickListener(v->{Haptics.tap(v,false);closeTray(false);launch(a);});line.setOnLongClickListener(v->{Haptics.tap(v,false);appMenu(a,"Change shortcuts",()->editTray(edge));return true;});
   }
   TextView edit=button("Edit shortcuts",()->editTray(edge));edit.setFocusable(true);edit.setFocusableInTouchMode(true);edit.setOnFocusChangeListener((v,focus)->v.setBackground(focus?shape(0xff393939,0xff161616,0xffededed,14):satin()));trayControls.add(edit);panel.addView(edit,new LinearLayout.LayoutParams(-1,dp(48)));
   FrameLayout.LayoutParams p=new FrameLayout.LayoutParams(Math.min(dp(216),Math.max(dp(152),outer.getWidth()*2/3)),FrameLayout.LayoutParams.WRAP_CONTENT,Gravity.CENTER_VERTICAL|(left?Gravity.LEFT:Gravity.RIGHT));
   tray.addView(panel,p);outer.addView(tray,new FrameLayout.LayoutParams(-1,-1));tray.setTag(panel);atEdges(edges(getWindowManager().getCurrentWindowMetrics().getWindowInsets()));
   if(leftHandle!=null)leftHandle.setVisibility(View.GONE);if(rightHandle!=null)rightHandle.setVisibility(View.GONE);
   if(MotionFX.enabled(this)){panel.setPivotX(left?0:dp(216));panel.setTranslationX(left?-dp(175):dp(175));panel.setScaleX(.88f);panel.setAlpha(.25f);
   panel.animate().translationX(0).scaleX(1f).alpha(1f).setDuration(265).setInterpolator(MotionFX.ease()).start();}
   trayIndex=TrayFocus.first(trayControls.size());focusTraySelection();
 }
 private void closeTray(boolean animate){
   if(tray==null)return;FrameLayout old=tray;tray=null;View restore=previousFocus;trayControls.clear();
   View panel=(View)old.getTag();Runnable done=()->{if(old.getParent() instanceof ViewGroup)((ViewGroup)old.getParent()).removeView(old);if(tray==null){root.setDescendantFocusability(ViewGroup.FOCUS_AFTER_DESCENDANTS);root.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_AUTO);if(leftHandle!=null)leftHandle.setVisibility(View.VISIBLE);if(rightHandle!=null)rightHandle.setVisibility(View.VISIBLE);if(restore!=null&&restore.isAttachedToWindow())restore.requestFocus();}};
   if(animate&&panel!=null&&MotionFX.enabled(this))panel.animate().alpha(0f).scaleX(.88f).setDuration(150).withEndAction(done).start();else done.run();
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
   if(code==KeyEvent.KEYCODE_ESCAPE||code==KeyEvent.KEYCODE_BUTTON_B){if(editingHome){setEditing(false);return true;}if(searching){home(false,0);return true;}}
   if(!searching){
     if(code==KeyEvent.KEYCODE_BUTTON_L1){openTray("left");return true;}
     if(code==KeyEvent.KEYCODE_BUTTON_R1){openTray("right");return true;}
     if(pager!=null&&(code==KeyEvent.KEYCODE_PAGE_UP||code==KeyEvent.KEYCODE_PAGE_DOWN)){pager.page(page+(code==KeyEvent.KEYCODE_PAGE_UP?-1:1),true);return true;}
     if(code==KeyEvent.KEYCODE_BUTTON_A){View focus=getCurrentFocus();if(focus!=null&&focus.isClickable()){focus.performClick();return true;}}
   }
   return super.dispatchKeyEvent(event);
 }
 private boolean onList;
 /** Is the finger on something that can scroll further by itself, such as a list in a widget? */
 private static boolean scrolls(View v,float x,float y){
   if(v instanceof ViewGroup){ViewGroup g=(ViewGroup)v;
     for(int i=g.getChildCount()-1;i>=0;i--){View c=g.getChildAt(i);float cx=x+g.getScrollX()-c.getLeft(),cy=y+g.getScrollY()-c.getTop();
       if(c.getVisibility()==View.VISIBLE&&cx>=0&&cy>=0&&cx<c.getWidth()&&cy<c.getHeight()&&scrolls(c,cx,cy))return true;}
   }
   return v.canScrollVertically(1);
 }
 @Override public boolean dispatchTouchEvent(MotionEvent e){
   if(tray!=null||dragging)return super.dispatchTouchEvent(e);
   int a=e.getActionMasked();
   if(a==MotionEvent.ACTION_DOWN){sx=e.getX();sy=e.getY();gestureConsumed=false;returning=false;openingSearch=false;onList=!searching&&scrolls(getWindow().getDecorView(),sx,sy);}
   float dx=e.getX()-sx,dy=e.getY()-sy;
   if(searching){
     if(a==MotionEvent.ACTION_MOVE&&!gestureConsumed&&dy>dp(14)&&dy>Math.abs(dx)*1.4f&&(resultScroll==null||!resultScroll.canScrollVertically(-1))){
       MotionEvent cancel=MotionEvent.obtain(e);cancel.setAction(MotionEvent.ACTION_CANCEL);super.dispatchTouchEvent(cancel);cancel.recycle();gestureConsumed=true;returning=true;
     }
     if(returning){
       if(a==MotionEvent.ACTION_MOVE){root.setTranslationY(Math.max(0,dy*.8f));return true;}
       if(a==MotionEvent.ACTION_UP||a==MotionEvent.ACTION_CANCEL){returning=false;if(a==MotionEvent.ACTION_UP&&dy>dp(65)){home(false,0);}else MotionFX.settle(root);return true;}
       return true;
     }
     return super.dispatchTouchEvent(e);
   }
   if(!editingHome&&a==MotionEvent.ACTION_MOVE&&!gestureConsumed&&!onList&&dy<-dp(24)&&Math.abs(dy)>1.4*Math.abs(dx)){
     MotionEvent cancel=MotionEvent.obtain(e);cancel.setAction(MotionEvent.ACTION_CANCEL);super.dispatchTouchEvent(cancel);cancel.recycle();
     gestureConsumed=true;openingSearch=true;
   }
   if(openingSearch){
     if(a==MotionEvent.ACTION_MOVE&&pager!=null&&MotionFX.enabled(this)){pager.setTranslationY(getResources().getDisplayMetrics().density*MotionPolicy.searchShift(-dy/Math.max(1,getResources().getDisplayMetrics().density)));pager.setAlpha(.92f);return true;}
     if(a==MotionEvent.ACTION_UP||a==MotionEvent.ACTION_CANCEL){openingSearch=false;if(a==MotionEvent.ACTION_UP&&dy<-dp(65)){search();}else if(pager!=null)MotionFX.settle(pager);return true;}
     return true;
   }
   return super.dispatchTouchEvent(e);
 }
 @Override public void onBackPressed(){if(tray!=null){closeTray(true);return;}if(editingHome){setEditing(false);return;}if(searching){home(false,0);}else if(page!=0){if(pager!=null)pager.page(0,true);else{page=0;home(false,0);}}else if(!HomeRole.held(this))super.onBackPressed();}
}
