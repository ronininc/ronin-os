package org.ronininc.kingmaker.pixel;

import java.nio.charset.StandardCharsets;
import java.util.concurrent.atomic.AtomicBoolean;

/** An explicit personal-Studio grant for one selected, bounded text attachment and one turn. */
final class PhoneFileGrant {
    static final String CAPABILITY="phone-text-turn-v1";
    static final int MAX_BYTES=6000;
    private final String text;
    private final AtomicBoolean used=new AtomicBoolean();
    PhoneFileGrant(String text){
        if(!valid(text))throw new IllegalArgumentException("Text attachment is empty or too large");
        this.text=text;
    }
    static boolean valid(String text){
        return text!=null&&!text.isBlank()&&text.length()<=MAX_BYTES&&text.getBytes(StandardCharsets.UTF_8).length<=MAX_BYTES;
    }
    String consume(String workspace,boolean supported){
        return "ronin".equals(workspace)&&supported&&used.compareAndSet(false,true)?text:null;
    }
}
