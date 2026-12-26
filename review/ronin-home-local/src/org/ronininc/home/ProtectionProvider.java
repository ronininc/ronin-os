package org.ronininc.home;
import android.app.*;
import android.content.*;
import android.content.pm.ResolveInfo;
import android.net.*;
import android.widget.Toast;
import java.util.*;
/** Owner-selected normal app shortcut; never a scan, VPN controller or trust assertion. */
final class ProtectionProvider {
 private static final String PREF="owner_protection_provider";
 private static List<ResolveInfo> apps(Context c){
  List<ResolveInfo> out=new ArrayList<>(ShortcutSlots.inventory(c));
  out.removeIf(a->a.activityInfo.packageName.equals(c.getPackageName()));
  return out;
 }
 private static String selected(Context c){return c.getSharedPreferences(PREF,0).getString("component","");}
 static String label(Context c){
  String choice=selected(c);ResolveInfo a=ShortcutSlots.resolve(choice,apps(c));
  return a==null?"Choose your installed protection app":AppLooks.label(c,a)+" · selected, not verified";
 }
 static void select(Activity a,Runnable changed){
  List<ResolveInfo> list=apps(a);String[] labels=new String[list.size()+1];labels[0]="None";int checked=0;
  for(int i=0;i<list.size();i++){ResolveInfo ri=list.get(i);labels[i+1]=AppLooks.label(a,ri)+" ("+ri.activityInfo.packageName+")";if(ShortcutSlots.id(ri).equals(selected(a)))checked=i+1;}
  new AlertDialog.Builder(a).setTitle("Choose protection provider").setSingleChoiceItems(labels,checked,(d,i)->{
   String target=i==0?"":ShortcutSlots.id(list.get(i-1));List<ResolveInfo> current=apps(a);
   List<String> allowed=new ArrayList<>();for(ResolveInfo ri:current)allowed.add(ShortcutSlots.id(ri));
   a.getSharedPreferences(PREF,0).edit().putString("component",ProtectionPolicy.choose(target,allowed)).apply();
   d.dismiss();changed.run();
  }).setNegativeButton("Cancel",null).show();
 }
 static void open(Activity a){
  ResolveInfo ri=ShortcutSlots.resolve(selected(a),apps(a));if(ri==null){Toast.makeText(a,"Choose an installed protection app first",Toast.LENGTH_SHORT).show();return;}
  Intent launch=new Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER).setComponent(new ComponentName(ri.activityInfo.packageName,ri.activityInfo.name)).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK|Intent.FLAG_ACTIVITY_RESET_TASK_IF_NEEDED);
  try{a.startActivity(launch);}catch(ActivityNotFoundException|SecurityException failure){Toast.makeText(a,"Selected app unavailable",Toast.LENGTH_SHORT).show();}
 }
 static String networkState(Context c){
  try{ConnectivityManager cm=c.getSystemService(ConnectivityManager.class);if(cm==null)return ProtectionPolicy.transport(null);
   Network n=cm.getActiveNetwork();NetworkCapabilities caps=n==null?null:cm.getNetworkCapabilities(n);
   return ProtectionPolicy.transport(caps==null?null:caps.hasTransport(NetworkCapabilities.TRANSPORT_VPN));
  }catch(RuntimeException e){return ProtectionPolicy.transport(null);}
 }
}
