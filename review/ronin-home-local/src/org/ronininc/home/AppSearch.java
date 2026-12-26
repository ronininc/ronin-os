package org.ronininc.home;
import java.text.Normalizer;
import java.util.Locale;
/** How search compares names: without capitals and without accents, so "telefono" finds "Tel\u00e9fono". */
final class AppSearch {
 private AppSearch(){}
 static String plain(String s){return Normalizer.normalize(s,Normalizer.Form.NFD).replaceAll("\\p{M}+","").toLowerCase(Locale.ROOT);}
}
