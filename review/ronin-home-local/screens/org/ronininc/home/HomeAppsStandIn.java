package org.ronininc.home;
import android.content.ComponentName;
import android.content.pm.LauncherApps;
import android.graphics.Rect;
import android.os.*;
import java.util.*;
import org.robolectric.annotation.*;
import org.robolectric.shadows.ShadowLauncherApps;
/** What Android offers a Home app beyond the owner's own apps. Robolectric keeps the lists; this one also remembers what was asked to open, and who listens. */
@Implements(LauncherApps.class)
public class HomeAppsStandIn extends ShadowLauncherApps {
 static final List<String> asked=new ArrayList<>();static final List<LauncherApps.Callback> heard=new ArrayList<>();static RuntimeException refuses;
 static void forget(){asked.clear();heard.clear();refuses=null;}
 @Implementation protected void startMainActivity(ComponentName app,UserHandle whose,Rect from,Bundle options){if(refuses!=null)throw refuses;asked.add("open "+app.flattenToString()+" of "+whose.hashCode());}
 @Implementation @Override protected void startAppDetailsActivity(ComponentName app,UserHandle whose,Rect from,Bundle options){if(refuses!=null)throw refuses;asked.add("info "+app.flattenToString()+" of "+whose.hashCode());}
 @Implementation @Override protected void registerCallback(LauncherApps.Callback c,Handler h){heard.add(c);super.registerCallback(c,h);}
 @Implementation @Override protected void unregisterCallback(LauncherApps.Callback c){heard.remove(c);super.unregisterCallback(c);}
}
