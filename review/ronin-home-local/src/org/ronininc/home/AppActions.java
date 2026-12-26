package org.ronininc.home;
import android.app.*;
import android.content.*;
import android.content.pm.*;
import android.net.Uri;
import android.os.UserManager;
import android.provider.Settings;
import android.widget.Toast;
import java.util.ArrayList;

/** What holding an app offers: delete it, or open its Android page. Deleting always goes through Android's own prompt. */
final class AppActions {
 private AppActions(){}
 static boolean canDelete(Context c,ResolveInfo a){
  UserManager users=c.getSystemService(UserManager.class);
  boolean restricted=users!=null&&(users.hasUserRestriction(UserManager.DISALLOW_UNINSTALL_APPS)||users.hasUserRestriction(UserManager.DISALLOW_APPS_CONTROL));
  return AppActionPolicy.canDelete(c.getPackageName(),a.activityInfo.packageName,(a.activityInfo.applicationInfo.flags&ApplicationInfo.FLAG_SYSTEM)!=0,restricted);
 }
 static void delete(Activity c,ResolveInfo a){start(c,new Intent(Intent.ACTION_DELETE,uri(a)).addFlags(Intent.FLAG_ACTIVITY_EXCLUDE_FROM_RECENTS));}
 static void info(Activity c,ResolveInfo a){start(c,new Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS,uri(a)));}
 /** extra is an optional last choice, such as changing favorites. */
 static AlertDialog menu(Activity c,ResolveInfo a,String extra,Runnable extraAction){
  ArrayList<String> names=new ArrayList<>();ArrayList<Runnable> actions=new ArrayList<>();
  if(canDelete(c,a)){names.add("Uninstall app (Android confirmation)");actions.add(()->delete(c,a));names.add("App info");}
  else names.add(a.activityInfo.packageName.equals(c.getPackageName())?"App info":"App info · built in, can only be turned off");
  actions.add(()->info(c,a));
  if(extra!=null){names.add(extra);actions.add(extraAction);}
  return new AlertDialog.Builder(c).setTitle(AppLooks.label(c,a)).setItems(names.toArray(new String[0]),(d,i)->actions.get(i).run()).setNegativeButton("Cancel",null).show();
 }
 private static Uri uri(ResolveInfo a){return Uri.fromParts("package",a.activityInfo.packageName,null);}
 /** In a task of its own, like every app Home opens. */
 private static void start(Activity c,Intent i){try{c.startActivity(i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK));}catch(ActivityNotFoundException|SecurityException e){Toast.makeText(c,"Not available on this phone",Toast.LENGTH_SHORT).show();}}
}
