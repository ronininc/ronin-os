package org.ronininc.home;
public final class AppActionPolicyTest {
 static int n;
 static void eq(boolean a,boolean b){if(a!=b)throw new AssertionError("check "+(n+1));n++;}
 public static void main(String[] p){
  String own="org.ronininc.home";
  eq(AppActionPolicy.canDelete(own,"com.example.game",false,false),true);
  eq(AppActionPolicy.canDelete(own,"com.android.phone",true,false),false);
  eq(AppActionPolicy.canDelete(own,own,false,false),false);
  eq(AppActionPolicy.canDelete(own,"com.example.game",false,true),false);
  eq(AppActionPolicy.canDelete(own,"",false,false),false);
  eq(AppActionPolicy.canDelete(own,null,false,false),false);
  System.out.println(n+"/"+n+" app delete checks passed");
 }
}
