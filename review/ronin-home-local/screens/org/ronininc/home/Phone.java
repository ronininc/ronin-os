package org.ronininc.home;
import android.app.*;
import android.content.*;
import android.content.pm.*;
import android.graphics.*;
import android.graphics.drawable.*;
import android.os.*;
import android.view.*;
import android.widget.*;
import java.io.*;
import java.lang.reflect.*;
import java.util.*;
import org.robolectric.*;
import org.robolectric.shadows.*;
import static org.robolectric.Shadows.shadowOf;

/** A pretend phone: installed apps with icons, touches, drags and pictures of the real screens. */
final class Phone {
 static final String[] APPS={"Calculator","Calendar","Camera","Chrome","Clock","Contacts","Drive","Files","Gmail","Google","Maps","Messages","Notes","Phone","Photos","Play Store","Recorder","Safety","Settings","Spotify","Telegram","Translate","WhatsApp","YouTube","YT Music","Wallet"};
 static final List<String> BUILT_IN=List.of("Camera","Chrome","Phone","Messages","Settings","Clock","Photos","Files","Contacts");
 static String pkg(String name){return "com.example."+name.toLowerCase(Locale.ROOT).replace(" ","");}
 static String id(String name){return pkg(name)+"/"+pkg(name)+".Main";}
 static int next=0x7f990000;
 static void install(Context c,String name,boolean system){
  ShadowPackageManager pm=shadowOf(c.getPackageManager());String p=pkg(name);
  PackageInfo pi=new PackageInfo();pi.packageName=p;pi.applicationInfo=new ApplicationInfo();pi.applicationInfo.packageName=p;pi.applicationInfo.name=name;pi.applicationInfo.nonLocalizedLabel=name;pi.applicationInfo.flags=ApplicationInfo.FLAG_INSTALLED|(system?ApplicationInfo.FLAG_SYSTEM:0);
  int icon=next++;pi.applicationInfo.icon=icon;
  ActivityInfo a=new ActivityInfo();a.packageName=p;a.name=p+".Main";a.exported=true;a.nonLocalizedLabel=name;a.applicationInfo=pi.applicationInfo;a.icon=icon;
  pm.installPackage(pi);pm.addOrUpdateActivity(a);ComponentName cn=new ComponentName(p,p+".Main");
  IntentFilter f=new IntentFilter(Intent.ACTION_MAIN);f.addCategory(Intent.CATEGORY_LAUNCHER);
  try{pm.addIntentFilterForActivity(cn,f);}catch(Exception e){throw new RuntimeException(e);}
  pm.addDrawableResolution(p,icon,icon(c,name));
 }
 static void uninstall(Context c,String name){shadowOf(c.getPackageManager()).removeActivity(new ComponentName(pkg(name),pkg(name)+".Main"));shadowOf(c.getPackageManager()).removePackage(pkg(name));c.sendBroadcast(new Intent(Intent.ACTION_PACKAGE_REMOVED,android.net.Uri.parse("package:"+pkg(name))));}
 static void announce(Context c,String name){c.sendBroadcast(new Intent(Intent.ACTION_PACKAGE_ADDED,android.net.Uri.parse("package:"+pkg(name))));}
 static Drawable icon(Context c,String name){
  int s=192;Bitmap b=Bitmap.createBitmap(s,s,Bitmap.Config.ARGB_8888);Canvas k=new Canvas(b);Paint p=new Paint(Paint.ANTI_ALIAS_FLAG);
  float hue=Math.abs(name.hashCode())%360;p.setColor(Color.HSVToColor(new float[]{hue,.62f,.86f}));k.drawCircle(s/2f,s/2f,s/2f-6,p);
  p.setColor(Color.WHITE);p.setTextSize(96);p.setTextAlign(Paint.Align.CENTER);p.setFakeBoldText(true);k.drawText(name.substring(0,1),s/2f,s/2f+34,p);
  return new BitmapDrawable(c.getResources(),b);
 }
 static void installAll(Context c,int n){for(int i=0;i<n;i++){String base=APPS[i%APPS.length];install(c,i<APPS.length?base:base+" "+(i/APPS.length+1),i<APPS.length&&BUILT_IN.contains(base));}}
 static void idle(){shadowOf(Looper.getMainLooper()).idle();}
 static void idle(long ms){shadowOf(Looper.getMainLooper()).idleFor(java.time.Duration.ofMillis(ms));}
 static List<View> all(View v){ArrayList<View> out=new ArrayList<>();out.add(v);if(v instanceof ViewGroup)for(int i=0;i<((ViewGroup)v).getChildCount();i++)out.addAll(all(((ViewGroup)v).getChildAt(i)));return out;}
 static View byDescription(Activity a,String d){for(View v:all(a.getWindow().getDecorView()))if(v.getContentDescription()!=null&&v.getContentDescription().toString().equals(d))return v;return null;}
 static View byText(View root,String d){for(View v:all(root))if(v instanceof TextView&&((TextView)v).getText().toString().equals(d))return v;return null;}
 static <T extends View> T first(Activity a,Class<T> type){for(View v:all(a.getWindow().getDecorView()))if(type.isInstance(v))return type.cast(v);return null;}
 static Rect at(View v){int[] p=new int[2];v.getLocationInWindow(p);return new Rect(p[0],p[1],p[0]+v.getWidth(),p[1]+v.getHeight());}
 static long clock(){return SystemClock.uptimeMillis();}
 static void touch(Activity a,int action,float x,float y,long down){MotionEvent e=MotionEvent.obtain(down,clock(),action,x,y,0);a.dispatchTouchEvent(e);e.recycle();}
 static void swipe(Activity a,float x1,float y1,float x2,float y2,int steps,int stepMs){long d=clock();touch(a,MotionEvent.ACTION_DOWN,x1,y1,d);for(int i=1;i<=steps;i++){idle(stepMs);touch(a,MotionEvent.ACTION_MOVE,x1+(x2-x1)*i/steps,y1+(y2-y1)*i/steps,d);}touch(a,MotionEvent.ACTION_UP,x2,y2,d);}
 static void tap(Activity a,View v){Rect r=at(v);long d=clock();touch(a,MotionEvent.ACTION_DOWN,r.centerX(),r.centerY(),d);idle(60);touch(a,MotionEvent.ACTION_UP,r.centerX(),r.centerY(),d);idle();}
 static boolean drag(Activity a,int action,float x,float y,Object local){DragEvent e=DragEventBuilder.newBuilder().setAction(action).setX(x).setY(y).setLocalState(local).setClipDescription(new ClipDescription("x",new String[]{"text/plain"})).build();return a.getWindow().getDecorView().dispatchDragEvent(e);}
 static File dir(){File f=new File(System.getProperty("shots","shots"));f.mkdirs();return f;}
 static void shot(Activity a,String name){shot(a.getWindow().getDecorView(),name);}
 /** Draws the window over a sample wallpaper, light at the top like the README pictures. */
 static void shot(View v,String name){
  Bitmap b=Bitmap.createBitmap(Math.max(1,v.getWidth()),Math.max(1,v.getHeight()),Bitmap.Config.ARGB_8888);Canvas k=new Canvas(b);
  Paint p=new Paint();p.setShader(new LinearGradient(0,0,v.getWidth(),v.getHeight(),new int[]{0xffdfe4f0,0xff6f86b8,0xff10121c,0xff07070d},new float[]{0f,.28f,.46f,1f},Shader.TileMode.CLAMP));k.drawRect(0,0,v.getWidth(),v.getHeight(),p);
  v.draw(k);save(b,name);
 }
 static void save(Bitmap b,String name){try(FileOutputStream o=new FileOutputStream(new File(dir(),name+".png"))){b.compress(Bitmap.CompressFormat.PNG,100,o);}catch(IOException e){throw new RuntimeException(e);}}
 // Reaching into Home the way a finger does, and looking at what it keeps.
 static Object local(String app){try{Class<?> k=Class.forName("org.ronininc.home.MainActivity$LocalDrag");Constructor<?> q=k.getDeclaredConstructor(String.class);q.setAccessible(true);return q.newInstance(Phone.id(app));}catch(Exception x){throw new RuntimeException(x);}}
 static Object field(Object o,String n){try{Field f=o.getClass().getDeclaredField(n);f.setAccessible(true);return f.get(o);}catch(Exception x){throw new RuntimeException(x);}}
 static Object call(Object o,String n,Class<?>[] t,Object... a){try{Method m=o.getClass().getDeclaredMethod(n,t);m.setAccessible(true);return m.invoke(o,a);}catch(Exception x){throw new RuntimeException(x);}}
 static android.content.pm.ResolveInfo app(MainActivity a,String name){for(Object r:(List<?>)field(a,"apps"))if(((android.content.pm.ResolveInfo)r).activityInfo.packageName.equals(Phone.pkg(name)))return (android.content.pm.ResolveInfo)r;return null;}
 /** What a real long press does before Android takes over: put up the drop targets, start the drag. */
 static Object hold(MainActivity a,String name){Object l=local(name);call(a,"dragTargets",new Class<?>[]{android.content.pm.ResolveInfo.class},app(a,name));Phone.idle(50);View t=Phone.byDescription(a,name);Rect r=Phone.at(t);Phone.drag(a,DragEvent.ACTION_DRAG_STARTED,r.centerX(),r.centerY(),l);return l;}
 static void drop(MainActivity a,Object l,float x,float y){Phone.drag(a,DragEvent.ACTION_DRAG_LOCATION,x,y,l);Phone.idle(30);Phone.drag(a,DragEvent.ACTION_DROP,x,y,l);Phone.drag(a,DragEvent.ACTION_DRAG_ENDED,0,0,l);Phone.idle(400);}
 static int page(MainActivity a){HomePager p=Phone.first(a,HomePager.class);return p==null?-1:p.currentPage();}
 static void go(MainActivity a,int n){Phone.first(a,HomePager.class).page(n,false);Phone.idle(400);}
 static List<String> order(MainActivity a){ArrayList<String> o=new ArrayList<>();for(Object s:(List<?>)field(a,"order"))o.add(s.toString().replaceAll(".*example\\.","").replace(".Main",""));return o;}
 static boolean searching(MainActivity a){return (Boolean)field(a,"searching");}
}
