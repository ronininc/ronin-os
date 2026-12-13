package org.ronininc.kingmaker.pixel;
public final class StudioJobAlertPolicyChecks {
    private static void check(boolean pass){if(!pass)throw new AssertionError();}
    public static void main(String[] args){
        String id="10000000-2000-3000-4000-500000000000";
        check(StudioJobAlertPolicy.post(true,true,true,true,id));
        check(!StudioJobAlertPolicy.post(false,true,true,true,id));
        check(!StudioJobAlertPolicy.post(true,false,true,true,id));
        check(!StudioJobAlertPolicy.post(true,true,false,true,id));
        check(!StudioJobAlertPolicy.post(true,true,true,false,id));
        check(!StudioJobAlertPolicy.post(true,true,true,true,null));
        check(!StudioJobAlertPolicy.post(true,true,true,true,"remote data"));
        System.out.println("7 Studio job alert policy checks passed");
    }
}
