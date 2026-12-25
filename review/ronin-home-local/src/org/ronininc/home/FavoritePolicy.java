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
 /** Whoever stays among the six keeps the place it had; a new one takes the place of the one that left. */
 static List<String> inPlace(List<String> before,List<String> best){
  ArrayList<String> fresh=new ArrayList<>(best);fresh.removeAll(before);ArrayList<String> out=new ArrayList<>();
  for(String s:before)if(best.contains(s))out.add(s);else if(!fresh.isEmpty()&&!s.isEmpty())out.add(fresh.remove(0));
  out.addAll(fresh);return out;
 }
 static int increment(int n){return n<0?1:n>=1000000?1000000:n+1;}
}
