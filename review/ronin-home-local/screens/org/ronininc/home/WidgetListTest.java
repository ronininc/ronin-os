package org.ronininc.home;
import android.app.*;
import android.appwidget.*;
import android.content.*;
import android.content.pm.*;
import android.graphics.*;
import android.view.*;
import android.widget.*;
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
/** Choosing a widget for the home node card, with Ronin's own list. */
@RunWith(RobolectricTestRunner.class)
@Config(qualifiers="w412dp-h915dp-420dpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
public class WidgetListTest {
 static AppWidgetProviderInfo widget(Context c,String app,String pack,String name,boolean settings,int category,int features)throws Exception{
  AppWidgetProviderInfo w=new AppWidgetProviderInfo();w.provider=new ComponentName(pack,pack+".W"+Math.abs(name.hashCode()));w.label=name;w.widgetCategory=category;w.widgetFeatures=features;w.minWidth=100;w.minHeight=100;
  if(settings)w.configure=new ComponentName(pack,pack+".Settings");
  ActivityInfo a=new ActivityInfo();a.packageName=pack;a.name=w.provider.getClassName();a.nonLocalizedLabel=name;a.applicationInfo=new ApplicationInfo();a.applicationInfo.packageName=pack;a.applicationInfo.nonLocalizedLabel=app;a.applicationInfo.uid=android.os.Process.myUid();
  java.lang.reflect.Field f=AppWidgetProviderInfo.class.getField("providerInfo");f.set(w,a);shadowOf(AppWidgetManager.getInstance(c)).addInstalledProvider(w);return w;
 }
 static void few(Context c)throws Exception{
  widget(c,"Clock","com.example.clock","Digital clock",false,1,0);widget(c,"Clock","com.example.clock","Analog clock",false,1,0);widget(c,"Battery","com.example.battery","Battery",false,1,0);
  widget(c,"Mail","com.example.mail","Inbox",true,1,0);widget(c,"Keyguard","com.example.keyguard","Only on the lock screen",false,2,0);widget(c,"Shy","com.example.shy","Hidden",false,1,2);
  for(int i=1;i<=12;i++)widget(c,"Weather "+i,"com.example.weather"+i,"Forecast "+i,false,1,0);
 }
 static ActivityController<MainActivity> home(){Bars.gestures();Context x=RuntimeEnvironment.getApplication();Phone.installAll(x,26);ActivityController<MainActivity> c=Robolectric.buildActivity(MainActivity.class).setup();Phone.idle(400);return c;}
 static AlertDialog list(MainActivity a){Phone.byText(a.getWindow().getDecorView(),"+ Add widget").performClick();Phone.idle(400);Dialog d=ShadowDialog.getLatestDialog();assertNotNull("nothing opened",d);assertTrue(d.isShowing());return (AlertDialog)d;}
 static List<String> rows(AlertDialog d){ArrayList<String> r=new ArrayList<>();ListAdapter l=d.getListView().getAdapter();for(int i=0;i<l.getCount();i++){View v=l.getView(i,null,d.getListView());if(v instanceof TextView)r.add("("+((TextView)v).getText()+")");else{LinearLayout n=(LinearLayout)((LinearLayout)v).getChildAt(1);TextView b=(TextView)n.getChildAt(1);r.add(((TextView)n.getChildAt(0)).getText()+(b.getVisibility()==View.VISIBLE?" / "+b.getText():""));}}return r;}
 static void pick(AlertDialog d,String name){List<String> r=rows(d);for(int i=0;i<r.size();i++)if(r.get(i).startsWith(name)){shadowOf(d).clickOnItem(i);Phone.idle(400);return;}fail("no "+name+" in "+r);}
 static void pic(MainActivity a,AlertDialog d,String name){if(!LooksTest.PICTURES)return;View h=a.getWindow().getDecorView(),v=d.getWindow().getDecorView();Bitmap b=Bitmap.createBitmap(h.getWidth(),h.getHeight(),Bitmap.Config.ARGB_8888);Canvas k=new Canvas(b);k.drawColor(0xff101622);h.draw(k);k.drawColor(0x99000000);k.translate((h.getWidth()-v.getWidth())/2f,(h.getHeight()-v.getHeight())/2f);v.draw(k);Phone.save(b,name);}
 static int id(Context c){return c.getSharedPreferences("mission_widget",0).getInt("id",-1);}
 static int pending(MainActivity a)throws Exception{java.lang.reflect.Field f=MainActivity.class.getDeclaredField("pendingWidget");f.setAccessible(true);return f.getInt(a);}
 @Test public void theListOpens_sortedAndHonest()throws Exception{few(RuntimeEnvironment.getApplication());try(ActivityController<MainActivity> c=home()){AlertDialog d=list(c.get());List<String> r=rows(d);
  assertTrue(r.get(0).startsWith("(No home node widget is installed yet"));assertEquals("Battery",r.get(1));assertEquals("Analog clock / Clock",r.get(2));assertEquals("Digital clock / Clock",r.get(3));assertEquals("Inbox / Mail",r.get(4));assertEquals(17,r.size());assertFalse(d.getListView().getAdapter().isEnabled(0));
  pic(c.get(),d,"widget-list");}}
 @Test public void theHomeNodesWidget_comesFirst()throws Exception{Context x=RuntimeEnvironment.getApplication();few(x);widget(x,"Ronin Launcher","org.ronininc.launcher.phone","Home computer",false,1,0);try(ActivityController<MainActivity> c=home()){AlertDialog d=list(c.get());assertEquals("Home computer / Ronin Launcher",rows(d).get(0));pic(c.get(),d,"widget-list-node");}}
 @Test public void allowed_itStandsThereAtOnce()throws Exception{Context x=RuntimeEnvironment.getApplication();few(x);shadowOf(AppWidgetManager.getInstance(x)).setAllowedToBindAppWidgets(true);try(ActivityController<MainActivity> c=home()){MainActivity a=c.get();pick(list(a),"Analog clock");assertNull("asked again",shadowOf(a).getNextStartedActivity());assertTrue(id(a)>=0);assertEquals(-1,pending(a));assertNotNull(Phone.byText(a.getWindow().getDecorView(),"Edit widget"));}}
 @Test public void firstTime_androidAsks_yes()throws Exception{Context x=RuntimeEnvironment.getApplication();few(x);ShadowAppWidgetManager m=shadowOf(AppWidgetManager.getInstance(x));m.setAllowedToBindAppWidgets(false);try(ActivityController<MainActivity> c=home()){MainActivity a=c.get();pick(list(a),"Digital clock");Intent i=shadowOf(a).getNextStartedActivity();assertEquals(AppWidgetManager.ACTION_APPWIDGET_BIND,i.getAction());int id=i.getIntExtra(AppWidgetManager.EXTRA_APPWIDGET_ID,-1);assertEquals(pending(a),id);ComponentName p=i.getParcelableExtra(AppWidgetManager.EXTRA_APPWIDGET_PROVIDER);assertEquals("com.example.clock",p.getPackageName());
  for(AppWidgetProviderInfo w:AppWidgetManager.getInstance(x).getInstalledProviders())if(w.provider.equals(p))m.addBoundWidget(id,w);
  shadowOf(a).receiveResult(i,Activity.RESULT_OK,new Intent().putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID,id));Phone.idle(300);assertEquals(id,id(a));assertEquals(-1,pending(a));}}
 @Test public void firstTime_androidAsks_no_andAgain()throws Exception{Context x=RuntimeEnvironment.getApplication();few(x);shadowOf(AppWidgetManager.getInstance(x)).setAllowedToBindAppWidgets(false);try(ActivityController<MainActivity> c=home()){MainActivity a=c.get();for(int k=0;k<2;k++){pick(list(a),"Battery");Intent i=shadowOf(a).getNextStartedActivity();assertNotNull("the second try did nothing",i);shadowOf(a).receiveResult(i,Activity.RESULT_CANCELED,null);Phone.idle(300);assertEquals(-1,id(a));assertEquals(-1,pending(a));}}}
 @Test public void homeButton_closesTheList()throws Exception{few(RuntimeEnvironment.getApplication());try(ActivityController<MainActivity> c=home()){AlertDialog d=list(c.get());c.newIntent(new Intent(Intent.ACTION_MAIN));Phone.idle(300);assertFalse("the list still covers Home",d.isShowing());assertEquals(-1,pending(c.get()));assertTrue(list(c.get()).isShowing());}}
 @Test public void noWidgets_saysSo()throws Exception{try(ActivityController<MainActivity> c=home()){AlertDialog d=list(c.get());assertNotNull(Phone.byText(d.getWindow().getDecorView(),"No app on this phone offers a widget yet."));}}
 @Test public void largeText_nothingIsCut()throws Exception{few(RuntimeEnvironment.getApplication());for(String q:new String[]{"w360dp-h640dp-xhdpi","w412dp-h915dp-420dpi","w915dp-h412dp-land-420dpi"})for(float s:new float[]{1f,1.3f,2f}){RuntimeEnvironment.setQualifiers(q);RuntimeEnvironment.setFontScale(s);try(ActivityController<MainActivity> c=home()){AlertDialog d=list(c.get());ListView l=d.getListView();assertTrue(q+" "+s,l.getHeight()>0);for(int i=0;i<l.getChildCount();i++)cut(l.getChildAt(i),q+" x"+s);if(s==2f)pic(c.get(),d,"widget-list-x2-"+q);}}RuntimeEnvironment.setFontScale(1f);}
 static void cut(View v,String where){if(v instanceof ViewGroup){for(int i=0;i<((ViewGroup)v).getChildCount();i++)cut(((ViewGroup)v).getChildAt(i),where);return;}if(!(v instanceof TextView)||v.getVisibility()!=View.VISIBLE)return;TextView t=(TextView)v;assertTrue(where+": "+t.getText()+" needs "+t.getLayout().getHeight()+" has "+t.getHeight(),t.getLayout().getHeight()+t.getPaddingTop()+t.getPaddingBottom()<=t.getHeight());}
}
