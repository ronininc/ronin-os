package org.ronininc.kingmaker.pixel;
public final class BrainChoiceChecks {
    private static void require(boolean pass){if(!pass)throw new AssertionError();}
    public static void main(String[] args){
        var cloud=new BrainChoice("chatgpt","ChatGPT",BrainChoice.Kind.STUDIO_CLOUD);
        require(BrainChoice.selected(BrainChoice.AUTO,false,true,false)==BrainChoice.STUDIO);
        require(BrainChoice.selected(BrainChoice.AUTO,false,false,false)==BrainChoice.PHONE);
        require(BrainChoice.selected(BrainChoice.AUTO,false,true,true)==BrainChoice.PHONE);
        require(BrainChoice.selected(BrainChoice.AUTO,true,true,false)==BrainChoice.PHONE);
        require(BrainChoice.selected(cloud,true,true,false)==BrainChoice.PHONE);
        require(BrainChoice.selected(BrainChoice.CUSTOM,true,true,false)==BrainChoice.PHONE);
        require(BrainChoice.selected(cloud,false,true,false)==cloud);
        require(BrainChoice.selected(BrainChoice.QWEN,true,true,false)==BrainChoice.QWEN);
        require(BrainChoice.selected(BrainChoice.NANO,false,true,false)==BrainChoice.NANO);
        require(BrainChoice.defaultAssistant()==BrainChoice.STUDIO);
        require(BrainChoice.selected(BrainChoice.defaultAssistant(),false,true,false)==BrainChoice.STUDIO);
        require(BrainChoice.selected(BrainChoice.defaultAssistant(),false,false,false)==BrainChoice.STUDIO);
        require(BrainChoice.selected(BrainChoice.defaultAssistant(),false,true,true)==BrainChoice.STUDIO);
        require(BrainChoice.selected(BrainChoice.defaultAssistant(),true,true,false)==BrainChoice.PHONE);
        // A picture goes only to a brain that can take one; the others say why in plain words.
        for(var sees:new BrainChoice[]{BrainChoice.STUDIO,BrainChoice.NANO,BrainChoice.PHONE,BrainChoice.AUTO})require(sees.blind().isEmpty());
        for(var words:new BrainChoice[]{BrainChoice.QWEN,BrainChoice.CRM,BrainChoice.CUSTOM,cloud})require(!words.blind().isEmpty());
        require(BrainChoice.QWEN.blind().equals("Qwen on this phone cannot see pictures"));
        require(BrainChoice.PHONE.withPicture()==BrainChoice.NANO);
        require(BrainChoice.QWEN.withPicture()==BrainChoice.QWEN&&BrainChoice.STUDIO.withPicture()==BrainChoice.STUDIO);
        System.out.println("25 brain selection, sight and local-context checks passed");
    }
}
