package org.ronininc.kingmaker.pixel;

import android.Manifest;
import android.bluetooth.*;
import android.content.Context;
import android.content.pm.PackageManager;
import android.hardware.usb.UsbManager;
import android.media.AudioDeviceInfo;
import android.media.AudioManager;
import java.util.*;
import java.text.DateFormat;

/** Observations supplied by Android. No discovery scan or accessory access requests. */
final class ConnectedAccessories implements AutoCloseable {
    private final Context context;
    private final BluetoothManager manager;
    private final BluetoothAdapter adapter;
    private final Map<Integer,BluetoothProfile> profiles = new HashMap<>();
    private final Set<Integer> requested = new HashSet<>();
    private Map<String,Long> seen = new LinkedHashMap<>();
    private boolean disposed;
    private final BluetoothProfile.ServiceListener watcher = new BluetoothProfile.ServiceListener() {
        public void onServiceConnected(int profile,BluetoothProfile proxy){
            if (disposed){ release(profile,proxy); return; }
            profiles.put(profile,proxy);
        }
        public void onServiceDisconnected(int profile){profiles.remove(profile);requested.remove(profile);}
    };
    ConnectedAccessories(Context c){
        context=c.getApplicationContext();
        manager=context.getSystemService(BluetoothManager.class);
        adapter=manager==null?null:manager.getAdapter();
    }
    boolean allowed(){return context.checkSelfPermission(Manifest.permission.BLUETOOTH_CONNECT)==PackageManager.PERMISSION_GRANTED;}
    void initialize(){
        if(!allowed()||adapter==null||disposed)return;
        for(int p:new int[]{BluetoothProfile.HEADSET,BluetoothProfile.A2DP,BluetoothProfile.LE_AUDIO}){
            if(!requested.add(p))continue;
            try{ if(!adapter.getProfileProxy(context,watcher,p))requested.remove(p); }
            catch(RuntimeException unavailable){requested.remove(p);}
        }
    }
    private void release(int p,BluetoothProfile proxy){
        try{if(adapter!=null)adapter.closeProfileProxy(p,proxy);}catch(RuntimeException ignored){}
    }
    private static String safe(String value,String fallback){
        if(value==null)return fallback;
        String clean=value.replaceAll("[\\p{Cc}\\p{Cf}]"," ").strip();
        return clean.isBlank()?fallback:clean.substring(0,Math.min(clean.length(),70));
    }
    private void bluetooth(Set<String> names,List<BluetoothDevice> devices){
        for(var device:devices){
            try{names.add(safe(device.getAlias(),safe(device.getName(),"Bluetooth accessory"))+" · Bluetooth");}
            catch(RuntimeException ignored){}
        }
    }
    List<String> capture() {
        var names=new LinkedHashSet<String>();
        if(allowed()){
            for(var profile:profiles.values()) try {bluetooth(names,profile.getConnectedDevices());} catch(RuntimeException ignored){}
            if(manager!=null)try{bluetooth(names,manager.getConnectedDevices(BluetoothProfile.GATT));}catch(RuntimeException ignored){}
        }
        var audio=context.getSystemService(AudioManager.class);
        if(audio!=null)for(var device:audio.getDevices(AudioManager.GET_DEVICES_OUTPUTS)){
            int type=device.getType();
            if(type==AudioDeviceInfo.TYPE_WIRED_HEADPHONES||type==AudioDeviceInfo.TYPE_WIRED_HEADSET)
                names.add("Wired audio · Plugged in");
            else if(type==AudioDeviceInfo.TYPE_USB_HEADSET||type==AudioDeviceInfo.TYPE_USB_DEVICE)
                names.add(safe(String.valueOf(device.getProductName()),"USB audio")+" · USB");
            else if(allowed() && (type==AudioDeviceInfo.TYPE_BLUETOOTH_A2DP||type==AudioDeviceInfo.TYPE_BLUETOOTH_SCO
                ||type==AudioDeviceInfo.TYPE_BLE_HEADSET||type==AudioDeviceInfo.TYPE_BLE_SPEAKER||type==AudioDeviceInfo.TYPE_HEARING_AID))
                names.add(safe(String.valueOf(device.getProductName()),"Bluetooth audio")+" · Bluetooth");
        }
        var usb=context.getSystemService(UsbManager.class);
        if(usb!=null)for(var device:usb.getDeviceList().values()){
            try{names.add(safe(device.getProductName(),"USB accessory")+" · USB");}
            catch(RuntimeException ignored){}
        }
        var next=new LinkedHashMap<String,Long>();
        long now=System.currentTimeMillis();
        for(String name:names) next.put(name,seen.getOrDefault(name,now));
        seen=next;
        return List.copyOf(names);
    }
    String diagnostics(){
        capture();
        var rows=new ArrayList<String>();
        var format=DateFormat.getTimeInstance(DateFormat.SHORT);
        for(var item:seen.entrySet())rows.add(item.getKey()+"\nSeen since "+format.format(new Date(item.getValue())));
        if(rows.isEmpty())rows.add("No accessories reported connected.");
        rows.add(allowed()?"Only connections Android reports are shown.":"Bluetooth details off. Enable Nearby devices to see them.");
        return String.join("\n\n",rows);
    }
    @Override public void close(){
        disposed=true;
        for(var entry:profiles.entrySet())release(entry.getKey(),entry.getValue());
        profiles.clear();requested.clear();seen.clear();
    }
}
