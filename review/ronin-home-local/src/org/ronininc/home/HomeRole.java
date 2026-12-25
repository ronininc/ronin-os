package org.ronininc.home;
import android.app.Activity;
import android.app.role.RoleManager;
import android.content.Intent;
import android.provider.Settings;
final class HomeRole {
 static boolean held(Activity a){try{RoleManager r=a.getSystemService(RoleManager.class);return r!=null&&r.isRoleAvailable(RoleManager.ROLE_HOME)&&r.isRoleHeld(RoleManager.ROLE_HOME);}catch(RuntimeException unavailable){return false;}}
 static final int ASK=701;private static long asked;
 /** After two refusals Android answers for the owner without asking. Then its own list of Home apps opens instead. */
 static void answered(Activity a){if(!held(a)&&android.os.SystemClock.elapsedRealtime()-asked<600)settings(a);}
 static void request(Activity a){
   asked=android.os.SystemClock.elapsedRealtime();
   RoleManager r=a.getSystemService(RoleManager.class);
   if(r!=null&&r.isRoleAvailable(RoleManager.ROLE_HOME)&&!r.isRoleHeld(RoleManager.ROLE_HOME)){
     try{a.startActivityForResult(r.createRequestRoleIntent(RoleManager.ROLE_HOME),ASK);return;}catch(android.content.ActivityNotFoundException|SecurityException ignored){}
   }
   settings(a);
 }
 private static void settings(Activity a){
   try{a.startActivity(new Intent(Settings.ACTION_HOME_SETTINGS));}catch(android.content.ActivityNotFoundException|SecurityException e){android.widget.Toast.makeText(a,"Choose Home app in Android Settings",android.widget.Toast.LENGTH_LONG).show();}
 }
}
