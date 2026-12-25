package org.ronininc.input;
import android.app.Activity;
import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.widget.Toast;
import java.io.*;
import java.util.UUID;

/** User-selected local GIF only. No network search, no filesystem traversal. */
public final class GifPickerActivity extends Activity {
 static final int MAX=10*1024*1024;
 @Override protected void onCreate(Bundle b){super.onCreate(b);if(b==null){Intent i=new Intent(Intent.ACTION_OPEN_DOCUMENT);i.addCategory(Intent.CATEGORY_OPENABLE);i.setType("image/gif");try{startActivityForResult(i,81);}catch(android.content.ActivityNotFoundException e){Toast.makeText(this,"No file picker",Toast.LENGTH_SHORT).show();finish();}}}
 @Override protected void onActivityResult(int request,int result,Intent data){
  super.onActivityResult(request,result,data);
  if(request!=81||result!=RESULT_OK||data==null||data.getData()==null){finish();return;}
  Uri src=data.getData();
  // A file in the cloud can take long. Home and the keyboard live in this process and must not wait for it.
  new Thread(()->{boolean ok=keep(src);runOnUiThread(()->{Toast.makeText(this,ok?"GIF selected. Return to your chat and tap Insert GIF.":"Choose a valid GIF under 10 MB",Toast.LENGTH_LONG).show();finish();});},"RoninGif").start();
 }
 private boolean keep(Uri src){
    String token=UUID.randomUUID().toString();File dir=new File(getCacheDir(),"chosen_gif");dir.mkdirs();File f=new File(dir,token+".gif");
    try(InputStream in=getContentResolver().openInputStream(src);OutputStream out=new FileOutputStream(f)){
      if(in==null)throw new IOException();byte[] header=new byte[6];new DataInputStream(in).readFully(header);String magic=new String(header,java.nio.charset.StandardCharsets.US_ASCII);
      if(!magic.equals("GIF87a")&&!magic.equals("GIF89a"))throw new IOException("Not a GIF");
      out.write(header);byte[] buf=new byte[16384];long total=6;int n;while((n=in.read(buf))!=-1){total+=n;if(total>MAX)throw new IOException("Too large");out.write(buf,0,n);}
      String old=getSharedPreferences("gif_selection",0).getString("token","");
      getSharedPreferences("gif_selection",0).edit().putString("token",token).apply();
      if(old.matches("[a-f0-9-]{36}")){Uri previous=GifProvider.uri(this,old);revokeUriPermission(previous,Intent.FLAG_GRANT_READ_URI_PERMISSION);new File(dir,old+".gif").delete();}
      return true;
    }catch(Exception e){f.delete();return false;}
 }
}
