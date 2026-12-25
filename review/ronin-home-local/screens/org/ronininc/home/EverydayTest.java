package org.ronininc.home;
import android.app.*;
import android.content.*;
import android.graphics.*;
import android.text.InputType;
import android.view.*;
import android.view.inputmethod.EditorInfo;
import android.widget.*;
import java.io.*;
import java.util.*;
import org.junit.*;
import org.junit.runner.RunWith;
import org.robolectric.*;
import org.robolectric.android.controller.ActivityController;
import org.robolectric.annotation.*;
import org.robolectric.shadows.*;
import org.ronininc.input.RoninInputMethodService;
import static org.junit.Assert.*;
import static org.robolectric.Shadows.shadowOf;
import static org.ronininc.home.Phone.*;
/** A day with Ronin Home: opening, moving, leaving, coming back, writing. Every check passes or fails. */
@RunWith(RobolectricTestRunner.class)
@Config(qualifiers="w412dp-h915dp-420dpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
public class EverydayTest {
 static ActivityController<MainActivity> start(int apps){Bars.gestures();Phone.installAll(RuntimeEnvironment.getApplication(),apps);ActivityController<MainActivity> c=Robolectric.buildActivity(MainActivity.class).setup();Phone.idle(400);return c;}
 static View window(Activity a){return a.getWindow().getDecorView();}
 @Test public void theDock_opensItsFourApps(){try(ActivityController<MainActivity> c=start(26)){MainActivity a=c.get();
  String[][] dock={{"Phone",Intent.ACTION_DIAL,null},{"Messages",Intent.ACTION_MAIN,Intent.CATEGORY_APP_MESSAGING},{"Browser",Intent.ACTION_MAIN,Intent.CATEGORY_APP_BROWSER},{"Camera",android.provider.MediaStore.INTENT_ACTION_STILL_IMAGE_CAMERA,null}};
  for(String[] d:dock){Phone.byDescription(a,"Open "+d[0]).performClick();Phone.idle();Intent i=shadowOf(a).getNextStartedActivity();assertNotNull(d[0]+" opens nothing",i);assertEquals(d[0],d[1],i.getAction());if(d[2]!=null)assertTrue(d[0]+" "+i,i.getSelector()!=null&&i.getSelector().hasCategory(d[2]));assertTrue(d[0]+" would open inside Home",(i.getFlags()&Intent.FLAG_ACTIVITY_NEW_TASK)!=0);}}}
 /** Held at the edge the page turns. Away from the edge it stays, and that is where the app goes. All others keep their order. */
 @Test public void anApp_canBeCarriedToTheNextPage(){try(ActivityController<MainActivity> c=start(60)){MainActivity a=c.get();go(a,1);List<String> was=order(a);int per=Phone.first(a,HomePager.class).getWidth();Object l=hold(a,"Calendar");
  drag(a,DragEvent.ACTION_DRAG_LOCATION,window(a).getWidth()-5,1200,l);Phone.idle(500);assertEquals("the page did not turn",2,page(a));drag(a,DragEvent.ACTION_DRAG_LOCATION,window(a).getWidth()/2f,1200,l);Phone.idle(1500);assertEquals("it went on turning",2,page(a));
  int from=order(a).indexOf("calendar");drop(a,l,window(a).getWidth()/2f,1200);int to=order(a).indexOf("calendar");assertTrue("moved from "+from+" to "+to,to>from);assertEquals(2,page(a));List<String> others=order(a);others.remove("calendar");was.remove("calendar");assertEquals("the others changed places",was,others);
  View t=Phone.byDescription(a,"Calendar");Rect r=Phone.at(t);assertTrue("it is not on the page shown: "+r,r.left>=0&&r.right<=window(a).getWidth());}}
 @Test public void anAppThatCameWithThePhone_hasNoDelete(){try(ActivityController<MainActivity> c=start(26)){MainActivity a=c.get();go(a,1);hold(a,"Chrome");assertNull(Phone.byText(window(a),"Delete app"));assertNotNull(Phone.byText(window(a),"App info"));}}
 /** The apps stand by name until the person moves one. From then on their order stays, and a new app comes last. */
 @Test public void newAndRemovedApps_leaveThePersonsOrderAlone(){try(ActivityController<MainActivity> c=start(60)){MainActivity a=c.get();go(a,2);List<String> was=order(a);Phone.uninstall(a,"Maps");Phone.idle(600);was.remove("maps");assertEquals(was,order(a));assertEquals("the page jumped",2,page(a));
  Phone.install(a,"Aardvark",false);Phone.announce(a,"Aardvark");Phone.idle(600);assertEquals("by name",1,order(a).indexOf("aardvark"));
  go(a,1);Object l=hold(a,"Calendar");Rect r=Phone.at(Phone.byDescription(a,"Calculator"));drop(a,l,r.centerX(),r.centerY());was=order(a);assertTrue("nothing moved: "+was,was.indexOf("calendar")<was.indexOf("calculator"));
  Phone.install(a,"Abacus",false);Phone.announce(a,"Abacus");Phone.idle(600);was.add("abacus");assertEquals("the person's order",was,order(a));assertEquals("the page jumped",1,page(a));}}
 @Test public void aPhoneWithNoOtherApps_works(){try(ActivityController<MainActivity> c=start(0)){MainActivity a=c.get();assertNotNull(Phone.byDescription(a,"Open Phone"));go(a,1);assertNotNull("no way into the settings",Phone.byText(window(a),"Ronin Settings"));}}
 /** Back goes to the first page. There it does nothing when Ronin is the phone's Home; tried out as an ordinary app it leaves. */
 @Test public void back_goesToTheFirstPage(){for(boolean home:new boolean[]{true,false})try(ActivityController<MainActivity> c=start(60)){MainActivity a=c.get();ShadowRoleManager r=shadowOf((android.app.role.RoleManager)a.getSystemService(android.app.role.RoleManager.class));r.addAvailableRole(android.app.role.RoleManager.ROLE_HOME);if(home)r.addHeldRole(android.app.role.RoleManager.ROLE_HOME);else r.removeHeldRole(android.app.role.RoleManager.ROLE_HOME);
  go(a,2);a.onBackPressed();Phone.idle(500);assertEquals(0,page(a));assertFalse(a.isFinishing());a.onBackPressed();Phone.idle(200);assertEquals(home?"Home closed itself":"no way back out",!home,a.isFinishing());}}
 /** Back from an app that search opened: the search is still there. The home button always means the first page. */
 @Test public void search_isStillThereAfterBack_andHomeClosesIt(){try(ActivityController<MainActivity> c=start(26)){MainActivity a=c.get();call(a,"search",new Class<?>[]{});Phone.idle(300);Phone.first(a,EditText.class).setText("cam");Phone.idle();Phone.byDescription(a,"Camera").performClick();Phone.idle();assertEquals(Phone.pkg("Camera"),shadowOf(a).getNextStartedActivity().getComponent().getPackageName());
  c.pause().stop();Phone.idle(100);c.restart().start().resume();Phone.idle(400);assertTrue(searching(a));assertEquals("cam",Phone.first(a,EditText.class).getText().toString());c.newIntent(new Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_HOME));Phone.idle(500);assertFalse("the home button left search open",searching(a));assertEquals(0,page(a));}}
 @Test public void aFullTray_fitsOnSmallPhones(){for(String q:new String[]{"w320dp-h568dp-xhdpi","w360dp-h640dp-xhdpi","w800dp-h360dp-land-xhdpi"})for(float f:new float[]{1f,2f}){RuntimeEnvironment.setQualifiers(q);RuntimeEnvironment.setFontScale(f);try(ActivityController<MainActivity> c=start(26)){MainActivity a=c.get();a.getSharedPreferences("shortcut_slots",0).edit().putString("left",Phone.id("Gmail")+"\n"+Phone.id("Maps")+"\n"+Phone.id("Spotify")+"\n"+Phone.id("Notes")).commit();Phone.byDescription(a,"Unfold left app shortcuts").performClick();Phone.idle(500);
  Rect e=Phone.at(Phone.byText(window(a),"Edit shortcuts"));float den=a.getResources().getDisplayMetrics().density;assertTrue(q+" text "+f+": Edit shortcuts "+e+" in a window "+window(a).getWidth()+" by "+window(a).getHeight(),e.left>=0&&e.right<=window(a).getWidth()&&e.bottom<=window(a).getHeight()&&e.height()>=44*den);}}RuntimeEnvironment.setFontScale(1f);}
 @Test public void anOwnPhoto_fillsTheWholeScreen()throws Exception{Context x=RuntimeEnvironment.getApplication();Bitmap b=Bitmap.createBitmap(900,1900,Bitmap.Config.ARGB_8888);b.eraseColor(0xff3f6f4f);try(OutputStream o=new FileOutputStream(new File(x.getFilesDir(),"home-wallpaper.jpg"))){b.compress(Bitmap.CompressFormat.JPEG,95,o);}
  try(ActivityController<MainActivity> c=start(26)){MainActivity a=c.get();View d=window(a);Bitmap s=Bitmap.createBitmap(d.getWidth(),d.getHeight(),Bitmap.Config.ARGB_8888);d.draw(new Canvas(s));for(int[] p:new int[][]{{2,2},{d.getWidth()-3,2},{2,d.getHeight()-3},{d.getWidth()-3,d.getHeight()-3}}){int v=s.getPixel(p[0],p[1]);assertTrue("no photo at "+p[0]+", "+p[1]+": "+Integer.toHexString(v),Color.green(v)>Color.red(v)*1.3f&&Color.green(v)>Color.blue(v)*1.2f);}}finally{WallpaperStore.clear(x);}}
 /** The keyboard in portrait, on its side and on a narrow phone: every label fits its key, and enough of the app stays in sight. */
 @Test public void theKeyboard_fitsEveryPhone()throws Exception{int text=InputType.TYPE_CLASS_TEXT;
  keys("w412dp-h915dp-420dpi",text,.42f);keys("w412dp-h915dp-420dpi",text,.42f,"Switch letters and symbols");keys("w412dp-h915dp-420dpi",text,.42f,"Emoji and GIF");keys("w412dp-h915dp-420dpi",InputType.TYPE_CLASS_PHONE,.42f);keys("w320dp-h568dp-xhdpi",text,.5f);keys("w320dp-h693dp-xxhdpi",text,.42f);keys("w915dp-h412dp-land-420dpi",text,.55f);keys("w915dp-h412dp-land-420dpi",text,.55f,"Emoji and GIF");keys("w800dp-h1280dp-xhdpi",text,.42f);}
 static void keys(String phone,int type,float most,String... then)throws Exception{RuntimeEnvironment.setQualifiers(phone);Activity a=Robolectric.buildActivity(Activity.class).setup().get();RoninInputMethodService k=Robolectric.buildService(RoninInputMethodService.class).get();View pad=k.onCreateInputView();EditorInfo e=new EditorInfo();e.inputType=type;k.onStartInputView(e,false);
  FrameLayout f=new FrameLayout(a);f.addView(pad,new FrameLayout.LayoutParams(-1,-2,Gravity.BOTTOM));a.setContentView(f);Phone.idle(100);String where=phone+" "+Arrays.toString(then);
  for(String t:then){boolean hit=false;for(View v:Phone.all(pad))if(t.contentEquals(String.valueOf(v.getContentDescription()))){v.performClick();hit=true;break;}assertTrue(where+": no key "+t,hit);Phone.idle(100);}
  int seen=0;float den=a.getResources().getDisplayMetrics().density;for(View v:Phone.all(pad))if(v instanceof TextView&&v.isClickable()&&v.isShown()){seen++;android.text.Layout x=((TextView)v).getLayout();String n=where+": \""+((TextView)v).getText()+"\"";assertTrue(n+" does not fit its key",x==null||x.getLineCount()<=1&&x.getHeight()<=v.getHeight()&&x.getEllipsisCount(0)==0);assertTrue(n+" is only "+v.getWidth()/den+" dp wide",v.getWidth()>=24*den);}
  assertTrue(where+": only "+seen+" keys",seen>=5);assertTrue(where+": the keyboard takes "+pad.getHeight()+" of "+f.getHeight(),pad.getHeight()<=most*f.getHeight());}
}
