package org.ronininc.home;
final class GridFit {
 static int rows(int usableHeightDp,boolean editing){return Math.max(1,Math.min(6,(usableHeightDp-145-(editing?45:0))/95));}
 static int icon(int desired,int width,int height,int horizontalPadding,int verticalPadding,int labelHeight){
  return Math.max(0,Math.min(desired,Math.min(width-horizontalPadding,height-verticalPadding-labelHeight)));
 }
}
