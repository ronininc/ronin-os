package org.ronininc.kingmaker.pixel;

public final class AppTilePolicyChecks {
    private static void check(boolean pass){if(!pass)throw new AssertionError();}
    public static void main(String[] args){
        var own="org.ronininc.kingmaker.pixel";
        check(AppTilePolicy.uninstallAvailable(own,"com.example.demo",true,false,false));
        check(!AppTilePolicy.uninstallAvailable(own,own,true,false,false));
        check(!AppTilePolicy.uninstallAvailable(own,"com.android.systemui",true,true,false));
        check(!AppTilePolicy.uninstallAvailable(own,"com.example.demo",true,false,true));
        check(!AppTilePolicy.uninstallAvailable(own,"com.example.demo",false,false,false));
        check(!AppTilePolicy.uninstallAvailable(own,"com.example.demo?all=true",true,false,false));
        check(!AppTilePolicy.uninstallAvailable(own,null,true,false,false));
        System.out.println("7 app tile uninstall policy checks passed");
    }
}
