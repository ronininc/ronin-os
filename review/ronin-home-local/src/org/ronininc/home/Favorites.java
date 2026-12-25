package org.ronininc.home;
import android.app.*;
import android.content.*;
import android.content.pm.PackageManager;
import android.content.pm.ResolveInfo;
import android.widget.Toast;
import java.util.*;
final class Favorites {
 private static final String PREF="favorites_home";
 static List<String> ids(List<ResolveInfo> list){ArrayList<String> ids=new ArrayList<>();for(ResolveInfo a:list)ids.add(ShortcutSlots.id(a));return ids;}
 static List<String> get(Context c,List<ResolveInfo> all){
  android.content.SharedPreferences p=c.getSharedPreferences(PREF,0);
  List<String> installed=ids(all);
  String custom=p.getString("pinned",null);
  if(custom!=null)return FavoritePolicy.selected(Arrays.asList(custom.split("\n")),installed);
  // Stable starter order, followed by launch counts recorded only inside Ronin.
  ArrayList<String> preferred=new ArrayList<>();
  preferred.addAll(starters(c,all));
  preferred.addAll(installed);
  HashMap<String,Integer> counts=new HashMap<>();
  for(String id:installed)counts.put(id,p.getInt("count:"+id,0));
  String before=p.getString("places","");List<String> six=FavoritePolicy.places(Arrays.asList(before.split("\n")),FavoritePolicy.ranked(preferred,counts));
  String now=String.join("\n",six);if(!now.equals(before))p.edit().putString("places",now).apply();
  return six;
 }
 /** What this phone calls, writes, takes pictures, browses and keeps photos with, whatever those apps are called in its language. */
 private static List<String> starters(Context c,List<ResolveInfo> all){
  String[] names={"Phone","Messages","Camera","Chrome","Photos"};ArrayList<String> found=new ArrayList<>();
  for(int i=0;i<names.length;i++){String id=null;try{id=of(starter(c,i),all);}catch(RuntimeException unknown){/* the name decides */}
   if(id==null)for(ResolveInfo a:all)if(ShortcutSlots.own(a)&&AppLooks.label(c,a).equalsIgnoreCase(names[i])){id=ShortcutSlots.id(a);break;}
   if(id!=null)found.add(id);}
  for(ResolveInfo a:all)if(ShortcutSlots.own(a)&&a.activityInfo.packageName.equals(c.getPackageName())&&a.activityInfo.name.equals(SettingsActivity.class.getName()))found.add(ShortcutSlots.id(a));
  return found;
 }
 /** The packages for one job, the owner's own choice first. */
 private static List<String> starter(Context c,int job){
  ArrayList<String> packages=new ArrayList<>();PackageManager pm=c.getPackageManager();
  if(job==0){android.telecom.TelecomManager t=c.getSystemService(android.telecom.TelecomManager.class);if(t!=null)packages.add(t.getDefaultDialerPackage());}
  if(job==1)packages.add(android.provider.Telephony.Sms.getDefaultSmsPackage(c));
  Intent i=job==0?new Intent(Intent.ACTION_DIAL):job==2?new Intent(android.provider.MediaStore.INTENT_ACTION_STILL_IMAGE_CAMERA):new Intent(Intent.ACTION_MAIN).addCategory(job==1?Intent.CATEGORY_APP_MESSAGING:job==3?Intent.CATEGORY_APP_BROWSER:Intent.CATEGORY_APP_GALLERY);
  ResolveInfo chosen=pm.resolveActivity(i,0);if(chosen!=null)packages.add(chosen.activityInfo.packageName);
  for(ResolveInfo r:pm.queryIntentActivities(i,0))if((r.activityInfo.applicationInfo.flags&android.content.pm.ApplicationInfo.FLAG_SYSTEM)!=0)packages.add(r.activityInfo.packageName);
  return packages;
 }
 private static String of(List<String> packages,List<ResolveInfo> all){for(String p:packages)for(ResolveInfo a:all)if(ShortcutSlots.own(a)&&a.activityInfo.packageName.equals(p))return ShortcutSlots.id(a);return null;}
 static void record(Context c,String id){
  android.content.SharedPreferences p=c.getSharedPreferences(PREF,0);
  // Manual mode does not collect launch counts. No Android usage access or network.
  if(p.contains("pinned"))return;
  String key="count:"+id;p.edit().putInt(key,FavoritePolicy.increment(p.getInt(key,0))).apply();
 }
 static AlertDialog edit(Activity a,List<ResolveInfo> all,Runnable changed){
  android.content.SharedPreferences p=a.getSharedPreferences(PREF,0);
  List<String> current=get(a,all);all=new ArrayList<>(all);all.sort(Comparator.comparing((ResolveInfo r)->!current.contains(ShortcutSlots.id(r))));List<String> installed=ids(all);
  CharSequence[] names=ShortcutSlots.names(a,all);boolean[] checked=new boolean[all.size()];
  for(int i=0;i<all.size();i++)checked[i]=current.contains(installed.get(i));
  return new AlertDialog.Builder(a).setTitle("Choose favorite apps")
   .setMultiChoiceItems(names,checked,(d,i,on)->{
    checked[i]=on;int count=0;for(boolean b:checked)if(b)count++;
    if(count>FavoritePolicy.LIMIT){checked[i]=false;((AlertDialog)d).getListView().setItemChecked(i,false);Toast.makeText(a,"Six are chosen. Untick one first.",Toast.LENGTH_LONG).show();}
   }).setNegativeButton("Cancel",null)
   .setNeutralButton("Most launched",(d,w)->{Runnable go=()->{p.edit().remove("pinned").apply();changed.run();};if(!p.contains("pinned"))go.run();else new AlertDialog.Builder(a).setTitle("Give up the six you chose?").setMessage("Home then shows the apps you open most. Ronin counts from now on.").setNegativeButton("Keep mine",null).setPositiveButton("Give up",(e,v)->go.run()).show();})
   .setPositiveButton("Save",(d,w)->{
    ArrayList<String> chosen=new ArrayList<>();
    for(String id:current){int i=installed.indexOf(id);if(i>=0&&checked[i])chosen.add(id);}
    for(int i=0;i<checked.length;i++)if(checked[i]&&!chosen.contains(installed.get(i)))chosen.add(installed.get(i));
    p.edit().clear().putString("pinned",String.join("\n",FavoritePolicy.selected(chosen,installed))).apply();changed.run();
   }).show();
 }
}
