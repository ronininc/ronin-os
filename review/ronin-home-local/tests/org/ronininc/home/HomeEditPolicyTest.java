package org.ronininc.home;
import java.util.*;
public final class HomeEditPolicyTest {
 static int n;static void is(boolean v,String message){n++;if(!v)throw new AssertionError(message);}
 static ArrayList<String> list(String... items){return new ArrayList<>(Arrays.asList(items));}
 public static void main(String[] args){
  ArrayList<String> order=list("a","hidden","b","c","d");
  is(HomeEditPolicy.moveRelative(order,"a","c",true)&&order.equals(list("hidden","b","c","a","d")),"forward after target, hidden unchanged");
  is(HomeEditPolicy.moveRelative(order,"d","b",false)&&order.equals(list("hidden","d","b","c","a")),"backward before target");
  is(!HomeEditPolicy.moveRelative(order,"d","b",false),"no-op preserves order");
  is(!HomeEditPolicy.moveRelative(order,"b","b",true),"same icon no-op");
  is(!HomeEditPolicy.moveRelative(order,"missing","b",true),"unknown source no-op");
  is(!HomeEditPolicy.moveRelative(order,"b","missing",true),"unknown anchor no-op");
  is(HomeEditPolicy.moveEnd(order,"d")&&order.equals(list("hidden","b","c","a","d")),"empty cell moves to end");
  is(!HomeEditPolicy.moveEnd(order,"d"),"same last no-op");
  is(HomeEditPolicy.adjacent(list("b","c","a"),"c",-1).equals("b"),"accessible move earlier");
  is(HomeEditPolicy.adjacent(list("b","c","a"),"c",1).equals("a"),"accessible move later");
  is(HomeEditPolicy.adjacent(list("b","c","a"),"b",-1)==null,"first cannot move earlier");
  is(HomeEditPolicy.adjacent(list("b","c","a"),"a",1)==null,"last cannot move later");
  is(HomeEditPolicy.canHide("own","other/Activity"),"can hide other icon");
  is(!HomeEditPolicy.canHide("own","own/Settings"),"own Settings remains discoverable");
  is(!HomeEditPolicy.canHide("own",null),"null cannot hide");
  System.out.println(n+"/"+n+" home edit order and eligibility checks");
 }
}
