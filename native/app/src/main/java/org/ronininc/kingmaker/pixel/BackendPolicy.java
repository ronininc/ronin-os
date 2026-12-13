package org.ronininc.kingmaker.pixel;

import java.net.URI;
import java.util.Locale;

final class BackendPolicy {
    enum Route { PHONE, KINGMAKER, HTTPS }
    private BackendPolicy() {}
    static URI endpoint(String raw) {
        if(raw==null||raw.length()>600)return null;
        try{
            URI uri=URI.create(raw.strip());
            String path=uri.getRawPath();
            if(!"https".equalsIgnoreCase(uri.getScheme())||uri.getHost()==null||uri.getRawUserInfo()!=null
                    ||uri.getRawQuery()!=null||uri.getRawFragment()!=null||uri.getPort()>65535||uri.getPort()==0
                    ||path==null||!path.matches("/(?:[A-Za-z0-9_-]+/)*chat/completions")
                    ||!uri.normalize().equals(uri)) return null;
            return uri;
        }catch(IllegalArgumentException ex){return null;}
    }
    static boolean qwenRecommended(boolean arm64,boolean lowRam,long totalRam,long freeStorage){
        return arm64 && !lowRam && totalRam>=5_000_000_000L && freeStorage>=1_850_000_000L;
    }
    static boolean heavy(String request) {
        String text=request.toLowerCase(Locale.ROOT).strip();
        return request.length()>=550 || text.matches("^(?:please )?(?:deeply analyze|analyze in depth|think this through|do a detailed analysis|use my cloud backend|ask my cloud backend|draft a detailed plan|write a comprehensive|research in depth)(?:\\b|:).*");
    }
    static Route route(String selected,boolean phoneReady,boolean privateInput,String request){
        if(privateInput||"phone".equals(selected))return Route.PHONE;
        if("https".equals(selected))return phoneReady && !heavy(request) ? Route.PHONE : Route.HTTPS;
        return Route.KINGMAKER;
    }
}
