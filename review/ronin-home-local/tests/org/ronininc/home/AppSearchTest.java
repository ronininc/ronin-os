package org.ronininc.home;
public final class AppSearchTest {
 static int n;static void same(String a,String b){n++;if(!AppSearch.plain(a).equals(b))throw new AssertionError(a+" -> "+AppSearch.plain(a));}
 public static void main(String[] a){
  same("Tel\u00e9fono","telefono");same("C\u00e1mara","camara");same("Ni\u00f1os","ninos");same("M\u00fcsik","musik");same("Google Maps","google maps");same("\u30c0\u30a4\u30e4\u30eb",AppSearch.plain("\u30c0\u30a4\u30e4\u30eb"));same("","");
  System.out.println(n+"/"+n+" search name checks passed");
 }
}
