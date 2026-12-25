package org.ronininc.home;
import android.app.*;
import android.content.*;
import android.graphics.*;
import android.text.*;
import android.view.*;
import android.widget.*;
import java.io.*;
import java.util.*;
import org.junit.*;
import org.junit.runner.RunWith;
import org.robolectric.*;
import org.robolectric.android.controller.ActivityController;
import org.robolectric.annotation.*;
import org.robolectric.shadows.*;
import static org.junit.Assert.*;
import static org.ronininc.home.Phone.*;
/** What an owner sees: large text, a pale wallpaper, a phone turned over. Every check passes or fails. */
@RunWith(RobolectricTestRunner.class)
@Config(qualifiers="w412dp-h915dp-420dpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
public class LooksTest {
 static final String[] UPRIGHT={"w360dp-h640dp-xhdpi","w360dp-h780dp-xxhdpi","w412dp-h915dp-420dpi"};static final String LYING="w915dp-h412dp-land-420dpi";
 static final boolean PICTURES=Boolean.getBoolean("pictures");
 static ActivityController<MainActivity> open(String q,float font){RuntimeEnvironment.setQualifiers(q);RuntimeEnvironment.setFontScale(font);Bars.gestures();Phone.installAll(RuntimeEnvironment.getApplication(),26);Phone.install(RuntimeEnvironment.getApplication(),"Ronin Settings",false);ActivityController<MainActivity> c=Robolectric.buildActivity(MainActivity.class).setup();Phone.idle(400);return c;}
 static void picture(MainActivity a,String name){if(PICTURES)Phone.shot(a,name);}
 static void look(MainActivity a)throws Exception{AppLooks.reader.submit(()->{}).get();Phone.idle(100);}
 /** No line of a name ends inside a word, and nothing Ronin wrote itself ends in dots. */
 static void words(Activity a,String where){for(View v:Phone.all(a.getWindow().getDecorView()))if(v instanceof TextView&&v.isShown()&&v.getWidth()>0){TextView t=(TextView)v;Layout l=t.getLayout();if(l==null||t.getText().length()==0)continue;String s=t.getText().toString();List<String> parts=GridFit.pieces(s);
   for(int i=0;i<Math.min(l.getLineCount(),t.getMaxLines())-1;i++){int end=l.getLineEnd(i);boolean fine=false;int at=0;for(String p:parts){at=s.indexOf(p,at)+p.length();if(s.substring(Math.min(at,end),Math.max(at,end)).trim().isEmpty())fine=true;}assertTrue(where+": \""+s+"\" is cut after \""+s.substring(0,end)+"\"",fine);}
   int seen=Math.min(l.getLineCount(),t.getMaxLines()),room=t.getHeight()-t.getCompoundPaddingTop()-t.getCompoundPaddingBottom();if(!(t instanceof EditText))assertTrue(where+": \""+s+"\" needs "+(l.getLineBottom(seen-1)-l.getLineTop(0))+" and has "+room+" in height",l.getLineBottom(seen-1)-l.getLineTop(0)<=room+1);
   if(List.of("Mission Command","Phone","Messages","Browser","Camera","Edit","Search").contains(s))assertEquals(where+": \""+s+"\" ends in dots",0,l.getEllipsisCount(0));}}
 @Test public void largeText_neverCutsAWordInTwo(){for(String q:UPRIGHT)for(float f:new float[]{1f,1.3f,1.5f,2f})try(ActivityController<MainActivity> c=open(q,f)){MainActivity a=c.get();words(a,q+" text "+f+" home");picture(a,"text"+f+"-"+q+"-1-home");go(a,1);words(a,q+" text "+f+" apps");picture(a,"text"+f+"-"+q+"-2-apps");}}
 @Test public void largeText_onItsSide(){for(float f:new float[]{1f,2f})try(ActivityController<MainActivity> c=open(LYING,f)){MainActivity a=c.get();words(a,"lying text "+f+" home");picture(a,"text"+f+"-lying-1-home");go(a,1);words(a,"lying text "+f+" apps");picture(a,"text"+f+"-lying-2-apps");}}
 @Test public void normalText_staysItsSize(){try(ActivityController<MainActivity> c=open(UPRIGHT[2],1f)){MainActivity a=c.get();go(a,1);TextView t=(TextView)Phone.byText(Phone.byDescription(a,"Calendar"),"Calendar");assertEquals(12*a.getResources().getDisplayMetrics().scaledDensity,t.getTextSize(),.6f);}}
 /** Upright, at any text size: a name in an outer column ends beside the handle, never under it. */
 @Test public void upright_noNameOrIconUnderAHandle(){StringBuilder bad=new StringBuilder();int seen=0;for(String q:UPRIGHT)for(float f:new float[]{1f,1.3f,2f}){RuntimeEnvironment.setQualifiers(q);RuntimeEnvironment.setFontScale(f);Bars.gestures();Context x=RuntimeEnvironment.getApplication();for(String n:new String[]{"Authenticator","Calculators","Digital Wellbeing","Messages","Play Services Info","Contacts","Screenshots","Settings","Voice Recorder"})for(String k:new String[]{""," 2"," 3"})Phone.install(x,n+k,true);
   try(ActivityController<MainActivity> c=Robolectric.buildActivity(MainActivity.class).setup()){MainActivity a=c.get();Phone.idle(300);go(a,1);Rect l=Phone.at((View)field(a,"leftHandle")),r=Phone.at((View)field(a,"rightHandle"));for(View v:Phone.all((View)field(a,"pager")))if(v instanceof FitTile&&v.isShown()){Rect at=Phone.at(v);if(at.right<=0||at.left>=a.getWindow().getDecorView().getWidth())continue;seen++;
     TextView t=(TextView)((ViewGroup)v).getChildAt(1);Rect name=Phone.at(t);float wide=0;for(int i=0;i<Math.min(t.getMaxLines(),t.getLayout().getLineCount());i++)wide=Math.max(wide,t.getLayout().getLineMax(i));int mid=name.centerX();name.left=Math.round(mid-wide/2);name.right=Math.round(mid+wide/2);for(Rect h:new Rect[]{l,r})if(Rect.intersects(name,h)||Rect.intersects(Phone.at(((ViewGroup)v).getChildAt(0)),h))bad.append("\n").append(q).append(" text ").append(f).append(": ").append(t.getText()).append(" ").append(name).append(" under ").append(h);}}}
   RuntimeEnvironment.setFontScale(1f);assertTrue("tiles seen: "+seen,seen>60);assertEquals("",bad.toString());}
 /** Who never swipes up finds search too: a button beside the page dots, on every page and at every size. */
 @Test public void search_hasAButtonOnEveryPage(){for(String q:new String[]{"w320dp-h568dp-xhdpi",UPRIGHT[0],UPRIGHT[2],LYING,"w1280dp-h752dp-land-xhdpi"})for(float f:new float[]{1f,2f})try(ActivityController<MainActivity> c=open(q,f)){MainActivity a=c.get();View d=a.getWindow().getDecorView();float den=a.getResources().getDisplayMetrics().density;
   for(int pg=0;pg<2;pg++){go(a,pg);View s=Phone.byDescription(a,"Search apps");assertNotNull(q+" text "+f+", page "+pg+": no search button",s);Rect r=Phone.at(s);assertTrue(q+" text "+f+": search button "+r,r.width()>=40*den&&r.height()>=30*den&&r.left>=0&&r.right<=d.getWidth()&&r.bottom<=d.getHeight());
     for(String o:new String[]{"Open Phone","Open Messages","Open Browser","Open Camera","Favorites home page","App page 1","Unfold left app shortcuts","Unfold right app shortcuts"}){Rect x=Phone.at(Phone.byDescription(a,o));assertFalse(q+" text "+f+": search "+r+" lies on "+o+" "+x,Rect.intersects(r,x));}}
   picture(a,"search-button-"+q+"-text"+f);Phone.byDescription(a,"Search apps").performClick();Phone.idle(300);assertTrue("search did not open",(Boolean)field(a,"searching"));assertTrue("no writing field",((EditText)field(a,"searchField")).hasFocus());}}
 /** Many apps and large text make many pages. All their dots stay on the screen, beside each other. */
 @Test public void dots_ofManyPagesStayOnTheScreen(){for(String q:new String[]{UPRIGHT[0],LYING}){RuntimeEnvironment.setQualifiers(q);RuntimeEnvironment.setFontScale(2f);Bars.gestures();Phone.installAll(RuntimeEnvironment.getApplication(),180);try(ActivityController<MainActivity> c=Robolectric.buildActivity(MainActivity.class).setup()){Phone.idle(900);MainActivity a=c.get();ViewGroup dots=(ViewGroup)field(a,"indicators");int w=a.getWindow().getDecorView().getWidth(),end=0;assertTrue(q+": only "+dots.getChildCount()+" pages",dots.getChildCount()>12);
   for(int i=0;i<dots.getChildCount();i++){Rect r=Phone.at(dots.getChildAt(i));assertTrue(q+": dot "+(i+1)+" of "+dots.getChildCount()+" at "+r+" on a screen "+w+" wide",r.left>=end&&r.right<=w&&r.width()>0);end=r.right;}
   for(int pg=0;pg<3;pg++){go(a,pg);View hit=dots.getChildAt(pg),lit=(View)hit.getTag();assertTrue(q+": the bright dot is "+lit.getWidth()*lit.getScaleX()+" wide in a room of "+hit.getWidth(),lit.getWidth()*lit.getScaleX()<=hit.getWidth());}go(a,1);picture(a,"many-pages-"+q);}}}
 /** The words in the dock keep a little distance to the edge of their button, also at double text size. */
 @Test public void dock_wordsStayInsideTheirButtons(){StringBuilder bad=new StringBuilder();for(String q:new String[]{"w320dp-h568dp-xhdpi",UPRIGHT[0],UPRIGHT[2],LYING})for(float f:new float[]{1f,1.3f,2f})try(ActivityController<MainActivity> c=open(q,f)){MainActivity a=c.get();float den=a.getResources().getDisplayMetrics().density;for(String n:new String[]{"Phone","Messages","Browser","Camera"}){ViewGroup b=(ViewGroup)Phone.byDescription(a,"Open "+n);TextView t=(TextView)b.getChildAt(1);float free=(b.getWidth()-t.getLayout().getLineMax(0))/2/den;if(free<2.5f||t.getLayout().getLineCount()>1||t.getLayout().getEllipsisCount(0)>0)bad.append("\n").append(q).append(" text ").append(f).append(": ").append(n).append(" has ").append(free).append(" dp on each side");}}assertEquals("",bad.toString());}
 static WindowInsets bars(int left,int right){Insets i=Insets.of(left,63,right,0);return new WindowInsets.Builder().setInsets(WindowInsets.Type.systemBars(),i).setInsetsIgnoringVisibility(WindowInsets.Type.systemBars(),i).build();}
 /** Turned from one side to the other, Android sends new edges and nothing else: no redraw, no new screen. */
 @Test public void handlesAndTray_moveWhenThePhoneIsTurnedOver(){try(ActivityController<MainActivity> c=open(LYING,1f)){MainActivity a=c.get();View root=(View)field(a,"root"),left=(View)field(a,"leftHandle"),right=(View)field(a,"rightHandle"),decor=a.getWindow().getDecorView();float den=a.getResources().getDisplayMetrics().density;
   for(int[] e:new int[][]{{0,126},{126,0},{0,126},{0,0}}){root.dispatchApplyWindowInsets(bars(e[0],e[1]));Phone.idle(100);Rect l=Phone.at(left),r=Phone.at(right);String w=" with edges "+e[0]+" and "+e[1];
     assertTrue("left handle lies on the edge"+w+": "+l,l.left>=e[0]&&l.left<=e[0]+5*den);LinearLayout dock=(LinearLayout)((ViewGroup)root).getChildAt(1);assertTrue("right handle lies on the dock"+w+": "+r+" "+Phone.at(dock),r.right<=Phone.at(dock).left&&r.right>=Phone.at(dock).left-8*den);}
   call(a,"openTray",new Class<?>[]{String.class},"left");Phone.idle(400);View panel=(View)((View)field(a,"tray")).getTag();root.dispatchApplyWindowInsets(bars(126,0));Phone.idle(100);assertTrue("open tray under the buttons "+Phone.at(panel),Phone.at(panel).left>=126);picture(a,"tray-lying-left");call(a,"closeTray",new Class<?>[]{boolean.class},false);
   call(a,"openTray",new Class<?>[]{String.class},"right");Phone.idle(400);panel=(View)((View)field(a,"tray")).getTag();root.dispatchApplyWindowInsets(bars(0,126));Phone.idle(100);assertTrue("open tray under the buttons "+Phone.at(panel),Phone.at(panel).right<=decor.getWidth()-126);}}
 @Test public void onItsSide_theRightHandleLeavesNamesAndIconsFree(){try(ActivityController<MainActivity> c=open(LYING,1f)){MainActivity a=c.get();go(a,1);Rect l=Phone.at((View)field(a,"leftHandle")),r=Phone.at((View)field(a,"rightHandle"));int seen=0;for(View v:Phone.all((View)field(a,"pager")))if(v instanceof FitTile&&v.isShown()){Rect at=Phone.at(v);if(at.right<=0||at.left>=a.getWindow().getDecorView().getWidth())continue;seen++;TextView t=(TextView)((ViewGroup)v).getChildAt(1);Rect name=Phone.at(t);float wide=0;for(int i=0;i<t.getLayout().getLineCount();i++)wide=Math.max(wide,t.getLayout().getLineWidth(i));int mid=name.centerX();name.left=Math.round(mid-wide/2);name.right=Math.round(mid+wide/2);
     for(Rect h:new Rect[]{l,r}){assertFalse(v.getContentDescription()+" name "+name+" under the handle "+h,Rect.intersects(name,h));assertFalse(v.getContentDescription()+" icon under the handle",Rect.intersects(Phone.at(((ViewGroup)v).getChildAt(0)),h));}}assertTrue("tiles seen: "+seen,seen>=8);}}
 static void photo(int top,int bottom)throws Exception{Context x=RuntimeEnvironment.getApplication();Bitmap b=Bitmap.createBitmap(540,1200,Bitmap.Config.ARGB_8888);Canvas k=new Canvas(b);k.drawColor(bottom);Paint p=new Paint();p.setColor(top);k.drawRect(0,0,540,400,p);File f=new File(x.getFilesDir(),"home-wallpaper.jpg");try(FileOutputStream o=new FileOutputStream(f)){b.compress(Bitmap.CompressFormat.JPEG,92,o);}f.setLastModified(1000L*(1+(top&0xffff)+(bottom&0xffff)));}
 static int ground(MainActivity a){return ((android.graphics.drawable.ColorDrawable)((View)field(a,"root")).getBackground()).getColor();}
 @Test public void paleWallpaper_getsAVeil_aDarkOneNone()throws Exception{
  photo(0xff101010,0xff080808);try(ActivityController<MainActivity> c=open(UPRIGHT[2],1f)){look(c.get());assertEquals("over a dark photo",0,ground(c.get())>>>24);}
  photo(0xffdfe4f0,0xff101010);try(ActivityController<MainActivity> c=open(UPRIGHT[2],1f)){MainActivity a=c.get();look(a);assertTrue("over a pale sky: "+(ground(a)>>>24),ground(a)>>>24>100);picture(a,"veil-pale-1-home");call(a,"search",new Class<?>[]{});assertTrue("search too",ground(a)>>>24>100);call(a,"home",new Class<?>[]{boolean.class,int.class},false,0);
   a.getSharedPreferences("appearance",0).edit().putBoolean("veil",false).apply();c.pause().resume();Phone.idle(200);assertEquals("switched off in Settings",0,ground(a)>>>24);picture(a,"veil-pale-2-off");a.getSharedPreferences("appearance",0).edit().remove("veil").apply();}
  try(ActivityController<MainActivity> c=open(UPRIGHT[2],1f)){assertTrue("the next start knows it at once",ground(c.get())>>>24>100);}
  photo(0xff101010,0xff080808);try(ActivityController<MainActivity> c=open(UPRIGHT[2],1f)){look(c.get());assertEquals("a new dark photo takes it away",0,ground(c.get())>>>24);}
  WallpaperStore.clear(RuntimeEnvironment.getApplication());}
 static int over(WallpaperColors w)throws Exception{PaperStandIn.colors=w;try(ActivityController<MainActivity> c=open(UPRIGHT[2],1f)){look(c.get());return ground(c.get())>>>24;}finally{PaperStandIn.colors=null;}}
 /** The standard wallpaper of the Android these checks run on. That of 15 and 16 is black, but white behind the first two rows of names. */
 static Bitmap standard()throws Exception{return BitmapFactory.decodeResource(android.content.res.Resources.getSystem(),Class.forName("com.android.internal.R$drawable").getField("default_wallpaper").getInt(null));}
 /** The pink one of Android 12 phones as stripes, each color with its share of a thousand. The three main colors Android names are dark, the picture is not. */
 static final int[] PINK={0x441951,43,0x963b73,71,0xb1537f,67,0xbc5e88,69,0xd37f9d,80,0xdd8eac,83,0xe195b4,85,0xe79ebb,76,0xeba3bc,72,0xe8a6c1,32,0xeaa6c0,86,0xeca6be,80,0xeca8c0,70,0xedaac1,86};
 static Bitmap stripes(int... colorsAndShares){Bitmap b=Bitmap.createBitmap(100,1000,Bitmap.Config.ARGB_8888);Canvas k=new Canvas(b);Paint p=new Paint();int y=0;for(int i=0;i<colorsAndShares.length;i+=2){p.setColor(0xff000000|colorsAndShares[i]);k.drawRect(0,y,100,y+=colorsAndShares[i+1],p);}return b;}
 /** White names had 1.9 to 1 on the pink one and 1.2 to 1 on the white part of the black one. */
 @Test @Config(shadows=PaperStandIn.class) public void onAndroidsOwnWallpapers_namesCanBeReadEverywhere()throws Exception{
  Bitmap phone=standard();RuntimeEnvironment.setQualifiers("w800dp-h1280dp-xhdpi");Bitmap tablet=standard();assertTrue("the tablet has its own",tablet.getWidth()>phone.getWidth());int n=0;
  for(Bitmap b:new Bitmap[]{phone,tablet,stripes(PINK)}){n++;int black=over(WallpaperColors.fromBitmap(b)),weak=0,faint=0;int[] dots=new int[b.getWidth()*b.getHeight()];b.getPixels(dots,0,b.getWidth(),0,0,b.getWidth(),b.getHeight());
   for(int d:dots){int seen=0xff000000;for(int i=0;i<3;i++)seen|=Math.round((d>>(8*i)&255)*(255-black)/255f)<<(8*i);double contrast=1.05/(WallpaperPolicy.brightness(seen)+.05);if(contrast<3)faint++;if(contrast<3.5)weak++;}
   String with=" of "+dots.length+" dots with "+black+" of 255 black";assertTrue("wallpaper "+n+": white has less than 3 to 1 on "+faint+with,faint*1000L<=dots.length);assertTrue("wallpaper "+n+": white has less than 3.5 to 1 on "+weak+with,weak*50L<=dots.length);assertTrue("wallpaper "+n+" too dark: "+black,black<=128);}}
 @Test @Config(shadows=PaperStandIn.class) public void onlyAPaleWallpaper_isDarkened()throws Exception{
  Bitmap plain=Bitmap.createBitmap(90,200,Bitmap.Config.ARGB_8888);plain.eraseColor(0xff101010);assertEquals("a black one stays as it is",0,over(WallpaperColors.fromBitmap(plain)));
  plain.eraseColor(0xfff6f6f6);assertTrue("a white one gets the most",over(WallpaperColors.fromBitmap(plain))>=120);
  plain.eraseColor(0xff101010);new Canvas(plain).drawRect(0,0,90,16,new Paint(){{setColor(0xffffffff);}});assertEquals("a dark one with a small white strip stays as it is",0,over(WallpaperColors.fromBitmap(plain)));}
 /** A moving wallpaper names its colors itself and has no full list: then its main colors and Android's own verdict count. */
 @Test @Config(shadows=PaperStandIn.class) public void movingWallpaper_isJudgedByWhatItSays()throws Exception{
  Color dark=Color.valueOf(0xff201030),pale=Color.valueOf(0xfff0e8e0),red=Color.valueOf(0xffad4579);
  assertEquals("dark",0,over(new WallpaperColors(dark,null,null)));assertTrue("one pale color",over(new WallpaperColors(dark,pale,null))>=110);
  assertTrue("not dark, says Android",over(new WallpaperColors(red,null,null,0))>=35);assertTrue("fit for black letters, says Android",over(new WallpaperColors(red,null,null,WallpaperColors.HINT_SUPPORTS_DARK_TEXT))>=100);assertEquals("dark, says Android",0,over(new WallpaperColors(red,null,null,WallpaperColors.HINT_SUPPORTS_DARK_THEME)));}
 @Test public void settings_haveNoPaleBox_andTheVeilSwitch(){Bars.gestures();try(ActivityController<SettingsActivity> c=Robolectric.buildActivity(SettingsActivity.class).setup()){SettingsActivity a=c.get();Phone.idle(200);assertFalse(Phone.first(a,ScrollView.class).getDefaultFocusHighlightEnabled());View row=Phone.byText(a.getWindow().getDecorView(),"Pale wallpaper");assertNotNull(row);while(!row.isClickable())row=(View)row.getParent();row.performClick();Phone.idle(100);assertFalse(a.getSharedPreferences("appearance",0).getBoolean("veil",true));}}
}
