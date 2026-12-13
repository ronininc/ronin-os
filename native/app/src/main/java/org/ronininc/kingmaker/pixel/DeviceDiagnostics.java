package org.ronininc.kingmaker.pixel;

import android.app.Activity;
import android.app.ActivityManager;
import android.app.Dialog;
import android.content.Context;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.net.ConnectivityManager;
import android.net.NetworkCapabilities;
import android.os.BatteryManager;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import java.text.DateFormat;
import java.util.Date;
import java.util.Locale;
import java.util.function.Supplier;

/** Read-only dashboard. Saves numbers and event times, never prompts, contacts or notification text. */
final class DeviceDiagnostics extends Dialog {
    private static final String PREFS = "private_diagnostics";
    private static final Handler MAIN = new Handler(Looper.getMainLooper());
    private final Activity owner;
    private final Supplier<String> model, studio, alerts;
    private TextView engine, hardware, mesh, notices, peripherals;
    private Button bluetooth;
    private final ConnectedAccessories accessories;
    private final Runnable requestBluetooth;
    private final Runnable refresh = new Runnable() {
        @Override public void run() {
            if (!isShowing()) return;
            update();
            MAIN.postDelayed(this, 1500);
        }
    };
    DeviceDiagnostics(Activity owner, Supplier<String> model, Supplier<String> studio, Supplier<String> alerts,
                      ConnectedAccessories accessories,Runnable requestBluetooth) {
        super(owner,android.R.style.Theme_Material_NoActionBar);
        setOwnerActivity(owner);
        this.owner=owner;this.model=model;this.studio=studio;this.alerts=alerts;
        this.accessories=accessories;this.requestBluetooth=requestBluetooth;
    }
    static void sample(Context c,double rate,int tokens,double first) {
        if(!Double.isFinite(rate)||rate<=0||tokens<=0)return;
        c.getSharedPreferences(PREFS,0).edit().putFloat("decode",(float)rate).putInt("tokens",tokens)
                .putFloat("first",Double.isFinite(first)&&first>0?(float)first:-1)
                .putLong("qwenAt",System.currentTimeMillis()).apply();
    }
    static void resetStudio(Context c){
        c.getSharedPreferences(PREFS,0).edit().remove("studioReady").remove("studioSend").apply();
    }
    static void observed(Context c,String key) {
        c.getSharedPreferences(PREFS,0).edit().putLong(key,System.currentTimeMillis()).apply();
    }
    private String time(String key) {
        long time=owner.getSharedPreferences(PREFS,0).getLong(key,0);
        return time==0?"Not observed":DateFormat.getDateTimeInstance(DateFormat.SHORT,DateFormat.MEDIUM).format(new Date(time));
    }
    @Override protected void onCreate(Bundle state) {
        super.onCreate(state);
        var scroll=new ScrollView(owner);scroll.setFillViewport(true);
        var page=new LinearLayout(owner);page.setOrientation(LinearLayout.VERTICAL);page.setBackgroundColor(0xff080808);
        page.setOnApplyWindowInsetsListener((v,i)->{
            var e=i.getInsets(android.view.WindowInsets.Type.systemBars()|android.view.WindowInsets.Type.displayCutout());
            v.setPadding(dp(20)+e.left,dp(18)+e.top,dp(20)+e.right,dp(18)+e.bottom);
            return i;
        });
        page.setPadding(dp(20),dp(18),dp(20),dp(18));
        scroll.addView(page,new ViewGroup.LayoutParams(-1,-2));
        var top=new LinearLayout(owner);
        var back=new Button(owner);back.setText("‹");back.setContentDescription("Back to Kingmaker");back.setOnClickListener(v->dismiss());
        top.addView(back,new LinearLayout.LayoutParams(dp(52),dp(48)));
        var title=new TextView(owner);title.setText("DIAGNOSTICS");title.setGravity(android.view.Gravity.CENTER_VERTICAL);
        title.setTextSize(21);title.setTextColor(0xfff2f0ea);title.setTypeface(Typeface.MONOSPACE,Typeface.BOLD);
        var titleSize=new LinearLayout.LayoutParams(-1,dp(48));titleSize.setMarginStart(dp(14));top.addView(title,titleSize);
        page.addView(top);
        engine=section(page,"PHONE INFERENCE");hardware=section(page,"THIS PIXEL");mesh=section(page,"CONNECTED DEVICES");
        peripherals=section(page,"PHONE ACCESSORIES");
        bluetooth=new Button(owner);bluetooth.setText("Allow Bluetooth device details");bluetooth.setOnClickListener(v->requestBluetooth.run());
        page.addView(bluetooth);
        notices=section(page,"ORB AND CALLS");section(page,"SCRIPTURE ARMOR").setText("Android protection not integrated. This page does not scan files or start a VPN.");
        setContentView(scroll);
        if(getWindow()!=null){getWindow().setStatusBarColor(0xff080808);getWindow().setNavigationBarColor(0xff080808);}
    }
    @Override protected void onStart(){ super.onStart(); update(); MAIN.postDelayed(refresh,1500); }
    @Override protected void onStop(){ MAIN.removeCallbacks(refresh); super.onStop(); }
    private TextView section(LinearLayout page,String label) {
        var card=new LinearLayout(owner);card.setOrientation(LinearLayout.VERTICAL);card.setPadding(dp(16),dp(14),dp(16),dp(14));
        var shape=new GradientDrawable();shape.setColor(0xff141414);shape.setCornerRadius(dp(18));shape.setStroke(dp(1),0xff3b3b3b);
        card.setBackground(shape);
        var head=new TextView(owner);head.setText(label);head.setTextColor(0xffc3c2bb);head.setTextSize(12);head.setTypeface(Typeface.MONOSPACE);
        card.addView(head);
        var body=new TextView(owner);body.setTextSize(16);body.setTextColor(0xfff2f0ea);body.setPadding(0,dp(7),0,0);body.setLineSpacing(dp(4),1f);card.addView(body);
        var layout=new LinearLayout.LayoutParams(-1,-2);layout.topMargin=dp(12);page.addView(card,layout);return body;
    }
    private void update() {
        var p=owner.getSharedPreferences(PREFS,0);
        float rate=p.getFloat("decode",0), first=p.getFloat("first",-1);
        engine.setText(model.get()+"\n"+(rate>0?String.format(Locale.ROOT,"%.1f tok/s · last Qwen decode\n%d output tokens",rate,p.getInt("tokens",0))
                +(first>0?String.format(Locale.ROOT," · first token %.2fs",first):"")+"\nMeasured: "+time("qwenAt")
                :"Token speed: not measured yet") );
        var b=owner.getSystemService(BatteryManager.class);
        int battery=b==null?-1:b.getIntProperty(BatteryManager.BATTERY_PROPERTY_CAPACITY);
        var memory=new ActivityManager.MemoryInfo();
        var manager=owner.getSystemService(ActivityManager.class);
        if(manager!=null)manager.getMemoryInfo(memory);
        var c=owner.getSystemService(ConnectivityManager.class);
        var n=c==null?null:c.getNetworkCapabilities(c.getActiveNetwork());
        String net=n==null?"Not connected":n.hasTransport(NetworkCapabilities.TRANSPORT_VPN)?"VPN"
                :n.hasTransport(NetworkCapabilities.TRANSPORT_WIFI)?"Wi-Fi"
                :n.hasTransport(NetworkCapabilities.TRANSPORT_CELLULAR)?"Cellular":"Connected";
        hardware.setText(net+" · Battery "+(battery>=0&&battery<=100?battery+"%":"unavailable")
                +"\n"+(memory.totalMem==0?"Memory unavailable":gib(memory.availMem)+" / "+gib(memory.totalMem)+" RAM available")
                +"\n"+gib(owner.getFilesDir().getUsableSpace())+" storage available");
        mesh.setText(studio.get()+"\nStudio last ready: "+time("studioReady")+"\nLast request handed off: "+time("studioSend")
                +"\nOther devices and Studio token speed: not reported");
        peripherals.setText(accessories.diagnostics());
        bluetooth.setVisibility(accessories.allowed()?android.view.View.GONE:android.view.View.VISIBLE);
        notices.setText(alerts.get()+"\nLast orb preview: "+time("orbAt")+"\nCall previews do not record audio.");
    }
    private static String gib(long bytes){return String.format(Locale.ROOT,"%.1f GiB",bytes/1073741824.0);}
    private int dp(int n){return Math.round(owner.getResources().getDisplayMetrics().density*n);}
}
