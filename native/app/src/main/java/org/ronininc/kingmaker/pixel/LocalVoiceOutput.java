package org.ronininc.kingmaker.pixel;

import android.content.Context;
import android.os.Handler;
import android.os.Looper;
import android.speech.tts.TextToSpeech;
import android.speech.tts.Voice;

import java.util.Locale;
import java.util.UUID;
import java.util.function.BooleanSupplier;

/** Reads a user-invoked voice turn only, and only with an installed offline voice. */
final class LocalVoiceOutput {
    private final Context context;
    private final Handler main = new Handler(Looper.getMainLooper());
    private TextToSpeech engine;
    private boolean loaded, starting, closed;
    private String pending;
    private BooleanSupplier permitted;
    private java.util.function.Consumer<Boolean> pendingState,activeState;
    private String utterance;
    private boolean speaking;
    LocalVoiceOutput(Context context) { this.context=context.getApplicationContext(); }

    void speak(String result,BooleanSupplier allowed){
        speak(result,allowed,active->{});
    }
    void speak(String result,BooleanSupplier allowed,java.util.function.Consumer<Boolean> state) {
        if (closed || !allowed.getAsBoolean()) return;
        permitted=allowed;pendingState=state;
        pending=result.substring(0,Math.min(900,result.length()));
        if (loaded) { deliver(); return; }
        if (starting) return;
        starting=true;
        engine=new TextToSpeech(context,status -> main.post(() -> {
            if (closed) return;
            starting=false;
            loaded=status==TextToSpeech.SUCCESS;
            if(loaded&&engine!=null){
                int listen=engine.setOnUtteranceProgressListener(new android.speech.tts.UtteranceProgressListener(){
                    @Override public void onStart(String id){main.post(()->{
                        if(id.equals(utterance)&&activeState!=null){speaking=true;activeState.accept(true);}
                    });}
                    @Override public void onDone(String id){main.post(()->finish(id));}
                    @Override public void onError(String id){main.post(()->finish(id));}
                    @Override public void onStop(String id,boolean interrupted){main.post(()->finish(id));}
                });
                if(listen==TextToSpeech.SUCCESS)deliver();
                else {loaded=false;pending=null;pendingState=null;engine.shutdown();engine=null;}
            } else { pending=null;pendingState=null; if(engine!=null)engine.shutdown();engine=null; }
        }));
    }
    private void deliver() {
        String text=pending;pending=null;
        if (text==null || permitted==null || !permitted.getAsBoolean() || engine==null) return;
        try {
            String lang=Locale.getDefault().getLanguage();
            var voices=engine.getVoices();
            if(voices==null) return;
            Voice candidate=null;
            for(Voice v:voices) {
                if(v.isNetworkConnectionRequired() || !lang.equals(v.getLocale().getLanguage())
                        || (v.getFeatures()!=null && v.getFeatures().contains(TextToSpeech.Engine.KEY_FEATURE_NOT_INSTALLED))) continue;
                if(candidate==null || (v.getLocale().equals(Locale.getDefault()) && !candidate.getLocale().equals(Locale.getDefault()))
                        || (v.getLocale().equals(candidate.getLocale()) && v.getQuality()>candidate.getQuality())) candidate=v;
            }
            if(candidate==null || engine.setVoice(candidate)!=TextToSpeech.SUCCESS || engine.getVoice()==null
                    || engine.getVoice().isNetworkConnectionRequired() || !engine.getVoice().getName().equals(candidate.getName())) return;
            finish(utterance);
            utterance=UUID.randomUUID().toString();activeState=pendingState;pendingState=null;
            if(engine.speak(text,TextToSpeech.QUEUE_FLUSH,null,utterance)!=TextToSpeech.SUCCESS)finish(utterance);
        } catch(RuntimeException ignored) {finish(utterance);}
    }
    private void finish(String id){
        if(id==null||!id.equals(utterance))return;
        var state=activeState;
        boolean wasSpeaking=speaking;
        utterance=null;activeState=null;speaking=false;
        if(wasSpeaking&&state!=null)state.accept(false);
    }
    void stop() { pending=null;pendingState=null;permitted=null;finish(utterance);if(engine!=null&&loaded)engine.stop(); }
    void close() { closed=true;stop();if(engine!=null)engine.shutdown(); engine=null; }
}
