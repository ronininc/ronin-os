package org.ronininc.home;
import android.app.*;
import android.content.*;
import android.content.pm.*;
import android.os.*;
import android.view.*;
import android.widget.*;
import java.lang.reflect.Constructor;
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
/** Apps that Android keeps out of its ordinary list: those of a work profile, second copies of an app, and from Android 15 on the ones it archived. */
@RunWith(RobolectricTestRunner.class)
@Config(qualifiers="w412dp-h915dp-420dpi",shadows=HomeAppsStandIn.class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
public class OtherAppsTest {
 static Context x(){return RuntimeEnvironment.getApplication();}
 /** One app the way Android hands it to a Home app. */
 static void offer(UserHandle whose,String name,boolean archived)throws Exception{
  String pkg=pkg(name);ActivityInfo a=new ActivityInfo();a.packageName=pkg;a.name=pkg+".Main";a.nonLocalizedLabel=name;a.exported=true;a.applicationInfo=new ApplicationInfo();a.applicationInfo.packageName=pkg;a.applicationInfo.nonLocalizedLabel=name;a.applicationInfo.uid=whose.hashCode()*100000+10100;if(archived){a.isArchived=true;a.applicationInfo.isArchived=true;}
  Class<?> in=Class.forName("android.content.pm.LauncherActivityInfoInternal");Object internal=null;LauncherActivityInfo li=null;
  for(Constructor<?> k:in.getDeclaredConstructors()){k.setAccessible(true);Class<?>[] p=k.getParameterTypes();if(p.length==0||p[0]!=ActivityInfo.class)continue;Object[] v=new Object[p.length];v[0]=a;for(int i=1;i<p.length;i++)v[i]=p[i]==UserHandle.class?whose:p[i]==boolean.class?(Object)false:p[i]==float.class?(Object)1f:p[i]==int.class?(Object)0:null;internal=k.newInstance(v);break;}
  for(Constructor<?> k:LauncherActivityInfo.class.getDeclaredConstructors()){k.setAccessible(true);Class<?>[] p=k.getParameterTypes();if(!Arrays.asList(p).contains(in))continue;Object[] v=new Object[p.length];boolean fits=true;for(int i=0;i<p.length;i++)if(p[i]==Context.class)v[i]=x();else if(p[i]==in)v[i]=internal;else if(p[i]==UserHandle.class)v[i]=whose;else fits=false;if(fits){li=(LauncherActivityInfo)k.newInstance(v);break;}}
  shadowOf(x().getSystemService(LauncherApps.class)).addActivity(whose,li);}
 static UserHandle work(){shadowOf(x().getSystemService(UserManager.class)).addProfile(0,10,"Work",0x20/* a managed profile */);for(UserHandle u:x().getSystemService(UserManager.class).getUserProfiles())if(!u.equals(android.os.Process.myUserHandle()))return u;throw new AssertionError("no second profile");}
 static ActivityController<MainActivity> open(){Bars.gestures();ActivityController<MainActivity> c=Robolectric.buildActivity(MainActivity.class).setup();Phone.idle(400);return c;}
 static List<ResolveInfo> called(MainActivity a,String name){ArrayList<ResolveInfo> out=new ArrayList<>();for(Object r:(List<?>)field(a,"apps"))if(((ResolveInfo)r).loadLabel(x().getPackageManager()).toString().equals(name))out.add((ResolveInfo)r);return out;}
 static ResolveInfo ofWork(MainActivity a,String name){for(ResolveInfo r:called(a,name))if(r.activityInfo.applicationInfo.uid>=1000000)return r;throw new AssertionError("no work app "+name);}
 static void launch(MainActivity a,ResolveInfo r){call(a,"launch",new Class<?>[]{ResolveInfo.class},r);Phone.idle(100);}
 static List<String> choices(){ListView l=((AlertDialog)ShadowDialog.getLatestDialog()).getListView();ArrayList<String> out=new ArrayList<>();for(int i=0;i<l.getAdapter().getCount();i++)out.add(l.getAdapter().getItem(i).toString());return out;}
 @Before public void fresh(){HomeAppsStandIn.forget();}
 @Test public void workApps_standBesideTheOwners_andOpenInTheirOwnProfile()throws Exception{Phone.installAll(x(),26);UserHandle work=work();offer(work,"Outlook",false);offer(work,"WhatsApp",false);
  try(ActivityController<MainActivity> c=open()){MainActivity a=c.get();assertEquals("Outlook",1,called(a,"Outlook").size());assertEquals("WhatsApp of the owner and of work",2,called(a,"WhatsApp").size());while(shadowOf(a).getNextStartedActivity()!=null){}
   launch(a,ofWork(a,"WhatsApp"));assertEquals("[open "+id("WhatsApp")+" of 10]",HomeAppsStandIn.asked.toString());assertNull("the owner's own copy was opened as well",shadowOf(a).getNextStartedActivity());
   launch(a,called(a,"WhatsApp").get(0)==ofWork(a,"WhatsApp")?called(a,"WhatsApp").get(1):called(a,"WhatsApp").get(0));assertEquals(1,HomeAppsStandIn.asked.size());assertEquals(pkg("WhatsApp"),shadowOf(a).getNextStartedActivity().getComponent().getPackageName());}}
 /** Android has a page for each copy. Asked with the name alone it would show, and delete, the owner's own app. */
 @Test public void holdingAWorkApp_actsOnThatApp()throws Exception{Phone.installAll(x(),26);offer(work(),"WhatsApp",false);
  try(ActivityController<MainActivity> c=open()){MainActivity a=c.get();ResolveInfo r=ofWork(a,"WhatsApp");while(shadowOf(a).getNextStartedActivity()!=null){}
   AppActions.menu(a,r,null,null);Phone.idle(100);List<String> can=choices();assertFalse("it offers to delete the owner's app: "+can,can.contains("Delete app"));assertTrue(can.toString(),can.get(0).startsWith("App info"));assertFalse(can.toString(),can.get(0).contains("built in"));
   ListView l=((AlertDialog)ShadowDialog.getLatestDialog()).getListView();l.performItemClick(null,0,0);Phone.idle(100);assertEquals("[info "+id("WhatsApp")+" of 10]",HomeAppsStandIn.asked.toString());assertNull(shadowOf(a).getNextStartedActivity());
   go(a,1);call(a,"dragTargets",new Class<?>[]{ResolveInfo.class},r);Phone.idle(50);assertNull("it can be dropped on Delete",Phone.byText(a.getWindow().getDecorView(),"Delete app"));assertNotNull(Phone.byText(a.getWindow().getDecorView(),"App info"));}}
 /** The administrator adds an app while Home is in sight. */
 @Test public void aNewWorkApp_appearsByItself()throws Exception{Phone.installAll(x(),26);UserHandle work=work();
  try(ActivityController<MainActivity> c=open()){MainActivity a=c.get();assertEquals(0,called(a,"Teams").size());offer(work,"Teams",false);assertFalse("nobody listens to the other profiles",HomeAppsStandIn.heard.isEmpty());
   for(LauncherApps.Callback l:new ArrayList<>(HomeAppsStandIn.heard))l.onPackageAdded(pkg("Teams"),work);Phone.idle(600);assertEquals("Teams",1,called(a,"Teams").size());go(a,2);go(a,1);
   boolean seen=false;for(int p=1;p<4&&!seen;p++){go(a,p);seen=Phone.byText(a.getWindow().getDecorView(),"Teams")!=null;}assertTrue("no tile for it",seen);}
  assertTrue("still listening after Home was closed",HomeAppsStandIn.heard.isEmpty());}
 /** The six on the first page start with the owner's own phone, messages and camera, not with those of work. */
 @Test public void workApps_doNotTakeTheOwnersPlaces()throws Exception{Phone.installAll(x(),26);UserHandle work=work();for(String s:new String[]{"Phone","Messages","Camera","Chrome","Photos"})offer(work,s,false);
  x().getSharedPreferences("MainActivity",0).edit().putString("order",id("Phone")+"@10\n"+id("Camera")+"@10\n"+id("Messages")+"@10").commit();
  try(ActivityController<MainActivity> c=open()){MainActivity a=c.get();List<ResolveInfo> apps=new ArrayList<>();for(Object r:(List<?>)field(a,"apps"))apps.add((ResolveInfo)r);List<String> six=Favorites.get(a,apps);assertTrue(six.toString(),six.contains(id("Phone"))&&six.contains(id("Camera"))&&six.contains(id("Messages")));for(String s:six.subList(0,3))assertFalse(six.toString(),s.contains("@"));}}
 /** Two apps with one name: only the picture tells them apart, so every list to choose from shows it. */
 @Test public void twoAppsWithOneName_showTheirIcons()throws Exception{Phone.installAll(x(),26);offer(work(),"WhatsApp",false);
  try(ActivityController<SettingsActivity> c=Robolectric.buildActivity(SettingsActivity.class).setup()){SettingsActivity a=c.get();Phone.idle(200);
   for(String row:new String[]{"Favorites home","Left tray","Right tray"}){for(View v:Phone.all(a.getWindow().getDecorView()))if(v.getContentDescription()!=null&&v.getContentDescription().toString().startsWith(row+". ")){v.performClick();break;}Phone.idle(200);
    ListView l=((AlertDialog)ShadowDialog.getLatestDialog()).getListView();int with=0;for(int i=0;i<l.getAdapter().getCount();i++){CharSequence s=(CharSequence)l.getAdapter().getItem(i);if(s.toString().endsWith("WhatsApp")&&s instanceof android.text.Spanned&&((android.text.Spanned)s).getSpans(0,s.length(),android.text.style.ImageSpan.class).length==1)with++;}
    assertEquals(row+": both show a picture",2,with);ShadowDialog.getLatestDialog().dismiss();}}}
 @Test public void aWorkAppInATray_staysAndOpens()throws Exception{Phone.installAll(x(),26);offer(work(),"Outlook",false);x().getSharedPreferences("shortcut_slots",0).edit().putString("left",id("Outlook")+"@10\n"+id("Maps")).commit();
  try(ActivityController<MainActivity> c=open()){MainActivity a=c.get();Phone.byDescription(a,"Unfold left app shortcuts").performClick();Phone.idle(500);View t=Phone.byText(a.getWindow().getDecorView(),"Outlook");assertNotNull("not in the tray",t);((View)t.getParent()).performClick();Phone.idle(100);assertEquals("[open "+id("Outlook")+" of 10]",HomeAppsStandIn.asked.toString());}}
 /** A paused profile, or an app its administrator just took away: a word, no crash. */
 @Test public void aWorkAppThatCannotOpen_saysSo()throws Exception{Phone.installAll(x(),26);offer(work(),"Outlook",false);
  try(ActivityController<MainActivity> c=open()){MainActivity a=c.get();ResolveInfo r=ofWork(a,"Outlook");for(RuntimeException e:new RuntimeException[]{new ActivityNotFoundException("gone"),new SecurityException("paused"),new IllegalStateException("asleep")}){HomeAppsStandIn.refuses=e;ShadowToast.reset();launch(a,r);assertNotNull(e.getMessage(),ShadowToast.getTextOfLatestToast());ShadowToast.reset();AppActions.info(a,r);Phone.idle(50);assertNotNull(e.getMessage(),ShadowToast.getTextOfLatestToast());}}}
 /** Android 15 takes an unused app off the phone but keeps what it saved. The app stays in its place. Android brings one back at a tap only for a
  *  Home that may install apps, and Ronin doesn't ask for that: the tap shows Android's page, with the Restore button. */
 @Test public void anArchivedApp_staysInItsPlace_andLeadsToRestore()throws Exception{if(Build.VERSION.SDK_INT<35)return;Phone.installAll(x(),26);
  try(ActivityController<MainActivity> c=open()){MainActivity a=c.get();List<String> was=order(a);offer(android.os.Process.myUserHandle(),"Spotify",true);Phone.uninstall(x(),"Spotify");Phone.idle(600);
   assertEquals("Spotify",1,called(a,"Spotify").size());assertEquals("its place changed",was,order(a));ResolveInfo r=called(a,"Spotify").get(0);while(shadowOf(a).getNextStartedActivity()!=null){}ShadowToast.reset();
   launch(a,r);Intent page=shadowOf(a).getNextStartedActivity();assertEquals(android.provider.Settings.ACTION_APPLICATION_DETAILS_SETTINGS,page.getAction());assertEquals("package:"+pkg("Spotify"),page.getDataString());assertEquals("Spotify is archived. Restore brings it back.",ShadowToast.getTextOfLatestToast());
   assertEquals("a tap that opened nothing counts as a launch",0,x().getSharedPreferences("favorites_home",0).getInt("count:"+id("Spotify"),0));
   boolean told=false;for(int p=1;p<4&&!told;p++){go(a,p);told=Phone.byDescription(a,"Spotify, archived")!=null;}assertTrue("whoever listens isn't told",told);
   Phone.install(x(),"Spotify",false);ShadowLauncherApps.reset();Phone.announce(x(),"Spotify");Phone.idle(600);assertEquals("back, once",1,called(a,"Spotify").size());assertEquals(was,order(a));launch(a,called(a,"Spotify").get(0));assertEquals(pkg("Spotify"),shadowOf(a).getNextStartedActivity().getComponent().getPackageName());}}
}
