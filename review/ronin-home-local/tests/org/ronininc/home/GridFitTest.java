package org.ronininc.home;
public final class GridFitTest{
 static void eq(int a,int b){if(a!=b)throw new AssertionError(a+" != "+b);}
 public static void main(String[] a){
  eq(GridFit.icon(126,207,240,14,18,68),126);
  eq(GridFit.icon(144,105,160,14,18,68),74);
  eq(GridFit.icon(144,96,220,14,18,68),82);
  eq(GridFit.icon(144,70,220,14,18,68),56);
  eq(GridFit.icon(144,300,100,14,18,68),14);
  eq(GridFit.icon(144,300,60,14,18,68),0);
  eq(GridFit.rows(780,false),6);
  eq(GridFit.rows(520,false),3);
  eq(GridFit.rows(520,true),3);
  eq(GridFit.rows(100,false),1);
  System.out.println("10/10 viewport fit checks passed");
 }
}
