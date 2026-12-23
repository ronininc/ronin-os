package org.ronininc.home;
final class PageSnap {
 static int target(int start,int count,float delta,float velocity,int width){
   int direction=0;
   if(width>0&&Math.abs(delta)>=width*.22f)direction=delta<0?1:-1;
   else if(Math.abs(delta)>8&&Math.abs(velocity)>650&&Math.signum(delta)==Math.signum(velocity))direction=velocity<0?1:-1;
   return Math.max(0,Math.min(count-1,start+direction));
 }
}
