package org.ronininc.kingmaker.pixel;
final class StudioJobAlertPolicy {
    private StudioJobAlertPolicy(){}
    static boolean post(boolean optedIn,boolean systemAllowed,boolean assistantEnabled,boolean completed,String requestId){
        return optedIn&&systemAllowed&&assistantEnabled&&completed&&requestId!=null
            &&requestId.matches("[0-9a-f]{8}(?:-[0-9a-f]{4}){3}-[0-9a-f]{12}");
    }
}
