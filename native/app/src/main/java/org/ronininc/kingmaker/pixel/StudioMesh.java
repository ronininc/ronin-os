package org.ronininc.kingmaker.pixel;

import android.content.Context;
import android.content.SharedPreferences;
import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.InputStream;
import java.net.URI;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.util.Base64;
import java.util.UUID;
import javax.net.ssl.HttpsURLConnection;
import org.json.JSONObject;

/** Launcher-authorized native mesh. This class is called on the mesh worker, never UI. */
final class StudioMesh {
    static final String AUTH="https://company.example.invalid/api/connectors/launcher/studio/";
    enum State { UNAVAILABLE, UNPAIRED, WAITING, CONNECTING, OFFLINE, VERIFIED, APPROVAL_REQUIRED, NATIVE_INTERRUPTED }
    record Pair(String verifier,String hostname,String endpoint,String service,String state) {}
    record Lease(String value,long expires) {}
    record Reply(int status,JSONObject body) {}
    private final Context context;
    private final SharedPreferences config;
    private NativePeerBinding transport;
    private Object peer;
    private String studioId,verifiedWorkspace;
    private boolean supportsPhoneText,supportsPicture,handedOff;
    /** One 8 MB picture as base64 with its JSON escapes, plus the words. Matches maxPictureTurn in mesh-native. */
    private static final int MAX_PICTURE_TURN=11_500_000;
    static final class PhoneFileUnsupported extends Exception {}
    static final class WrongWorkspace extends Exception {}
    private volatile State state;
    StudioMesh(Context app) {
        context=app.getApplicationContext();
        config=context.getSharedPreferences("native-studio-mesh-v1",Context.MODE_PRIVATE);
        state=!NativePeerBinding.packaged()?State.UNAVAILABLE:config.getBoolean("nativeOpening",false)?State.NATIVE_INTERRUPTED:
            config.contains("paired")?State.OFFLINE:
            config.contains("pending")?State.WAITING:State.UNPAIRED;
    }
    State state(){return state;}
    boolean hasPairing(){return config.contains("paired");}
    void connectOrResume(boolean manual){
        if(state==State.UNAVAILABLE)return;
        if(config.getBoolean("nativeOpening",false)&&!manual){state=State.NATIVE_INTERRUPTED;return;}
        if(config.contains("pending"))finishApproval();
        else refresh();
    }
    boolean ready(){return state==State.VERIFIED;}
    String approval() throws Exception {
        if(state==State.UNAVAILABLE)throw new IllegalStateException();
        String key=config.getString("pending",null);
        if(key==null){
            byte[] bytes=new byte[32];new SecureRandom().nextBytes(bytes);
            key=Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
            if(!config.edit().putString("pending",key).commit())throw new IllegalStateException();
        }
        byte[] digest=MessageDigest.getInstance("SHA-256").digest(key.getBytes(StandardCharsets.UTF_8));
        StringBuilder hex=new StringBuilder();
        for(byte b:digest)hex.append(String.format(java.util.Locale.ROOT,"%02x",b&255));
        if(!ready())state=State.WAITING;
        return AUTH+"native-mesh-approve/"+hex;
    }
    void finishApproval(){
        String key=config.getString("pending",null);
        if(key==null || state==State.UNAVAILABLE)return;
        state=State.CONNECTING;
        try{
            Reply reply=post("native-mesh-enroll",key);
            if(reply.status==202||reply.status==429){state=State.WAITING;return;}
            if(reply.status==409||reply.status==410){config.edit().remove("pending").commit();state=State.APPROVAL_REQUIRED;return;}
            if(reply.status==401||reply.status==403){state=State.APPROVAL_REQUIRED;return;}
            if(reply.status!=200){state=State.OFFLINE;return;}
            JSONObject b=reply.body;
            Pair pair=new Pair(key,b.getString("hostname"),b.getString("endpoint"),b.getString("service"),UUID.randomUUID().toString());
            requirePair(pair);
            Lease first=leaseFrom(b);
            String grant=b.getString("oneUseGrant");
            if(!secret(grant))throw new IllegalArgumentException();
            var saved=new JSONObject().put("verifier",key).put("hostname",pair.hostname)
                .put("endpoint",pair.endpoint).put("service",pair.service).put("state",pair.state);
            // An enrollment grant is delivered once. Persist the verifier and peer metadata
            // before JNI so the same enrollment can resume after a native process failure.
            // The one-use grant is never written to storage.
            if(!config.edit().putString("paired",saved.toString()).remove("pending").commit())throw new IllegalStateException();
            connectTracked(pair,grant,first);
            state=State.VERIFIED;
        }catch(Exception | LinkageError lost){close();state=State.OFFLINE;}
    }
    void refresh(){
        if(state==State.UNAVAILABLE)return;
        String stored=config.getString("paired",null);
        if(stored==null)return;
        state=State.CONNECTING;
        try{
            Pair pair=decode(stored);
            Lease initial=freshLease(pair);
            refreshPeer(pair,initial);
            state=State.VERIFIED;
        }catch(SecurityException denied){close();state=State.APPROVAL_REQUIRED;}
        catch(NeedsEnrollment noNode){close();state=State.APPROVAL_REQUIRED;}
        catch(Exception | LinkageError offline){close();state=State.OFFLINE;}
    }
    record Answer(String text,String speaker,StudioTurnMetrics metrics,String phoneWriteDraft,boolean pictureSeen) {
        /** Without the Studio's own word for it, an answer is never shown or spoken as one that saw the picture. */
        Answer wordsOnly(){
            return new Answer("Your Studio answered the words only. It did not confirm that it saw the picture.\n\n"+text,
                speaker,metrics,phoneWriteDraft,false);
        }
    }
    boolean takesPictures(){return supportsPicture;}
    /** False only when nothing of the last turn left this phone. */
    boolean handedOff(){return handedOff;}
    Answer ask(String prompt,String requestId,String workspace,String selectedPhoneText,byte[] picture) throws Exception {
        handedOff=false;
        if(!ready()||peer==null||prompt==null||prompt.isBlank()||prompt.length()>2400)throw new IllegalStateException();
        try{
            Pair pair=decode(config.getString("paired",null));
            Lease lease=freshLease(pair);
            refreshPeer(pair,lease);
            JSONObject turn=new JSONObject().put("prompt",prompt).put("requestId",requestId);
            OrbAgent requested="ronin".equals(workspace)?OrbAgent.STUDIO:"orosolu".equals(workspace)?OrbAgent.OROSOLU:null;
            if(requested==null||!requested.matchesStudio(verifiedWorkspace))throw new WrongWorkspace();
            turn.put("workspace",workspace);
            if(selectedPhoneText!=null){
                String granted=new PhoneFileGrant(selectedPhoneText).consume(verifiedWorkspace,supportsPhoneText);
                if(granted==null)throw new PhoneFileUnsupported();
                turn.put("phoneFile",new JSONObject().put("format","text/plain").put("text",granted));
            }
            if(picture!=null){
                String format=PhoneFileGrant.pictureFormat(picture);
                byte[] granted=format==null||selectedPhoneText!=null?null:
                    new PhoneFileGrant(picture).consumePicture(verifiedWorkspace,supportsPicture);
                if(granted==null)throw new PhoneFileUnsupported();
                turn.put("phoneFile",new JSONObject().put("format",format).put("data",Base64.getEncoder().encodeToString(granted)));
            }
            String body=turn.toString();
            if(body.getBytes(StandardCharsets.UTF_8).length>(picture==null?8192:MAX_PICTURE_TURN))throw new PhoneFileUnsupported();
            handedOff=true;
            JSONObject result=bounded(picture==null?transport.turn(peer,body,lease.value):transport.pictureTurn(peer,body,lease.value));
            if(!Boolean.TRUE.equals(result.opt("mesh"))||!requestId.equals(result.optString("requestId"))
                    ||!workspace.equals(result.optString("workspace"))
                    ||!(result.opt("answer") instanceof String answer)||answer.isBlank()) throw new IllegalStateException();
            JSONObject telemetry=result.optJSONObject("telemetry");
            var reported=telemetry==null?StudioTurnMetrics.reported(null,null,null):
                StudioTurnMetrics.reported(telemetry.opt("tokens"),telemetry.opt("tokensPerSecond"),telemetry.opt("percent"));
            String speaker=result.optString("speaker","");
            if(!java.util.Set.of("solomon","kingmaker","hermes","openbot").contains(speaker))speaker="";
            var proposed=result.optJSONObject("phoneWrite");
            String draft=selectedPhoneText!=null&&proposed!=null
                &&"save-new-text".equals(proposed.optString("operation"))&&proposed.opt("text") instanceof String text
                &&PhoneFileGrant.valid(text)?text:null;
            return new Answer(answer,speaker,reported,draft,picture!=null&&Boolean.TRUE.equals(result.opt("pictureSeen")));
        }catch(WrongWorkspace | PhoneFileUnsupported mismatch){throw mismatch;}
        catch(SecurityException denied){close();state=State.APPROVAL_REQUIRED;throw denied;}
        catch(Exception | LinkageError offline){close();state=State.OFFLINE;throw new IllegalStateException();}
    }
    void disconnect(){
        close();
        config.edit().remove("pending").remove("paired").remove("nativeOpening").commit();
        if(state!=State.UNAVAILABLE)state=State.UNPAIRED;
    }
    void close(){
        studioId=null;verifiedWorkspace=null;supportsPhoneText=false;supportsPicture=false;
        if(transport!=null)transport.close(peer);
        peer=null;
        if(state==State.VERIFIED)state=State.OFFLINE;
    }
    private void refreshPeer(Pair pair,Lease lease)throws Exception{
        if(peer==null){connectTracked(pair,"",lease);return;}
        try{checkWith(lease);}
        catch(SecurityException denied){throw denied;}
        catch(Exception transportError){
            // Only the read-only probe retries. Keep the same no-backup node
            // state and existing device verifier; never repeat enrollment or a turn.
            close();
            connectTracked(pair,"",lease);
        }
    }
    private static final class NeedsEnrollment extends Exception {}
    private void connectTracked(Pair pair,String grant,Lease initial) throws Exception {
        if(!config.edit().putBoolean("nativeOpening",true).commit())throw new IllegalStateException();
        try{connect(pair,grant,initial);}
        finally{config.edit().remove("nativeOpening").commit();}
    }
    private void connect(Pair pair,String grant,Lease initial) throws Exception {
        close();
        requirePair(pair);
        transport=new NativePeerBinding();
        File dir=new File(context.getNoBackupFilesDir(),"studio-peer-"+pair.state);
        if(grant.isEmpty()){
            var entries=dir.list();
            if(entries==null||entries.length==0)throw new NeedsEnrollment();
        }else if(!dir.isDirectory()&&!dir.mkdir())throw new IllegalStateException();
        // Capture a short-lived lease for the first connection; refresh on expiry. Every user turn
        // requests a current Launcher lease, so loss of approval cannot route a new prompt.
        var last=new java.util.concurrent.atomic.AtomicReference<>(initial);
        peer=transport.open(context,pair.endpoint,pair.hostname,pair.service,dir.getAbsolutePath(),grant,()->{
            Lease a=last.get();
            if(a.expires-System.currentTimeMillis()<5000){a=freshLease(pair);last.set(a);}
            return a.value;
        });
        checkWith(initial.expires-System.currentTimeMillis()<5000?freshLease(pair):initial);
    }
    private void checkWith(Lease lease) throws Exception{
        String local=transport.nodeAddress(peer);
        if(local==null||!privateService(local+":1"))throw new IllegalStateException();
        JSONObject proof=bounded(transport.check(peer,lease.value));
        String candidate=proof.optString("studioId");
        if(!Boolean.TRUE.equals(proof.opt("mesh"))||!candidate.matches("[A-Za-z0-9_.:-]{1,120}")
            ||(studioId!=null&&!studioId.equals(candidate)))throw new SecurityException();
        studioId=candidate;
        verifiedWorkspace=proof.optString("workspace","");
        supportsPhoneText=false;supportsPicture=false;
        var capabilities=proof.optJSONArray("capabilities");
        if(capabilities!=null)for(int i=0;i<Math.min(24,capabilities.length());i++){
            if(PhoneFileGrant.CAPABILITY.equals(capabilities.optString(i)))supportsPhoneText=true;
            if(PhoneFileGrant.PICTURE_CAPABILITY.equals(capabilities.optString(i)))supportsPicture=transport.takesPictures();
        }
    }
    private static Pair decode(String input) throws Exception{
        JSONObject b=bounded(input);
        Pair pair=new Pair(b.getString("verifier"),b.getString("hostname"),b.getString("endpoint"),b.getString("service"),b.getString("state"));
        requirePair(pair);return pair;
    }
    private static void requirePair(Pair p)throws Exception{
        URI endpoint=new URI(p.endpoint);
        if(!"wss".equals(endpoint.getScheme())||endpoint.getHost()==null||endpoint.getUserInfo()!=null
            ||endpoint.getFragment()!=null||endpoint.getQuery()!=null||!(endpoint.getPort()==-1||endpoint.getPort()==443)
            ||!p.hostname.matches("[a-z0-9][a-z0-9-]{0,62}")||!privateService(p.service)
            ||!secret(p.verifier)||!UUID.fromString(p.state).toString().equals(p.state))throw new IllegalArgumentException();
    }
    private static boolean privateService(String s){
        if(s==null||!s.matches("100\\.[0-9]{1,3}\\.[0-9]{1,3}\\.[0-9]{1,3}:[0-9]{1,5}"))return false;
        String[] chunks=s.split("[.:]");
        int b=Integer.parseInt(chunks[1]),c=Integer.parseInt(chunks[2]),d=Integer.parseInt(chunks[3]),port=Integer.parseInt(chunks[4]);
        return b>=64&&b<=127&&c<=255&&d<=255&&port>0&&port<=65535;
    }
    private static boolean secret(String s){return s!=null&&s.matches("[A-Za-z0-9_.~-]{24,2048}");}
    private static Lease freshLease(Pair p)throws Exception{
        Reply r=post("native-mesh-lease",p.verifier);
        if(r.status==401||r.status==403)throw new SecurityException();
        if(r.status!=200)throw new IllegalStateException();
        return leaseFrom(r.body);
    }
    private static Lease leaseFrom(JSONObject b)throws Exception{
        String token=b.getString("lease");
        long time=b.getLong("expiresAt");
        if(!secret(token)||time<=System.currentTimeMillis())throw new SecurityException();
        return new Lease(token,time);
    }
    private static JSONObject bounded(String data)throws Exception{
        if(data==null||data.length()>65536)throw new IllegalArgumentException();
        return new JSONObject(data);
    }
    private static Reply post(String route,String verifier)throws Exception{
        HttpsURLConnection c=(HttpsURLConnection)new URI(AUTH+route).toURL().openConnection();
        c.setInstanceFollowRedirects(false);c.setConnectTimeout(8000);c.setReadTimeout(8000);
        c.setRequestMethod("POST");c.setRequestProperty("Content-Type","application/json");
        c.setRequestProperty("Accept","application/json");c.setUseCaches(false);c.setDoOutput(true);
        byte[] body=new JSONObject().put("verifier",verifier).toString().getBytes(StandardCharsets.UTF_8);
        c.setFixedLengthStreamingMode(body.length);
        try{
            try(var out=c.getOutputStream()){out.write(body);}
            int status=c.getResponseCode();
            if(status!=200)return new Reply(status,null);
            String type=c.getContentType();
            if(type==null||!type.toLowerCase(java.util.Locale.ROOT).startsWith("application/json"))throw new IllegalStateException();
            try(InputStream input=c.getInputStream();var out=new ByteArrayOutputStream()){
                byte[] bytes=new byte[2048];int n;
                while((n=input.read(bytes))!=-1){if(out.size()+n>65536)throw new IllegalStateException();out.write(bytes,0,n);}
                return new Reply(status,bounded(out.toString(StandardCharsets.UTF_8.name())));
            }
        }finally{c.disconnect();}
    }
}
