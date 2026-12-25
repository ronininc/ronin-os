package org.ronininc.home;
/** Which apps Android will let the owner delete. Android itself asks for the final yes. */
final class AppActionPolicy {
 private AppActionPolicy(){}
 static boolean canDelete(String own,String target,boolean system,boolean restricted){
  return target!=null&&!target.isEmpty()&&!target.equals(own)&&!system&&!restricted;
 }
}
