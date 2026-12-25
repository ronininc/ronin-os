package org.ronininc.home;
import android.app.Activity;
import android.app.AlertDialog;
import android.appwidget.*;
import android.content.Context;
import android.content.pm.PackageManager;
import android.content.res.TypedArray;
import android.graphics.drawable.Drawable;
import android.text.TextUtils;
import android.view.*;
import android.widget.*;
import java.util.*;
import java.util.function.Consumer;

/** Ronin's own list of widgets. Android has one as well, but on Android 15 it ends by itself when one icon of the system cannot be read, and then nothing opens. */
final class WidgetList {
 private WidgetList(){}
 private static final class Row{
  final AppWidgetProviderInfo widget;final String pack,app,name;
  Row(PackageManager pm,AppWidgetProviderInfo w){
   widget=w;pack=w.provider.getPackageName();String a=pack,n=null;
   try{a=String.valueOf(w.getActivityInfo().applicationInfo.loadLabel(pm));n=w.loadLabel(pm);}catch(RuntimeException unreadable){}
   app=a;name=TextUtils.isEmpty(n)?a:n;
  }
 }
 static AlertDialog show(Activity a,AppWidgetManager manager,Consumer<AppWidgetProviderInfo> chosen){
  PackageManager pm=a.getPackageManager();ArrayList<Row> rows=new ArrayList<>();boolean ours=false;
  for(AppWidgetProviderInfo w:manager.getInstalledProviders())if(WidgetOrder.offered(w.widgetCategory,w.widgetFeatures)){Row r=new Row(pm,w);rows.add(r);ours|=WidgetOrder.ours(r.pack);}
  rows.sort((x,y)->WidgetOrder.compare(x.pack,x.app,x.name,y.pack,y.app,y.name));
  AlertDialog.Builder box=new AlertDialog.Builder(a).setTitle("Choose a widget").setNegativeButton("Cancel",null);
  if(rows.isEmpty())return box.setMessage("No app on this phone offers a widget yet.").show();
  if(!ours)rows.add(0,null);
  return box.setAdapter(new Rows(box.getContext(),rows),(d,i)->{if(rows.get(i)!=null)chosen.accept(rows.get(i).widget);}).show();
 }
 private static final class Rows extends BaseAdapter{
  final Context c;final List<Row> rows;final int bright,soft;
  Rows(Context c,List<Row> rows){this.c=c;this.rows=rows;TypedArray t=c.obtainStyledAttributes(new int[]{android.R.attr.textColorPrimary,android.R.attr.textColorSecondary});bright=t.getColor(0,0xffffffff);soft=t.getColor(1,0xffb9b9b9);t.recycle();}
  private int dp(float n){return Math.round(n*c.getResources().getDisplayMetrics().density);}
  @Override public int getCount(){return rows.size();}
  @Override public Object getItem(int i){return rows.get(i);}
  @Override public long getItemId(int i){return i;}
  @Override public int getViewTypeCount(){return 2;}
  @Override public int getItemViewType(int i){return rows.get(i)==null?1:0;}
  @Override public boolean areAllItemsEnabled(){return false;}
  @Override public boolean isEnabled(int i){return rows.get(i)!=null;}
  private TextView line(float size,int color){TextView t=new TextView(c);t.setTextSize(size);t.setTextColor(color);return t;}
  @Override public View getView(int i,View old,ViewGroup parent){
   Row r=rows.get(i);
   if(r==null){
    TextView t=old==null?line(13,soft):(TextView)old;t.setText("No home node widget is installed yet. Any other widget fits here too.");t.setPadding(dp(24),dp(4),dp(24),dp(10));return t;
   }
   LinearLayout row=(LinearLayout)old;
   if(row==null){
    row=new LinearLayout(c);row.setGravity(Gravity.CENTER_VERTICAL);row.setPadding(dp(24),dp(8),dp(24),dp(8));row.setMinimumHeight(dp(60));
    ImageView icon=new ImageView(c);icon.setScaleType(ImageView.ScaleType.FIT_CENTER);icon.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);LinearLayout.LayoutParams ip=new LinearLayout.LayoutParams(dp(40),dp(40));ip.setMarginEnd(dp(16));row.addView(icon,ip);
    LinearLayout names=new LinearLayout(c);names.setOrientation(LinearLayout.VERTICAL);names.addView(line(16,bright));names.addView(line(13,soft));row.addView(names,new LinearLayout.LayoutParams(0,-2,1));
   }
   LinearLayout names=(LinearLayout)row.getChildAt(1);String below=WidgetOrder.below(r.name,r.app);TextView second=(TextView)names.getChildAt(1);
   ((TextView)names.getChildAt(0)).setText(r.name);second.setText(below);second.setVisibility(below.isEmpty()?View.GONE:View.VISIBLE);icon((ImageView)row.getChildAt(0),r.widget);
   return row;
  }
 }
 private static void icon(ImageView v,AppWidgetProviderInfo w){
  if(v.getTag()==w)return;v.setTag(w);v.setImageDrawable(null);Context c=v.getContext();
  AppLooks.reader.execute(()->{Drawable d=read(c,w);v.post(()->{if(v.getTag()==w)v.setImageDrawable(d);});});
 }
 /** The widget's icon, else its app's, else Android's plain one. */
 private static Drawable read(Context c,AppWidgetProviderInfo w){
  PackageManager pm=c.getPackageManager();
  try{Drawable d=w.loadIcon(c,0);if(d!=null)return d;}catch(RuntimeException unreadable){}
  try{return w.getActivityInfo().applicationInfo.loadIcon(pm);}catch(RuntimeException unreadable){return pm.getDefaultActivityIcon();}
 }
}
