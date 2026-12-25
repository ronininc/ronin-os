package org.ronininc.kingmaker.pixel;

import android.content.Context;
import android.net.ConnectivityManager;
import android.net.LinkAddress;
import android.net.LinkProperties;
import android.net.NetworkCapabilities;
import java.lang.reflect.*;
import org.json.JSONArray;
import org.json.JSONObject;

/** The optional gomobile Android artifact is isolated here; absence is never treated as success. */
final class NativePeerBinding {
    interface Lease { String current() throws Exception; }
    private final Class<?> api, peerType, leaseType, snapshotType;
    NativePeerBinding() throws Exception {
        api=Class.forName("nativepeer.Nativepeer");
        peerType=Class.forName("nativepeer.Peer");
        leaseType=Class.forName("nativepeer.DeviceLease");
        snapshotType=Class.forName("nativepeer.NetworkSnapshot");
    }
    static boolean packaged() {
        if(!java.util.Arrays.asList(android.os.Build.SUPPORTED_ABIS).contains("arm64-v8a"))return false;
        try { Class.forName("nativepeer.Nativepeer",false,NativePeerBinding.class.getClassLoader());return true; }
        catch (Exception | LinkageError error) { return false; }
    }
    Object open(Context context,String endpoint,String host,String service,String dir,String grant,Lease lease) throws Exception {
        Context app=context.getApplicationContext();
        Object net=callback(snapshotType,"snapshot",()->networkSnapshot(app));
        api.getMethod("installAndroidNetwork",snapshotType).invoke(null,net);
        Object scope=callback(leaseType,"current",lease);
        return api.getMethod("openViaGateway",String.class,String.class,String.class,String.class,String.class,leaseType)
            .invoke(null,endpoint,host,service,dir,grant,scope);
    }
    String check(Object peer,String lease) throws Exception {
        return (String)peerType.getMethod("check",String.class).invoke(peer,lease);
    }
    String turn(Object peer,String request,String lease) throws Exception {
        return (String)peerType.getMethod("turn",String.class,String.class).invoke(peer,request,lease);
    }
    /** An older transport has no picture turn. Then no picture is sent, rather than one cut down to fit. */
    boolean takesPictures() {
        try{peerType.getMethod("pictureTurn",String.class,String.class);return true;}
        catch(NoSuchMethodException | LinkageError older){return false;}
    }
    String pictureTurn(Object peer,String request,String lease) throws Exception {
        return (String)peerType.getMethod("pictureTurn",String.class,String.class).invoke(peer,request,lease);
    }
    String nodeAddress(Object peer) throws Exception {
        return (String)peerType.getMethod("nodeAddress").invoke(peer);
    }
    void close(Object peer) {
        if(peer==null)return;
        try{peerType.getMethod("close").invoke(peer);}catch(Exception | LinkageError ignored){}
    }
    private static Object callback(Class<?> type,String method,Lease call){
        return Proxy.newProxyInstance(type.getClassLoader(),new Class<?>[]{type},(obj,m,args)->{
            if(m.getName().equals(method)){try{return call.current();}catch(Exception denied){return "";}}
            return switch(m.getName()){
                case "toString" -> "Native mesh callback";
                case "hashCode" -> System.identityHashCode(obj);
                case "equals" -> obj==args[0];
                default -> throw new UnsupportedOperationException();
            };
        });
    }
    private static String networkSnapshot(Context app) {
        try{
            var manager=app.getSystemService(ConnectivityManager.class);
            if(manager==null)return "[]";
            var active=manager.getActiveNetwork();
            if(active==null)return "[]";
            NetworkCapabilities caps=manager.getNetworkCapabilities(active);
            LinkProperties links=manager.getLinkProperties(active);
            if(caps==null||!caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
                ||links==null||links.getInterfaceName()==null)return "[]";
            var addrs=new JSONArray();
            for(LinkAddress x:links.getLinkAddresses())
                addrs.put(x.getAddress().getHostAddress().split("%",2)[0]+"/"+x.getPrefixLength());
            if(addrs.length()==0)return "[]";
            return new JSONArray().put(new JSONObject()
                .put("name",links.getInterfaceName()).put("index",0)
                .put("mtu",Math.max(0,links.getMtu())).put("addresses",addrs)).toString();
        }catch(Exception denied){return "[]";}
    }
}
