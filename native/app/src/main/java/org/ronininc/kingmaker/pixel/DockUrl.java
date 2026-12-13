package org.ronininc.kingmaker.pixel;

import java.net.InetAddress;
import java.net.URI;
import java.util.Locale;
import java.util.regex.Pattern;

/** Parse an entered endpoint without weakening the connected session's HTTPS boundary. */
public final class DockUrl {
    public static final String PATH = "/pixel-assist";
    private static final Pattern DNS = Pattern.compile("(?i)[a-z0-9](?:[a-z0-9.-]{0,251}[a-z0-9])?");

    enum State { READY, THIS_DEVICE, HTTP_ONLY, INVALID }
    record Input(State state, String origin) {}

    private DockUrl() {}

    public static String origin(String raw) {
        Input input=parse(raw,false,false);
        return input.state()==State.READY?input.origin():null;
    }

    public static String sharedOrigin(String raw) {
        Input input=entered(raw);
        return input.state()==State.READY?input.origin():null;
    }

    static Input entered(String raw) { return parse(raw,true,true); }

    private static Input parse(String raw,boolean allowBare,boolean allowDisplayPath) {
        var invalid=new Input(State.INVALID,null);
        if(raw==null || raw.length()>300 || raw.isBlank())return invalid;
        try {
            String value=raw.strip();
            if(allowBare && !value.contains("://")) value="https://"+value;
            URI uri=new URI(value);
            String scheme=uri.getScheme(), host=uri.getHost(), path=uri.getRawPath();
            if((!"https".equalsIgnoreCase(scheme) && !"http".equalsIgnoreCase(scheme)) || host==null
                    || uri.getRawUserInfo()!=null || uri.getRawQuery()!=null || uri.getRawFragment()!=null
                    || (path!=null && !path.isEmpty() && !"/".equals(path) && !(allowDisplayPath && PATH.equals(path)))) return invalid;
            int port=uri.getPort();
            if(port==0 || port>65535 || (port==-1 && uri.getRawAuthority().endsWith(":")))return invalid;
            host=host.toLowerCase(Locale.ROOT);
            boolean thisDevice;
            if(host.startsWith("[") && host.endsWith("]")){
                String literal=host.substring(1,host.length()-1);
                if(!literal.matches("[0-9a-f:.]+") || !literal.contains(":"))return invalid;
                InetAddress address=InetAddress.getByName(literal);
                thisDevice=address.isLoopbackAddress()||address.isAnyLocalAddress();
                if(address.isMulticastAddress())return invalid;
            }else{
                if(host.endsWith("."))host=host.substring(0,host.length()-1);
                if(!DNS.matcher(host).matches() || host.contains(".."))return invalid;
                if(host.matches(".*[.](?:[0-9]+|0x[0-9a-f]+)$") || host.matches("(?:[0-9]+|0x[0-9a-f]+)")){
                    if(!host.matches("(?:[0-9]{1,3}\\.){3}[0-9]{1,3}"))return invalid;
                    for(String octet:host.split("\\.")){
                        if((octet.length()>1&&octet.startsWith("0"))||Integer.parseInt(octet)>255)return invalid;
                    }
                }
                thisDevice=host.startsWith("127.")||host.equals("0.0.0.0")
                        ||host.equals("localhost")||host.endsWith(".localhost")||host.equals("localhost.localdomain");
            }
            if(thisDevice)return new Input(State.THIS_DEVICE,null);
            if(!"https".equalsIgnoreCase(scheme))return new Input(State.HTTP_ONLY,null);
            return new Input(State.READY,"https://"+host+(port==-1||port==443?"":":"+port));
        }catch(Exception ignored){return invalid;}
    }

    public static boolean allowsPage(String value, String configuredOrigin) {
        return configuredOrigin != null && configuredOrigin.equals(origin(configuredOrigin))
                && (configuredOrigin + PATH).equals(value);
    }
}
