package org.ronininc.kingmaker.pixel;
public final class BackendPolicyChecks {
    static void check(boolean pass){if(!pass)throw new AssertionError();}
    public static void main(String[] args){
        check(BackendPolicy.endpoint("https://example.com/v1/chat/completions")!=null);
        check(BackendPolicy.endpoint("https://example.com:9443/gateway/v1/chat/completions")!=null);
        check(BackendPolicy.endpoint("http://example.com/v1/chat/completions")==null);
        check(BackendPolicy.endpoint("https://secret@example.com/v1/chat/completions")==null);
        check(BackendPolicy.endpoint("https://example.com/v1/chat/completions?token=secret")==null);
        check(BackendPolicy.endpoint("https://example.com/v1/chat/completions#secret")==null);
        check(BackendPolicy.endpoint("https://example.com/v1/model")==null);
        check(BackendPolicy.route("studio",true,false,"Hi")==BackendPolicy.Route.KINGMAKER);
        check(BackendPolicy.route("https",true,false,"Hi")==BackendPolicy.Route.PHONE);
        check(BackendPolicy.route("https",true,false,"Deeply analyze this plan")==BackendPolicy.Route.HTTPS);
        check(BackendPolicy.route("https",true,true,"Deeply analyze these local notes")==BackendPolicy.Route.PHONE);
        check(BackendPolicy.route("https",false,false,"Hi")==BackendPolicy.Route.HTTPS);
        check(BackendPolicy.route("phone",false,false,"Deeply analyze this")==BackendPolicy.Route.PHONE);
        check(BackendPolicy.qwenRecommended(true,false,6_000_000_000L,2_000_000_000L));
        check(!BackendPolicy.qwenRecommended(false,false,6_000_000_000L,2_000_000_000L));
        check(!BackendPolicy.qwenRecommended(true,false,6_000_000_000L,1_000_000_000L));
        System.out.println("16 backend-policy, privacy, and model-selection checks passed");
    }
}
