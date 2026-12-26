package org.ronininc.input;

import android.Manifest;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.content.res.ColorStateList;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.graphics.drawable.InsetDrawable;
import android.graphics.drawable.StateListDrawable;
import android.inputmethodservice.InputMethodService;
import android.text.InputType;
import android.view.Gravity;
import android.view.HapticFeedbackConstants;
import android.view.KeyEvent;
import android.view.MotionEvent;
import android.view.View;
import android.view.WindowInsets;
import android.view.inputmethod.EditorInfo;
import android.view.inputmethod.InputConnection;
import android.view.inputmethod.InputMethodManager;
import android.widget.LinearLayout;
import android.widget.PopupMenu;
import android.widget.PopupWindow;
import android.widget.TextView;
import java.util.ArrayList;
import java.util.List;

/** Real native IME. No Internet permission, text history, personalized dictionary, clipboard read,
 * or background recording. Extended actions are unavailable in credential/private editors. */
public final class RoninInputMethodService extends InputMethodService {
 private enum Panel { KEYS, EMOJI, EDIT }
 private LinearLayout pad,keys,suggestions;
 private TextView shiftKey,spaceKey,micKey,readKey;
 private final List<TextView> letterKeys=new ArrayList<>();
 private PopupWindow accents;
 private boolean caps,capsLock,more,digits,silver,numberField,phoneField,rich,canSuggest,visible;
 private boolean suggestionsEnabled=true;
 private long shiftAt,editorEpoch;
 private int inputType,imeOptions,fieldId=-1,handMode,emojiCategory;
 private String editorPackage="",composing="",voiceStatus="";
 private Panel panel=Panel.KEYS;
 private KeyboardPolicy.Language language=KeyboardPolicy.Language.EN;
 private KeyboardVoice voice;
 private int dp(float n){return Math.round(n*getResources().getDisplayMetrics().density);}
 private int heightDp(){return getResources().getConfiguration().screenHeightDp;}
 private android.content.SharedPreferences prefs(){return getSharedPreferences("keyboard",0);}
 @Override public void onCreate(){
   super.onCreate();voice=new KeyboardVoice(this);
   language=KeyboardPolicy.Language.saved(prefs().getString("language","EN"));
   handMode=KeyboardPolicy.handMode(prefs().getInt("hand",KeyboardPolicy.FULL));
   suggestionsEnabled=prefs().getBoolean("suggestions",true);
 }
 @Override public View onCreateInputView(){
   pad=new LinearLayout(this);pad.setOrientation(LinearLayout.VERTICAL);
   applyInsets(null);
   pad.setOnApplyWindowInsetsListener((v,in)->{applyInsets(in);return in;});
   render();pad.requestApplyInsets();return pad;
 }
 private void applyInsets(WindowInsets in){
   if(pad==null)return;
   int left=0,right=0,bottom=0;
   if(in!=null){
     android.graphics.Insets safe=in.getInsetsIgnoringVisibility(WindowInsets.Type.navigationBars()|WindowInsets.Type.displayCutout());
     left=safe.left;right=safe.right;bottom=safe.bottom;
   }
   // The IME sometimes receives zero nav-bar inset even while Android overlays its gesture pill.
   // Reserve a real navigation-safe floor below the utility row, independent of the symbol keys.
   pad.setPadding(dp(3)+left,dp(4),dp(3)+right,KeyboardPolicy.bottomSafePx(bottom,dp(KeyboardPolicy.navigationFloorDp(heightDp())),dp(4)));
 }
 @Override public boolean onEvaluateFullscreenMode(){return false;}
 @Override public boolean onEvaluateInputViewShown(){return super.onEvaluateInputViewShown();}
 @Override public void onStartInput(EditorInfo editor,boolean restarting){
   super.onStartInput(editor,restarting);
   editorEpoch++; stopVoice(); closeAccents();
   if(restarting&&editor!=null&&editor.inputType==inputType&&editor.fieldId==fieldId&&editorPackage.equals(editor.packageName))finishComposition();
   // A new EditorInfo is a boundary for ephemeral suggestions and speech; never retain typed text across it.
   composing="";
 }
 @Override public void onStartInputView(EditorInfo editor,boolean restarting){
   super.onStartInputView(editor,restarting);visible=true;
   int now=editor==null?0:editor.inputType,options=editor==null?0:editor.imeOptions,id=editor==null?-1:editor.fieldId;
   String pkg=editor==null||editor.packageName==null?"":editor.packageName;
   boolean same=restarting&&now==inputType&&options==imeOptions&&id==fieldId&&pkg.equals(editorPackage);
   inputType=now;imeOptions=options;fieldId=id;editorPackage=pkg;
   int type=now&InputType.TYPE_MASK_CLASS;
   numberField=type==InputType.TYPE_CLASS_NUMBER;phoneField=type==InputType.TYPE_CLASS_PHONE;
   rich=KeyboardPolicy.richText(now,options);canSuggest=KeyboardPolicy.predictionsAllowed(now,options)&&suggestionsEnabled;
   if(!same){digits=numberField||phoneField||type==InputType.TYPE_CLASS_DATETIME;caps=false;capsLock=false;more=false;panel=Panel.KEYS;automaticCaps();}
   if(!rich)panel=Panel.KEYS;
   if(!same||keys==null||!rich)render();else refreshSuggestions();
 }
 @Override public void onFinishInputView(boolean finishingInput){
   visible=false;editorEpoch++;stopVoice();finishComposition();closeAccents();rich=false;canSuggest=false;
   super.onFinishInputView(finishingInput);
 }
 @Override public void onFinishInput(){
   visible=false;editorEpoch++;stopVoice();finishComposition();closeAccents();rich=false;canSuggest=false;
   super.onFinishInput();
 }
 @Override public void onDestroy(){
   visible=false;editorEpoch++;stopVoice();closeAccents();super.onDestroy();
 }
 @Override public void onUpdateSelection(int oldStart,int oldEnd,int newStart,int newEnd,int candidateStart,int candidateEnd){
   super.onUpdateSelection(oldStart,oldEnd,newStart,newEnd,candidateStart,candidateEnd);
   if(!composing.isEmpty()&&(candidateEnd<0||newStart!=candidateEnd||newEnd!=candidateEnd)){
     finishComposition();refreshSuggestions();
   }
 }
 private boolean canUseRich(){
   EditorInfo current=getCurrentInputEditorInfo();
   return visible&&rich&&current!=null&&current.inputType==inputType&&current.fieldId==fieldId&&editorPackage.equals(current.packageName)&&KeyboardPolicy.richText(current.inputType,current.imeOptions);
 }
 private void stopVoice(){
   boolean changed=!voiceStatus.isEmpty()||voice!=null&&(voice.listening()||voice.speaking());
   if(voice!=null&&changed)voice.cancel();voiceStatus="";if(changed){refreshSuggestions();updateVoiceLabels();}
 }
 private void updateVoiceLabels(){
   if(micKey!=null){boolean live=voice!=null&&voice.listening();micKey.setText(live?"■":"Mic");micKey.setContentDescription(live?"Stop and finish dictation":"Dictate on-device");}
   if(readKey!=null){boolean live=voice!=null&&voice.speaking();readKey.setText(live?"■":"Read");readKey.setContentDescription(live?"Stop read aloud":"Read selected text with offline voice");}
 }
 private void voiceMessage(String message){
   voiceStatus=message==null?"":message;
   refreshSuggestions();updateVoiceLabels();
   if(!voiceStatus.isEmpty()&&voice!=null&&!voice.listening()&&!voice.speaking())notice(voiceStatus);
 }
 private void dictate(){
   if(!canUseRich())return;finishComposition();
   if(voice.listening()){voice.finish(this::voiceMessage);return;}
   if(!KeyboardVoice.available(this)){notice("Android has no on-device speech recognizer. Install an offline speech language or choose another keyboard.");return;}
   if(checkSelfPermission(Manifest.permission.RECORD_AUDIO)!=PackageManager.PERMISSION_GRANTED){
     Intent intent=new Intent(this,VoicePermissionActivity.class).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
     try{startActivity(intent);}catch(RuntimeException e){notice("Microphone permission screen unavailable.");}
     return;
   }
   final long mine=editorEpoch;
   voice.begin(language.locale(),this::voiceMessage,text->{
     if(mine!=editorEpoch||!canUseRich())return;
     InputConnection c=getCurrentInputConnection();
     if(c!=null){c.commitText(text,1);automaticCaps();refreshLetters();}
   });
   updateVoiceLabels();
 }
 private void readAloud(){
   if(!canUseRich())return;
   if(voice.speaking()){stopVoice();return;}
   finishComposition();
   // Selection is read ONLY for this explicit Read tap, never from credential/private editors.
   InputConnection c=getCurrentInputConnection();if(c==null)return;
   CharSequence selected;
   try{selected=c.getSelectedText(0);}catch(RuntimeException e){notice("This app does not expose selected text.");return;}
   if(selected==null||selected.length()==0){notice("Select text first, then tap Read.");return;}
   voice.read(selected.subSequence(0,Math.min(selected.length(),500)).toString(),language.locale(),this::voiceMessage);
   updateVoiceLabels();
 }
 private GradientDrawable surface(int top,int bottom,int border,int radius){
   GradientDrawable g=new GradientDrawable(GradientDrawable.Orientation.TL_BR,new int[]{top,bottom});
   g.setCornerRadius(dp(radius));g.setStroke(dp(1),border);return g;
 }
 private LinearLayout row(){LinearLayout row=new LinearLayout(this);row.setGravity(Gravity.CENTER);keys.addView(row,new LinearLayout.LayoutParams(-1,-2));return row;}
 private void render(){
   if(pad==null)return;
   silver=getSharedPreferences("appearance",0).getBoolean("silverKeys",false);pad.removeAllViews();
   // An opaque charcoal base keeps silver labels legible on white and colored editors.
   pad.setBackground(surface(0xff242427,0xff09090b,0xff414145,16));
   LinearLayout widthRow=new LinearLayout(this);widthRow.setOrientation(LinearLayout.HORIZONTAL);
   pad.addView(widthRow,new LinearLayout.LayoutParams(-1,-2));
   keys=new LinearLayout(this);keys.setOrientation(LinearLayout.VERTICAL);
   if(handMode==KeyboardPolicy.RIGHT)widthRow.addView(new View(this),new LinearLayout.LayoutParams(0,1,.20f));
   widthRow.addView(keys,new LinearLayout.LayoutParams(0,-2,handMode==KeyboardPolicy.FULL?1f:.80f));
   if(handMode==KeyboardPolicy.LEFT)widthRow.addView(new View(this),new LinearLayout.LayoutParams(0,1,.20f));
   letterKeys.clear();shiftKey=null;spaceKey=null;micKey=null;readKey=null;suggestions=null;
   if(rich){suggestions=row();refreshSuggestions();}
   switch(panel){
     case EMOJI: if(rich){renderEmoji();break;} panel=Panel.KEYS;renderKeys();break;
     case EDIT: if(rich){renderEdit();break;} panel=Panel.KEYS;renderKeys();break;
     default:renderKeys();
   }
   renderUtility();
 }
 private void renderKeys(){
   String[] letters=digits?KeyboardPolicy.symbolRows(more):language.rows;
   if(numberField||phoneField)letters=phoneField?new String[]{"123","456","789","*0#"}:new String[]{"123","456","789",".0-"};
   for(int i=0;i<letters.length;i++){
     LinearLayout r=row();
     if(i==1&&!digits&&letters[i].length()<letters[0].length())r.setPadding(dp(12),0,dp(12),0);
     if(i==2&&!digits){
       shiftKey=key(r,capsLock?"⇪":"⇧",capsLock?"Caps lock on":"Shift",1.35f,this::shift,caps,false);
     }
     if(i==2&&digits&&!numberField&&!phoneField)key(r,more?"123":"#+=","More symbols",1.55f,()->{commitBoundary();more=!more;render();},false,false);
     for(int n=0;n<letters[i].length();n++){
       String raw=String.valueOf(letters[i].charAt(n));
       if(!digits&&!numberField&&!phoneField){
         String shown=letter(raw);TextView k=key(r,shown,shown,1,()->typeLetter(raw),false,false);
         k.setTag(raw);letterKeys.add(k);k.setOnLongClickListener(v->showAlternatives(k,letter(raw)));
       }else{
         TextView k=key(r,raw,raw,1,()->typeSymbol(raw),false,false);
         if(!numberField&&!phoneField)k.setOnLongClickListener(v->showAlternatives(k,raw));
       }
     }
     if(i==2&&!numberField&&!phoneField)repeat(key(r,"⌫","Backspace",1.45f,this::backspace,false,false),this::backspace);
   }
   LinearLayout bottom=row();
   if(!numberField&&!phoneField){
     key(bottom,digits?"ABC":"123","Switch letters and symbols",1.2f,()->{commitBoundary();digits=!digits;caps=false;capsLock=false;more=false;render();},false,false);
     if(rich)key(bottom,"☺︎","Emoji and GIF",.85f,()->openPanel(Panel.EMOJI),false,false);
     key(bottom,",","Comma",.68f,()->typeSymbol(","),false,false);
     spaceKey=key(bottom,"space "+language.shortName,"Space, hold and drag to move cursor",3.7f,this::space,false,false);
     cursorTrackpad(spaceKey);
     key(bottom,".","Period",.68f,()->typeSymbol("."),false,false);
   }else{
     if(phoneField)key(bottom,"+","Plus",1.25f,()->typeSymbol("+"),false,false);
     repeat(key(bottom,"⌫","Backspace",3f,this::backspace,false,false),this::backspace);
   }
   key(bottom,enterLabel(),"Enter",1.4f,this::enter,false,false);
 }
 private String enterLabel(){
   switch(imeOptions&EditorInfo.IME_MASK_ACTION){
     case EditorInfo.IME_ACTION_SEARCH:return "Search";case EditorInfo.IME_ACTION_SEND:return "Send";
     case EditorInfo.IME_ACTION_GO:return "Go";case EditorInfo.IME_ACTION_NEXT:return "Next";
     case EditorInfo.IME_ACTION_DONE:return "Done";default:return "↵";
   }
 }
 private void renderUtility(){
   LinearLayout utility=row();
   TextView globe=key(utility,language.shortName,"Language, hold for language and keyboard options",1.32f,()->language(language.next()),false,true);
   GlobeIcon globeIcon=new GlobeIcon(dp(18),silver);globeIcon.setBounds(0,0,dp(18),dp(18));
   globe.setCompoundDrawables(globeIcon,null,null,null);globe.setCompoundDrawablePadding(dp(4));
   globe.setOnLongClickListener(v->{showLanguageOptions(globe);return true;});
   if(rich){
     key(utility,panel==Panel.EDIT?"ABC":"Edit","Editing, clipboard and cursor controls",1.15f,()->openPanel(panel==Panel.EDIT?Panel.KEYS:Panel.EDIT),panel==Panel.EDIT,true);
     micKey=key(utility,"Mic","Dictate on-device",1.05f,this::dictate,false,true);
     readKey=key(utility,"Read","Read selected text with offline voice",1.05f,this::readAloud,false,true);
   }else{
     key(utility,"Keyboard","Choose another keyboard",1.7f,this::chooseKeyboard,false,true);
   }
   key(utility,"⌄","Lower keyboard",.95f,()->{commitBoundary();requestHideSelf(0);},false,true);
   updateVoiceLabels();
 }
 private void chooseKeyboard(){
   commitBoundary();InputMethodManager m=getSystemService(InputMethodManager.class);if(m!=null)m.showInputMethodPicker();
 }
 private void language(KeyboardPolicy.Language next){
   commitBoundary();language=next;prefs().edit().putString("language",next.name()).apply();render();
 }
 private void showLanguageOptions(View anchor){
   PopupMenu menu=new PopupMenu(this,anchor);
   for(KeyboardPolicy.Language item:KeyboardPolicy.Language.values())menu.getMenu().add(1,item.ordinal(),item.ordinal(),item.name);
   menu.getMenu().add(2,10,10,"Full-width keyboard");menu.getMenu().add(2,11,11,"One-handed left");
   menu.getMenu().add(2,12,12,"One-handed right");menu.getMenu().add(2,13,13,suggestionsEnabled?"Turn suggestions off":"Turn suggestions on");
   menu.getMenu().add(2,14,14,"Choose another keyboard");
   menu.setOnMenuItemClickListener(item->{
     int id=item.getItemId();
     if(id<10){language(KeyboardPolicy.Language.values()[id]);return true;}
     if(id==14){chooseKeyboard();return true;}
     commitBoundary();
     if(id==13){suggestionsEnabled=!suggestionsEnabled;prefs().edit().putBoolean("suggestions",suggestionsEnabled).apply();
       canSuggest=KeyboardPolicy.predictionsAllowed(inputType,imeOptions)&&suggestionsEnabled;
     }else{
       handMode=KeyboardPolicy.handMode(id-10);prefs().edit().putInt("hand",handMode).apply();
     }
     render();return true;
   });menu.show();
 }
 private void openPanel(Panel next){if(next!=Panel.KEYS&&!canUseRich())return;commitBoundary();panel=next;render();}
 private void renderEdit(){
   LinearLayout toolbar=row();key(toolbar,"ABC","Return to keyboard",1,()->openPanel(Panel.KEYS),false,true);
   key(toolbar,"Select all","Select all text",1.6f,()->editorAction(android.R.id.selectAll),false,true);
   key(toolbar,"Undo","Undo",1,()->editorAction(android.R.id.undo),false,true);
   key(toolbar,"Redo","Redo",1,()->editorAction(android.R.id.redo),false,true);
   LinearLayout clip=row();key(clip,"Cut","Cut selected text",1,()->editorAction(android.R.id.cut),false,false);
   key(clip,"Copy","Copy selected text",1,()->editorAction(android.R.id.copy),false,false);
   key(clip,"Paste","Paste clipboard into editor",1,()->editorAction(android.R.id.paste),false,false);
   LinearLayout cursor=row();
   repeat(key(cursor,"←","Cursor left",1,()->moveCursor(KeyEvent.KEYCODE_DPAD_LEFT),false,false),()->moveCursor(KeyEvent.KEYCODE_DPAD_LEFT));
   repeat(key(cursor,"↑","Cursor up",1,()->moveCursor(KeyEvent.KEYCODE_DPAD_UP),false,false),()->moveCursor(KeyEvent.KEYCODE_DPAD_UP));
   repeat(key(cursor,"↓","Cursor down",1,()->moveCursor(KeyEvent.KEYCODE_DPAD_DOWN),false,false),()->moveCursor(KeyEvent.KEYCODE_DPAD_DOWN));
   repeat(key(cursor,"→","Cursor right",1,()->moveCursor(KeyEvent.KEYCODE_DPAD_RIGHT),false,false),()->moveCursor(KeyEvent.KEYCODE_DPAD_RIGHT));
   LinearLayout bottom=row();
   key(bottom,"Start","Move cursor to start",1,()->moveCursor(KeyEvent.KEYCODE_MOVE_HOME),false,false);
   key(bottom,"End","Move cursor to end",1,()->moveCursor(KeyEvent.KEYCODE_MOVE_END),false,false);
   repeat(key(bottom,"⌫","Backspace",1,this::backspace,false,false),this::backspace);
   key(bottom,"↵","Enter",1,this::enter,false,false);
 }
 private void editorAction(int action){
   if(!canUseRich())return;commitBoundary();InputConnection c=getCurrentInputConnection();
   // Clipboard actions belong to the editor. We never read the ClipboardManager or save clipboard history.
   if(c==null||!c.performContextMenuAction(action))notice("This app does not support that editing action.");
 }
 private void moveCursor(int code){commitBoundary();sendDownUpKeyEvents(code);}
 private void cursorTrackpad(TextView key){
   key.setOnTouchListener(new View.OnTouchListener(){
     float start,last;boolean drag;
     public boolean onTouch(View v,MotionEvent e){
       switch(e.getActionMasked()){
         case MotionEvent.ACTION_DOWN: tap(v);start=last=e.getRawX();drag=false;break;
         case MotionEvent.ACTION_MOVE:
           if(!drag&&Math.abs(e.getRawX()-start)>dp(13)){drag=true;commitBoundary();key.setPressed(false);}
           if(drag){
             int steps=KeyboardPolicy.cursorSteps(e.getRawX()-last,dp(14));
             for(int n=0;n<Math.abs(steps);n++)sendDownUpKeyEvents(steps<0?KeyEvent.KEYCODE_DPAD_LEFT:KeyEvent.KEYCODE_DPAD_RIGHT);
             last+=steps*dp(14);return true;
           }
           break;
         case MotionEvent.ACTION_UP:case MotionEvent.ACTION_CANCEL:
           if(drag){key.setPressed(false);return true;}break;
         default:break;
       }
       return false;
     }
   });
 }
 private static final String[][] EMOJIS={
   {"😀","😁","😂","🤣","😍","🥰","😉","😎","🤔","🙄","😭","😮","😱","😴","😅","🥺","😤","😇","🤩","😋","😐","🫠","🫡","🤯","🥳","😬","🤗","😏"},
   {"❤️","🔥","💯","✨","🎉","👍","👎","👏","🙏","💪","🤝","👋","👌","✌️","🤞","🤟","🫶","👊","✊","🤲","👀","💀","✅","⭐","💎","💡","🗝️","🔒","🛡️"},
   {"🐶","🐱","🐭","🐹","🐰","🦊","🐻","🐼","🐨","🐯","🦁","🐸","🐵","🐧","🐦","🦋","🌎","🌙","☀️","🌈","🌊","🌲","🌵","🌸","🍀"},
   {"🎂","🍕","☕","🍔","🥑","🌮","🍎","🍇","🍓","🥐","🍟","🍣","🍜","🍩","🍫","⚽","🏆","🚗","🚀","🎵","📷","💻","📱","🕶️","🎮","🎬"},
   {"🇺🇸","🇨🇴","🇲🇽","🇪🇸","🇫🇷","🇩🇪","🇧🇷","🇨🇦","🏳️","🏴","➡️","⬅️","⬆️","⬇️","❓","❗","💬","♻️","⭕","❌","⚠️","©️","™️"}
 };
 private void renderEmoji(){
   LinearLayout bar=row();key(bar,"ABC","Letters",.85f,()->openPanel(Panel.KEYS),false,true);
   key(bar,"Pick GIF","Choose a local GIF file",1.35f,this::pickGif,false,true);
   key(bar,"Insert","Insert selected GIF",1.1f,this::insertGif,false,true);
   key(bar,"Clear","Forget selected GIF",1f,this::clearGif,false,true);
   LinearLayout category=row();String[] categories={"😀","👍","🌿","🍕","⚑"};
   for(int i=0;i<categories.length;i++){final int c=i;key(category,categories[i],"Emoji category "+(i+1),1,()->{emojiCategory=c;render();},emojiCategory==i,true);}
   android.widget.ScrollView list=new android.widget.ScrollView(this);LinearLayout grid=new LinearLayout(this);grid.setOrientation(LinearLayout.VERTICAL);list.addView(grid);keys.addView(list,new LinearLayout.LayoutParams(-1,dp(heightDp()<480?88:145)));
   String[] symbols=EMOJIS[emojiCategory];
   for(int n=0;n<symbols.length;n+=7){LinearLayout r=new LinearLayout(this);grid.addView(r,new LinearLayout.LayoutParams(-1,dp(heightDp()<480?37:46)));
     for(int j=n;j<Math.min(n+7,symbols.length);j++){String symbol=symbols[j];
       android.widget.FrameLayout tile=new android.widget.FrameLayout(this);r.addView(tile,new LinearLayout.LayoutParams(0,-1,1));
       String code=Integer.toHexString(symbol.codePointAt(0));android.widget.ImageView image=new android.widget.ImageView(this);boolean loaded=false;
       try(java.io.InputStream in=getAssets().open("emoji/"+code+".png")){android.graphics.Bitmap bmp=android.graphics.BitmapFactory.decodeStream(in);if(bmp!=null){image.setImageBitmap(bmp);tile.addView(image,new android.widget.FrameLayout.LayoutParams(dp(30),dp(30),Gravity.CENTER));loaded=true;}}catch(java.io.IOException ignored){}
       if(!loaded){TextView glyph=new TextView(this);glyph.setText(symbol);glyph.setTextSize(24);glyph.setGravity(Gravity.CENTER);tile.addView(glyph,new android.widget.FrameLayout.LayoutParams(-1,-1));}
       tile.setContentDescription(symbol);tile.setClickable(true);tile.setFocusable(true);tile.setOnClickListener(v->{tap(v);typeSymbol(symbol);});
     }
   }
   LinearLayout bottom=row();key(bottom,"space","Space",3f,this::space,false,true);
   repeat(key(bottom,"⌫","Backspace",1,this::backspace,false,true),this::backspace);
 }
 private void pickGif(){
   if(!canUseRich())return;commitBoundary();
   Intent i=new Intent(this,GifPickerActivity.class).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
   try{startActivity(i);}catch(RuntimeException e){notice("File picker unavailable");}
 }
 private void clearGif(){
   if(!canUseRich())return;
   String token=getSharedPreferences("gif_selection",0).getString("token","");
   if(token.matches("[a-f0-9-]{36}")){
     revokeUriPermission(GifProvider.uri(this,token),Intent.FLAG_GRANT_READ_URI_PERMISSION);
     new java.io.File(new java.io.File(getCacheDir(),"chosen_gif"),token+".gif").delete();
   }
   getSharedPreferences("gif_selection",0).edit().remove("token").apply();notice("Selected GIF forgotten.");
 }
 private void insertGif(){
   if(!canUseRich())return;commitBoundary();
   String token=getSharedPreferences("gif_selection",0).getString("token","");
   if(!token.matches("[a-f0-9-]{36}")){notice("Pick a GIF first");return;}
   EditorInfo editor=getCurrentInputEditorInfo();boolean supported=false;
   if(editor!=null&&editor.contentMimeTypes!=null)for(String type:editor.contentMimeTypes)if(android.content.ClipDescription.compareMimeTypes("image/gif",type)){supported=true;break;}
   if(!supported){notice("This app does not accept GIF insertion");return;}
   InputConnection c=getCurrentInputConnection();if(c==null){notice("No active editor");return;}
   android.net.Uri uri=GifProvider.uri(this,token);
   if(!"image/gif".equals(getContentResolver().getType(uri))){notice("Choose a GIF again");return;}
   android.view.inputmethod.InputContentInfo info=new android.view.inputmethod.InputContentInfo(uri,new android.content.ClipDescription("Ronin GIF",new String[]{"image/gif"}),null);
   try{if(!c.commitContent(info,InputConnection.INPUT_CONTENT_GRANT_READ_URI_PERMISSION,null))notice("This editor rejected the GIF");}catch(SecurityException e){notice("Android refused the GIF grant");}
 }
 private void notice(String text){android.widget.Toast.makeText(this,text,android.widget.Toast.LENGTH_SHORT).show();}
 private void shift(){
   long at=android.os.SystemClock.uptimeMillis();
   if(capsLock){capsLock=false;caps=false;}else if(caps&&at-shiftAt<400)capsLock=true;else caps=!caps;
   shiftAt=at;refreshLetters();
 }
 private String letter(String raw){return caps?raw.toUpperCase(language.locale()):raw;}
 private void refreshLetters(){
   for(TextView k:letterKeys){String value=letter((String)k.getTag());k.setText(value);k.setContentDescription(value);}
   if(shiftKey!=null){shiftKey.setText(capsLock?"⇪":"⇧");shiftKey.setContentDescription(capsLock?"Caps lock on":"Shift");shiftKey.setActivated(caps);}
 }
 private void automaticCaps(){
   if(!rich||capsLock||digits)return;
   int modes=inputType&(InputType.TYPE_TEXT_FLAG_CAP_CHARACTERS|InputType.TYPE_TEXT_FLAG_CAP_WORDS|InputType.TYPE_TEXT_FLAG_CAP_SENTENCES);
   if(modes==0)return;
   InputConnection c=getCurrentInputConnection();
   try{caps=c!=null&&c.getCursorCapsMode(modes)!=0;}catch(RuntimeException ignored){}
 }
 private void typeLetter(String raw){
   stopVoice();String value=letter(raw);InputConnection c=getCurrentInputConnection();if(c==null)return;
   if(canSuggest&&canUseRich()&&composing.codePointCount(0,composing.length())<32){
     String next=composing+value;
     if(c.setComposingText(next,1))composing=next;
     else {finishComposition();c.commitText(value,1);}
   }else{finishComposition();c.commitText(value,1);}
   if(caps&&!capsLock){caps=false;refreshLetters();}
   refreshSuggestions();
 }
 private void typeSymbol(String value){commitBoundary();InputConnection c=getCurrentInputConnection();if(c!=null)c.commitText(value,1);refreshSuggestions();}
 private void space(){typeSymbol(" ");automaticCaps();refreshLetters();}
 private void enter(){commitBoundary();if(!sendDefaultEditorAction(true))sendDownUpKeyEvents(KeyEvent.KEYCODE_ENTER);automaticCaps();refreshLetters();}
 private void finishComposition(){
   if(!composing.isEmpty()){InputConnection c=getCurrentInputConnection();composing="";if(c!=null)c.finishComposingText();}
   refreshSuggestions();
 }
 private void commitBoundary(){stopVoice();finishComposition();closeAccents();}
 private void backspace(){
   stopVoice();InputConnection c=getCurrentInputConnection();
   if(!composing.isEmpty()&&canUseRich()&&c!=null){
     composing=composing.substring(0,composing.offsetByCodePoints(composing.length(),-1));
     c.setComposingText(composing,1);if(composing.isEmpty())c.finishComposingText();
   }else sendDownUpKeyEvents(KeyEvent.KEYCODE_DEL);
   refreshSuggestions();
 }
 private void refreshSuggestions(){
   if(suggestions==null)return;
   suggestions.removeAllViews();
   if(!voiceStatus.isEmpty()){
     TextView state=new TextView(this);state.setText(voiceStatus);state.setGravity(Gravity.CENTER);state.setTextColor(0xffeaeaea);
     state.setTextSize(12);state.setIncludeFontPadding(false);state.setMaxLines(1);state.setEllipsize(android.text.TextUtils.TruncateAt.END);
     suggestions.addView(state,new LinearLayout.LayoutParams(-1,dp(KeyboardPolicy.suggestionHeight(heightDp()))));return;
   }
   if(canSuggest&&panel==Panel.KEYS&&!composing.isEmpty()){
     List<String> possibilities=LocalSuggestions.forPrefix(composing,language);
     for(String word:possibilities)keyFace(suggestions,word,"Complete "+word,1,()->chooseSuggestion(word),false,KeyboardPolicy.suggestionHeight(heightDp()));
     if(!possibilities.isEmpty())return;
   }
   TextView empty=new TextView(this);empty.setGravity(Gravity.CENTER);empty.setTextColor(0xffd1d1d5);empty.setTextSize(11);empty.setIncludeFontPadding(false);
   empty.setText(canSuggest?"On-device suggestions · " + language.shortName:"Local keyboard · "+language.shortName);
   suggestions.addView(empty,new LinearLayout.LayoutParams(-1,dp(KeyboardPolicy.suggestionHeight(heightDp()))));
 }
 private void chooseSuggestion(String word){
   if(!canUseRich()||!canSuggest||composing.isEmpty())return;
   if(!LocalSuggestions.forPrefix(composing,language).contains(word))return;
   InputConnection c=getCurrentInputConnection();composing="";if(c!=null)c.commitText(word+" ",1);
   automaticCaps();refreshLetters();refreshSuggestions();
 }
 private void closeAccents(){if(accents!=null){accents.dismiss();accents=null;}}
 private boolean showAlternatives(TextView anchor,String value){
   String choices=KeyboardPolicy.alternatives(value,language);if(choices.isEmpty())return false;
   closeAccents();LinearLayout options=new LinearLayout(this);options.setBackground(surface(0xff303030,0xff111111,0xffbfbfbf,13));
   int[] codepoints=choices.codePoints().distinct().toArray();
   int wide=Math.min(dp(45)*codepoints.length,pad.getWidth());if(wide<dp(40))wide=dp(40);
   for(int cp:codepoints){String pick=new String(Character.toChars(cp));keyFace(options,pick,pick,1,()->{closeAccents();if(Character.isLetter(cp)&&!digits)typeLetter(pick);else typeSymbol(pick);},false,45);}
   accents=new PopupWindow(options,wide,dp(48),true);accents.setOutsideTouchable(true);
   int[] at=new int[2];anchor.getLocationOnScreen(at);
   int x=Math.max(0,Math.min(at[0],getResources().getDisplayMetrics().widthPixels-wide));
   try{accents.showAsDropDown(anchor,x-at[0],-anchor.getHeight()-dp(50),Gravity.LEFT);}
   catch(RuntimeException e){closeAccents();return false;}
   return true;
 }
 private TextView key(LinearLayout row,String label,String description,float weight,Runnable action,boolean active,boolean utility){
   return keyFace(row,label,description,weight,action,active,utility?KeyboardPolicy.utilityHeight(heightDp()):KeyboardPolicy.keyHeight(heightDp()));
 }
 private void tap(View view){
   if(org.ronininc.home.Haptics.enabled(this))view.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP);
 }
 private TextView keyFace(LinearLayout row,String label,String description,float weight,Runnable action,boolean active,int height){
   TextView key=new TextView(this);key.setText(label);key.setContentDescription(description);
   int wanted=label.codePointCount(0,label.length())==1?Math.min(21,height-10):label.length()>7?11:height<=26?12:13;
   key.setTextSize(wanted);key.setIncludeFontPadding(false);
   key.setAutoSizeTextTypeUniformWithConfiguration(8,wanted,1,android.util.TypedValue.COMPLEX_UNIT_SP);
   key.setTypeface(Typeface.create("sans-serif-medium",0));
   key.setGravity(Gravity.CENTER);key.setSingleLine();key.setEllipsize(android.text.TextUtils.TruncateAt.END);
   key.setClickable(true);key.setFocusable(true);key.setActivated(active);key.setPadding(dp(1),0,dp(1),0);
   int[][] states={{android.R.attr.state_pressed},{android.R.attr.state_activated},{android.R.attr.state_focused},{}};
   StateListDrawable d=new StateListDrawable();GradientDrawable dark=org.ronininc.home.MotionFX.glass(this,8,false),light=org.ronininc.home.MotionFX.glass(this,8,true);
   d.addState(states[0],silver?dark:light);d.addState(states[1],silver?dark:light);
   d.addState(states[2],surface(silver?0xfff1f1f1:0xff303030,silver?0xffbfbfbf:0xff111111,0xff969696,8));d.addState(states[3],silver?light:dark);
   // Insets are drawable gutters, not dead touch margins; the whole cell receives taps.
   key.setBackground(new InsetDrawable(d,dp(2),dp(2),dp(2),dp(3)));key.setPadding(dp(1),0,dp(1),0);
   int fg=silver?0xff080808:0xfff2f2f2,inv=silver?0xffededed:0xff080808;key.setTextColor(new ColorStateList(states,new int[]{inv,inv,fg,fg}));
   row.addView(key,new LinearLayout.LayoutParams(0,dp(height),weight));
   key.setOnClickListener(v->action.run());
   key.setOnTouchListener((v,e)->{if(e.getActionMasked()==MotionEvent.ACTION_DOWN)tap(v);return false;});
   return key;
 }
 private void repeat(TextView key,Runnable action){
   key.setOnLongClickListener(v->{
     Runnable again=new Runnable(){public void run(){if(!key.isPressed()||!key.isAttachedToWindow()||!visible)return;action.run();key.postDelayed(this,65);}};
     again.run();return true;
   });
 }
}
