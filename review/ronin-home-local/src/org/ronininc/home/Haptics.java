package org.ronininc.home;

import android.content.Context;
import android.media.AudioAttributes;
import android.os.Build;
import android.os.VibrationAttributes;
import android.os.VibrationEffect;
import android.os.Vibrator;
import android.os.VibratorManager;
import android.provider.Settings;
import android.view.HapticFeedbackConstants;
import android.view.View;

/** User-controlled, one short pulse per deliberate tap. No system settings are changed. */
public final class Haptics {
 public static boolean enabled(Context c){return c.getSharedPreferences("appearance",0).getBoolean("haptics",true);}
 private static boolean systemEnabled(Context c){try{return Settings.System.getInt(c.getContentResolver(),Settings.System.HAPTIC_FEEDBACK_ENABLED,1)!=0;}catch(RuntimeException denied){return false;}}
 private static Vibrator motor(Context c){VibratorManager m=c.getSystemService(VibratorManager.class);return m==null?null:m.getDefaultVibrator();}
 private static boolean pulse(Context c,boolean key){
   if(!enabled(c)||!systemEnabled(c))return false;
   try {
     Vibrator v=motor(c);if(v==null||!v.hasVibrator())return false;
     VibrationEffect effect=VibrationEffect.createOneShot(key?18:24,VibrationEffect.DEFAULT_AMPLITUDE);
     if(Build.VERSION.SDK_INT>=33)v.vibrate(effect,new VibrationAttributes.Builder().setUsage(VibrationAttributes.USAGE_TOUCH).build());
     else v.vibrate(effect,new AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_ASSISTANCE_SONIFICATION).build());
     return true;
   }catch(SecurityException|IllegalArgumentException ignored){return false;}
 }
 public static void tap(View view,boolean key){
   try {
     if(!enabled(view.getContext())||!systemEnabled(view.getContext()))return;
     if(!pulse(view.getContext(),key))view.performHapticFeedback(key?HapticFeedbackConstants.KEYBOARD_TAP:HapticFeedbackConstants.VIRTUAL_KEY);
   }catch(RuntimeException ignored){/* A failed haptic must never intercept the user's tap. */}
 }
 public static String test(Context c){
   if(!enabled(c))return "Ronin touch feedback is off.";
   if(!systemEnabled(c))return "Android touch vibration is off. Enable it in System vibration settings.";
   return pulse(c,false)?"Touch pulse requested. If you did not feel it, check Android touch vibration intensity.":"No available vibration motor or Android refused the request.";
 }
 private Haptics(){}
}
