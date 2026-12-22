package org.ronininc.home;
import java.util.*;
public final class FavoritePolicyTest {
 static void eq(Object a,Object b){if(!a.equals(b))throw new AssertionError(a+" != "+b);}
 public static void main(String[] args){
  List<String> all=List.of("a","b","c","d","e","f","g");
  eq(FavoritePolicy.selected(List.of(),all),List.of());
  eq(FavoritePolicy.selected(List.of("g","unknown","g","b"),all),List.of("g","b"));
  eq(FavoritePolicy.selected(all,all),all.subList(0,6));
  eq(FavoritePolicy.ranked(all,Map.of("g",9,"c",2)),List.of("g","c","a","b","d","e"));
  eq(FavoritePolicy.ranked(all,Map.of("a",-1,"b",0)),all.subList(0,6));
  eq(FavoritePolicy.ranked(List.of("g","g","b"),Map.of()),List.of("g","b"));
  eq(FavoritePolicy.increment(2),3);
  eq(FavoritePolicy.increment(1000000),1000000);
  eq(FavoritePolicy.increment(-4),1);
  System.out.println("9/9 favorite policy checks passed");
 }
}
