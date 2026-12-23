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
 static long count(long total,int next){
   if(total<0||next<0||total>MAX_SOURCE_BYTES-next)throw new IllegalArgumentException("Image exceeds 24 MiB");
   return total+next;
 }
}
