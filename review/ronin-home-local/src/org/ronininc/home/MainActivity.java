package org.ronininc.home;
import android.app.Activity;
import android.app.AlertDialog;
import android.content.*;
import android.content.pm.ResolveInfo;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.*;
import android.os.Bundle;
import android.provider.Settings;
import android.view.*;
import android.widget.*;
import java.util.*;
import android.view.inputmethod.InputMethodManager;
import android.view.inputmethod.EditorInfo;
import android.text.*;

public final class MainActivity extends Activity {
 private static final int SILVER=0xffe5e5e5, MUTED=0xffb9b9b9;
 private int cols=4,iconSize=56; private boolean labels=true; private HomePager pager; private LinearLayout indicators;
 private LinearLayout root, content, results, suggestions;
 private final ArrayList<ResolveInfo> apps=new ArrayList<>();
 private final ArrayList<String> order=new ArrayList<>();
 private int page=0, rows=4; private boolean arranging;
 private static final class LocalDrag {final String app; LocalDrag(String a){app=a;}}
 private void moveApp(String app,int target){if(target<0||!order.contains(app))return;order.remove(app);order.add(Math.min(target,order.size()),app);saveOrder();refresh();home(false,0);} private boolean searching=false;
 private float sx,sy; private boolean gestureConsumed;
 private EditText searchField; private ScrollView resultScroll; private boolean returning;
 private int dp(float n){return Math.round(n*getResources().getDisplayMetrics().density);}
 private String id(ResolveInfo a){return a.activityInfo.packageName+"/"+a.activityInfo.name;}
 private String label(ResolveInfo a){return a.loadLabel(getPackageManager()).toString();}
 @Override public void onCreate(Bundle b){super.onCreate(b);getWindow().setFlags(WindowManager.LayoutParams.FLAG_SHOW_WALLPAPER,WindowManager.LayoutParams.FLAG_SHOW_WALLPAPER); getWindow().setStatusBarColor(Color.TRANSPARENT);getWindow().setNavigationBarColor(Color.TRANSPARENT);refresh();home(false,0);offerDefaultHome();}
 @Override public void onResume(){super.onResume();if(root!=null&&!searching){refresh();home(false,0);}}
 @Override protected void onNewIntent(Intent i){super.onNewIntent(i);setIntent(i);searching=false;page=0;refresh();home(false,0);offerDefaultHome();}
 private void refresh(){
   apps.clear(); Intent q=new Intent(Intent.ACTION_MAIN);q.addCategory(Intent.CATEGORY_LAUNCHER);
   for(ResolveInfo a:getPackageManager().queryIntentActivities(q,0))
     if(!a.activityInfo.packageName.equals(getPackageName())||a.activityInfo.name.equals(SettingsActivity.class.getName()))apps.add(a);
   apps.sort(Comparator.comparing(this::label,String.CASE_INSENSITIVE_ORDER).thenComparing(this::id));
   order.clear();String saved=getSharedPreferences("MainActivity",0).getString("order","");
   for(String v:saved.split("\\n"))if(!v.isEmpty()&&apps.stream().anyMatch(a->id(a).equals(v))&&!order.contains(v))order.add(v);
   String settingsId=getPackageName()+"/"+SettingsActivity.class.getName();
   if(!order.contains(settingsId)&&apps.stream().anyMatch(a->id(a).equals(settingsId)))order.add(0,settingsId);
   for(ResolveInfo a:apps)if(!order.contains(id(a)))order.add(id(a));
   apps.sort(Comparator.comparingInt(a->order.indexOf(id(a))));
 }
 private void saveOrder(){getSharedPreferences("MainActivity",0).edit().putString("order",String.join("\n",order)).apply();}
 private GradientDrawable shape(int a,int b,int stroke,int radius){
   GradientDrawable g=new GradientDrawable(GradientDrawable.Orientation.TL_BR,new int[]{a,b});g.setCornerRadius(dp(radius));g.setStroke(dp(1),stroke);return g;
 }
 private Drawable satin(){return new RippleDrawable(android.content.res.ColorStateList.valueOf(0x55ffffff),shape(0xff242424,0xff111111,0xff363636,14),null);}
 private TextView text(String s,float size,int color){TextView t=new TextView(this);t.setText(s);t.setTextSize(size);t.setTextColor(color);t.setGravity(Gravity.CENTER);return t;}
 private TextView button(String s,Runnable r){TextView t=text(s,15,SILVER);t.setTypeface(Typeface.create("sans-serif-medium",0));t.setPadding(dp(14),0,dp(14),0);t.setMinHeight(dp(48));t.setBackground(satin());t.setElevation(dp(2));t.setOnClickListener(v->{Haptics.tap(v,false);r.run();});return t;}
 private LinearLayout vertical(){LinearLayout l=new LinearLayout(this);l.setOrientation(1);return l;}
 private LinearLayout horizontal(){LinearLayout l=new LinearLayout(this);l.setGravity(Gravity.CENTER_VERTICAL);return l;}
 private void base(boolean dark){
   root=vertical();root.setPadding(dp(17),dp(20),dp(17),dp(14));root.setBackgroundColor(dark?0xff080808:0x00000000);
   root.setOnApplyWindowInsetsListener((v,in)->{android.graphics.Insets i=in.getInsets(WindowInsets.Type.systemBars()|WindowInsets.Type.displayCutout());v.setPadding(dp(17)+i.left,dp(12)+i.top,dp(17)+i.right,dp(12)+i.bottom);return in;});
   setContentView(root);root.requestApplyInsets();
 }
 private void home(boolean move,int direction){
   if(searchField!=null){InputMethodManager im=getSystemService(InputMethodManager.class);if(im!=null)im.hideSoftInputFromWindow(searchField.getWindowToken(),0);}
   searching=false;searchField=null;resultScroll=null;returning=false;
   android.content.SharedPreferences prefs=getSharedPreferences("appearance",0);
   cols=Math.max(3,Math.min(5,prefs.getInt("columns",4)));
   iconSize=Math.max(42,Math.min(64,prefs.getInt("iconSize",56)));labels=prefs.getBoolean("labels",true);
   android.view.WindowMetrics wm=getWindowManager().getCurrentWindowMetrics();
   android.graphics.Insets wi=wm.getWindowInsets().getInsetsIgnoringVisibility(WindowInsets.Type.systemBars()|WindowInsets.Type.displayCutout());
   int h=Math.round((wm.getBounds().height()-wi.top-wi.bottom)/getResources().getDisplayMetrics().density);
   rows=GridFit.rows(h,arranging);int per=rows*cols;int pages=Math.max(1,(apps.size()+per-1)/per);
   page=Math.max(0,Math.min(pages,page));base(false);
   root.setBackgroundColor(0x00000000);
   if(arranging){LinearLayout edit=horizontal();edit.setGravity(Gravity.END);edit.addView(button("Done",()->{arranging=false;home(false,0);}),new LinearLayout.LayoutParams(-2,dp(45)));root.addView(edit);}
   ArrayList<View> deck=new ArrayList<>();
   for(int pg=0;pg<=pages;pg++){
     LinearLayout screen=vertical();screen.setPadding(dp(3),dp(16),dp(3),dp(6));
     if(pg==pages){
       FrameLayout blank=new FrameLayout(this);TextView hint=text("Hold to customize",14,SILVER);hint.setShadowLayer(dp(4),0,1,Color.BLACK);
       FrameLayout.LayoutParams hp=new FrameLayout.LayoutParams(-2,dp(48),Gravity.CENTER);blank.addView(hint,hp);
       blank.setOnLongClickListener(v->{settings();return true;});hint.setOnLongClickListener(v->{settings();return true;});screen.addView(blank,new LinearLayout.LayoutParams(-1,0,1));
     }else for(int r=0;r<rows;r++){
       LinearLayout row=horizontal();screen.addView(row,new LinearLayout.LayoutParams(-1,0,1));
       for(int c=0;c<cols;c++){int n=pg*per+r*cols+c;if(n<apps.size())row.addView(tile(apps.get(n)),new LinearLayout.LayoutParams(0,-1,1));else row.addView(new View(this),new LinearLayout.LayoutParams(0,-1,1));}
     }
     deck.add(screen);
   }
   pager=new HomePager(this,deck,page,p->{page=p;drawIndicators(deck.size());});root.addView(pager,new LinearLayout.LayoutParams(-1,0,1));
   indicators=horizontal();indicators.setGravity(Gravity.CENTER);root.addView(indicators,new LinearLayout.LayoutParams(-1,dp(32)));drawIndicators(deck.size());
   LinearLayout dock=horizontal();dock.setGravity(Gravity.CENTER);dock.setPadding(dp(12),dp(4),dp(12),dp(4));
   TextView search=button("⌕   Search",this::search);search.setTextSize(15);search.setBackground(new RippleDrawable(android.content.res.ColorStateList.valueOf(0x33ffffff),shape(0xab303030,0x8a0a0a0a,0x55ffffff,27),null));
   dock.addView(search,new LinearLayout.LayoutParams(dp(160),dp(49)));root.addView(dock,new LinearLayout.LayoutParams(-1,dp(59)));
 }
 private void drawIndicators(int count){
   if(indicators==null)return;indicators.removeAllViews();
   for(int i=0;i<count;i++){final int j=i;FrameLayout hit=new FrameLayout(this);View marker=new View(this);GradientDrawable dot=new GradientDrawable();dot.setColor(i==page?0xfff5f7fb:0x80e1e5e9);dot.setCornerRadius(dp(5));marker.setBackground(dot);
     hit.addView(marker,new FrameLayout.LayoutParams(dp(i==page?19:6),dp(6),Gravity.CENTER));hit.setContentDescription("Home page "+(i+1));hit.setOnClickListener(v->{Haptics.tap(v,false);if(pager!=null)pager.page(j,true);});indicators.addView(hit,new LinearLayout.LayoutParams(dp(24),-1));}
 }
 private View tile(ResolveInfo a){
   FitTile tile=new FitTile(this);tile.setOrientation(LinearLayout.VERTICAL);tile.setGravity(Gravity.CENTER);tile.setPadding(dp(3),dp(4),dp(3),dp(4));tile.setContentDescription(label(a));
   FrameLayout frame=new FrameLayout(this);frame.setElevation(dp(4));ImageView icon=new ImageView(this);icon.setImageDrawable(a.loadIcon(getPackageManager()));icon.setScaleType(ImageView.ScaleType.FIT_CENTER);FrameLayout.LayoutParams ip=new FrameLayout.LayoutParams(dp(iconSize),dp(iconSize),Gravity.CENTER);frame.addView(icon,ip);tile.addView(frame,new LinearLayout.LayoutParams(dp(iconSize+4),dp(iconSize+4)));
   TextView name=text(label(a),12,SILVER);name.setVisibility(labels||searching?View.VISIBLE:View.GONE);name.setMaxLines(2);name.setEllipsize(android.text.TextUtils.TruncateAt.END);name.setShadowLayer(dp(3),0,1,Color.BLACK);tile.addView(name,new LinearLayout.LayoutParams(-1,dp(30)));tile.bind(frame,icon,name,dp(iconSize));
   tile.setOnClickListener(v->{Haptics.tap(v,false);launch(a);});
   tile.setOnLongClickListener(v->{new AlertDialog.Builder(this).setTitle(label(a)).setItems(new String[]{"Rearrange by drag","Move earlier","Move later","Move to first page","App info"},(d,i)->{int n=order.indexOf(id(a));if(n<0)return;if(i==4){open(new Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS,android.net.Uri.parse("package:"+a.activityInfo.packageName)));return;} if(i==0){Toast.makeText(this,"Hold an app and drag onto another app",Toast.LENGTH_SHORT).show(); arranging=true;home(false,0);return;} int target=i==1?Math.max(0,n-1):i==2?Math.min(order.size()-1,n+1):0;moveApp(id(a),target);}).show();return true;});
   if(arranging&&!searching) {
     tile.setOnLongClickListener(v->v.startDragAndDrop(ClipData.newPlainText("Ronin local rearrange",""),new View.DragShadowBuilder(v),new LocalDrag(id(a)),0));
     tile.setOnDragListener((v,e)->{if(!(e.getLocalState() instanceof LocalDrag))return false;
       switch(e.getAction()){case DragEvent.ACTION_DRAG_STARTED:return true;case DragEvent.ACTION_DRAG_ENTERED:v.setAlpha(.55f);return true;case DragEvent.ACTION_DRAG_EXITED:case DragEvent.ACTION_DRAG_ENDED:v.setAlpha(1f);return true;case DragEvent.ACTION_DROP:LocalDrag drag=(LocalDrag)e.getLocalState();v.setAlpha(1f);moveApp(drag.app,order.indexOf(id(a)));return true;default:return true;}
     });
   }
   return tile;
 }
 private void launch(ResolveInfo a){Intent i=new Intent(Intent.ACTION_MAIN);i.addCategory(Intent.CATEGORY_LAUNCHER);i.setComponent(new ComponentName(a.activityInfo.packageName,a.activityInfo.name));i.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK|Intent.FLAG_ACTIVITY_RESET_TASK_IF_NEEDED);open(i);}
 private void open(Intent i){try{startActivity(i);}catch(ActivityNotFoundException|SecurityException e){Toast.makeText(this,"Not available on this phone",Toast.LENGTH_SHORT).show();}}
 private void search(){
   arranging=false;searching=true;base(true);LinearLayout bar=horizontal();TextView back=text("‹",32,SILVER);back.setContentDescription("Back to Home");back.setOnClickListener(v->{Haptics.tap(v,false);home(false,0);});bar.addView(back,new LinearLayout.LayoutParams(dp(44),dp(50)));TextView title=text("Search",24,SILVER);title.setGravity(Gravity.START|Gravity.CENTER_VERTICAL);bar.addView(title,new LinearLayout.LayoutParams(0,dp(50),1));root.addView(bar);
   searchField=new EditText(this);searchField.setSingleLine(true);searchField.setTextColor(SILVER);searchField.setHintTextColor(0xff999999);searchField.setHint("Search apps");searchField.setContentDescription("Search installed apps");
   searchField.setBackground(shape(0xff1a1a1a,0xff141414,0xff303030,14));searchField.setPadding(dp(16),0,dp(16),0);searchField.setInputType(InputType.TYPE_CLASS_TEXT);searchField.setImeOptions(EditorInfo.IME_ACTION_SEARCH|EditorInfo.IME_FLAG_NO_PERSONALIZED_LEARNING);searchField.setImportantForAutofill(View.IMPORTANT_FOR_AUTOFILL_NO);searchField.setSaveEnabled(false);searchField.setFilters(new InputFilter[]{new InputFilter.LengthFilter(96)});root.addView(searchField,new LinearLayout.LayoutParams(-1,dp(53)));
   resultScroll=new ScrollView(this);results=vertical();resultScroll.addView(results);root.addView(resultScroll,new LinearLayout.LayoutParams(-1,0,1));
   suggestions=horizontal();root.addView(suggestions,new LinearLayout.LayoutParams(-1,dp(46)));
   searchField.addTextChangedListener(new TextWatcher(){public void beforeTextChanged(CharSequence s,int a,int c,int f){} public void onTextChanged(CharSequence s,int a,int b,int c){} public void afterTextChanged(Editable e){filter();}});
   filter();searchField.requestFocus();searchField.post(()->{if(searching&&searchField!=null){InputMethodManager im=getSystemService(InputMethodManager.class);if(im!=null)im.showSoftInput(searchField,InputMethodManager.SHOW_IMPLICIT);}});
 }
 private void filter(){if(searchField==null)return;results.removeAllViews();suggestions.removeAllViews();String q=searchField.getText().toString().trim();if(q.isEmpty())return;
   List<ResolveInfo> found=new ArrayList<>();for(ResolveInfo a:apps)if(label(a).toLowerCase(Locale.ROOT).contains(q.toLowerCase(Locale.ROOT)))found.add(a);
   for(int j=0;j<Math.min(3,found.size());j++){ResolveInfo a=found.get(j);TextView b=text(label(a),14,SILVER);b.setOnClickListener(v->{Haptics.tap(v,false);launch(a);});b.setBackground(new RippleDrawable(android.content.res.ColorStateList.valueOf(0x33ffffff),new ColorDrawable(Color.TRANSPARENT),new ColorDrawable(Color.WHITE)));b.setSingleLine();b.setEllipsize(android.text.TextUtils.TruncateAt.END);LinearLayout.LayoutParams p=new LinearLayout.LayoutParams(0,dp(44),1);p.setMargins(dp(3),0,dp(3),0);suggestions.addView(b,p);}
   for(int j=0;j<found.size();j+=cols){LinearLayout row=horizontal();results.addView(row,new LinearLayout.LayoutParams(-1,dp(110)));for(int c=0;c<cols;c++)if(j+c<found.size())row.addView(tile(found.get(j+c)),new LinearLayout.LayoutParams(0,-1,1));else row.addView(new View(this),new LinearLayout.LayoutParams(0,-1,1));}
 }
 private void settings(){open(new Intent(this,SettingsActivity.class));}
 private void offerDefaultHome(){
   Intent entry=getIntent();
   if(entry==null||!entry.hasCategory(Intent.CATEGORY_LAUNCHER)||HomeRole.held(this)||getPreferences(0).getBoolean("homeOfferSeenV2",false))return;
   getPreferences(0).edit().putBoolean("homeOfferSeenV2",true).apply();
   new AlertDialog.Builder(this).setTitle("Make Ronin your Home").setMessage("Choose Ronin Home as Android’s default launcher. You can switch back anytime in Ronin Settings.")
    .setNegativeButton("Not now",null).setPositiveButton("Set as Home",(d,w)->HomeRole.request(this)).show();
 }
 @Override public boolean dispatchTouchEvent(MotionEvent e){
   if(arranging)return super.dispatchTouchEvent(e);
   int a=e.getActionMasked();
   if(a==MotionEvent.ACTION_DOWN){sx=e.getX();sy=e.getY();gestureConsumed=false;returning=false;}
   float dx=e.getX()-sx,dy=e.getY()-sy;
   if(searching){
     if(a==MotionEvent.ACTION_MOVE&&!gestureConsumed&&dy>dp(14)&&dy>Math.abs(dx)*1.4f&&(resultScroll==null||!resultScroll.canScrollVertically(-1))){
       MotionEvent cancel=MotionEvent.obtain(e);cancel.setAction(MotionEvent.ACTION_CANCEL);super.dispatchTouchEvent(cancel);cancel.recycle();gestureConsumed=true;returning=true;
     }
     if(returning){
       if(a==MotionEvent.ACTION_MOVE){root.setTranslationY(Math.max(0,dy*.8f));return true;}
       if(a==MotionEvent.ACTION_UP||a==MotionEvent.ACTION_CANCEL){returning=false;if(a==MotionEvent.ACTION_UP&&dy>dp(65)){home(false,0);}else root.animate().translationY(0).setDuration(180).start();return true;}
       return true;
     }
     return super.dispatchTouchEvent(e);
   }
   if(a==MotionEvent.ACTION_UP&&!gestureConsumed&&dy < -dp(65)&&Math.abs(dy)>1.4*Math.abs(dx)){
     MotionEvent cancel=MotionEvent.obtain(e);cancel.setAction(MotionEvent.ACTION_CANCEL);super.dispatchTouchEvent(cancel);cancel.recycle();gestureConsumed=true;search();return true;
   }
   return super.dispatchTouchEvent(e);
 }
 @Override public void onBackPressed(){if(arranging){arranging=false;home(false,0);}else if(searching){home(false,0);}else if(page!=0){if(pager!=null)pager.page(0,true);else{page=0;home(false,0);}}else super.onBackPressed();}
}
