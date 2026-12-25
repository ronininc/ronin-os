package org.ronininc.home;
import android.view.*;
import android.widget.*;
import android.graphics.*;
import org.junit.*;
import org.junit.runner.RunWith;
import org.robolectric.*;
import org.robolectric.android.controller.ActivityController;
import org.robolectric.annotation.*;
import org.robolectric.shadows.*;
import static org.junit.Assert.*;
import static org.ronininc.home.Phone.*;
@RunWith(RobolectricTestRunner.class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
public class TileSizeTest {
 /** Real screens in dp: small phones, and a 411x914 phone with Android's display size turned up. */
 @Test public void iconsOnTheFirstPage_areLargeEnough(){StringBuilder bad=new StringBuilder();for(String q:new String[]{"w320dp-h568dp-xhdpi","w360dp-h640dp-xhdpi","w316dp-h703dp-xxhdpi","w357dp-h795dp-xxhdpi","w360dp-h780dp-xxhdpi","w411dp-h731dp-420dpi","w411dp-h914dp-420dpi","w731dp-h411dp-land-420dpi","w640dp-h360dp-land-xhdpi"})for(boolean b:new boolean[]{false,true}){
   RuntimeEnvironment.setQualifiers(q);if(b)Bars.buttons();else Bars.gestures();Phone.installAll(RuntimeEnvironment.getApplication(),26);try(ActivityController<MainActivity> c=Robolectric.buildActivity(MainActivity.class).setup()){Phone.idle(400);MainActivity a=c.get();View card=Phone.byDescription(a,"Favorite: Phone");ImageView icon=null;for(View v:Phone.all(card))if(v instanceof ImageView)icon=(ImageView)v;float den=a.getResources().getDisplayMetrics().density;Rect r=Phone.at(icon);float side=Math.min(r.width()-icon.getPaddingLeft()-icon.getPaddingRight(),r.height()-icon.getPaddingTop()-icon.getPaddingBottom())/den;
    if(side<32)bad.append(q).append(b?" buttons ":" gestures ").append(Math.round(side)).append(" dp; ");}}
  assertEquals("icons smaller than 32 dp","",bad.toString());}
}
