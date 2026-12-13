package org.ronininc.kingmaker.pixel;
public final class DeviceHelpChecks{
    static void check(boolean pass){if(!pass)throw new AssertionError();}
    public static void main(String[] args){
        check(DeviceHelp.parse("Where is my app page")==DeviceHelp.Action.APPS);
        check(DeviceHelp.parse("What are you able to do")==DeviceHelp.Action.CAPABILITIES);
        check(DeviceHelp.parse("Can you show me all my apps?")==DeviceHelp.Action.APPS);
        check(DeviceHelp.parse("Yo what can you do right now?")==DeviceHelp.Action.CAPABILITIES);
        check(DeviceHelp.parse("Where are my apps?")==DeviceHelp.Action.APPS);
        check(DeviceHelp.parse("Is Qwen installed?")==DeviceHelp.Action.MODELS);
        check(DeviceHelp.parse("Open Instagram")==DeviceHelp.Action.NONE);
        check(DeviceHelp.parse("Read that Instagram notification")==DeviceHelp.Action.NONE);
        check(DeviceHelp.parse("What are you able to do with these files?")==DeviceHelp.Action.NONE);
        System.out.println("9 built-in phone-help checks passed, including both exact screenshot prompts.");
    }
}
