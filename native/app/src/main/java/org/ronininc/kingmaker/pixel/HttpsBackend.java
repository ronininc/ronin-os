package org.ronininc.kingmaker.pixel;

import android.content.Context;
import android.security.keystore.KeyGenParameterSpec;
import android.security.keystore.KeyProperties;
import android.util.Base64;
import org.json.JSONArray;
import org.json.JSONObject;

import javax.crypto.Cipher;
import javax.crypto.KeyGenerator;
import javax.crypto.SecretKey;
import javax.crypto.spec.GCMParameterSpec;
import javax.net.ssl.HttpsURLConnection;
import java.nio.charset.StandardCharsets;
import java.security.KeyStore;
import java.util.Arrays;

final class HttpsBackend {
    static final String PREFS="ronin-ai-backend";
    private final String alias;
    private final android.content.SharedPreferences prefs;
    HttpsBackend(Context context){this(context,null);}
    HttpsBackend(Context context,OrbAgent agent){
        if(agent!=null&&!agent.cloud())throw new IllegalArgumentException("Cloud gateway only");
        String suffix=agent==null?"":"-"+agent.id;
        this.alias="ronin-https-provider-v1"+suffix;
        prefs=context.getSharedPreferences(PREFS+suffix,Context.MODE_PRIVATE);
    }
    boolean configured(){return "https".equals(mode())&&BackendPolicy.endpoint(endpoint())!=null&&!model().isBlank();}
    String mode(){return prefs.getString("mode","studio");}
    String endpoint(){return prefs.getString("endpoint","");}
    String model(){return prefs.getString("model","");}
    void select(String mode){prefs.edit().putString("mode",mode).apply();}
    void remove() {
        prefs.edit().clear().apply();
        try { var store=KeyStore.getInstance("AndroidKeyStore");store.load(null);store.deleteEntry(alias); }
        catch(Exception ignored){}
    }
    private SecretKey key(boolean create) throws Exception {
        var store=KeyStore.getInstance("AndroidKeyStore");store.load(null);
        if(store.getKey(alias,null) instanceof SecretKey secret)return secret;
        if(!create)return null;
        var gen=KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES,"AndroidKeyStore");
        gen.init(new KeyGenParameterSpec.Builder(alias, KeyProperties.PURPOSE_ENCRYPT|KeyProperties.PURPOSE_DECRYPT)
                .setBlockModes(KeyProperties.BLOCK_MODE_GCM).setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
                .setKeySize(256).build());
        return gen.generateKey();
    }
    boolean save(String endpoint,String model,String secret){
        var uri=BackendPolicy.endpoint(endpoint);
        if(uri==null||model.isBlank()||model.length()>180||model.codePoints().anyMatch(Character::isISOControl)
                ||secret.length()>3000||secret.codePoints().anyMatch(Character::isISOControl))return false;
        var edit=prefs.edit();
        try {
            if (!secret.isEmpty()) {
                var c=Cipher.getInstance("AES/GCM/NoPadding");c.init(Cipher.ENCRYPT_MODE,key(true));
                c.updateAAD(uri.toASCIIString().getBytes(StandardCharsets.UTF_8));
                byte[] raw=secret.getBytes(StandardCharsets.UTF_8);
                try{edit.putString("iv",Base64.encodeToString(c.getIV(),Base64.NO_WRAP))
                        .putString("credential",Base64.encodeToString(c.doFinal(raw),Base64.NO_WRAP));}
                finally{Arrays.fill(raw,(byte)0);}
            } else edit.remove("iv").remove("credential");
            return edit.putString("endpoint",uri.toASCIIString()).putString("model",model).putString("mode","https").commit();
        } catch(Exception ex){return false;}
    }
    private String token(String endpoint,String box,String iv) throws Exception {
        if(box==null&&iv==null)return "";
        if(box==null||iv==null)throw new IllegalStateException();
        var sec=key(false); if(sec==null)throw new IllegalStateException();
        var c=Cipher.getInstance("AES/GCM/NoPadding");
        c.init(Cipher.DECRYPT_MODE,sec,new GCMParameterSpec(128,Base64.decode(iv,Base64.DEFAULT)));
        c.updateAAD(endpoint.getBytes(StandardCharsets.UTF_8));
        byte[] raw=c.doFinal(Base64.decode(box,Base64.DEFAULT));
        try{return new String(raw,StandardCharsets.UTF_8);}finally{Arrays.fill(raw,(byte)0);}
    }
    String answer(String request,boolean brief,java.util.function.BooleanSupplier canceled){
        var snapshot=prefs.getAll();
        String target=(String)snapshot.get("endpoint"), model=(String)snapshot.get("model");
        var uri=BackendPolicy.endpoint(target);
        if(uri==null||model==null||!"https".equals(snapshot.get("mode"))||canceled.getAsBoolean())return null;
        HttpsURLConnection conn=null;
        try{
            String secret=token(uri.toASCIIString(),(String)snapshot.get("credential"),(String)snapshot.get("iv"));
            if(canceled.getAsBoolean())return null;
            conn=(HttpsURLConnection)uri.toURL().openConnection();
            conn.setConnectTimeout(5000);conn.setReadTimeout(20_000);conn.setInstanceFollowRedirects(false);
            conn.setUseCaches(false);conn.setRequestMethod("POST");conn.setDoOutput(true);
            conn.setRequestProperty("Content-Type","application/json");
            conn.setRequestProperty("Accept","application/json");
            if(!secret.isEmpty())conn.setRequestProperty("Authorization","Bearer "+secret);
            var messages=new JSONArray();
            if(brief)messages.put(new JSONObject().put("role","system").put("content","For spoken output, use no more than two short sentences."));
            messages.put(new JSONObject().put("role","user").put("content",request));
            byte[] payload=new JSONObject().put("model",model).put("messages",messages).put("stream",false)
                    .toString().getBytes(StandardCharsets.UTF_8);
            conn.setFixedLengthStreamingMode(payload.length);
            if(canceled.getAsBoolean())return null;
            try(var out=conn.getOutputStream()){out.write(payload);}
            if(conn.getResponseCode()!=200||canceled.getAsBoolean())return null;
            try(var in=conn.getInputStream()){
                byte[] body=in.readNBytes(524_289);
                if(body.length>524_288||canceled.getAsBoolean())return null;
                var msg=new JSONObject(new String(body,StandardCharsets.UTF_8)).getJSONArray("choices").getJSONObject(0).getJSONObject("message");
                if(msg.has("tool_calls")&&!msg.isNull("tool_calls"))return null;
                if(!(msg.opt("content") instanceof String text)||text.isBlank())return null;
                return text.substring(0,Math.min(6000,text.length())).strip();
            }
        }catch(Exception ex){return null;}finally{if(conn!=null)conn.disconnect();}
    }
}
