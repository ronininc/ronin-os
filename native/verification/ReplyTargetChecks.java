package org.ronininc.kingmaker.pixel;
public final class ReplyTargetChecks {
    static void eq(boolean x){if(!x)throw new AssertionError();}
    public static void main(String[] args){
        ReplyTarget a=new ReplyTarget("notice",100L,8L,"p1","A","action","reply");
        eq(a.sameForConfirmation(new ReplyTarget("notice",100L,8L,"p1","A","action","reply"),1));
        eq(!a.sameForConfirmation(null,0));
        eq(!a.sameForConfirmation(a,2));
        eq(!a.sameForConfirmation(new ReplyTarget("notice",100L,9L,"p1","A","action","reply"),1));
        eq(!a.sameForConfirmation(new ReplyTarget("notice",101L,8L,"p1","A","action","reply"),1));
        eq(!a.sameForConfirmation(new ReplyTarget("notice",100L,8L,"p2","A","action","reply"),1));
        eq(!a.sameForConfirmation(new ReplyTarget("notice",100L,8L,"p1","B","action","reply"),1));
        eq(!a.sameForConfirmation(new ReplyTarget("notice",100L,8L,"p1","A","extra","reply"),1));
        eq(!a.sameForConfirmation(new ReplyTarget("notice",100L,8L,"p1","A","action","alt"),1));
        System.out.println("9 notification reply target checks passed");
    }
}
