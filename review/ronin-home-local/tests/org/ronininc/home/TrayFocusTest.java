package org.ronininc.home;
public final class TrayFocusTest {
 static void eq(int a,int b){if(a!=b)throw new AssertionError(a+" != "+b);}
 public static void main(String[] v){
  eq(TrayFocus.first(0),-1);eq(TrayFocus.first(1),0);eq(TrayFocus.first(5),0);
  eq(TrayFocus.move(0,5,-1),0);eq(TrayFocus.move(0,5,1),1);eq(TrayFocus.move(4,5,1),4);eq(TrayFocus.move(2,5,-1),1);eq(TrayFocus.move(0,0,1),-1);
  System.out.println("8/8 modal tray selection checks passed");
 }
}
