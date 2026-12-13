package org.ronininc.kingmaker.pixel;

import java.net.URI;

final class FaceTimeLink {
    private FaceTimeLink(){}
    static String parse(String input){
        if(input==null||input.length()>4000)return null;
        try {
            var uri=URI.create(input.strip());
            String payload=uri.getRawFragment()!=null ? uri.getRawFragment() : uri.getRawQuery();
            return "https".equalsIgnoreCase(uri.getScheme()) &&
                    "facetime.apple.com".equalsIgnoreCase(uri.getHost()) &&
                    uri.getRawUserInfo()==null && (uri.getPort()==-1||uri.getPort()==443)
                    && ("/join".equals(uri.getPath())||"/join/".equals(uri.getPath()))
                    && payload!=null && java.util.regex.Pattern.compile("(^|&)k=[^&]+").matcher(payload).find() ? uri.toASCIIString() : null;
        } catch(IllegalArgumentException ex){return null;}
    }
}
