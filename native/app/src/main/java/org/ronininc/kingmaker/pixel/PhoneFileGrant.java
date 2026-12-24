package org.ronininc.kingmaker.pixel;

import java.nio.charset.StandardCharsets;
import java.util.concurrent.atomic.AtomicBoolean;

/** An explicit personal-Studio grant for one bounded attachment and one turn: a selected text, or one camera picture. */
final class PhoneFileGrant {
    static final String CAPABILITY="phone-text-turn-v1", PICTURE_CAPABILITY="phone-picture-turn-v1";
    static final int MAX_BYTES=6000, MAX_PICTURE_BYTES=8_000_000;
    private static final byte[] PNG={(byte)0x89,'P','N','G','\r','\n',0x1a,'\n'};
    private final String text;
    private final byte[] picture;
    private final AtomicBoolean used=new AtomicBoolean();
    PhoneFileGrant(String text){
        if(!valid(text))throw new IllegalArgumentException("Text attachment is empty or too large");
        this.text=text;picture=null;
    }
    PhoneFileGrant(byte[] picture){
        if(pictureFormat(picture)==null)throw new IllegalArgumentException("Picture is not a JPEG or PNG of at most 8 MB");
        this.picture=picture;text=null;
    }
    static boolean valid(String text){
        return text!=null&&!text.isBlank()&&text.length()<=MAX_BYTES&&text.getBytes(StandardCharsets.UTF_8).length<=MAX_BYTES;
    }
    /** The picture's own first bytes decide its type; null for anything else, empty or over 8 MB. */
    static String pictureFormat(byte[] b){
        if(b==null||b.length<12||b.length>MAX_PICTURE_BYTES)return null;
        if((b[0]&255)==0xff&&(b[1]&255)==0xd8&&(b[2]&255)==0xff)return "image/jpeg";
        return java.util.Arrays.equals(b,0,PNG.length,PNG,0,PNG.length)?"image/png":null;
    }
    String consume(String workspace,boolean supported){return text!=null&&spend(workspace,supported)?text:null;}
    byte[] consumePicture(String workspace,boolean supported){return picture!=null&&spend(workspace,supported)?picture:null;}
    private boolean spend(String workspace,boolean supported){
        return "ronin".equals(workspace)&&supported&&used.compareAndSet(false,true);
    }
}
