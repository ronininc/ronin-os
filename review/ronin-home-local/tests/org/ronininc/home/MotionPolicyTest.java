package org.ronininc.home;
public final class MotionPolicyTest {
 static void close(float a,float b){if(Math.abs(a-b)>.0001f)throw new AssertionError(a+" != "+b);}
 public static void main(String[] args){
  close(MotionPolicy.pageScale(0),1);close(MotionPolicy.pageScale(.5f),.9775f);
  close(MotionPolicy.pageScale(2),.955f);close(MotionPolicy.pageScale(-.5f),.9775f);
  close(MotionPolicy.pageAlpha(0),1);close(MotionPolicy.pageAlpha(10),.84f);
  close(MotionPolicy.indicator(0),2.8f);close(MotionPolicy.indicator(1),1);
  close(MotionPolicy.indicatorAlpha(.5f),.74f);close(MotionPolicy.indicatorAlpha(5),.48f);
  close(MotionPolicy.settleMillis(0),135);close(MotionPolicy.settleMillis(4),300);
  close(MotionPolicy.searchShift(0),0);close(MotionPolicy.searchShift(48),-12);
  close(MotionPolicy.searchShift(500),-24);close(MotionPolicy.searchShift(-1),0);
  close(MotionPolicy.unit(Float.NaN),0);close(MotionPolicy.unit(Float.POSITIVE_INFINITY),0);
  System.out.println("18/18 bounded motion and transition checks passed");
 }
}
