package org.ronininc.home;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.ImageDecoder;
import android.net.Uri;
import android.util.AtomicFile;
import java.io.*;

/** Local-only wallpaper chosen by the owner through Android's document picker. */
final class WallpaperStore {
 private static final String NAME="home-wallpaper.jpg";
 private static AtomicFile file(Context c){return new AtomicFile(new File(c.getFilesDir(),NAME));}
 static synchronized boolean exists(Context c){
   AtomicFile f=file(c);
   try(FileInputStream in=f.openRead()){return in.read()!=-1;}
   catch(IOException e){return false;}
 }
 /** Changes whenever the saved photo does, so Home only decodes it again when it must. */
 static synchronized long stamp(Context c){return new File(c.getFilesDir(),NAME).lastModified();}
 static synchronized void clear(Context c){file(c).delete();}
 static synchronized Bitmap read(Context c){
   try(FileInputStream in=file(c).openRead()){return BitmapFactory.decodeStream(in);}
   catch(IOException|RuntimeException e){return null;}
 }
 static void importPhoto(Context c,Uri uri)throws IOException {
   if(uri==null||!"content".equals(uri.getScheme()))throw new IOException("Choose an image from Android's picker");
   File source=File.createTempFile("wallpaper-import-",".img",c.getCacheDir());
   Bitmap bitmap=null;
   try{
     try(InputStream in=c.getContentResolver().openInputStream(uri);FileOutputStream out=new FileOutputStream(source)){
       if(in==null)throw new IOException("Image unavailable");
       long total=0;byte[] buffer=new byte[32*1024];int n;
       while((n=in.read(buffer))!=-1){total=WallpaperPolicy.count(total,n);out.write(buffer,0,n);}
       if(total==0)throw new IOException("Image is empty");
     }
     bitmap=ImageDecoder.decodeBitmap(ImageDecoder.createSource(source),(decoder,info,s)->{
       int[] size=WallpaperPolicy.target(info.getSize().getWidth(),info.getSize().getHeight());
       decoder.setAllocator(ImageDecoder.ALLOCATOR_SOFTWARE);
       decoder.setTargetSize(size[0],size[1]);
     });
     synchronized(WallpaperStore.class){
       AtomicFile f=file(c);FileOutputStream out=f.startWrite();
       try{
         if(!bitmap.compress(Bitmap.CompressFormat.JPEG,92,out))throw new IOException("Image could not be saved");
         f.finishWrite(out);
       }catch(IOException|RuntimeException e){f.failWrite(out);throw e;}
     }
   }finally{
     if(bitmap!=null)bitmap.recycle();
     source.delete();
   }
 }
}
