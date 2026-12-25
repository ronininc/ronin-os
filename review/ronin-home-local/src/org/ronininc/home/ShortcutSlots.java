package org.ronininc.home;
import android.content.*;
import android.content.pm.ResolveInfo;
import java.util.*;

/** Locally selected normal Android launch targets, never commands or background actions. */
final class ShortcutSlots {
 static final int LIMIT=4;
 /** Apps of a work profile or a second copy of an app carry the number of their profile; the owner's own keep the id they always had. */
 static String id(ResolveInfo a){String id=a.activityInfo.packageName+"/"+a.activityInfo.name;return own(a)?id:id+"@"+user(a).hashCode();}
 static android.os.UserHandle user(ResolveInfo a){return android.os.UserHandle.getUserHandleForUid(a.activityInfo.applicationInfo.uid);}
 static boolean own(ResolveInfo a){return a.activityInfo.applicationInfo.uid<100000||user(a).equals(android.os.Process.myUserHandle());}
 /** Android 15 can take an unused app off the phone and keep what it saved. */
 static boolean archived(ResolveInfo a){return android.os.Build.VERSION.SDK_INT>=35&&a.activityInfo.isArchived;}
 /** What Android's ordinary list of apps leaves out: those of a work profile, second copies, and archived ones. No permission is needed for them. */
 private static List<ResolveInfo> others(Context c){
  ArrayList<ResolveInfo> out=new ArrayList<>();android.content.pm.LauncherApps la=c.getSystemService(android.content.pm.LauncherApps.class);
  for(android.os.UserHandle u:la.getProfiles()){
   boolean mine=u.equals(android.os.Process.myUserHandle());if(mine&&android.os.Build.VERSION.SDK_INT<35)continue;
   try{for(android.content.pm.LauncherActivityInfo i:la.getActivityList(null,u)){ResolveInfo r=new ResolveInfo();r.activityInfo=i.getActivityInfo();if(!mine||archived(r))out.add(r);}}
   catch(RuntimeException asleep){/* a profile that is just being set up or removed */}
  }
  return out;
 }
 static boolean eligible(ResolveInfo a,String own){return a!=null&&a.activityInfo!=null&&(!own.equals(a.activityInfo.packageName)||SettingsActivity.class.getName().equals(a.activityInfo.name));}
 static List<ResolveInfo> inventory(Context c){
  Intent q=new Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER);
  ArrayList<ResolveInfo> result=new ArrayList<>(c.getPackageManager().queryIntentActivities(q,0));result.addAll(others(c));
  result.removeIf(a->!eligible(a,c.getPackageName()));
  result.sort(Comparator.comparing((ResolveInfo a)->AppLooks.label(c,a),java.text.Collator.getInstance()).thenComparing(ShortcutSlots::id));return result;
 }
 /** The names for a list with ticks. Where two apps have the same name, each shows its icon. */
 static CharSequence[] names(Context c,List<ResolveInfo> all){
  HashMap<String,Integer> times=new HashMap<>();for(ResolveInfo a:all)times.merge(AppLooks.label(c,a),1,Integer::sum);
  CharSequence[] names=new CharSequence[all.size()];int size=Math.round(28*c.getResources().getDisplayMetrics().density);
  for(int i=0;i<names.length;i++){String name=AppLooks.full(c,all.get(i));names[i]=name;if(times.get(AppLooks.label(c,all.get(i)))<2)continue;
   android.graphics.drawable.Drawable d=AppLooks.read(c,all.get(i));d.setBounds(0,0,size,size);
   android.text.SpannableString s=new android.text.SpannableString("\u25cf  "+name);s.setSpan(new android.text.style.ImageSpan(d,android.text.style.ImageSpan.ALIGN_CENTER),0,1,0);names[i]=s;}
  return names;
 }
 static List<String> defaults(Context c,String side,List<ResolveInfo> available){
  List<String> targets=side.equals("left")?List.of("Kingmaker","Hermes","Solomon","OpenBot"):List.of("ChatGPT","Claude","Grok","Muse");
  ArrayList<String> pins=new ArrayList<>();
  for(String name:targets)for(ResolveInfo a:available){String label=AppLooks.label(c,a);if(label.equalsIgnoreCase(name)||label.toLowerCase(Locale.ROOT).startsWith(name.toLowerCase(Locale.ROOT)+" ")){if(!pins.contains(id(a)))pins.add(id(a));break;}}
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
