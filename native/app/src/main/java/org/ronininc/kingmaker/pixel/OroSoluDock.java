package org.ronininc.kingmaker.pixel;

import android.content.Context;
import android.security.keystore.KeyGenParameterSpec;
import android.security.keystore.KeyProperties;
import android.util.Base64;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.security.KeyStore;
import java.security.MessageDigest;
import java.security.SecureRandom;
import javax.crypto.Cipher;
import javax.crypto.KeyGenerator;
import javax.crypto.SecretKey;
import javax.crypto.spec.GCMParameterSpec;
import javax.net.ssl.HttpsURLConnection;
import org.json.JSONObject;

/** Android owns the device proof; Launcher/CRM cookies remain in the external browser. */
final class OroSoluDock {
    static final String ROOT="https://company.example.invalid/api/connectors/launcher/studio/";
    private static final String ALIAS="ronin-orosolu-launcher-dock-v1";
    private final android.content.SharedPreferences prefs;
    record Result(boolean passed, String message) {}
    OroSoluDock(Context context){prefs=context.getSharedPreferences(ALIAS,Context.MODE_PRIVATE);}
    private static String hex(byte[] bytes){
        StringBuilder b=new StringBuilder(bytes.length*2);
        for(byte value:bytes){b.append(Character.forDigit((value>>4)&15,16));b.append(Character.forDigit(value&15,16));}
        return b.toString();
    }
    private static SecretKey key(boolean create)throws Exception{
        var ks=KeyStore.getInstance("AndroidKeyStore");ks.load(null);
        if(ks.getKey(ALIAS,null) instanceof SecretKey k)return k;
        if(!create)throw new IllegalStateException("No device key");
        var gen=KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES,"AndroidKeyStore");
        gen.init(new KeyGenParameterSpec.Builder(ALIAS,KeyProperties.PURPOSE_ENCRYPT|KeyProperties.PURPOSE_DECRYPT)
            .setBlockModes(KeyProperties.BLOCK_MODE_GCM).setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE).setKeySize(256).build());
        return gen.generateKey();
    }
    String begin(){
        try{
            byte[] randomness=new byte[32];new SecureRandom().nextBytes(randomness);
            String token=hex(randomness);
            var c=Cipher.getInstance("AES/GCM/NoPadding");c.init(Cipher.ENCRYPT_MODE,key(true));
            var raw=token.getBytes(StandardCharsets.US_ASCII);
            String challenge=hex(MessageDigest.getInstance("SHA-256").digest(raw));
            if(!prefs.edit().putString("iv",Base64.encodeToString(c.getIV(),Base64.NO_WRAP))
                    .putString("secret",Base64.encodeToString(c.doFinal(raw),Base64.NO_WRAP)).putBoolean("chat",true).commit())return null;
            return ROOT+"native-chat-approve/"+challenge;
        }catch(Exception e){return null;}
    }
    boolean pending(){return prefs.contains("secret");}
    boolean selected(){return pending()&&prefs.getBoolean("chat",false);}
    void forget(){prefs.edit().clear().apply();}
    Result test(){return send(null,null,false);}
    Result ask(String prompt,String requestKey){return send(prompt,requestKey,false);}
    java.util.List<String> active(String key){Result r=send(null,key,true);String s=r.message();return !r.passed()||s.isEmpty()?java.util.List.of():java.util.List.of(s.split(","));}
    private Result send(String prompt,String requestKey,boolean activity){
        HttpsURLConnection c=null;
        try{
            String iv=prefs.getString("iv",null),box=prefs.getString("secret",null);
            if(iv==null||box==null)return new Result(false,"Connect your OroSolu Launcher account first.");
            var decrypt=Cipher.getInstance("AES/GCM/NoPadding");
            decrypt.init(Cipher.DECRYPT_MODE,key(false),new GCMParameterSpec(128,Base64.decode(iv,Base64.DEFAULT)));
            String verifier=new String(decrypt.doFinal(Base64.decode(box,Base64.DEFAULT)),StandardCharsets.US_ASCII);
            if(prompt!=null&&(prompt.isBlank()||prompt.length()>1000))return new Result(false,"Keep the question under 1,000 characters.");
            c=(HttpsURLConnection)new URL(ROOT+(activity?"native-activity":prompt==null?"native-proof":"native-turn")).openConnection();
            c.setInstanceFollowRedirects(false);c.setUseCaches(false);c.setConnectTimeout(activity?2500:7000);c.setReadTimeout(activity?2800:prompt==null?32000:66000);
            c.setRequestMethod("POST");c.setDoOutput(true);c.setRequestProperty("Content-Type","application/json");c.setRequestProperty("Accept","application/json");
            var request=new JSONObject().put("verifier",verifier);
            if(prompt!=null)request.put("prompt",prompt);
            if(requestKey!=null)request.put("requestKey",requestKey);
            byte[] body=request.toString().getBytes(StandardCharsets.UTF_8);
            c.setFixedLengthStreamingMode(body.length);
            try(var stream=c.getOutputStream()){stream.write(body);}
            int code=c.getResponseCode();
            if(activity&&code!=200)return new Result(false,"");
            if(code==401||code==403)return new Result(false,"Approve this phone in your browser using your OroSolu Launcher account, then try again.");
            if(code==429)return new Result(false,"The Studio is finishing another test. Try again in a few seconds.");
            if(code!=200)return new Result(false,"The Studio relay didn’t answer this test (HTTP "+code+").");
            try(var in=c.getInputStream()){
                byte[] reply=in.readNBytes(12001);
                if(reply.length>12000)return new Result(false,"Unexpected reply from the Studio relay.");
                var value=new JSONObject(new String(reply,StandardCharsets.UTF_8));
                if(activity){
                    var array=value.optJSONArray("active");
                    var active=new java.util.LinkedHashSet<String>();
                    if(array!=null)for(int i=0;i<Math.min(array.length(),7);i++){
                        String id=array.optString(i);
                        if(java.util.Set.of("kingmaker","hermes","openbot","blender","muse","godot","solomon").contains(id))active.add(id);
                    }
                    return new Result(true,String.join(",",active));
                }
                String answer=value.optString("answer");
                if(value.optBoolean("kingmakerAnswered",false)&&!answer.isBlank()&&answer.length()<=2400&&(prompt!=null||"42".equals(answer)))
                    return new Result(true,answer);
            }
            return new Result(false,"No verified Kingmaker answer came back.");
        }catch(Exception e){return new Result(false,"Could not reach the OroSolu Studio relay.");}
        finally{if(c!=null)c.disconnect();}
    }
}
