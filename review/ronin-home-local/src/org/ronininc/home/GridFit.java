package org.ronininc.home;
import java.text.BreakIterator;
import java.util.ArrayList;
import java.util.List;
final class GridFit {
 /** The parts of a name that stay in one piece: Android may start a new line between them, never inside one. */
 static List<String> pieces(String name){
  ArrayList<String> all=new ArrayList<>();BreakIterator b=BreakIterator.getLineInstance();b.setText(name);
  for(int from=b.first(),to=b.next();to!=BreakIterator.DONE;from=to,to=b.next()){String s=name.substring(from,to).trim();if(!s.isEmpty())all.add(s);}
  return all;
 }
 /** The text size at which the widest piece still fits its line, so large text gets smaller before it cuts a word in two. */
 static float name(float size,float widest,float room,float least){return widest<=room||widest<=0?size:Math.max(Math.min(size,least),size*room/widest);}
 /** A phone lying on its side: too low for the dock to sit under the apps, so it stands beside them. */
 static boolean side(int widthDp,int heightDp){return widthDp>heightDp&&heightDp<480;}
 /** The room for one page dot: what a finger likes, and less when many pages share the row. */
 static int dot(int wanted,int room,int count){return Math.max(1,Math.min(wanted,room/Math.max(1,count)));}
 /** The columns the owner chose, and more where the screen is wide enough for them. */
 static int columns(int chosen,int widthDp){return Math.max(Math.max(3,Math.min(5,chosen)),Math.min(8,widthDp/125));}
 /** around: what shares the height with the apps (dock, page dots, margins). tile: one app with its name, taller with large text. */
 static int rows(int usableHeightDp,int around,int tile){return Math.max(1,Math.min(6,(usableHeightDp-around)/Math.max(1,tile)));}
 static int icon(int desired,int width,int height,int horizontalPadding,int verticalPadding,int labelHeight){
  return Math.max(0,Math.min(desired,Math.min(width-horizontalPadding,height-verticalPadding-labelHeight)));
 }
}
