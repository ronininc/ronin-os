package org.ronininc.home;
import java.util.*;
final class SlotPolicy {
 static List<String> filter(List<String> input,List<String> installed){
  LinkedHashSet<String> choices=new LinkedHashSet<>();Set<String> allow=new HashSet<>(installed);
  for(String item:input){if(item!=null&&allow.contains(item)){choices.add(item);if(choices.size()==4)break;}}
  return new ArrayList<>(choices);
 }
}
