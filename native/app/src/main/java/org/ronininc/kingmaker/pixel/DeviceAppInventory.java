package org.ronininc.kingmaker.pixel;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.net.Uri;
import android.widget.*;
import android.text.*;
import java.util.*;
import java.util.function.Consumer;
import org.json.*;

/** Only installed, launchable apps in this Android profile and documented Intent handlers. */
final class DeviceAppInventory implements AutoCloseable {
    private final Activity owner;
    private final java.util.concurrent.ExecutorService io=java.util.concurrent.Executors.newSingleThreadExecutor();
    private volatile long scannedAt;
    private boolean active;
    private boolean disposed;
    private volatile List<RoninApps.Entry> launches;
    private List<AppCapabilityIndex.Listing> entries=List.of();
    private Runnable render;
    DeviceAppInventory(Activity owner){this.owner=owner;}
    List<RoninApps.Entry> launchable(){
        var cached=launches;
        return cached!=null?cached:RoninApps.list(owner);
    }
    void refresh(boolean force){
        if(active||disposed||(!force&&System.currentTimeMillis()-scannedAt<10_000L))return;
        active=true; if(render!=null)render.run();
        io.execute(()->{
            var packages=RoninApps.list(owner);
            Map<String,Set<AppCapabilityIndex.Action>> found=new HashMap<>();
            find(found,Intent.ACTION_DIAL,"tel:000000",AppCapabilityIndex.Action.DIAL);
            find(found,Intent.ACTION_SENDTO,"smsto:000000",AppCapabilityIndex.Action.SMS);
            find(found,Intent.ACTION_SENDTO,"mailto:example@example.invalid",AppCapabilityIndex.Action.EMAIL);
            find(found,Intent.ACTION_VIEW,"https://example.invalid/",AppCapabilityIndex.Action.WEB);
            var unique=new LinkedHashMap<String,AppCapabilityIndex.Listing>();
            for(var app:packages) unique.putIfAbsent(app.packageName(),new AppCapabilityIndex.Listing(
                app.packageName(),clean(app.packageLabel()),AppCapabilityIndex.actions(app.packageName(),found)));
            owner.runOnUiThread(()->{
                if(disposed||owner.isDestroyed())return;
                launches=List.copyOf(packages);
                entries=List.copyOf(unique.values());scannedAt=System.currentTimeMillis();
                active=false;if(render!=null)render.run();
            });
        });
    }
    private void find(Map<String,Set<AppCapabilityIndex.Action>> found,String action,String uri,AppCapabilityIndex.Action capability){
        try {
            var intent=new Intent(action,Uri.parse(uri));
            if(capability==AppCapabilityIndex.Action.WEB)intent.addCategory(Intent.CATEGORY_BROWSABLE);
            for(var handler:owner.getPackageManager().queryIntentActivities(intent,PackageManager.MATCH_DEFAULT_ONLY)){
                var info=handler.activityInfo;
                if(info==null||!info.exported||!info.enabled||info.permission!=null)continue;
                found.computeIfAbsent(info.packageName,x->EnumSet.noneOf(AppCapabilityIndex.Action.class)).add(capability);
            }
        }catch(RuntimeException ignored){}
    }
    private static String clean(String text) {
        var value=text.replaceAll("[\\p{Cc}\\p{Cf}]"," ").strip();
        return value.length()>100?value.substring(0,100):value;
    }
    private static String actions(AppCapabilityIndex.Listing app){
        var names=new ArrayList<String>();
        for(var action:AppCapabilityIndex.Action.values())if(app.actions().contains(action))names.add(action.label);
        return String.join(" · ",names);
    }
    boolean answer(String brief,Consumer<String> report){
        String key=AppCapabilityIndex.lookup(brief);
        if(key==null)return false;
        refresh(false);
        if(scannedAt==0){report.accept("I’m scanning the apps in this Android profile. Open App capabilities to see the live list.");return true;}
        var matches=AppCapabilityIndex.matching(entries,key);
        if(matches.size()!=1){report.accept(matches.isEmpty()?"No app by that name is visible in this Android profile. Check App capabilities for its installed name.":"More than one app has that name. Pick the right one in App capabilities.");return true;}
        var app=matches.get(0);
        report.accept(app.label()+": "+actions(app)+". No API or MCP connector is linked for this app.");
        return true;
    }
    void show(Consumer<RoninApps.Entry> open,Runnable saveCatalog){
        var box=new LinearLayout(owner);box.setOrientation(LinearLayout.VERTICAL);
        box.setPadding(dp(18),dp(8),dp(18),dp(8));
        var summary=new TextView(owner);box.addView(summary);
        var find=new EditText(owner);find.setHint("Find an installed app");find.setSingleLine(true);box.addView(find);
        var list=new ListView(owner);box.addView(list,new LinearLayout.LayoutParams(-1,dp(330)));
        var visible=new ArrayList<AppCapabilityIndex.Listing>();
        Runnable draw=()->{
            String query=find.getText().toString().strip().toLowerCase(Locale.ROOT);
            visible.clear();
            for(var app:entries) if((app.label()+" "+app.id()).toLowerCase(Locale.ROOT).contains(query))visible.add(app);
            summary.setText((active?"Scanning this profile…":entries.size()+" launchable apps in this profile")
                +"\nLaunch and Android actions only. No linked API/MCP connectors.");
            list.setAdapter(new ArrayAdapter<>(owner,android.R.layout.simple_list_item_1,
                visible.stream().map(app->app.label()+"\n"+actions(app)).toArray(String[]::new)));
        };
        var alert=new AlertDialog.Builder(owner).setTitle("App capabilities").setView(box)
            .setPositiveButton("Close",null)
            .setNeutralButton("Rescan",null).setNegativeButton("Save JSON",null).create();
        alert.setOnShowListener(dialog->{
            render=draw; draw.run();
            alert.getButton(AlertDialog.BUTTON_NEUTRAL).setOnClickListener(v->refresh(true));
            alert.getButton(AlertDialog.BUTTON_NEGATIVE).setOnClickListener(v->{if(scannedAt!=0)saveCatalog.run();});
        });
        alert.setOnDismissListener(dialog->{if(render==draw)render=null;});
        find.addTextChangedListener(new TextWatcher(){
            public void beforeTextChanged(CharSequence s,int start,int count,int after){}
            public void onTextChanged(CharSequence s,int start,int before,int count){draw.run();}
            public void afterTextChanged(Editable text){}
        });
        list.setOnItemClickListener((parent,view,position,id)->{
            var app=visible.get(position);
            new AlertDialog.Builder(owner).setTitle(app.label())
              .setMessage(app.id()+"\n\n"+actions(app)+"\n\nAPI / MCP: not linked. Android actions don’t grant access to app data.")
              .setPositiveButton("Open app",(dlg,which)->launchable().stream().filter(x->app.id().equals(x.packageName())).findFirst().ifPresent(open))
              .setNegativeButton("Back",null).show();
        });
        alert.show();refresh(false);
    }
    String json() throws JSONException {
        var output=new JSONArray();
        for(var item:entries){
            var actions=new JSONArray();
            for(var action:AppCapabilityIndex.Action.values())if(item.actions().contains(action))
                actions.put(new JSONObject().put("id",action.id).put("delivery","user_visible_android_intent"));
            output.put(new JSONObject().put("package",item.id()).put("label",item.label()).put("actions",actions)
                    .put("apiConnector","not_configured").put("mcpConnector","not_configured"));
        }
        return new JSONObject().put("schema","ronin.android.capabilities.v1").put("scope","current_profile_launchable_apps")
                .put("scannedAtEpochMs",scannedAt).put("apps",output).toString(2);
    }
    private int dp(int px){return Math.round(px*owner.getResources().getDisplayMetrics().density);}
    @Override public void close(){disposed=true;render=null;io.shutdownNow();}
}
