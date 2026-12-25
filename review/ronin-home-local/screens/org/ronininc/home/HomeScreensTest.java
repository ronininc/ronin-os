package org.ronininc.home;
import android.app.*;
import android.content.*;
import android.graphics.*;
import android.view.*;
import android.widget.*;
import java.time.Duration;
import java.util.*;
import org.junit.*;
import org.junit.runner.RunWith;
import org.robolectric.*;
import org.robolectric.android.controller.ActivityController;
import org.robolectric.annotation.*;
import org.robolectric.shadows.*;
import static org.junit.Assert.*;
import static org.robolectric.Shadows.shadowOf;
import static org.ronininc.home.Phone.*;
/** The promises of Ronin Home 1.15 that only the real screens can break. Every check passes or fails. */
@RunWith(RobolectricTestRunner.class)
@Config(qualifiers="w412dp-h915dp-420dpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
public class HomeScreensTest {
 static final String[] PHONES={"w360dp-h640dp-xhdpi","w360dp-h780dp-xxhdpi","w384dp-h832dp-xxhdpi","w411dp-h731dp-420dpi","w412dp-h915dp-420dpi","w915dp-h412dp-land-420dpi"};
 static ActivityController<MainActivity> start(int apps){Phone.installAll(RuntimeEnvironment.getApplication(),apps);ActivityController<MainActivity> c=Robolectric.buildActivity(MainActivity.class).setup();Phone.idle(400);return c;}
 static void phone(String q,boolean buttons){RuntimeEnvironment.setQualifiers(q);if(buttons)Bars.buttons();else Bars.gestures();}
 /** Four spots of the icon, not only its middle. */
 static float[][] spots(Rect r){return new float[][]{{r.centerX(),r.top+r.height()*.15f},{r.centerX(),r.centerY()},{r.centerX(),r.top+r.height()*.85f},{r.left+r.width()*.2f,r.centerY()}};}
 static Rect icon(MainActivity a,String n){return Phone.at(((ViewGroup)Phone.byDescription(a,n)).getChildAt(0));}
 @Test public void holdAFirstRowAppAndLetGo_opensItsMenu(){for(String q:PHONES)for(boolean b:new boolean[]{false,true})for(int s=0;s<4;s++){phone(q,b);try(ActivityController<MainActivity> c=start(26)){MainActivity a=c.get();go(a,1);float[] at=spots(icon(a,"Calculator"))[s];Object l=hold(a,"Calculator");drop(a,l,at[0],at[1]);Dialog d=ShadowDialog.getLatestDialog();Intent i=shadowOf(a).getNextStartedActivity();assertTrue(q+(b?" buttons":" gestures")+" spot "+s+": no menu, opened "+(i==null?null:i.getAction()),i==null&&d!=null&&d.isShowing());d.dismiss();ShadowDialog.reset();}}}
 @Test public void dropOnAFirstRowApp_movesThere(){for(String q:PHONES)for(int s=0;s<4;s++){phone(q,true);try(ActivityController<MainActivity> c=start(26)){MainActivity a=c.get();go(a,1);float[] at=spots(icon(a,"Calculator"))[s];List<String> was=order(a);int target=was.indexOf("calculator");Object l=hold(a,"Chrome");drop(a,l,at[0],at[1]);Intent i=shadowOf(a).getNextStartedActivity();assertNull(q+" spot "+s+" opened "+i,i);assertEquals(q+" spot "+s,target,order(a).indexOf("chrome"));}}}
 @Test public void dropOnDelete_asksAndroid_andTheAppGoes(){for(String q:PHONES){phone(q,false);try(ActivityController<MainActivity> c=start(26)){MainActivity a=c.get();go(a,1);Object l=hold(a,"Calculator");View del=Phone.byText(a.getWindow().getDecorView(),"Delete app");
   if(del==null){assertTrue(q,!AppActions.canDelete(a,app(a,"Calculator")));continue;}
   Rect r=Phone.at(del);drop(a,l,r.centerX(),r.centerY());Intent i=shadowOf(a).getNextStartedActivity();assertEquals(q,Intent.ACTION_DELETE,i.getAction());assertEquals(q,"package:com.example.calculator",i.getData().toString());Phone.uninstall(a,"Calculator");Phone.idle(600);assertFalse(q,order(a).contains("calculator"));assertEquals(q,1,page(a));}}}
 @Test public void aListInAWidget_scrolls(){phone(PHONES[4],false);try(ActivityController<MainActivity> c=start(26)){MainActivity a=c.get();LinearLayout panel=(LinearLayout)((View)Phone.byText(a.getWindow().getDecorView(),"HOME NODE").getParent()).getParent();panel.removeViewAt(1);ListView list=new ListView(a);ArrayList<String> rows=new ArrayList<>();for(int i=0;i<60;i++)rows.add("Row "+i);list.setAdapter(new ArrayAdapter<>(a,android.R.layout.simple_list_item_1,rows));panel.addView(list,new LinearLayout.LayoutParams(-1,0,1));Phone.idle(100);
   Rect r=Phone.at(list);Phone.swipe(a,r.centerX(),r.bottom-20,r.centerX(),r.top+20,12,16);Phone.idle(400);assertFalse("search opened instead",searching(a));assertTrue("the list stood still",list.getFirstVisiblePosition()>0);
   Rect f=Phone.at(Phone.byDescription(a,"Favorite: Phone"));Phone.swipe(a,f.centerX(),f.bottom,f.centerX(),f.bottom-900,12,16);Phone.idle(400);assertTrue("a swipe up beside the list still opens search",searching(a));}}
 @Test public void aPage_neverStaysHalfway(){for(int by:new int[]{22,-18}){phone(PHONES[4],false);Bars.animate();try(ActivityController<MainActivity> c=start(60)){MainActivity a=c.get();go(a,1);HomePager p=Phone.first(a,HomePager.class);int w=p.getWidth();ShadowChoreographer.setPaused(true);ShadowChoreographer.setFrameDelay(Duration.ofMillis(16));
   Phone.swipe(a,w*.8f,1200,w*.3f,1200,6,12);for(int i=0;i<4;i++)Phone.idle(16);assertTrue("caught while it slides",p.getScrollX()%w!=0);long d=Phone.clock();Phone.touch(a,MotionEvent.ACTION_DOWN,w/2f,1300,d);for(int k=1;k<=5;k++){Phone.idle(12);Phone.touch(a,MotionEvent.ACTION_MOVE,w/2f,1300+k*by,d);}Phone.idle(12);Phone.touch(a,MotionEvent.ACTION_UP,w/2f,1300+5*by,d);for(int i=0;i<120;i++)Phone.idle(16);
   ShadowChoreographer.setPaused(false);assertEquals("stands between two pages",0,p.getScrollX()%w);}}}
 @Test public void keyboardFocus_bringsItsPage(){phone(PHONES[4],false);try(ActivityController<MainActivity> c=start(60)){MainActivity a=c.get();go(a,1);View t=Phone.byDescription(a,"Camera");t.requestFocusFromTouch();View n=t.focusSearch(View.FOCUS_RIGHT);assertNotNull(n);n.requestFocus();Phone.idle(600);Rect r=Phone.at(n);assertTrue("focus is off the screen at "+r,r.right<=a.getWindow().getDecorView().getWidth()&&r.left>=0);}}
 @Test public void turning_keepsPageAndSearch(){phone(PHONES[4],false);try(ActivityController<MainActivity> c=start(80)){go(c.get(),2);RuntimeEnvironment.setQualifiers("+land");c.configurationChange();Phone.idle(400);assertEquals(2,page(c.get()));}RuntimeEnvironment.setQualifiers(PHONES[4]);try(ActivityController<MainActivity> c=start(26)){call(c.get(),"search",new Class<?>[]{});Phone.idle(300);Phone.first(c.get(),EditText.class).setText("cam");Phone.idle();RuntimeEnvironment.setQualifiers("+land");c.configurationChange();Phone.idle(400);assertTrue(searching(c.get()));assertEquals("cam",Phone.first(c.get(),EditText.class).getText().toString());}}
 @Test public void searchWithoutAccents_finds(){Bars.gestures();Context x=RuntimeEnvironment.getApplication();for(String n:new String[]{"C\u00e1mara","Tel\u00e9fono"})Phone.install(x,n,true);try(ActivityController<MainActivity> c=Robolectric.buildActivity(MainActivity.class).setup()){MainActivity a=c.get();Phone.idle(300);call(a,"search",new Class<?>[]{});Phone.idle(200);for(String q:new String[]{"telefono","camara"}){Phone.first(a,EditText.class).setText(q);Phone.idle(100);assertNotNull(q,field(a,"firstResult"));}}}
 @Test public void defaultHome_worksAfterTwoRefusals(){Bars.gestures();Phone.installAll(RuntimeEnvironment.getApplication(),5);shadowOf((android.app.role.RoleManager)RuntimeEnvironment.getApplication().getSystemService(android.app.role.RoleManager.class)).addAvailableRole(android.app.role.RoleManager.ROLE_HOME);try(ActivityController<SettingsActivity> c=Robolectric.buildActivity(SettingsActivity.class).setup()){SettingsActivity a=c.get();Phone.idle(200);View row=null;for(View v:Phone.all(a.getWindow().getDecorView()))if(v instanceof TextView&&((TextView)v).getText().toString().startsWith("Default Home"))row=v;while(row!=null&&!row.isClickable())row=(View)row.getParent();row.performClick();ShadowActivity.IntentForResult i=shadowOf(a).getNextStartedActivityForResult();shadowOf(a).getNextStartedActivity();shadowOf(a).receiveResult(i.intent,Activity.RESULT_CANCELED,null);Phone.idle(300);Intent n=shadowOf(a).getNextStartedActivity();assertNotNull("the row does nothing",n);assertEquals(android.provider.Settings.ACTION_HOME_SETTINGS,n.getAction());}}
 @Test public void theIcon_hasItsOwnGround(){Activity a=Robolectric.buildActivity(Activity.class).setup().get();int id=a.getApplicationInfo().icon;assertTrue("silver on nothing: invisible on white",id!=0&&a.getDrawable(id) instanceof android.graphics.drawable.AdaptiveIconDrawable);}
 static WindowInsets edges(int left,int top,int right,int bottom){Insets bars=Insets.of(0,top,0,0),nav=Insets.of(0,0,0,bottom),cut=Insets.of(left,0,right,0);return new WindowInsets.Builder().setInsets(WindowInsets.Type.statusBars(),bars).setInsetsIgnoringVisibility(WindowInsets.Type.statusBars(),bars).setInsets(WindowInsets.Type.navigationBars(),nav).setInsetsIgnoringVisibility(WindowInsets.Type.navigationBars(),nav).setInsets(WindowInsets.Type.displayCutout(),cut).setInsetsIgnoringVisibility(WindowInsets.Type.displayCutout(),cut).build();}
 /** Seen on real Android 12 and 15: from one side straight to the other there is no configuration change, only new edges. */
 @Test public void turnedToTheOtherSide_theHandlesFollow(){phone(PHONES[5],false);try(ActivityController<MainActivity> c=start(26)){MainActivity a=c.get();go(a,1);View d=a.getWindow().getDecorView();int w=d.getWidth();
   for(int[] e:new int[][]{{136,0},{0,136},{136,0}}){d.dispatchApplyWindowInsets(edges(e[0],63,e[1],63));Phone.idle(200);
     for(String h:new String[]{"Unfold left app shortcuts","Unfold right app shortcuts"}){Rect r=Phone.at(Phone.byDescription(a,h));assertTrue(h+" lies under the camera or the bar: "+r+" with edges "+e[0]+"/"+e[1],r.left>=e[0]&&r.right<=w-e[1]);
       for(String b:new String[]{"Open Phone","Open Messages","Open Browser","Open Camera"}){Rect o=Phone.at(Phone.byDescription(a,b));assertFalse(h+" "+r+" lies on "+b+" "+o+" with edges "+e[0]+"/"+e[1],Rect.intersects(r,o));}
       for(String b:new String[]{"Calculator","Calendar","Camera","Chrome","Clock"}){Rect o=icon(a,b);assertFalse(h+" "+r+" lies on the icon of "+b+" "+o,Rect.intersects(r,o));}}}}}
 static double light(int c){double s=0;double[] k={.2126,.7152,.0722};int[] v={Color.red(c),Color.green(c),Color.blue(c)};for(int i=0;i<3;i++){double x=v[i]/255.;s+=k[i]*(x<=.03928?x/12.92:Math.pow((x+.055)/1.055,2.4));}return s;}
 static void wait(MainActivity a){for(int i=0;i<10;i++){try{Thread.sleep(30);}catch(InterruptedException e){}Phone.idle(60);}}
 /** The clock is white. The ground under it is the top of Android 15's default wallpaper, as measured on a real screen. */
 @Test @Config(shadows=PaperStandIn.class) public void theClock_canBeReadOnAPaleWallpaper()throws Exception{phone(PHONES[4],false);PaperStandIn.set(WallpaperColors.fromBitmap(LooksTest.standard()));
   try(ActivityController<MainActivity> c=start(26)){MainActivity a=c.get();View d=a.getWindow().getDecorView();int top=63;double least=99;
   for(int pg=0;pg<2;pg++){go(a,pg);wait(a);d.dispatchApplyWindowInsets(edges(0,top,0,63));Phone.idle(200);Bitmap b=Bitmap.createBitmap(d.getWidth(),d.getHeight(),Bitmap.Config.ARGB_8888);Canvas k=new Canvas(b);k.drawColor(Color.rgb(229,232,242));d.draw(k);for(float y:new float[]{.3f,.5f,.75f})least=Math.min(least,1.05/(light(b.getPixel(d.getWidth()/10,(int)(top*y)))+.05));}
   assertTrue("white on the ground of the status bar has a contrast of only "+Math.round(least*100)/100.,least>=3);}finally{PaperStandIn.colors=null;}}
 static void does(Context c,String app,String action,String... categories){android.content.IntentFilter f=new android.content.IntentFilter(action);for(String k:categories)f.addCategory(k);try{shadowOf(c.getPackageManager()).addIntentFilterForActivity(new ComponentName(Phone.pkg(app),Phone.pkg(app)+".Main"),f);}catch(Exception e){throw new RuntimeException(e);}}
 /** A phone in Spanish: the apps carry other names there. */
 @Test public void starterFavorites_areThePhonesOwnApps_inAnyLanguage(){phone(PHONES[4],false);Context x=RuntimeEnvironment.getApplication();for(String n:new String[]{"Ajustes","Android Auto","Asistente","Calculadora","Calendario","C\u00e1mara","Chrome","Fotos","Mensajes","Tel\u00e9fono"})Phone.install(x,n,true);String d=Intent.CATEGORY_DEFAULT;
   does(x,"Tel\u00e9fono",Intent.ACTION_DIAL,d);does(x,"Mensajes",Intent.ACTION_MAIN,Intent.CATEGORY_APP_MESSAGING,d);does(x,"C\u00e1mara",android.provider.MediaStore.INTENT_ACTION_STILL_IMAGE_CAMERA,d);does(x,"Chrome",Intent.ACTION_MAIN,Intent.CATEGORY_APP_BROWSER,d);does(x,"Fotos",Intent.ACTION_MAIN,Intent.CATEGORY_APP_GALLERY,d);
   try(ActivityController<MainActivity> c=Robolectric.buildActivity(MainActivity.class).setup()){Phone.idle(400);ArrayList<String> shown=new ArrayList<>();for(View v:Phone.all(c.get().getWindow().getDecorView())){CharSequence t=v.getContentDescription();if(t!=null&&t.toString().startsWith("Favorite: "))shown.add(t.toString().substring(10));}
   assertEquals(java.util.List.of("Tel\u00e9fono","Mensajes","C\u00e1mara","Chrome","Fotos","Ronin Settings"),shown);}}
 static android.appwidget.AppWidgetProviderInfo widget(Context c,String pkg,String app,String name){
  android.content.pm.PackageInfo i=new android.content.pm.PackageInfo();i.packageName=pkg;i.applicationInfo=new android.content.pm.ApplicationInfo();i.applicationInfo.packageName=pkg;i.applicationInfo.nonLocalizedLabel=app;i.applicationInfo.flags=android.content.pm.ApplicationInfo.FLAG_INSTALLED;shadowOf(c.getPackageManager()).installPackage(i);
  android.content.pm.ActivityInfo r=new android.content.pm.ActivityInfo();r.packageName=pkg;r.name=pkg+".Widget";r.nonLocalizedLabel=name;r.applicationInfo=i.applicationInfo;
  android.appwidget.AppWidgetProviderInfo w=new android.appwidget.AppWidgetProviderInfo();w.provider=new ComponentName(pkg,pkg+".Widget");w.minWidth=w.minHeight=100;w.initialLayout=android.R.layout.simple_list_item_1;w.widgetCategory=1;
  w.icon=0x7f080609;/* a picture nobody can read: on this Android 15's own list closes */org.robolectric.util.ReflectionHelpers.setField(w,"providerInfo",r);shadowOf(android.appwidget.AppWidgetManager.getInstance(c)).addInstalledProvider(w);return w;}
 static AlertDialog list(MainActivity a){Phone.tap(a,Phone.byText(a.getWindow().getDecorView(),"+ Add widget"));Phone.idle(400);AlertDialog d=ShadowAlertDialog.getLatestAlertDialog();if(d!=null&&d.isShowing())return d;Intent i=shadowOf(a).getNextStartedActivity();fail("Ronin shows no list of widgets, it asks for "+(i==null?null:i.getAction()));return null;}
 /** Android 15's own list of widgets closes itself on the picture of one of its own widgets, seen on a real Android 15. */
 @Test public void aWidget_canBeAdded_alsoWhereAndroidsOwnListCloses(){phone(PHONES[4],false);Context x=RuntimeEnvironment.getApplication();
  widget(x,"com.example.clock","Clock","Analog clock");widget(x,"com.example.calendar","Calendar","Month");android.appwidget.AppWidgetProviderInfo node=widget(x,"org.ronininc.example","Zebra","Home computer");
  android.appwidget.AppWidgetManager m=android.appwidget.AppWidgetManager.getInstance(x);shadowOf(m).setAllowedToBindAppWidgets(false);
  try(ActivityController<MainActivity> c=Robolectric.buildActivity(MainActivity.class).setup()){MainActivity a=c.get();Phone.idle(400);while(shadowOf(a).getNextStartedActivityForResult()!=null){}
   for(int turn=0;turn<2;turn++){AlertDialog d=list(a);android.widget.ListView l=d.getListView();assertEquals(3,l.getAdapter().getCount());
    ArrayList<String> words=new ArrayList<>();for(int n=0;n<3;n++)for(View v:Phone.all(l.getAdapter().getView(n,null,l)))if(v instanceof TextView)words.add(((TextView)v).getText().toString());
    assertEquals(java.util.List.of("Home computer","Zebra","Month","Calendar","Analog clock","Clock"),words);
    if(turn==0){Phone.idle(300);Phone.shot(d.getWindow().getDecorView(),"widget-list");}
    l.performItemClick(l.getAdapter().getView(0,null,l),0,0);Phone.idle(200);
    org.robolectric.shadows.ShadowActivity.IntentForResult ask=shadowOf(a).getNextStartedActivityForResult();assertEquals("android.appwidget.action.APPWIDGET_BIND",ask.intent.getAction());
    assertEquals(node.provider,ask.intent.getParcelableExtra("appWidgetProvider",ComponentName.class));int id=ask.intent.getIntExtra("appWidgetId",-1);assertTrue(id>=0);
    if(turn==0){/* the person says no: nothing changes, and the button works again */shadowOf(a).receiveResult(ask.intent,Activity.RESULT_CANCELED,null);Phone.idle(300);assertNotNull(Phone.byText(a.getWindow().getDecorView(),"+ Add widget"));continue;}
    shadowOf(m).bindAppWidgetId(id,node.provider);shadowOf(a).receiveResult(ask.intent,Activity.RESULT_OK,new Intent().putExtra("appWidgetId",id));Phone.idle(600);
    boolean there=false;for(View v:Phone.all(a.getWindow().getDecorView()))there|=v instanceof android.appwidget.AppWidgetHostView;assertTrue("the chosen widget is not on the first page",there);assertNotNull(Phone.byText(a.getWindow().getDecorView(),"Edit widget"));}}}
}
