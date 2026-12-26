package org.ronininc.input;

import android.Manifest;
import android.app.Activity;
import android.content.pm.PackageManager;
import android.os.Bundle;
import android.widget.Toast;

/** Launched only from an explicit Mic tap; granting permission does not begin recording. */
public final class VoicePermissionActivity extends Activity {
    private static final int MIC=164;
    @Override public void onCreate(Bundle state){
        super.onCreate(state);
        if(checkSelfPermission(Manifest.permission.RECORD_AUDIO)==PackageManager.PERMISSION_GRANTED){finish();return;}
        if(state==null)new android.app.AlertDialog.Builder(this)
            .setTitle("Enable on-device dictation")
            .setMessage("Ronin records only after you tap Mic on the keyboard. It uses Android’s installed on-device speech recognizer. Ronin does not send audio to a cloud service or save recordings. After granting permission, return to your keyboard and tap Mic again.")
            .setPositiveButton("Enable microphone",(d,i)->requestPermissions(new String[]{Manifest.permission.RECORD_AUDIO},MIC))
            .setNegativeButton("Not now",(d,i)->finish()).setOnCancelListener(d->finish()).show();
    }
    @Override public void onRequestPermissionsResult(int code,String[] permissions,int[] grants){
        super.onRequestPermissionsResult(code,permissions,grants);
        if(code==MIC){
            boolean granted=grants.length==1&&grants[0]==PackageManager.PERMISSION_GRANTED;
            Toast.makeText(this,granted?"Microphone ready. Tap Mic to dictate.":"Microphone permission not granted.",Toast.LENGTH_SHORT).show();
            finish();
        }
    }
}
