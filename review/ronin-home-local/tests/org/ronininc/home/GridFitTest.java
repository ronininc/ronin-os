package org.ronininc.home;
public final class GridFitTest{
 static int n;
 static void eq(int a,int b){n++;if(a!=b)throw new AssertionError("check "+n+": "+a+" != "+b);}
 static void is(boolean a){n++;if(!a)throw new AssertionError("check "+n);}
 static void near(float a,float b){n++;if(Math.abs(a-b)>.01f)throw new AssertionError("check "+n+": "+a+" != "+b);}
 static void same(java.util.List<String> a,String... b){n++;if(!a.equals(java.util.Arrays.asList(b)))throw new AssertionError("check "+n+": "+a);}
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
  // a name shrinks until its longest word fits the line, never below the smallest size, and never grows
  near(GridFit.name(24,80,90,11),24);near(GridFit.name(24,120,90,11),18);near(GridFit.name(24,300,90,11),11);near(GridFit.name(24,0,90,11),24);near(GridFit.name(9,300,90,11),9);
  // where a line may break: at spaces and after a hyphen, and between any two signs of Chinese or Japanese
  same(GridFit.pieces("Ronin Settings"),"Ronin","Settings");same(GridFit.pieces("Wi-Fi Calling"),"Wi-","Fi","Calling");same(GridFit.pieces("Calendar"),"Calendar");same(GridFit.pieces("\u8a2d\u5b9a"),"\u8a2d","\u5b9a");same(GridFit.pieces("  Maps  "),"Maps");same(GridFit.pieces(""));
  // page dots: as wide as wished while there is room, then all of them share it, never none
  eq(GridFit.dot(48,564,7),48);eq(GridFit.dot(48,564,18),31);eq(GridFit.dot(48,564,0),48);eq(GridFit.dot(48,10,40),1);
  is(GridFit.side(830,360));is(!GridFit.side(411,830));is(!GridFit.side(1280,750));is(!GridFit.side(360,360));
  System.out.println(n+"/"+n+" viewport fit checks passed");
 }
}
