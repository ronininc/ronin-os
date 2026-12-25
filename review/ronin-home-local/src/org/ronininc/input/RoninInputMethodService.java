package org.ronininc.input;

import android.content.res.ColorStateList;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.graphics.drawable.StateListDrawable;
import android.inputmethodservice.InputMethodService;
import android.text.InputType;
import android.view.Gravity;
import android.view.HapticFeedbackConstants;
import android.view.KeyEvent;
import android.view.View;
import android.view.WindowInsets;
import android.view.inputmethod.EditorInfo;
import android.view.inputmethod.InputConnection;
import android.view.inputmethod.InputMethodManager;
import android.widget.LinearLayout;
import android.widget.TextView;

/** Real Android IME. Only explicit key taps reach the current editor.
 * No input reads, text history, dictionary personalization, clipboard, network, or analytics. */
public final class RoninInputMethodService extends InputMethodService {
 private LinearLayout pad;private final java.util.ArrayList<TextView> letterKeys=new java.util.ArrayList<>();private TextView shiftKey;private boolean chord;
 private boolean caps,capsLock,more;private long shiftAt;
 private boolean digits,silver,numberField,phoneField,emoji,mediaAllowed;private int field=-1;
 /** A phone on its side is low: smaller keys there, so the text being written stays in view. */
 private boolean low(){return getResources().getConfiguration().screenHeightDp<480;}
 private int dp(float n){return Math.round(n*getResources().getDisplayMetrics().density);}
 @Override public View onCreateInputView(){
   pad=new LinearLayout(this);pad.setOrientation(LinearLayout.VERTICAL);pad.setPadding(dp(4),dp(6),dp(4),dp(7));
   // Keep the bottom row clear of the navigation bar where Android draws it over the keyboard.
   pad.setOnApplyWindowInsetsListener((v,in)->{v.setPadding(dp(4),dp(6),dp(4),dp(7)+in.getInsets(WindowInsets.Type.navigationBars()).bottom);return in;});
   render();return pad;
 }
 @Override public boolean onEvaluateFullscreenMode(){return false;}
 @Override public void onStartInputView(EditorInfo editor,boolean restarting){
   super.onStartInputView(editor,restarting);
   int type=editor==null?0:editor.inputType&InputType.TYPE_MASK_CLASS;
   numberField=type==InputType.TYPE_CLASS_NUMBER;phoneField=type==InputType.TYPE_CLASS_PHONE;
   // Some apps start the same field again after every letter. The owner's symbols, capitals and emoji stay up then.
   int now=editor==null?0:editor.inputType;boolean same=restarting&&now==field;if(!same){digits=numberField||phoneField||type==InputType.TYPE_CLASS_DATETIME;caps=false;capsLock=false;more=false;emoji=false;}
   field=now;
   int variation=editor==null?0:editor.inputType&InputType.TYPE_MASK_VARIATION;
   mediaAllowed=type==InputType.TYPE_CLASS_TEXT&&variation!=InputType.TYPE_TEXT_VARIATION_PASSWORD&&variation!=InputType.TYPE_TEXT_VARIATION_VISIBLE_PASSWORD&&variation!=InputType.TYPE_TEXT_VARIATION_WEB_PASSWORD;
   if(!same)render();
 }
 @Override public void onFinishInputView(boolean finishingInput){caps=false;digits=false;numberField=false;phoneField=false;emoji=false;mediaAllowed=false;field=-1;super.onFinishInputView(finishingInput);}
 private GradientDrawable surface(int top,int bottom,int border,int radius){
   GradientDrawable g=new GradientDrawable(GradientDrawable.Orientation.TL_BR,new int[]{top,bottom});
   g.setCornerRadius(dp(radius));g.setStroke(dp(1),border);return g;
 }
 private LinearLayout row(){LinearLayout row=new LinearLayout(this);row.setGravity(Gravity.CENTER);pad.addView(row,new LinearLayout.LayoutParams(-1,-2));return row;}
 private void render(){
   if(pad==null)return;
   silver=getSharedPreferences("appearance",0).getBoolean("silverKeys",false);pad.removeAllViews();letterKeys.clear();shiftKey=null;
   pad.setBackground(org.ronininc.home.MotionFX.glass(this,22,false));
   if(emoji&&mediaAllowed){renderEmoji();return;}
   String[] letters=digits?new String[]{more?"~`|^=+{}[]":"1234567890",more?"_;<>\\€£¥•":"@#$%&*()-","'\"!?.,:/"}:new String[]{"qwertyuiop","asdfghjkl","zxcvbnm"};
   if(numberField||phoneField)letters=phoneField?new String[]{"123","456","789","*0#"}:new String[]{"123","456","789",".0-"};
   for(int i=0;i<letters.length;i++){
     LinearLayout r=row();
     if(i==1&&!digits)r.setPadding(dp(15),0,dp(15),0);
     if(i==2&&!digits)shiftKey=key(r,capsLock?"⇪":"⇧",capsLock?"Caps lock on":"Shift",1.35f,this::shift,caps);
     if(i==2&&digits&&!numberField&&!phoneField)key(r,more?"123":"#+=","More symbols",1.35f,()->{more=!more;render();},false);
     for(char c:letters[i].toCharArray()){String value=String.valueOf(caps?Character.toUpperCase(c):c);TextView letter=key(r,value,value,1,()->{chord=shiftKey!=null&&shiftKey.isPressed();commit(String.valueOf(caps||chord?Character.toUpperCase(c):c));if(caps&&!capsLock&&!chord){caps=false;recase();}},false);if(!digits)letterKeys.add(letter);}
     if(i==2&&!numberField&&!phoneField)key(r,"⌫","Backspace",1.35f,()->sendDownUpKeyEvents(KeyEvent.KEYCODE_DEL),false);
   }
   LinearLayout bottom=row();
   if(!numberField&&!phoneField)key(bottom,digits?"ABC":"123","Switch letters and symbols",1.25f,()->{digits=!digits;caps=false;capsLock=false;more=false;render();},false);
   if(mediaAllowed)key(bottom,"☺","Emoji and GIF",1.25f,()->{emoji=true;render();},false);
   key(bottom,"⌨","Choose keyboard",1.25f,()->{InputMethodManager m=getSystemService(InputMethodManager.class);if(m!=null)m.showInputMethodPicker();},false);
   if(!numberField&&!phoneField){key(bottom,",","Comma",.9f,()->commit(","),false);key(bottom,"space","Space",3f,()->commit(" "),false);key(bottom,".","Period",.9f,()->commit("."),false);}
   else {if(phoneField)key(bottom,"+","Plus",1.25f,()->commit("+"),false);else key(bottom,",","Comma",1.25f,()->commit(","),false);key(bottom,"⌫","Backspace",3f,()->sendDownUpKeyEvents(KeyEvent.KEYCODE_DEL),false);}
   key(bottom,"↵","Enter",1.5f,()->{if(!sendDefaultEditorAction(true))sendDownUpKeyEvents(KeyEvent.KEYCODE_ENTER);},false);
 }
 private void renderEmoji(){
   LinearLayout bar=row();key(bar,"ABC","Letters",1,()->{emoji=false;render();},false);key(bar,"Pick GIF","Choose GIF file",1.5f,()->{android.content.Intent i=new android.content.Intent(this,GifPickerActivity.class);i.addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK);try{startActivity(i);}catch(android.content.ActivityNotFoundException e){notice("File picker unavailable");}},false);key(bar,"Insert GIF","Insert selected GIF",1.5f,this::insertGif,false);
   String[] symbols={"😀","😁","😂","🤣","😍","🥰","😉","😎","🤔","🙄","😭","😮","😱","😴","❤️","🔥","💯","✨","🎉","🚀","💀","👀","🐶","🐱","👍","👏","🙏","💪","🤝","👋","✅","⭐","💎","🎂","🍕","☕","🍔","🥑","⚽","🏆","🚗","🌎","🌙","☀️","🌈","🌊","🎵","📷","💻","📱","🕶️","💡","🗝️","🔒","🛡️","🇺🇸","🇨🇴","🇲🇽"};
   android.widget.ScrollView list=new android.widget.ScrollView(this);LinearLayout grid=new LinearLayout(this);grid.setOrientation(LinearLayout.VERTICAL);list.addView(grid);pad.addView(list,new LinearLayout.LayoutParams(-1,dp(low()?94:192)));
   for(int n=0;n<symbols.length;n+=7){LinearLayout r=new LinearLayout(this);grid.addView(r,new LinearLayout.LayoutParams(-1,dp(47)));for(int j=n;j<Math.min(n+7,symbols.length);j++){String symbol=symbols[j];android.widget.FrameLayout tile=new android.widget.FrameLayout(this);r.addView(tile,new LinearLayout.LayoutParams(0,-1,1));
       String code=Integer.toHexString(symbol.codePointAt(0));
       android.widget.ImageView image=new android.widget.ImageView(this);boolean loaded=false;
       try(java.io.InputStream in=getAssets().open("emoji/"+code+".png")){android.graphics.Bitmap bmp=android.graphics.BitmapFactory.decodeStream(in);if(bmp!=null){image.setImageBitmap(bmp);tile.addView(image,new android.widget.FrameLayout.LayoutParams(dp(32),dp(32),Gravity.CENTER));loaded=true;}}catch(java.io.IOException ignored){}
       if(!loaded){TextView glyph=new TextView(this);glyph.setText(symbol);glyph.setTextSize(25);glyph.setGravity(Gravity.CENTER);tile.addView(glyph,new android.widget.FrameLayout.LayoutParams(-1,-1));}
       tile.setContentDescription(symbol);tile.setClickable(true);org.ronininc.home.MotionFX.press(tile,true);tile.setOnClickListener(v->{org.ronininc.home.Haptics.tap(v,true);commit(symbol);});
   }}
   LinearLayout bottom=row();key(bottom,"space","Space",3,()->commit(" "),false);key(bottom,"⌫","Backspace",1,()->sendDownUpKeyEvents(KeyEvent.KEYCODE_DEL),false);
 }
 private void notice(String text){android.widget.Toast.makeText(this,text,android.widget.Toast.LENGTH_SHORT).show();}
 private void insertGif(){
   if(!mediaAllowed)return;
   String token=getSharedPreferences("gif_selection",0).getString("token","");
   if(!token.matches("[a-f0-9-]{36}")){notice("Pick a GIF first");return;}
   EditorInfo editor=getCurrentInputEditorInfo();
   boolean supported=false;if(editor!=null&&editor.contentMimeTypes!=null)for(String type:editor.contentMimeTypes)if(android.content.ClipDescription.compareMimeTypes("image/gif",type)){supported=true;break;}
   if(!supported){notice("This app does not accept GIF insertion");return;}
   InputConnection c=getCurrentInputConnection();if(c==null){notice("No active editor");return;}
   android.net.Uri uri=GifProvider.uri(this,token);
   if(!"image/gif".equals(getContentResolver().getType(uri))){notice("Choose a GIF again");return;}
   android.view.inputmethod.InputContentInfo info=new android.view.inputmethod.InputContentInfo(uri,new android.content.ClipDescription("Ronin GIF",new String[]{"image/gif"}),null);
   try{if(!c.commitContent(info,InputConnection.INPUT_CONTENT_GRANT_READ_URI_PERMISSION,null))notice("This editor rejected the GIF");}catch(SecurityException e){notice("Android refused the GIF grant");}
 }
 /** Once for one capital, twice quickly to stay in capitals, again to stop. */
 private void shift(){
   if(chord){chord=false;return;} // it was held for one letter
   long at=android.os.SystemClock.uptimeMillis();
   if(capsLock){capsLock=false;caps=false;}else if(caps&&at-shiftAt<400)capsLock=true;else caps=!caps;
   shiftAt=at;recase();
 }
 /** Capitals on or off in place, so a key is never taken from under a finger. */
 private void recase(){
   for(TextView k:letterKeys){char c=k.getText().charAt(0);String now=String.valueOf(caps?Character.toUpperCase(c):Character.toLowerCase(c));k.setText(now);k.setContentDescription(now);}
   if(shiftKey!=null){shiftKey.setText(capsLock?"⇪":"⇧");shiftKey.setContentDescription(capsLock?"Caps lock on":"Shift");shiftKey.setActivated(caps);}
 }
 private void commit(String s){InputConnection c=getCurrentInputConnection();if(c!=null)c.commitText(s,1);}
 private TextView key(LinearLayout row,String label,String description,float weight,Runnable action,boolean active){
   TextView key=new org.ronininc.home.FitText(this,label,label.length()==1?20:13,9);key.setContentDescription(description);key.setTypeface(Typeface.create("sans-serif-medium",0));
   key.setGravity(Gravity.CENTER);key.setClickable(true);key.setFocusable(true);key.setActivated(active);
   int[][] states={{android.R.attr.state_pressed},{android.R.attr.state_activated},{android.R.attr.state_focused},{}};
   StateListDrawable d=new StateListDrawable();
   GradientDrawable dark=org.ronininc.home.MotionFX.glass(this,9,false),light=org.ronininc.home.MotionFX.glass(this,9,true);
   d.addState(states[0],silver?dark:light);d.addState(states[1],silver?dark:light);d.addState(states[2],surface(silver?0xfff1f1f1:0xff303030,silver?0xffbfbfbf:0xff111111,0xff969696,8));d.addState(states[3],silver?light:dark);
   int x=dp(2),y=dp(low()?2:3);key.setBackground(new android.graphics.drawable.InsetDrawable(d,x,y,x,y));int fg=silver?0xff080808:0xffe7e7e7,inv=silver?0xffe7e7e7:0xff080808;key.setTextColor(new ColorStateList(states,new int[]{inv,inv,fg,fg}));
   row.addView(key,new LinearLayout.LayoutParams(0,dp(low()?37:52)+2*y,weight));
   key.setElevation(dp(2));org.ronininc.home.MotionFX.press(key,true);key.setOnClickListener(v->{org.ronininc.home.Haptics.tap(v,true);action.run();});
   if(description.equals("Backspace"))key.setOnLongClickListener(v->{ // held: keep deleting until let go
     Runnable again=new Runnable(){public void run(){if(!key.isPressed()||!key.isAttachedToWindow())return;action.run();key.postDelayed(this,50);}};again.run();return true;});
   return key;
 }
}
