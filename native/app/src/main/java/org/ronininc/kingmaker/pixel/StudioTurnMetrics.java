package org.ronininc.kingmaker.pixel;

record StudioTurnMetrics(int tokens,double tokensPerSecond,int percent){
    static StudioTurnMetrics reported(Object tokens,Object rate,Object percent){
        return new StudioTurnMetrics(integer(tokens,100_000_000),decimal(rate,100_000),integer(percent,100));
    }
    private static int integer(Object value,int max){
        double n=decimal(value,max);
        return n>=0&&n==Math.rint(n)?(int)n:-1;
    }
    private static double decimal(Object value,int max){
        if(!(value instanceof Number number))return -1;
        double n=number.doubleValue();
        return Double.isFinite(n)&&n>=0&&n<=max?n:-1;
    }
    boolean reported(){return tokens>=0||tokensPerSecond>=0||percent>=0;}
}
