package org.ronininc.home;
import android.app.*;
import android.content.*;
import android.content.pm.*;
import android.net.Uri;
import android.os.UserManager;
import android.provider.Settings;
import android.widget.Toast;
import java.util.ArrayList;

/** What Home does with an app: open it, delete it, or show its Android page. Deleting always goes through Android's own prompt. */
final class AppActions {
 private AppActions(){}
 /** Opens the app in a task of its own, in the profile it belongs to. An archived one has nothing to open: Android's page has the button that brings it back. */
 static boolean open(Activity c,ResolveInfo a){
  if(ShortcutSlots.archived(a)){if(info(c,a))Toast.makeText(c,AppLooks.label(c,a)+" is archived. Restore brings it back.",Toast.LENGTH_LONG).show();return false;}
  if(!ShortcutSlots.own(a))return tried(c,()->c.getSystemService(LauncherApps.class).startMainActivity(app(a),ShortcutSlots.user(a),null,null));
  return start(c,new Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER).setComponent(app(a)).addFlags(Intent.FLAG_ACTIVITY_RESET_TASK_IF_NEEDED));
 }
 static boolean canDelete(Context c,ResolveInfo a){
  if(!ShortcutSlots.own(a))return false; // Android's prompt goes by the name, and would delete the owner's own copy
  UserManager users=c.getSystemService(UserManager.class);
  boolean restricted=users!=null&&(users.hasUserRestriction(UserManager.DISALLOW_UNINSTALL_APPS)||users.hasUserRestriction(UserManager.DISALLOW_APPS_CONTROL));
  return AppActionPolicy.canDelete(c.getPackageName(),a.activityInfo.packageName,(a.activityInfo.applicationInfo.flags&ApplicationInfo.FLAG_SYSTEM)!=0,restricted);
 }
 static void delete(Activity c,ResolveInfo a){start(c,new Intent(Intent.ACTION_DELETE,uri(a)).addFlags(Intent.FLAG_ACTIVITY_EXCLUDE_FROM_RECENTS));}
 static boolean info(Activity c,ResolveInfo a){
  if(ShortcutSlots.own(a))return start(c,new Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS,uri(a)));
  return tried(c,()->c.getSystemService(LauncherApps.class).startAppDetailsActivity(app(a),ShortcutSlots.user(a),null,null));
 }
 /** extra is an optional last choice, such as changing favorites. */
 static AlertDialog menu(Activity c,ResolveInfo a,String extra,Runnable extraAction){
  ArrayList<String> names=new ArrayList<>();ArrayList<Runnable> actions=new ArrayList<>();
  boolean delete=canDelete(c,a),builtIn=ShortcutSlots.own(a)&&(a.activityInfo.applicationInfo.flags&ApplicationInfo.FLAG_SYSTEM)!=0&&!a.activityInfo.packageName.equals(c.getPackageName());
  if(delete){names.add("Delete app");actions.add(()->delete(c,a));}
  names.add(!delete&&builtIn?"App info · built in, can only be turned off":"App info");
  actions.add(()->info(c,a));
  if(extra!=null){names.add(extra);actions.add(extraAction);}
  return new AlertDialog.Builder(c).setTitle(AppLooks.full(c,a)).setItems(names.toArray(new String[0]),(d,i)->actions.get(i).run()).setNegativeButton("Cancel",null).show();
 }
 private static Uri uri(ResolveInfo a){return Uri.fromParts("package",a.activityInfo.packageName,null);}
 private static ComponentName app(ResolveInfo a){return new ComponentName(a.activityInfo.packageName,a.activityInfo.name);}
 /** In a task of its own, like everything Home opens. */
 private static boolean start(Activity c,Intent i){return tried(c,()->c.startActivity(i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)));}
 /** Android may refuse: the app was just taken away, or its profile is asleep. */
 private static boolean tried(Activity c,Runnable go){try{go.run();return true;}catch(RuntimeException refused){Toast.makeText(c,"Not available right now",Toast.LENGTH_SHORT).show();return false;}}
}
