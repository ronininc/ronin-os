package org.ronininc.input;

import android.content.Context;
import android.content.Intent;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.speech.RecognitionListener;
import android.speech.RecognizerIntent;
import android.speech.SpeechRecognizer;
import android.speech.tts.TextToSpeech;
import android.speech.tts.UtteranceProgressListener;
import android.speech.tts.Voice;
import java.util.Locale;
import java.util.Set;
import java.util.function.Consumer;

/** Explicit, foreground-only Android on-device speech. No cloud fallback, stored utterances or partial text. */
final class KeyboardVoice {
    private final Context context;
    private final Handler main=new Handler(Looper.getMainLooper());
    private SpeechRecognizer recognition;
    private TextToSpeech tts;
    private long generation;
    private boolean finishing;
    KeyboardVoice(Context context){this.context=context;}
    static boolean available(Context c){
        try{return SpeechRecognizer.isOnDeviceRecognitionAvailable(c);}
        catch(RuntimeException ignored){return false;}
    }
    boolean listening(){return recognition!=null;}
    boolean speaking(){return tts!=null;}
    void cancel(){
        generation++; finishing=false;
        if(recognition!=null){
            SpeechRecognizer old=recognition;recognition=null;
            try{old.cancel();}catch(RuntimeException ignored){}
            try{old.destroy();}catch(RuntimeException ignored){}
        }
        if(tts!=null){
            TextToSpeech old=tts;tts=null;
            try{old.stop();old.shutdown();}catch(RuntimeException ignored){}
        }
    }
    private boolean active(long g){return generation==g;}
    private void doneSpeech(long g,Consumer<String> status,String message){
        if(!active(g))return;
        cancel();status.accept(message);
    }
    void begin(Locale locale,Consumer<String> status,Consumer<String> result){
        cancel();long mine=generation;
        if(!available(context)){status.accept("On-device speech is unavailable on this phone.");return;}
        try{
            recognition=SpeechRecognizer.createOnDeviceSpeechRecognizer(context);
            recognition.setRecognitionListener(new RecognitionListener(){
                @Override public void onReadyForSpeech(Bundle b){if(active(mine))status.accept("Listening on-device · Tap stop");}
                @Override public void onBeginningOfSpeech(){}
                @Override public void onRmsChanged(float rms){}
                @Override public void onBufferReceived(byte[] bytes){}
                @Override public void onEndOfSpeech(){if(active(mine))status.accept("Finishing dictation…");}
                @Override public void onError(int error){
                    String message=error==SpeechRecognizer.ERROR_NO_MATCH||error==SpeechRecognizer.ERROR_SPEECH_TIMEOUT
                        ?"No speech recognized. Try again.":"On-device recognition stopped. Check your offline speech language.";
                    doneSpeech(mine,status,message);
                }
                @Override public void onResults(Bundle b){
                    if(!active(mine))return;
                    var choices=b==null?null:b.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION);
                    String spoken=choices==null||choices.isEmpty()?null:choices.get(0);
                    cancel();
                    if(spoken==null||spoken.isBlank()){status.accept("No speech recognized.");return;}
                    status.accept("");result.accept(spoken.substring(0,Math.min(spoken.length(),1000)));
                }
                @Override public void onPartialResults(Bundle b){}
                @Override public void onEvent(int type,Bundle b){}
            });
            Intent request=new Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH)
                .putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL,RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
                .putExtra(RecognizerIntent.EXTRA_LANGUAGE,locale.toLanguageTag())
                .putExtra(RecognizerIntent.EXTRA_PREFER_OFFLINE,true)
                .putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS,false)
                .putExtra(RecognizerIntent.EXTRA_MAX_RESULTS,1);
            status.accept("Starting on-device dictation…");recognition.startListening(request);
            main.postDelayed(()->doneSpeech(mine,status,"Dictation ended after one minute. Try again."),60_000);
        }catch(RuntimeException ex){doneSpeech(mine,status,"On-device speech is unavailable on this phone.");}
    }
    void finish(Consumer<String> status){
        if(recognition==null||finishing)return;
        finishing=true;
        try{recognition.stopListening();status.accept("Finishing dictation…");}
        catch(RuntimeException ex){cancel();status.accept("On-device recognition stopped.");}
    }
    private static Voice offlineVoice(Set<Voice> voices,Locale wanted){
        if(voices==null)return null;
        Voice languageMatch=null;
        for(Voice v:voices){
            Set<String> features=v.getFeatures();
            if(v.isNetworkConnectionRequired() || features!=null&&features.contains(TextToSpeech.Engine.KEY_FEATURE_NOT_INSTALLED)
                ||!wanted.getLanguage().equals(v.getLocale().getLanguage()))continue;
            if(wanted.equals(v.getLocale()))return v;
            if(languageMatch==null)languageMatch=v;
        }
        return languageMatch;
    }
    void read(String explicitlySelected,Locale locale,Consumer<String> status){
        cancel();
        if(explicitlySelected==null||explicitlySelected.isBlank()){status.accept("Select text in the editor before tapping Read.");return;}
        final long mine=generation;
        final String text=explicitlySelected.substring(0,Math.min(explicitlySelected.length(),500));
        try{
            status.accept("Preparing Android’s offline voice…");
            tts=new TextToSpeech(context,initial->main.post(()->{
                if(!active(mine)||tts==null)return;
                if(initial!=TextToSpeech.SUCCESS){doneSpeech(mine,status,"No Android offline voice is available.");return;}
                try{
                    Voice v=offlineVoice(tts.getVoices(),locale);
                    if(v==null||tts.setVoice(v)!=TextToSpeech.SUCCESS){doneSpeech(mine,status,"No installed offline voice for this language.");return;}
                    tts.setOnUtteranceProgressListener(new UtteranceProgressListener(){
                        @Override public void onStart(String id){}
                        @Override public void onDone(String id){main.post(()->doneSpeech(mine,status,""));}
                        @Override public void onError(String id){main.post(()->doneSpeech(mine,status,"Offline voice could not read the selection."));}
                    });
                    status.accept("Reading selection · Offline voice");
                    int sent=tts.speak(text,TextToSpeech.QUEUE_FLUSH,null,"ronin-selection");
                    if(sent!=TextToSpeech.SUCCESS)doneSpeech(mine,status,"Offline voice could not read the selection.");
                }catch(RuntimeException e){doneSpeech(mine,status,"No Android offline voice is available.");}
            }));
            main.postDelayed(()->doneSpeech(mine,status,"Read aloud stopped."),30_000);
        }catch(RuntimeException ex){doneSpeech(mine,status,"No Android offline voice is available.");}
    }
}
