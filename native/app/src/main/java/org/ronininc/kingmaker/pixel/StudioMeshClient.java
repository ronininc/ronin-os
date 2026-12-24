package org.ronininc.kingmaker.pixel;

import android.content.*;
import android.os.*;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicReference;

/** Only the Studio worker blocks here; no JNI is loaded in Home. */
final class StudioMeshClient {
    private final Context app;
    private final HandlerThread replies=new HandlerThread("Studio mesh callbacks");
    private final Messenger receiver;
    private final Object lock=new Object();
    private volatile StudioMesh.State state;
    private volatile boolean profile;
    private volatile Messenger remote;
    private volatile ServiceConnection connection;
    private CountDownLatch bound;
    private int nextId;
    private record Pending(int id,CountDownLatch done,AtomicReference<Bundle> result) {}
    private Pending pending;
    StudioMeshClient(Context context){
        app=context.getApplicationContext();
        state=NativePeerBinding.packaged()?StudioMesh.State.UNPAIRED:StudioMesh.State.UNAVAILABLE;
        replies.start();
        receiver=new Messenger(new Handler(replies.getLooper(),m->{
            synchronized(lock){
                if(pending!=null&&m.arg1==pending.id){
                    pending.result.set(m.getData());pending.done.countDown();
                }
            }
            return true;
        }));
    }
    StudioMesh.State state(){return state;}
    boolean hasPairing(){return profile;}
    boolean ready(){return state==StudioMesh.State.VERIFIED&&remote!=null;}
    void connect(boolean manual){call(StudioMeshService.CONNECT,packet("manual",manual),90);}
    String approval(){return call(StudioMeshService.APPROVAL,new Bundle(),15).getString("value");}
    private volatile boolean wrongWorkspace,phoneFileUnsupported,takesPictures,delivered,handedOff;
    boolean workspaceMismatch(){return wrongWorkspace;}
    boolean phoneFileUnsupported(){return phoneFileUnsupported;}
    /** What the Studio last said about pictures. Every turn asks again before one is sent. */
    boolean takesPictures(){return ready()&&takesPictures;}
    /** False only when nothing of the last turn left this phone; a turn cut off half way counts as handed off. */
    boolean handedOff(){return handedOff;}
    StudioMesh.Answer ask(String prompt,String id,String workspace,String selectedPhoneText,byte[] picture){
        wrongWorkspace=false;phoneFileUnsupported=false;handedOff=false;
        Bundle b=new Bundle();b.putString("prompt",prompt);b.putString("id",id);b.putString("workspace",workspace);
        b.putString("phoneText",selectedPhoneText);
        Bundle reply;
        try(SharedMemory shared=picture==null?null:share(picture)){
            if(shared!=null){b.putParcelable("phonePicture",shared);b.putInt("phonePictureBytes",picture.length);}
            reply=call(StudioMeshService.TURN,b,90);
        }catch(android.system.ErrnoException noMemory){return null;}
        handedOff=delivered&&reply.getBoolean("handedOff",true);
        wrongWorkspace=reply.getBoolean("workspaceMismatch");
        phoneFileUnsupported=reply.getBoolean("phoneFileUnsupported");
        String text=reply.getString("value");
        return text==null?null:new StudioMesh.Answer(text,reply.getString("speaker",""),
            StudioTurnMetrics.reported(reply.get("tokens"),reply.get("rate"),reply.get("percent")),reply.getString("phoneWriteDraft"),
            reply.getBoolean("pictureSeen"));
    }
    private static SharedMemory share(byte[] picture) throws android.system.ErrnoException {
        SharedMemory shared=SharedMemory.create("look",picture.length);
        try{
            var view=shared.mapReadWrite();
            try{view.put(picture);}finally{SharedMemory.unmap(view);}
            shared.setProtect(android.system.OsConstants.PROT_READ);
            return shared;
        }catch(RuntimeException | android.system.ErrnoException failed){shared.close();throw failed;}
    }
    void disconnect(){call(StudioMeshService.FORGET,new Bundle(),15);}
    void close(){
        if(remote!=null)call(StudioMeshService.CLOSE,new Bundle(),10);
        unbind();
    }
    void dispose(){unbind();replies.quitSafely();}
    private static Bundle packet(String k,boolean v){Bundle b=new Bundle();b.putBoolean(k,v);return b;}
    private void unbind(){
        ServiceConnection c;
        synchronized(lock){c=connection;connection=null;remote=null;if(bound!=null)bound.countDown();}
        if(c!=null)try{app.unbindService(c);}catch(IllegalArgumentException ignored){}
        if(state==StudioMesh.State.VERIFIED)state=StudioMesh.State.OFFLINE;
    }
    private Messenger connectBinder() throws InterruptedException {
        if(remote!=null)return remote;
        unbind();
        final CountDownLatch wait=new CountDownLatch(1);
        ServiceConnection c=new ServiceConnection(){
            @Override public void onServiceConnected(ComponentName n,IBinder b){
                synchronized(lock){
                    if(connection==this){remote=new Messenger(b);wait.countDown();}
                }
            }
            @Override public void onServiceDisconnected(ComponentName n){lost();}
            @Override public void onBindingDied(ComponentName n){lost();}
            @Override public void onNullBinding(ComponentName n){lost();}
            private void lost(){
                synchronized(lock){
                    if(connection!=this)return;
                    remote=null;state=StudioMesh.State.NATIVE_INTERRUPTED;wait.countDown();
                    if(pending!=null)pending.done.countDown();
                }
            }
        };
        synchronized(lock){bound=wait;connection=c;}
        if(!app.bindService(new Intent(app,StudioMeshService.class),c,Context.BIND_AUTO_CREATE)){
            unbind();return null;
        }
        if(!wait.await(8,TimeUnit.SECONDS)){unbind();return null;}
        return remote;
    }
    private Bundle call(int operation,Bundle args,int timeout){
        delivered=false;
        if(state==StudioMesh.State.UNAVAILABLE)return Bundle.EMPTY;
        if(operation==StudioMeshService.CONNECT)state=StudioMesh.State.CONNECTING;
        Pending r=new Pending(++nextId,new CountDownLatch(1),new AtomicReference<>());
        try{
            Messenger service=connectBinder();
            if(service==null)throw new RemoteException();
            synchronized(lock){pending=r;}
            Message m=Message.obtain();m.what=operation;m.arg1=r.id;m.replyTo=receiver;m.setData(args);
            service.send(m);delivered=true;
            if(!r.done.await(timeout,TimeUnit.SECONDS)||r.result.get()==null)throw new RemoteException();
            Bundle result=r.result.get();
            state=StudioMesh.State.valueOf(result.getString("state","OFFLINE"));
            profile=result.getBoolean("profile");takesPictures=result.getBoolean("takesPictures");
            return result;
        }catch(InterruptedException cancelled){Thread.currentThread().interrupt();unbind();}
        catch(RuntimeException|RemoteException unavailable){unbind();state=StudioMesh.State.NATIVE_INTERRUPTED;}
        finally{synchronized(lock){if(pending==r)pending=null;}}
        return Bundle.EMPTY;
    }
}
