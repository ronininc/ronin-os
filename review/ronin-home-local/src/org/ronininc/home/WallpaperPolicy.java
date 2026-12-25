package org.ronininc.home;

/** Pure bounds policy for the locally selected launcher image. */
final class WallpaperPolicy {
 static final int MAX_EDGE=2560;
 static final long MAX_SOURCE_BYTES=24L*1024*1024;
 static final long MAX_SOURCE_PIXELS=100_000_000L;
 static int[] target(int width,int height){
   if(width<=0||height<=0||(long)width*height>MAX_SOURCE_PIXELS)throw new IllegalArgumentException("Unsupported image dimensions");
   double scale=Math.min(1.0,MAX_EDGE/(double)Math.max(width,height));
   return new int[]{Math.max(1,(int)Math.round(width*scale)),Math.max(1,(int)Math.round(height*scale))};
 }
 /** How bright a color looks, from 0 for black to 1 for white. */
 static float brightness(int color){
   double sum=0;for(int i=0;i<3;i++){double c=(color>>(16-8*i)&255)/255.0;sum+=new double[]{.2126,.7152,.0722}[i]*(c<=.04045?c/12.92:Math.pow((c+.055)/1.055,2.4));}
   return (float)sum;
 }
 /** A picture is as pale as its brightest tenth: the first names also stand in front of a strip of light sky over dark mountains. */
 static float brightness(int[] picture){
   if(picture.length==0)return 0;float[] all=new float[picture.length];for(int i=0;i<all.length;i++)all[i]=brightness(picture[i]);
   java.util.Arrays.sort(all);return all[Math.min(all.length-1,all.length*9/10)];
 }
 /** The same for a list of colors and how much of the picture each one covers. */
 static float brightness(int[] colors,int[] shares){
   long all=0;for(int share:shares)all+=share;if(all<=0)return 0;
   Integer[] order=new Integer[colors.length];for(int i=0;i<order.length;i++)order[i]=i;
   java.util.Arrays.sort(order,(a,b)->Float.compare(brightness(colors[b]),brightness(colors[a])));
   long seen=0;for(int i:order)if((seen+=shares[i])*10>=all)return brightness(colors[i]);
   return 0;
 }
 /** The black between a pale wallpaper and the white names on it. None on a dark one, never more than half. */
 static int veil(float brightness){
   if(!(brightness>.2f))return 0;
   return (int)Math.round(255*Math.min(.5,1-Math.pow(.2/Math.min(1,brightness),1/2.2)))<<24;
 }
 static long count(long total,int next){
   if(total<0||next<0||total>MAX_SOURCE_BYTES-next)throw new IllegalArgumentException("Image exceeds 24 MiB");
   return total+next;
 }
}
