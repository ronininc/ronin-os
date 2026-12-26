package org.ronininc.input;

import android.text.InputType;
import android.view.inputmethod.EditorInfo;
import java.util.Locale;

/** Pure layout and editor privacy policy. Never examines editor text. */
final class KeyboardPolicy {
    static final int FULL=0, LEFT=1, RIGHT=2;
    enum Language {
        EN("EN","English (US)","en-US",new String[]{"qwertyuiop","asdfghjkl","zxcvbnm"}),
        ES("ES","Español","es-US",new String[]{"qwertyuiop","asdfghjklñ","zxcvbnm"}),
        FR("FR","Français","fr-FR",new String[]{"azertyuiop","qsdfghjklm","wxcvbn"}),
        DE("DE","Deutsch","de-DE",new String[]{"qwertzuiopü","asdfghjklöä","yxcvbnm"});
        final String shortName, name, tag; final String[] rows;
        Language(String s,String n,String t,String[] r){shortName=s;name=n;tag=t;rows=r;}
        Locale locale(){return Locale.forLanguageTag(tag);}
        Language next(){return values()[(ordinal()+1)%values().length];}
        static Language saved(String name){for(Language l:values())if(l.name().equals(name))return l;return EN;}
    }
    static boolean sensitive(int inputType,int imeOptions){
        int type=inputType&InputType.TYPE_MASK_CLASS, variation=inputType&InputType.TYPE_MASK_VARIATION;
        return type==InputType.TYPE_NULL ||
            (imeOptions&EditorInfo.IME_FLAG_NO_PERSONALIZED_LEARNING)!=0 ||
            type==InputType.TYPE_CLASS_TEXT && (
                variation==InputType.TYPE_TEXT_VARIATION_PASSWORD ||
                variation==InputType.TYPE_TEXT_VARIATION_VISIBLE_PASSWORD ||
                variation==InputType.TYPE_TEXT_VARIATION_WEB_PASSWORD) ||
            type==InputType.TYPE_CLASS_NUMBER && variation==InputType.TYPE_NUMBER_VARIATION_PASSWORD;
    }
    static boolean richText(int inputType,int imeOptions){
        return !sensitive(inputType,imeOptions)&&(inputType&InputType.TYPE_MASK_CLASS)==InputType.TYPE_CLASS_TEXT;
    }
    static boolean predictionsAllowed(int inputType,int imeOptions){
        if(!richText(inputType,imeOptions)||(inputType&InputType.TYPE_TEXT_FLAG_NO_SUGGESTIONS)!=0)return false;
        int variation=inputType&InputType.TYPE_MASK_VARIATION;
        return variation==InputType.TYPE_TEXT_VARIATION_NORMAL||
            variation==InputType.TYPE_TEXT_VARIATION_SHORT_MESSAGE||
            variation==InputType.TYPE_TEXT_VARIATION_LONG_MESSAGE||
            variation==InputType.TYPE_TEXT_VARIATION_PERSON_NAME;
    }
    static String[] symbolRows(boolean alternate){
        return alternate?new String[]{"[]{}#%^*+=","_\\|~<>€£¥•",String.valueOf((char)96)+".,?!'"}:
            new String[]{"1234567890","-/:;()$&@\"",".,?!'"};
    }
    static String alternatives(String key,Language language){
        if(key==null||key.length()!=1)return "";
        boolean upper=Character.isUpperCase(key.charAt(0));char c=Character.toLowerCase(key.charAt(0));
        String result;
        switch(c){
            case 'a': result="áàâäãåæ";break; case 'c':result="çćč";break;
            case 'e': result="éèêëę";break; case 'i':result="íìîï";break;
            case 'n':result="ñń";break;case 'o':result="óòôöõøœ";break;
            case 's':result="ßśš";break;case 'u':result="úùûü";break;
            case 'y':result="ýÿ";break;case 'z':result="źżž";break;
            case '.':result="…·";break;case '?':result="¿";break;case '!':result="¡";break;
            case '-':result="–—";break;case '"':result="“”«»";break;case '\'':result="‘’";break;
            default:return "";
        }
        return upper?result.toUpperCase(language.locale()):result;
    }
    static int keyHeight(int displayHeightDp){return displayHeightDp<360?26:displayHeightDp<480?32:48;}
    static int utilityHeight(int displayHeightDp){return displayHeightDp<360?26:displayHeightDp<480?30:40;}
    static int navigationFloorDp(int displayHeightDp){return displayHeightDp<480?36:42;}
    static int suggestionHeight(int displayHeightDp){return displayHeightDp<360?18:displayHeightDp<480?22:32;}
    /** Always leave a real utility row above the OS home gesture area, even when the IME is given zero insets. */
    static int bottomSafePx(int navigationInsetPx,int densityFloorPx,int marginPx){
        return Math.max(Math.max(0,navigationInsetPx),Math.max(0,densityFloorPx))+Math.max(0,marginPx);
    }
    static int handMode(int requested){return requested==LEFT||requested==RIGHT?requested:FULL;}
    static int cursorSteps(float deltaPx,float unitPx){
        if(!Float.isFinite(deltaPx)||!Float.isFinite(unitPx)||unitPx<=0)return 0;
        return Math.max(-8,Math.min(8,(int)(deltaPx/unitPx)));
    }
    private KeyboardPolicy(){}
}
