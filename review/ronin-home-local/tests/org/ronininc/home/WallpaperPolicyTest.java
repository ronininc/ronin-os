package org.ronininc.home;
import java.util.Arrays;
public final class WallpaperPolicyTest {
 static void target(int w,int h,int ew,int eh){if(!Arrays.equals(WallpaperPolicy.target(w,h),new int[]{ew,eh}))throw new AssertionError("image target");}
 static void reject(Runnable r){try{r.run();}catch(IllegalArgumentException ok){return;}throw new AssertionError("expected rejection");}
 static void near(double a,double b){if(Math.abs(a-b)>.005)throw new AssertionError(a+" is not "+b);}
 public static void main(String[] args){
  target(2400,1800,2400,1800);target(6000,4000,2560,1707);target(4000,6000,1707,2560);target(1,5000,1,2560);
  reject(()->WallpaperPolicy.target(0,5));reject(()->WallpaperPolicy.target(100000,100000));reject(()->WallpaperPolicy.target(Integer.MAX_VALUE,Integer.MAX_VALUE));
  if(WallpaperPolicy.count(0,32)!=32||WallpaperPolicy.count(WallpaperPolicy.MAX_SOURCE_BYTES,0)!=WallpaperPolicy.MAX_SOURCE_BYTES)throw new AssertionError("size");
  reject(()->WallpaperPolicy.count(WallpaperPolicy.MAX_SOURCE_BYTES,1));reject(()->WallpaperPolicy.count(0,-1));
  // black, white and a mid grey as the eye sees them
  near(WallpaperPolicy.brightness(0xff000000),0);near(WallpaperPolicy.brightness(0xffffffff),1);near(WallpaperPolicy.brightness(0xff808080),.216);
  // a dark wallpaper stays as it is, a pale one gets a veil, never more than half black
  if(WallpaperPolicy.veil(0)!=0||WallpaperPolicy.veil(.2f)!=0||WallpaperPolicy.veil(Float.NaN)!=0)throw new AssertionError("veil over a dark wallpaper");
  if(WallpaperPolicy.veil(1)>>>24!=128||WallpaperPolicy.veil(7)>>>24!=128||(WallpaperPolicy.veil(1)&0xffffff)!=0)throw new AssertionError("veil over white");
  for(float light=.21f,last=0;light<=1;light+=.01f){float now=WallpaperPolicy.veil(light)>>>24;if(now<last||now>128)throw new AssertionError("veil gets lighter at "+light);last=now;}
  // white names on the veiled wallpaper: at least 3 to 1 at any brightness, what large text and icons need
  for(int grey=0;grey<256;grey++){int c=0xff000000|grey<<16|grey<<8|grey;int a=WallpaperPolicy.veil(WallpaperPolicy.brightness(c))>>>24;int g=Math.round(grey*(255-a)/255f);
   float under=WallpaperPolicy.brightness(0xff000000|g<<16|g<<8|g),name=WallpaperPolicy.brightness(0xffe5e5e5);if((name+.05f)/(under+.05f)<3)throw new AssertionError("a name on grey "+grey+" has only "+(name+.05f)/(under+.05f));}
  // a picture counts as pale when a tenth of it is: a strip of bright sky over dark mountains is where the first names stand
  int[] sky=new int[100];java.util.Arrays.fill(sky,0xff101010);java.util.Arrays.fill(sky,0,28,0xffdfe4f0);if(WallpaperPolicy.brightness(sky)<.7f)throw new AssertionError("pale sky missed");
  java.util.Arrays.fill(sky,0xff101010);java.util.Arrays.fill(sky,0,13,0xffe5e9f2);if(WallpaperPolicy.brightness(sky)<.7f)throw new AssertionError("Android 16's own wallpaper is white behind the first two rows");
  java.util.Arrays.fill(sky,0xff101010);java.util.Arrays.fill(sky,0,9,0xffffffff);if(WallpaperPolicy.brightness(sky)>.1f)throw new AssertionError("a few lights darken a whole picture");
  near(WallpaperPolicy.brightness(new int[0]),0);
  // a list of colors and how much of the picture each covers gives the same answer as the picture itself
  near(WallpaperPolicy.brightness(new int[]{0xffdfe4f0,0xff101010},new int[]{28,72}),WallpaperPolicy.brightness(0xffdfe4f0));near(WallpaperPolicy.brightness(new int[]{0xffffffff,0xff101010},new int[]{9,91}),WallpaperPolicy.brightness(0xff101010));
  near(WallpaperPolicy.brightness(new int[]{0xff101010,0xff808080,0xffffffff},new int[]{50,41,9}),.216);near(WallpaperPolicy.brightness(new int[]{0xff101010,0xff808080,0xffffffff},new int[]{45,42,13}),1);near(WallpaperPolicy.brightness(new int[]{0xff808080},new int[]{1}),.216);
  near(WallpaperPolicy.brightness(new int[0],new int[0]),0);near(WallpaperPolicy.brightness(new int[]{0xffffffff},new int[]{0}),0);near(WallpaperPolicy.brightness(new int[]{0xffffffff,0xff000000},new int[]{Integer.MAX_VALUE,Integer.MAX_VALUE}),1);
  System.out.println("31/31 wallpaper checks passed");
 }
}
