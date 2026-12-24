package org.ronininc.kingmaker.pixel;

record BrainChoice(String id,String label,Kind kind) {
    enum Kind { AUTO, PHONE_AUTO, QWEN, NANO, STUDIO_AUTO, STUDIO_LOCAL, STUDIO_CLOUD, CRM_RELAY, CUSTOM }
    static final BrainChoice AUTO=new BrainChoice("auto","Auto",Kind.AUTO);
    static final BrainChoice PHONE=new BrainChoice("phone","Phone · Auto",Kind.PHONE_AUTO);
    static final BrainChoice QWEN=new BrainChoice("qwen","Phone · Qwen",Kind.QWEN);
    static final BrainChoice NANO=new BrainChoice("nano","Phone · Gemini Nano",Kind.NANO);
    static final BrainChoice STUDIO=new BrainChoice("studio","Studio · Auto local",Kind.STUDIO_AUTO);
    static final BrainChoice CRM=new BrainChoice("crm","OroSolu · Studio relay",Kind.CRM_RELAY);
    static final BrainChoice CUSTOM=new BrainChoice("custom","Custom HTTPS · External",Kind.CUSTOM);
    // Default to the personal Studio; phone inference is an explicit choice.
    static BrainChoice defaultAssistant(){return STUDIO;}
    boolean remote(){return kind==Kind.STUDIO_AUTO||kind==Kind.STUDIO_LOCAL||kind==Kind.STUDIO_CLOUD;}
    boolean namedStudio(){return kind==Kind.STUDIO_LOCAL||kind==Kind.STUDIO_CLOUD;}
    boolean external(){return kind==Kind.STUDIO_CLOUD||kind==Kind.CUSTOM;}
    /** Empty when this choice can take a picture, otherwise why it cannot. */
    String blind(){
        return switch(kind){
            case AUTO,PHONE_AUTO,NANO,STUDIO_AUTO -> "";
            case QWEN -> "Qwen on this phone cannot see pictures";
            case CRM_RELAY -> "The OroSolu relay carries words only";
            case CUSTOM -> "The custom AI backend gets words only";
            case STUDIO_LOCAL,STUDIO_CLOUD -> label+" is not available over the private mesh";
        };
    }
    /** Phone · Auto lets the phone pick its model, so with a picture it picks the one that can see. */
    BrainChoice withPicture(){return kind==Kind.PHONE_AUTO?NANO:this;}
    static BrainChoice selected(BrainChoice asked,boolean privateInput,boolean studioReady,boolean preferPhone){
        if(privateInput && (asked.remote()||asked.external()||asked.kind==Kind.CRM_RELAY||asked.kind==Kind.AUTO))return PHONE;
        if(asked.kind!=Kind.AUTO)return asked;
        return studioReady&&!preferPhone?STUDIO:PHONE;
    }
}
