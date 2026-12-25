package org.ronininc.home;
import java.util.*;
final class FavoritePolicy {
 static final int LIMIT=6;
 static List<String> selected(List<String> input,List<String> installed){
  Set<String> allow=new HashSet<>(installed);LinkedHashSet<String> result=new LinkedHashSet<>();
  for(String item:input)if(allow.contains(item)){result.add(item);if(result.size()==LIMIT)break;}
  return new ArrayList<>(result);
 }
 static List<String> ranked(List<String> ordered,Map<String,Integer> counts){
  ArrayList<String> copy=new ArrayList<>(new LinkedHashSet<>(ordered));
  copy.sort(Comparator.comparingInt((String a)->Math.max(0,counts.getOrDefault(a,0))).reversed());
  return selected(copy,ordered);
 }
 /** An app that stays among the six keeps its place. A new one takes the place that became free. */
 static List<String> places(List<String> was,List<String> now){
  ArrayList<String> fresh=new ArrayList<>(now),result=new ArrayList<>();fresh.removeAll(was);
  for(String item:was)if(now.contains(item))result.add(item);else if(!fresh.isEmpty()&&!item.isEmpty())result.add(fresh.remove(0));
  result.addAll(fresh);return result;
 }
 static int increment(int n){return n<0?1:n>=1000000?1000000:n+1;}
}
