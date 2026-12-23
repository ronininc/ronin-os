package org.ronininc.home;
/** Modal tray's logical selection. No system input interception or launch action. */
final class TrayFocus {
 static int first(int size){return size>0?0:-1;}
 static int move(int current,int size,int delta){if(size<=0)return -1;return Math.max(0,Math.min(size-1,current+delta));}
}
