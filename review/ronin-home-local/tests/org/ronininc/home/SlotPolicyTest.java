package org.ronininc.home;
import java.util.List;
public final class SlotPolicyTest {
 static void eq(Object a,Object b){if(!a.equals(b))throw new AssertionError(a+" != "+b);}
 public static void main(String[] p){
  List<String> installed=List.of("a/A","b/B","c/C","d/D","e/E");
  eq(SlotPolicy.filter(List.of(),installed),List.of());
  eq(SlotPolicy.filter(List.of("a/A","b/B","a/A"),installed),List.of("a/A","b/B"));
  eq(SlotPolicy.filter(List.of("unknown/X","b/B"),installed),List.of("b/B"));
  eq(SlotPolicy.filter(List.of("e/E","d/D","c/C","b/B","a/A"),installed),List.of("e/E","d/D","c/C","b/B"));
  eq(SlotPolicy.filter(List.of("intent://anything","b/B","a/A"),installed),List.of("b/B","a/A"));
  System.out.println("5/5 shortcut slot allowlist/order/limit checks passed");
 }
}
