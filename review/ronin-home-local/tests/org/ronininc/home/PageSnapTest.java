package org.ronininc.home;
public final class PageSnapTest {
 static void check(int got,int want){if(got!=want)throw new AssertionError(got+" != "+want);}
 public static void main(String[] a){
  check(PageSnap.target(0,5,-120,-100,400),1);
  check(PageSnap.target(2,5,120,100,400),1);
  check(PageSnap.target(2,5,15,800,400),1);
  check(PageSnap.target(2,5,-15,-800,400),3);
  check(PageSnap.target(2,5,-15,800,400),2);
  check(PageSnap.target(2,5,-15,50,400),2);
  check(PageSnap.target(4,5,-190,-900,400),4);
  check(PageSnap.target(0,5,190,900,400),0);
  check(PageSnap.target(1,5,0,0,400),1);
  check(PageSnap.target(1,5,-89,0,400),2);
  System.out.println("10/10 page snap checks passed");
 }
}
