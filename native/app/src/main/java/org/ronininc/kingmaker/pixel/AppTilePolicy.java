package org.ronininc.kingmaker.pixel;

final class AppTilePolicy {
    private AppTilePolicy(){}
    static boolean uninstallAvailable(String own,String target,boolean installed,boolean system,boolean restricted){
        return installed&&!system&&!restricted&&own!=null&&target!=null&&!own.equals(target)
            &&target.length()<=255&&target.matches("[A-Za-z][A-Za-z0-9_]*(?:\\.[A-Za-z][A-Za-z0-9_]*)+");
    }
}
