package org.ronininc.home;
import java.util.List;
final class ProtectionPolicy {
 static String choose(String requested,List<String> installed){
  return requested!=null&&!requested.isEmpty()&&installed.contains(requested)?requested:"";
 }
 static String transport(Boolean vpn){
  return vpn==null?"Network status unavailable":vpn?"Android reports VPN on active network":"No VPN reported on active network";
 }
}
