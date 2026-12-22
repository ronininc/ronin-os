package org.ronininc.home;
import java.util.List;
public final class ProtectionPolicyTest {
 static void eq(Object a,Object b){if(!a.equals(b))throw new AssertionError(a+" != "+b);}
 public static void main(String[] args){
  List<String> apps=List.of("a/A","b/B");
  eq(ProtectionPolicy.choose("a/A",apps),"a/A");
  eq(ProtectionPolicy.choose("x/X",apps),"");
  eq(ProtectionPolicy.choose(null,apps),"");
  eq(ProtectionPolicy.choose("",apps),"");
  eq(ProtectionPolicy.transport(true),"Android reports VPN on active network");
  eq(ProtectionPolicy.transport(false),"No VPN reported on active network");
  eq(ProtectionPolicy.transport(null),"Network status unavailable");
  System.out.println("7/7 protection provider and truthful transport checks passed");
 }
}
