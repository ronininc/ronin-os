package org.ronininc.home;
import java.util.Arrays;
public final class WallpaperPolicyTest {
 static void target(int w,int h,int ew,int eh){if(!Arrays.equals(WallpaperPolicy.target(w,h),new int[]{ew,eh}))throw new AssertionError("image target");}
 static void reject(Runnable r){try{r.run();}catch(IllegalArgumentException ok){return;}throw new AssertionError("expected rejection");}
 public static void main(String[] args){
  target(2400,1800,2400,1800);target(6000,4000,2560,1707);target(4000,6000,1707,2560);target(1,5000,1,2560);
  reject(()->WallpaperPolicy.target(0,5));reject(()->WallpaperPolicy.target(100000,100000));reject(()->WallpaperPolicy.target(Integer.MAX_VALUE,Integer.MAX_VALUE));
  if(WallpaperPolicy.count(0,32)!=32||WallpaperPolicy.count(WallpaperPolicy.MAX_SOURCE_BYTES,0)!=WallpaperPolicy.MAX_SOURCE_BYTES)throw new AssertionError("size");
  reject(()->WallpaperPolicy.count(WallpaperPolicy.MAX_SOURCE_BYTES,1));reject(()->WallpaperPolicy.count(0,-1));
  System.out.println("10/10 wallpaper bounds checks passed");
 }
}
