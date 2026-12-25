package org.ronininc.home;
import android.content.Context;
import android.content.pm.ResolveInfo;
import android.content.res.Configuration;
import android.graphics.drawable.Drawable;
import android.os.Handler;
import android.os.Looper;
import android.widget.ImageView;
import java.util.*;
import java.util.concurrent.*;

/** Names and icons of the apps on this phone. Each is read from its app once, and again only after that app was updated.
 *  Icons are read off the main thread, so a phone full of apps opens Home at once and the icons follow. */
final class AppLooks {
 private AppLooks(){}
 private static final ConcurrentHashMap<String,String> names=new ConcurrentHashMap<>();
 private static final ConcurrentHashMap<String,Drawable.ConstantState> icons=new ConcurrentHashMap<>();
 /** Reads whatever Home shows but must not wait for. */
 static final ExecutorService reader=Executors.newSingleThreadExecutor(r->{Thread t=new Thread(r,"RoninIcons");t.setDaemon(true);return t;});
 private static final Handler ui=new Handler(Looper.getMainLooper());
 /** An update moves an app to a new folder, so its place on disk is its version. */
 static String version(ResolveInfo a){return ShortcutSlots.id(a)+"|"+(ShortcutSlots.archived(a)?"archived":a.activityInfo.applicationInfo.sourceDir)+"|";}
 private static String key(Context c,ResolveInfo a,boolean icon){
  Configuration f=c.getResources().getConfiguration();
  return version(a)+(icon?f.densityDpi+"/"+(f.uiMode&Configuration.UI_MODE_NIGHT_MASK):Locale.getDefault().toLanguageTag());
 }
 /** Forgets what belonged to an app that was removed or replaced. */
 static void keep(List<ResolveInfo> apps){
  HashSet<String> here=new HashSet<>();for(ResolveInfo a:apps)here.add(version(a));
  for(Map<String,?> known:List.of(names,icons))known.keySet().removeIf(k->!here.contains(k.substring(0,k.lastIndexOf('|')+1)));
 }
 static String label(Context c,ResolveInfo a){
  String key=key(c,a,false),name=names.get(key);
  if(name==null){name=String.valueOf(a.loadLabel(c.getPackageManager()));names.put(key,name);}
  return name;
 }
 /** The name with what sets the app apart, for whoever listens and for lists without icons: "Work Outlook", "Spotify, archived". */
 static String full(Context c,ResolveInfo a){
  String name=label(c,a);if(!ShortcutSlots.own(a))name=String.valueOf(c.getPackageManager().getUserBadgedLabel(name,ShortcutSlots.user(a)));
  return ShortcutSlots.archived(a)?name+", archived":name;
 }
 /** The icon as Android shows it: that of a work app carries its sign. */
 static Drawable read(Context c,ResolveInfo a){
  Drawable plain=a.loadIcon(c.getPackageManager());return ShortcutSlots.own(a)?plain:c.getPackageManager().getUserBadgedIcon(plain,ShortcutSlots.user(a));
 }
 static void icon(ImageView v,ResolveInfo a){
  Context c=v.getContext();String key=key(c,a,true);Drawable.ConstantState known=icons.get(key);
  v.setTag(key);
  if(known!=null){v.setImageDrawable(known.newDrawable(c.getResources()));return;}
  reader.execute(()->{
   final Drawable d;try{d=read(c,a);}catch(RuntimeException unreadable){return;}
   if(d.getConstantState()!=null)icons.put(key,d.getConstantState());
   ui.post(()->{if(key.equals(v.getTag()))v.setImageDrawable(d.getConstantState()==null?d:d.getConstantState().newDrawable(c.getResources()));});
  });
 }
}
