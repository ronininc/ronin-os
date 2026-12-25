package org.ronininc.home;
import java.text.Normalizer;
import java.util.Locale;
/** How search compares names: without capitals and without accents, so "telefono" finds "Tel\u00e9fono". */
final class AppSearch {
 private AppSearch(){}
 /** With and without the spaces and signs, so "whats app" finds "WhatsApp" and "email" finds "E-Mail". */
 static boolean finds(String name,String typed){String n=plain(name),t=plain(typed),bare=bare(t);return n.contains(t)||!bare.isEmpty()&&bare(n).contains(bare);}
 private static String bare(String s){return s.replaceAll("[^\\p{L}\\p{N}]+","");}
 static String plain(String s){return Normalizer.normalize(s,Normalizer.Form.NFD).replaceAll("\\p{M}+","").toLowerCase(Locale.ROOT);}
}
