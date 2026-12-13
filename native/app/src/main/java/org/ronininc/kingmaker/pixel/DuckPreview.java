package org.ronininc.kingmaker.pixel;
import java.net.URI;
import java.net.URLEncoder;
import java.net.URLDecoder;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.regex.Pattern;
import javax.net.ssl.HttpsURLConnection;

/** Explicit, bounded preview of ordinary HTML results. No cookies, scripts, remote images, or redirects. */
final class DuckPreview {
    record Hit(String title,String url,String host,String snippet) {}
    private static final Pattern ANCHOR=Pattern.compile("(?is)<a\\b([^>]{1,2200})>(.{0,3500}?)</a\\s*>");
    private static final Pattern CLASS=Pattern.compile("(?is)\\bclass\\s*=\\s*(['\"])(.*?)\\1");
    private static final Pattern HREF=Pattern.compile("(?is)\\bhref\\s*=\\s*(['\"])(.*?)\\1");
    private static final int MAX=262144;
    static List<Hit> fetch(String query) {
        HttpsURLConnection c=null;
        try {
            var uri=URI.create("https://html.duckduckgo.com/html/?q="+URLEncoder.encode(query,StandardCharsets.UTF_8));
            c=(HttpsURLConnection)uri.toURL().openConnection();
            c.setInstanceFollowRedirects(false);c.setConnectTimeout(5000);c.setReadTimeout(6500);
            c.setUseCaches(false);c.setRequestProperty("Accept","text/html");
            if(c.getResponseCode()!=200||c.getContentType()==null||!c.getContentType().toLowerCase(java.util.Locale.ROOT).startsWith("text/html"))return List.of();
            try(var in=c.getInputStream()){
                byte[] raw=in.readNBytes(MAX+1);
                return raw.length>MAX?List.of():parse(new String(raw,StandardCharsets.UTF_8));
            }
        }catch(Exception ignored){return List.of();}finally{if(c!=null)c.disconnect();}
    }
    static List<Hit> parse(String html){
        if(html.length()>MAX||html.contains("challenge-form")||html.contains("anomaly-modal"))return List.of();
        var items=new ArrayList<Hit>();
        var found=ANCHOR.matcher(html);int previous=-1;
        while(found.find()&&items.size()<3){
            var style=attribute(CLASS,found.group(1));
            if(!style.contains("result__a")||style.contains("result__a--ad"))continue;
            int from=Math.max(previous,Math.max(0,found.start()-720));previous=found.end();
            if(html.substring(from,found.start()).contains("result--ad"))continue;
            String link=publicLink(attribute(HREF,found.group(1)).replace("&amp;","&"));
            String title=plain(found.group(2),105),snippet="";
            if(link==null||title.isEmpty()||items.stream().anyMatch(i->i.url().equals(link)))continue;
            var candidates=ANCHOR.matcher(html);
            candidates.region(found.end(),Math.min(html.length(),found.end()+4900));
            while(candidates.find()){
                var cls=attribute(CLASS,candidates.group(1));
                if(cls.contains("result__a"))break;
                if(cls.contains("result__snippet")){snippet=plain(candidates.group(2),170);break;}
            }
            items.add(new Hit(title,link,URI.create(link).getHost(),snippet));
        }
        return List.copyOf(items);
    }
    private static String attribute(Pattern p,String s){var m=p.matcher(s);return m.find()?m.group(2):"";}
    private static String plain(String value,int max){
        String s=value.replaceAll("(?s)<[^>]*>","").replace("&amp;","&").replace("&quot;","\"").replace("&#39;","'").replace("&lt;","<").replace("&gt;",">").replace("&nbsp;"," ")
            .replaceAll("[\\p{Cc}\\p{Cf}\\s]+"," ").strip();
        return s.substring(0,Math.min(s.length(),max));
    }
    private static String publicLink(String x){
        try{
            if(x.startsWith("//"))x="https:"+x;
            var u=URI.create(x);
            if(("duckduckgo.com".equals(u.getHost())||"html.duckduckgo.com".equals(u.getHost()))&&"/l/".equals(u.getPath())&&u.getRawQuery()!=null){
                for(String p:u.getRawQuery().split("&"))if(p.startsWith("uddg=")){u=URI.create(URLDecoder.decode(p.substring(5),StandardCharsets.UTF_8));break;}
            }
            var host=u.getHost();
            if(!"https".equalsIgnoreCase(u.getScheme())||host==null||!host.contains(".")||host.matches("[0-9.]+")
                ||host.endsWith(".local")||u.getRawUserInfo()!=null||u.toASCIIString().length()>950)return null;
            return u.toASCIIString();
        }catch(RuntimeException ignored){return null;}
    }
}
