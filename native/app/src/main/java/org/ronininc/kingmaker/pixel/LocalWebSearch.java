package org.ronininc.kingmaker.pixel;
import android.content.Context;
import android.net.Uri;
import org.json.JSONObject;
import java.net.URI;
import java.nio.charset.StandardCharsets;
import java.util.regex.Pattern;
import javax.net.ssl.HttpsURLConnection;

final class LocalWebSearch {
    private static final Pattern ASKS=Pattern.compile("^(?:(?:can|could) you )?(?:search (?:the )?web for|look up on the web) (.{2,240})$",Pattern.CASE_INSENSITIVE);
    private final android.content.SharedPreferences prefs;
    LocalWebSearch(Context c){prefs=c.getSharedPreferences("ronin-web-search",Context.MODE_PRIVATE);}
    static String query(String text){var m=ASKS.matcher(text.strip());return m.matches()?m.group(1).strip():null;}
    static URI endpoint(String input) {
        try{var uri=URI.create(input.strip());
            if(!"https".equalsIgnoreCase(uri.getScheme())||uri.getHost()==null||uri.getRawUserInfo()!=null||uri.getRawQuery()!=null
                    ||uri.getRawFragment()!=null||uri.getPort()>65535||uri.getPort()==0
                    ||!uri.getRawPath().matches("/(?:[A-Za-z0-9_-]+/)*search"))return null;
            return uri;
        }catch(RuntimeException ex){return null;}
    }
    boolean save(String input){
        if(input.isBlank()){prefs.edit().remove("url").apply();return true;}
        var uri=endpoint(input);if(uri==null)return false;return prefs.edit().putString("url",uri.toASCIIString()).commit();
    }
    String url(){return prefs.getString("url","");}
    record Results(String excerpts,String sources){}
    Results fetch(String question,java.util.function.BooleanSupplier cancelled){
        var uri=endpoint(url());if(uri==null||cancelled.getAsBoolean())return null;
        HttpsURLConnection connection=null;
        try{
            connection=(HttpsURLConnection)URI.create(uri+"?format=json&q="+Uri.encode(question)).toURL().openConnection();
            connection.setInstanceFollowRedirects(false);connection.setUseCaches(false);
            connection.setConnectTimeout(6000);connection.setReadTimeout(8500);connection.setRequestProperty("Accept","application/json");
            if(connection.getResponseCode()!=200||cancelled.getAsBoolean())return null;
            try(var in=connection.getInputStream()){
                byte[] bytes=in.readNBytes(393_217);
                if(bytes.length>393_216||cancelled.getAsBoolean())return null;
                var rows=new JSONObject(new String(bytes,StandardCharsets.UTF_8)).getJSONArray("results");
                StringBuilder refs=new StringBuilder(), data=new StringBuilder();
                int n=0;
                for(int i=0;i<rows.length()&&n<4;i++){
                    var row=rows.optJSONObject(i);if(row==null)continue;
                    var link=publicLink(row.optString("url"));if(link==null)continue;
                    String title=clean(row.optString("title"),100), snippet=clean(row.optString("content"),300);
                    if(snippet.isBlank())continue;
                    refs.append("\n").append(++n).append(". ").append(title).append("\n").append(link).append("\n");
                    data.append("Source ").append(n).append(": ").append(title).append(". ").append(snippet).append("\n");
                }
                return n==0?null:new Results(data.toString(),refs.toString());
            }
        }catch(Exception ex){return null;}finally{if(connection!=null)connection.disconnect();}
    }
    private static String publicLink(String value){
        if(value.length()>350)return null;
        try{
            var uri=URI.create(value);
            if (!"https".equalsIgnoreCase(uri.getScheme())||uri.getHost()==null||uri.getRawUserInfo()!=null)return null;
            return uri.toASCIIString();
        }catch(RuntimeException ex){return null;}
    }
    private static String clean(String value,int max){
        String s=android.text.Html.fromHtml(value,android.text.Html.FROM_HTML_MODE_LEGACY).toString()
            .replaceAll("[\\p{Cc}\\p{Cf}]+"," ").strip();
        return s.substring(0,Math.min(s.length(),max));
    }
}
