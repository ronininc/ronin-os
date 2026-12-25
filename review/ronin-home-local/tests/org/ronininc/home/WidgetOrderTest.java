package org.ronininc.home;
import java.util.*;
/** Ronin's own widget list: what stands first, what stands below a name, what is left out. */
public final class WidgetOrderTest {
 private static int checks;
 private static void ok(boolean good,String what){checks++;if(!good)throw new AssertionError(what);}
 private static String sorted(String... rows){
  ArrayList<String[]> all=new ArrayList<>();for(String r:rows)all.add(r.split("\\|"));
  all.sort((a,b)->WidgetOrder.compare(a[0],a[1],a[2],b[0],b[1],b[2]));
  StringBuilder b=new StringBuilder();for(String[] r:all)b.append(b.length()==0?"":", ").append(r[2]);return b.toString();
 }
 public static void main(String[] args){
  ok(WidgetOrder.ours("org.ronininc.launcher.phone"),"a Ronin app can show the home computer");
  ok(!WidgetOrder.ours("org.ronininc2.other")&&!WidgetOrder.ours("com.example.org.ronininc.x"),"a name that only looks like Ronin does not count");
  ok(sorted("com.clock|Clock|Digital clock","org.ronininc.launcher.phone|Ronin Launcher|Home computer","com.battery|Battery|Battery").equals("Home computer, Battery, Digital clock"),"the home computer comes first");
  ok(sorted("com.mail|mail|Inbox","com.clock|Clock|Digital clock","com.clock|Clock|Analog clock","com.zoo|Zoo|Animals").equals("Analog clock, Digital clock, Inbox, Animals"),"then by app and by name, capitals or not");
  ok(sorted("com.b|Same|Same","com.a|Same|Same").equals("Same, Same")&&WidgetOrder.compare("com.a","Same","Same","com.b","Same","Same")<0,"two of the same name keep one order");
  ok(WidgetOrder.below("Analog clock","Clock").equals("Clock"),"the app stands below its widget");
  ok(WidgetOrder.below("Battery","battery").isEmpty(),"no app name that says the same again");
  ok(WidgetOrder.offered(1,0)&&WidgetOrder.offered(3,0)&&WidgetOrder.offered(1,1),"a widget for the home screen is offered");
  ok(!WidgetOrder.offered(2,0)&&!WidgetOrder.offered(1,2)&&!WidgetOrder.offered(1,3),"one for the lock screen only, or one its app keeps to itself, is not");
  ok(!WidgetOrder.mustAsk(false,0)&&WidgetOrder.mustAsk(true,0)&&WidgetOrder.mustAsk(true,1)&&WidgetOrder.mustAsk(true,4)&&!WidgetOrder.mustAsk(true,5),"a widget is set up first, unless its app says that can wait");
  System.out.println(checks+"/"+checks+" widget list checks passed");
 }
}
