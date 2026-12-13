package org.ronininc.kingmaker.pixel;

import java.net.URI;

/** Data-only, explicit Android app shortcut. Never parse this as an Intent URI. */
record VoiceCallTarget(String packageName,String uri) {
    static VoiceCallTarget parse(String app,String link){
        if(app==null||link==null)return null;
        app=app.strip();link=link.strip();
        if(app.length()>180||!app.matches("[A-Za-z][A-Za-z0-9_]*(\\.[A-Za-z][A-Za-z0-9_]*)+")||link.length()>512)return null;
        try{
            var target=new URI(link);
            if(target.isOpaque()||target.getHost()==null||target.getRawUserInfo()!=null||
                target.getRawQuery()!=null||target.getRawFragment()!=null||target.getPort()!=-1)return null;
            String scheme=target.getScheme().toLowerCase(java.util.Locale.ROOT);
            if(java.util.Set.of("http","intent","file","content","javascript","data","android-app","tel","sms","mailto","market","geo","about","blob").contains(scheme))return null;
            if(scheme.equals("https")&&(target.getPath()==null||target.getPath().equals("/")||target.getPath().isEmpty()))return null;
            return new VoiceCallTarget(app,link);
        }catch(java.net.URISyntaxException|NullPointerException e){return null;}
    }
}
