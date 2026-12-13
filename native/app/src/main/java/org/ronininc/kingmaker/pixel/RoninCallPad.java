package org.ronininc.kingmaker.pixel;

import android.app.Activity;
import android.app.Dialog;
import android.content.Intent;
import android.graphics.Color;
import android.graphics.ImageDecoder;
import android.graphics.drawable.GradientDrawable;
import android.net.Uri;
import android.view.Gravity;
import android.view.View;
import android.view.WindowInsets;
import android.widget.*;

import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.StandardCopyOption;

final class RoninCallPad {
    static final int PICK_ART = 48;
    private static final long MAX = 80L * 1024 * 1024;
    private final Activity activity;
    private Dialog dialog;
    private FrameLayout layers;
    private View visual;
    private VideoView video;
    private boolean copying, foreground=true;

    RoninCallPad(Activity activity) { this.activity=activity; }
    void show() {
        if (dialog!=null && dialog.isShowing()) return;
        dialog=new Dialog(activity,android.R.style.Theme_Material_NoActionBar);
        layers=new FrameLayout(activity); layers.setBackgroundColor(Color.BLACK);
        var controls=new LinearLayout(activity);
        controls.setOrientation(LinearLayout.VERTICAL);
        controls.setGravity(Gravity.CENTER_HORIZONTAL);
        controls.setOnApplyWindowInsetsListener((v,insets)->{
            var bars=insets.getInsets(WindowInsets.Type.systemBars()|WindowInsets.Type.displayCutout());
            v.setPadding(dp(22)+bars.left,dp(10)+bars.top,dp(22)+bars.right,dp(12)+bars.bottom);
            return insets;
        });
        var top=new LinearLayout(activity);top.setGravity(Gravity.CENTER_VERTICAL);
        var title=label("R O N I N   /   P H O N E",14);
        top.addView(title,new LinearLayout.LayoutParams(0,dp(48),1));
        top.addView(button("Backdrop",this::backgroundMenu));
        top.addView(button("Close",()->dialog.dismiss()));
        controls.addView(top,new LinearLayout.LayoutParams(-1,dp(50)));
        controls.addView(new View(activity),new LinearLayout.LayoutParams(-1,0,1f));
        var number=label("",25);number.setGravity(Gravity.CENTER);
        number.setContentDescription("Phone number");
        controls.addView(number,new LinearLayout.LayoutParams(-1,dp(48)));
        var keypad=new LinearLayout(activity);keypad.setOrientation(LinearLayout.VERTICAL);
        keypad.setPadding(dp(8),dp(6),dp(8),dp(8));keypad.setBackground(tile(0xe918181a,24));
        var second=new String[][]{{"1","2","3"},{"4","5","6"},{"7","8","9"},{"+","0","⌫"}};
        var digits=new StringBuilder();
        for(var rowValues:second){
            var row=new LinearLayout(activity);row.setGravity(Gravity.CENTER);
            for(String digit:rowValues) {
                var key=button(digit,()->{
                    if(digit.equals("⌫")){if(digits.length()>0)digits.deleteCharAt(digits.length()-1);}
                    else if(digit.equals("+")){if(digits.length()==0)digits.append("+");}
                    else if(digits.length()<16)digits.append(digit);
                    number.setText(digits);number.setContentDescription("Phone number "+digits);
                });
                if(digit.equals("⌫")) key.setContentDescription("Delete digit");
                key.setTextSize(20);
                var lp=new LinearLayout.LayoutParams(0,dp(50),1);lp.setMargins(dp(3),dp(3),dp(3),dp(3));
                row.addView(key,lp);
            }
            keypad.addView(row);
        }
        var dial=button("Continue to call",()->openDialer(digits.toString()));
        var lp=new LinearLayout.LayoutParams(-1,dp(53));lp.setMargins(dp(3),dp(7),dp(3),dp(2));
        keypad.addView(dial,lp);
        controls.addView(keypad,new LinearLayout.LayoutParams(-1,-2));
        layers.addView(controls,new FrameLayout.LayoutParams(-1,-1));
        dialog.setContentView(layers);
        dialog.setOnDismissListener(d->{release();dialog=null;layers=null;});
        dialog.show();
        if(dialog.getWindow()!=null) dialog.getWindow().setLayout(-1,-1);
        controls.requestApplyInsets();
        loadBackdrop();
    }
    private TextView label(String value,int size){
        var t=new TextView(activity);t.setText(value);t.setTextSize(size);t.setTextColor(0xfff3f2ef);return t;
    }
    private GradientDrawable tile(int color,int radius){
        var d=new GradientDrawable();d.setCornerRadius(dp(radius));d.setColor(color);d.setStroke(dp(1),0xff626268);return d;
    }
    private Button button(String name,Runnable click){
        var b=new Button(activity);b.setText(name);b.setAllCaps(false);b.setTextColor(0xffeeedeb);
        b.setMinWidth(0);b.setPadding(dp(8),0,dp(8),0);b.setBackground(tile(0xe4212225,16));b.setOnClickListener(v->click.run());return b;
    }
    private void openDialer(String raw){
        if(raw.isEmpty()) {
            launch(new Intent(Intent.ACTION_DIAL));
        } else {
            var tel=LocalCommsCommand.addressFor(LocalCommsCommand.Kind.DIAL,raw);
            if(tel==null){Toast.makeText(activity,"Enter a phone number",Toast.LENGTH_SHORT).show();return;}
            launch(new Intent(Intent.ACTION_DIAL,Uri.fromParts("tel",tel,null)));
        }
    }
    private void launch(Intent intent){
        try { activity.startActivity(intent); if(dialog!=null)dialog.dismiss(); }
        catch(android.content.ActivityNotFoundException | SecurityException ex){Toast.makeText(activity,"Android dialer unavailable",Toast.LENGTH_SHORT).show();}
    }
    private File chosen(){ return new File(activity.getFilesDir(),"ronin-call-backdrop"); }
    private android.content.SharedPreferences prefs(){return activity.getSharedPreferences("ronin-call-skin",Activity.MODE_PRIVATE);}
    private void backgroundMenu(){
        if(copying) return;
        new android.app.AlertDialog.Builder(activity).setTitle("Call backdrop")
            .setItems(new String[]{"Choose a local image or MP4","Restore plain black"},(d,w)->{
                if(w==1) { chosen().delete();prefs().edit().remove("type").apply();loadBackdrop();return; }
                var pick=new Intent(Intent.ACTION_OPEN_DOCUMENT).addCategory(Intent.CATEGORY_OPENABLE)
                    .setType("*/*").putExtra(Intent.EXTRA_MIME_TYPES,new String[]{"image/*","video/mp4"})
                    .putExtra(Intent.EXTRA_LOCAL_ONLY,true);
                try { activity.startActivityForResult(pick,PICK_ART); } catch(android.content.ActivityNotFoundException ignored){}
            }).setNegativeButton("Close",null).show();
    }
    void selected(Uri uri){
        if(uri==null || !"content".equals(uri.getScheme()) || copying)return;
        String type=activity.getContentResolver().getType(uri);
        if(type==null || (!type.startsWith("image/") && !"video/mp4".equals(type))) return;
        copying=true;
        new Thread(()->{
            File temp=null;boolean ok=false;
            try {
                temp=File.createTempFile("call-bg-", ".tmp",activity.getFilesDir());
                try(var in=activity.getContentResolver().openInputStream(uri);var out=new java.io.FileOutputStream(temp)){
                    if(in==null)throw new IOException("No file");
                    byte[] buffer=new byte[64*1024];long length=0;int n;
                    while((n=in.read(buffer))!=-1){length+=n;if(length>MAX)throw new IOException("File too large");out.write(buffer,0,n);}
                    if(length==0)throw new IOException("Empty file");
                }
                if(type.startsWith("image/")) decode(temp); // Reject unsupported images before replacing the backdrop.
                Files.move(temp.toPath(),chosen().toPath(),StandardCopyOption.ATOMIC_MOVE,StandardCopyOption.REPLACE_EXISTING);
                prefs().edit().putString("type",type).apply();ok=true;
            } catch(IOException | RuntimeException ignored){} finally{if(temp!=null)temp.delete();}
            boolean done=ok;
            activity.runOnUiThread(()->{
                copying=false;
                if(activity.isDestroyed()||activity.isFinishing())return;
                if(done)loadBackdrop(); else Toast.makeText(activity,"Choose a readable image or MP4 under 80 MB",Toast.LENGTH_LONG).show();
            });
        },"ronin-call-backdrop").start();
    }
    private android.graphics.drawable.Drawable decode(File image) throws IOException {
        return ImageDecoder.decodeDrawable(ImageDecoder.createSource(image),(decoder,info,src)->{
            int w=info.getSize().getWidth(),h=info.getSize().getHeight();
            if(w<=0||h<=0||((long)w*h)>50_000_000L) throw new IllegalArgumentException("Image dimensions");
            float s=Math.min(1f,1440f/Math.max(w,h));
            decoder.setTargetSize(Math.max(1,Math.round(w*s)),Math.max(1,Math.round(h*s)));
        });
    }
    void pause(){ foreground=false; if(video!=null)video.pause(); }
    void resume(){ foreground=true; if(video!=null && dialog!=null && dialog.isShowing())video.start(); }
    private void release(){ if(video!=null){video.stopPlayback();video=null;} visual=null; }
    void close(){ if(dialog!=null)dialog.dismiss(); }
    private void loadBackdrop(){
        if(layers==null||dialog==null||!dialog.isShowing())return;
        if(visual!=null)layers.removeView(visual);
        release();
        var path=chosen(); String kind=prefs().getString("type","");
        if(!path.isFile())return;
        if ("video/mp4".equals(kind)){
            var player=new VideoView(activity);video=player;visual=player;
            player.setOnPreparedListener(mp->{mp.setVolume(0f,0f);mp.setLooping(true); if(foreground && dialog!=null && dialog.isShowing()) player.start();});
            player.setOnErrorListener((mp,what,extra)->{player.setVisibility(View.GONE);return true;});
            player.setVideoPath(path.getAbsolutePath());
            layers.addView(player,0,new FrameLayout.LayoutParams(-1,-1,Gravity.CENTER));
        } else if (kind.startsWith("image/")) {
            try {
                var image = new ImageView(activity);image.setScaleType(ImageView.ScaleType.FIT_CENTER);
                image.setImageDrawable(decode(path));visual=image;
                layers.addView(image,0,new FrameLayout.LayoutParams(-1,-1,Gravity.CENTER));
            } catch(IOException | RuntimeException ignored){}
        }
    }
    private int dp(int n){return Math.round(activity.getResources().getDisplayMetrics().density*n);}
}
