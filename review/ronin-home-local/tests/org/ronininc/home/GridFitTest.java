package org.ronininc.home;
public final class GridFitTest{
 static int n;
 static void eq(int a,int b){n++;if(a!=b)throw new AssertionError("check "+n+": "+a+" != "+b);}
 static void is(boolean a){n++;if(!a)throw new AssertionError("check "+n);}
 public static void main(String[] a){
  eq(GridFit.icon(126,207,240,14,18,68),126);
  eq(GridFit.icon(144,105,160,14,18,68),74);
  eq(GridFit.icon(144,96,220,14,18,68),82);
  eq(GridFit.icon(144,70,220,14,18,68),56);
  eq(GridFit.icon(144,300,100,14,18,68),14);
  eq(GridFit.icon(144,300,60,14,18,68),0);
  // an upright phone, with normal and with large text
  eq(GridFit.rows(780,145,95),6);eq(GridFit.rows(520,145,95),3);eq(GridFit.rows(100,145,95),1);eq(GridFit.rows(780,145,120),5);
  // the same phone on its side keeps two rows, and a tablet stops at six
  eq(GridFit.rows(330,77,95),2);eq(GridFit.rows(1200,145,95),6);eq(GridFit.rows(780,145,0),6);
  // the owner's columns on a phone, more on a wide screen, never a value outside the choices
  eq(GridFit.columns(4,377),4);eq(GridFit.columns(3,377),3);eq(GridFit.columns(5,326),5);eq(GridFit.columns(4,780),6);eq(GridFit.columns(4,1246),8);eq(GridFit.columns(1,326),3);eq(GridFit.columns(40,326),5);
  is(GridFit.side(830,360));is(!GridFit.side(411,830));is(!GridFit.side(1280,750));is(!GridFit.side(360,360));
  System.out.println(n+"/"+n+" viewport fit checks passed");
 }
}
