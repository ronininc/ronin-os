package org.ronininc.kingmaker.pixel;

public final class StudioTurnMetricsChecks {
    private static void check(boolean accept){if(!accept)throw new AssertionError();}
    public static void main(String[] args){
        var none=StudioTurnMetrics.reported(null,null,null);
        check(!none.reported()&&none.percent()==-1);
        var actual=StudioTurnMetrics.reported(342,17.25,75);
        check(actual.reported()&&actual.tokens()==342&&actual.tokensPerSecond()==17.25&&actual.percent()==75);
        check(StudioTurnMetrics.reported(0,0,0).percent()==0);
        check(StudioTurnMetrics.reported(1,1,100).percent()==100);
        check(StudioTurnMetrics.reported("100","10","98").tokens()==-1);
        check(!StudioTurnMetrics.reported(-1,Double.NaN,101).reported());
        check(StudioTurnMetrics.reported(4.4,Double.POSITIVE_INFINITY,20.2).percent()==-1);
        System.out.println("7 Studio telemetry validation groups passed");
    }
}
