package org.ronininc.kingmaker.pixel;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.pm.LauncherApps;
import android.os.Bundle;
import android.os.Process;

public final class PinShortcutActivity extends Activity {
    @Override protected void onCreate(Bundle state){
        super.onCreate(state);
        var host=getSystemService(LauncherApps.class);
        if(host==null||!host.hasShortcutHostPermission()
                ||!LauncherApps.ACTION_CONFIRM_PIN_SHORTCUT.equals(getIntent().getAction())){finish();return;}
        try{
            var request=host.getPinItemRequest(getIntent());
            if(request==null||!request.isValid()||request.getRequestType()!=LauncherApps.PinItemRequest.REQUEST_TYPE_SHORTCUT){finish();return;}
            var item=request.getShortcutInfo();
            if(item==null||!Process.myUserHandle().equals(item.getUserHandle())){finish();return;}
            new AlertDialog.Builder(this).setTitle("Add a shortcut to Ronin?")
                    .setMessage(PinnedWebShortcuts.label(item)+" will appear in All Apps with Ronin’s icon styling.")
                    .setPositiveButton("Add",(d,w)->{
                        if(request.isValid() && host.hasShortcutHostPermission()) {
                            try{ request.accept(); } catch(RuntimeException ignored){}
                        }
                        finish();
                    }).setNegativeButton("Cancel",(d,w)->finish()).setOnCancelListener(d->finish()).show();
        } catch(RuntimeException ex){finish();}
    }
}
