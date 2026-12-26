package org.ronininc.home;

/** What Ronin's own widget list shows, and in which order. The numbers are Android's (AppWidgetProviderInfo). */
final class WidgetOrder {
 private static final int HOME_SCREEN=1,RECONFIGURABLE=1,HIDDEN=2,SETUP_CAN_WAIT=4;
 private WidgetOrder(){}
 /** Apps of the Ronin family can show the home computer, so their widgets come first. */
 static boolean ours(String pack){return pack.startsWith("org.ronininc.");}
 static boolean offered(int category,int features){return (category&HOME_SCREEN)!=0&&(features&HIDDEN)==0;}
 /** Whether the widget's own settings have to be answered before it shows anything. */
 static boolean mustAsk(boolean hasSettings,int features){int can=RECONFIGURABLE|SETUP_CAN_WAIT;return hasSettings&&(features&can)!=can;}
 static int compare(String packA,String appA,String nameA,String packB,String appB,String nameB){
  if(ours(packA)!=ours(packB))return ours(packA)?-1:1;
  int n=appA.compareToIgnoreCase(appB);if(n==0)n=nameA.compareToIgnoreCase(nameB);return n!=0?n:packA.compareTo(packB);
 }
 /** The app's name under its widget, unless it says the same. */
 static String below(String name,String app){return name.equalsIgnoreCase(app)?"":app;}
}
