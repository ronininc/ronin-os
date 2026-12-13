package org.ronininc.kingmaker.pixel;

public final class VoiceCallTargetChecks {
    public static void main(String[] ignored){
        String app="com.example.voice";
        for(String u:new String[]{"example://call","https://voice.example/call"}){
            var t=VoiceCallTarget.parse(app,u);
            if(t==null||!app.equals(t.packageName())||!u.equals(t.uri()))throw new AssertionError(u);
        }
        for(String u:new String[]{"intent://call","https://voice.example/","https://u:p@voice.example/call",
            "https://voice.example/call?token=secret","https://voice.example/call#extra","content://private/call",
            "file://private/call","http://voice.example/call","//voice.example/call","example:opaque","example://call:23",
            "https://voice.example/voice\nnew"})if(VoiceCallTarget.parse(app,u)!=null)throw new AssertionError(u);
        if(VoiceCallTarget.parse("not-a-package","example://call")!=null)throw new AssertionError("invalid package");
        System.out.println("15 direct voice shortcut policy cases passed");
    }
}
