package org.ronininc.kingmaker.pixel;

import android.app.Service;
import android.content.Intent;
import android.os.*;

/** Isolate native panics from the Home/assistant UI. Same application UID, not exported. */
public final class StudioMeshService extends Service {
    static final int CONNECT=1, APPROVAL=2, FORGET=3, CLOSE=4, TURN=5;
    private HandlerThread worker;
    private StudioMesh mesh;
    private Messenger requests;
    @Override public void onCreate(){
        super.onCreate();
        worker=new HandlerThread("Private Studio mesh");
        worker.start();
        mesh=new StudioMesh(this);
        requests=new Messenger(new Handler(worker.getLooper(),this::receive));
    }
    @Override public IBinder onBind(Intent intent){return requests.getBinder();}
    private boolean receive(Message in){
        if(in.sendingUid!=android.os.Process.myUid()||in.replyTo==null)return true;
        Bundle out=new Bundle();
        try {
            Bundle args=in.getData();
            switch(in.what){
                case CONNECT -> mesh.connectOrResume(args.getBoolean("manual"));
                case APPROVAL -> out.putString("value",mesh.approval());
                case FORGET -> mesh.disconnect();
                case CLOSE -> mesh.close();
                case TURN -> {
                    var answer=mesh.ask(args.getString("prompt"),args.getString("id"),args.getString("workspace"),args.getString("phoneText"),picture(args));
                    out.putString("value",answer.text());out.putString("speaker",answer.speaker());
                    out.putBoolean("pictureSeen",answer.pictureSeen());
                    out.putString("phoneWriteDraft",answer.phoneWriteDraft());
                    out.putInt("tokens",answer.metrics().tokens());
                    out.putDouble("rate",answer.metrics().tokensPerSecond());
                    out.putInt("percent",answer.metrics().percent());
                }
                default -> {}
            }
        }catch(StudioMesh.PhoneFileUnsupported ignored){
            out.putBoolean("phoneFileUnsupported",true);
        }catch(StudioMesh.WrongWorkspace ignored){
            out.putBoolean("workspaceMismatch",true);
        }catch(Exception | LinkageError ignored){
            out.putBoolean("failed",true);
        }
        if(in.what==TURN)out.putBoolean("handedOff",mesh.handedOff());
        out.putBoolean("takesPictures",mesh.takesPictures());
        out.putString("state",mesh.state().name());
        out.putBoolean("profile",mesh.hasPairing());
        Message reply=Message.obtain();
        reply.arg1=in.arg1;reply.setData(out);
        try{in.replyTo.send(reply);}catch(RemoteException ignored){}
        return true;
    }
    /** A picture is far over the message limit, so it crosses from Home in shared memory and is never a file. */
    private static byte[] picture(Bundle args) throws Exception {
        if(!args.containsKey("phonePicture"))return null;
        int length=args.getInt("phonePictureBytes");
        try(SharedMemory shared=args.getParcelable("phonePicture")){
            if(shared==null||length<1||length>PhoneFileGrant.MAX_PICTURE_BYTES||length>shared.getSize())
                throw new StudioMesh.PhoneFileUnsupported();
            var view=shared.mapReadOnly();
            try{byte[] copy=new byte[length];view.get(copy);return copy;}
            finally{SharedMemory.unmap(view);}
        }
    }
    @Override public void onDestroy(){
        new Handler(worker.getLooper()).post(mesh::close);
        worker.quitSafely();
        super.onDestroy();
    }
}
