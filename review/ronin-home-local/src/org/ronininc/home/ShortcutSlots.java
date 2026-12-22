package org.ronininc.home;
import android.content.*;
import android.content.pm.ResolveInfo;
import java.util.*;

/** Locally selected normal Android launch targets, never commands or background actions. */
final class ShortcutSlots {
 static final int LIMIT=4;
 static String id(ResolveInfo a){return a.activityInfo.packageName+"/"+a.activityInfo.name;}
 static boolean eligible(ResolveInfo a,String own){return a!=null&&a.activityInfo!=null&&(!own.equals(a.activityInfo.packageName)||SettingsActivity.class.getName().equals(a.activityInfo.name));}
 static List<ResolveInfo> inventory(Context c){
  Intent q=new Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER);
  ArrayList<ResolveInfo> result=new ArrayList<>();
  for(ResolveInfo a:c.getPackageManager().queryIntentActivities(q,0))if(eligible(a,c.getPackageName()))result.add(a);
  result.sort(Comparator.comparing(a->a.loadLabel(c.getPackageManager()).toString(),String.CASE_INSENSITIVE_ORDER));return result;
 }
 static List<String> defaults(Context c,String side,List<ResolveInfo> available){
  List<String> targets=side.equals("left")?List.of("Kingmaker","Hermes","Solomon","OpenBot"):List.of("ChatGPT","Claude","Grok","Muse");
  ArrayList<String> pins=new ArrayList<>();
  for(String name:targets)for(ResolveInfo a:available){String label=a.loadLabel(c.getPackageManager()).toString();if(label.equalsIgnoreCase(name)||label.toLowerCase(Locale.ROOT).startsWith(name.toLowerCase(Locale.ROOT)+" ")){if(!pins.contains(id(a)))pins.add(id(a));break;}}
  return pins;
 }
 static List<String> get(Context c,String side,List<ResolveInfo> available){
  android.content.SharedPreferences p=c.getSharedPreferences("shortcut_slots",0);String raw=p.getString(side,null);
  if(raw==null)return defaults(c,side,available);
  return SlotPolicy.filter(Arrays.asList(raw.split("\\n")),available.stream().map(ShortcutSlots::id).collect(java.util.stream.Collectors.toList()));
 }
 static void set(Context c,String side,List<String> selected,List<ResolveInfo> available){
  if(!side.equals("left")&&!side.equals("right"))return;
  List<String> safe=SlotPolicy.filter(selected,available.stream().map(ShortcutSlots::id).collect(java.util.stream.Collectors.toList()));
  c.getSharedPreferences("shortcut_slots",0).edit().putString(side,String.join("\n",safe)).apply();
 }
 static ResolveInfo resolve(String id,List<ResolveInfo> apps){for(ResolveInfo a:apps)if(id(a).equals(id))return a;return null;}
}
