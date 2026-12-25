package org.ronininc.home;
final class GridFit {
 /** A phone lying on its side: too low for the dock to sit under the apps, so it stands beside them. */
 static boolean side(int widthDp,int heightDp){return widthDp>heightDp&&heightDp<480;}
 /** The columns the owner chose, and more where the screen is wide enough for them. */
 static int columns(int chosen,int widthDp){return Math.max(Math.max(3,Math.min(5,chosen)),Math.min(8,widthDp/125));}
 /** around: what shares the height with the apps (dock, page dots, margins). tile: one app with its name, taller with large text. */
 static int rows(int usableHeightDp,int around,int tile){return Math.max(1,Math.min(6,(usableHeightDp-around)/Math.max(1,tile)));}
 static int icon(int desired,int width,int height,int horizontalPadding,int verticalPadding,int labelHeight){
  return Math.max(0,Math.min(desired,Math.min(width-horizontalPadding,height-verticalPadding-labelHeight)));
 }
}
