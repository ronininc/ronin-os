package org.ronininc.input;
import android.content.*;
import android.database.Cursor;
import android.database.MatrixCursor;
import android.net.Uri;
import android.os.ParcelFileDescriptor;
import android.provider.OpenableColumns;
import java.io.*;
/** Read-only content URI for the single explicitly selected cached image. */
public final class GifProvider extends ContentProvider {
 /** Named after the package it is installed as, so a test copy can sit next to the real app. */
 static Uri uri(Context c,String token){return Uri.parse("content://"+c.getPackageName()+".gif/"+token);}
 @Override public boolean onCreate(){return true;}
 private File file(Uri uri)throws FileNotFoundException{
  String token=getContext().getSharedPreferences("gif_selection",0).getString("token","");
  if(!token.matches("[a-f0-9-]{36}")||uri.getPathSegments().size()!=1||!token.equals(uri.getLastPathSegment()))throw new FileNotFoundException();
  File f=new File(new File(getContext().getCacheDir(),"chosen_gif"),token+".gif");if(!f.isFile())throw new FileNotFoundException();return f;
 }
 @Override public ParcelFileDescriptor openFile(Uri uri,String mode)throws FileNotFoundException{if(!"r".equals(mode))throw new FileNotFoundException();return ParcelFileDescriptor.open(file(uri),ParcelFileDescriptor.MODE_READ_ONLY);}
 @Override public String getType(Uri uri){try{file(uri);return "image/gif";}catch(FileNotFoundException e){return null;}}
 @Override public Cursor query(Uri uri,String[] projection,String selection,String[] args,String sort){
  try{File f=file(uri);String[] cols=projection==null?new String[]{OpenableColumns.DISPLAY_NAME,OpenableColumns.SIZE}:projection;MatrixCursor c=new MatrixCursor(cols);Object[] v=new Object[cols.length];for(int i=0;i<cols.length;i++){if(OpenableColumns.DISPLAY_NAME.equals(cols[i]))v[i]="Ronin.gif";else if(OpenableColumns.SIZE.equals(cols[i]))v[i]=f.length();}c.addRow(v);return c;}catch(FileNotFoundException e){return null;}
 }
 @Override public Uri insert(Uri u,ContentValues v){throw new UnsupportedOperationException();}
 @Override public int update(Uri u,ContentValues v,String s,String[] a){throw new UnsupportedOperationException();}
 @Override public int delete(Uri u,String s,String[] a){throw new UnsupportedOperationException();}
}
