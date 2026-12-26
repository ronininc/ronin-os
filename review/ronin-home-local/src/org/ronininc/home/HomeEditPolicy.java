package org.ronininc.home;
import java.util.*;

/** Reorders the full saved component sequence, including icons hidden from the grid. No data deletion. */
final class HomeEditPolicy {
 private HomeEditPolicy(){}
 static boolean moveRelative(List<String> order,String moving,String anchor,boolean after){
   if(moving==null||anchor==null||moving.equals(anchor)||!order.contains(moving)||!order.contains(anchor))return false;
   ArrayList<String> old=new ArrayList<>(order);order.remove(moving);int at=order.indexOf(anchor);order.add(at+(after?1:0),moving);
   return !order.equals(old);
 }
 static boolean moveEnd(List<String> order,String moving){
   if(moving==null||!order.contains(moving)||Objects.equals(order.get(order.size()-1),moving))return false;
   order.remove(moving);order.add(moving);return true;
 }
 static String adjacent(List<String> visible,String moving,int by){
   int at=visible.indexOf(moving);if(at<0)return null;int next=at+Integer.signum(by);
   return by!=0&&next>=0&&next<visible.size()?visible.get(next):null;
 }
 static boolean canHide(String own,String target){return target!=null&&!target.startsWith(own+"/")&&!target.isEmpty();}
}
